//! The window of "wikijs view": `wikijs-view URL DIRECTORY BROWSER`.
//!
//! It is a program of its own, so it stays open after the command has ended. The directory is the one of the site, and
//! keeps the page and size of the window from the last time. BROWSER is the same directory for all sites of a wiki, and
//! keeps the session, so signing in once is enough.

#![windows_subsystem = "windows"]

use std::error::Error;
use std::fs;
use std::path::{Path, PathBuf};

use serde_json::{Value, json};
use tao::dpi::LogicalSize;
use tao::event::{Event, WindowEvent};
use tao::event_loop::{ControlFlow, EventLoopBuilder};
use tao::window::WindowBuilder;
use wry::cookie::Cookie;
use wry::{NewWindowResponse, WebContext, WebView, WebViewBuilder};

/// The name that Wiki.js gives to the cookie.
const SESSION: &str = "wikiSession";

fn main() {
    let arguments: Vec<String> = std::env::args().skip(1).collect();
    let [url, directory, browser] = arguments.as_slice() else {
        eprintln!("Usage: wikijs-view URL DIRECTORY BROWSER");
        std::process::exit(2);
    };
    let directory = PathBuf::from(directory);
    if let Err(error) = open(url, &directory, Path::new(browser)) {
        // There is no terminal to print it to.
        let _ = fs::create_dir_all(&directory);
        let _ = fs::write(directory.join("error.log"), format!("{error}\n"));
        std::process::exit(1);
    }
}

fn open(url: &str, directory: &Path, browser: &Path) -> Result<(), Box<dyn Error>> {
    let site = origin(url).ok_or("Not the address of a website")?.to_string();
    fs::create_dir_all(directory)?;
    let state_file = directory.join("window.json");
    let state: Value = fs::read_to_string(&state_file)
        .ok()
        .and_then(|text| serde_json::from_str(&text).ok())
        .unwrap_or_default();
    let start = state["url"].as_str().filter(|last| origin(last) == Some(&site)).unwrap_or(url).to_string();
    let width = state["width"].as_f64().unwrap_or(1280.0).clamp(400.0, 8000.0);
    let height = state["height"].as_f64().unwrap_or(860.0).clamp(300.0, 8000.0);

    let event_loop = EventLoopBuilder::<String>::with_user_event().build();
    let titles = event_loop.create_proxy();
    let window = WindowBuilder::new()
        .with_title(site.split("://").last().unwrap_or("Wiki"))
        .with_inner_size(LogicalSize::new(width, height))
        .with_maximized(state["maximized"].as_bool().unwrap_or(false))
        .build(&event_loop)?;

    let mut context = WebContext::new(Some(browser.to_path_buf()));
    let builder = WebViewBuilder::new_with_web_context(&mut context)
        .with_url("about:blank")
        .with_document_title_changed_handler(move |title| {
            let _ = titles.send_event(title);
        })
        // Links that open a new tab go to the usual browser.
        .with_new_window_req_handler(|link, _| {
            if origin(&link).is_some() {
                let _ = open::that_detached(link);
            }
            NewWindowResponse::Deny
        });
    #[cfg(not(target_os = "linux"))]
    let webview = builder.build(&window)?;
    #[cfg(target_os = "linux")]
    let webview = {
        use tao::platform::unix::WindowExtUnix;
        use wry::WebViewBuilderExtUnix;
        builder.build_gtk(window.default_vbox().ok_or("The window has no content")?)?
    };

    // Before the first page is loaded, or Wiki.js would already have started a new session.
    share_session(&webview, &site, directory);
    webview.load_url(&start)?;

    event_loop.run(move |event, _, control_flow| {
        *control_flow = ControlFlow::Wait;
        match event {
            Event::UserEvent(title) if !title.is_empty() => window.set_title(&title),
            Event::WindowEvent { event: WindowEvent::CloseRequested, .. } => {
                let last = webview.url().ok().filter(|last| origin(last) == Some(&site) && !last.contains("/login"));
                let size = window.inner_size().to_logical::<f64>(window.scale_factor());
                // A maximized window keeps the size it has otherwise.
                let (width, height) = if window.is_maximized() { (width, height) } else { (size.width, size.height) };
                let state = json!({
                    "url": last.unwrap_or_else(|| start.clone()),
                    "width": width, "height": height, "maximized": window.is_maximized(),
                });
                let _ = fs::write(&state_file, state.to_string());
                *control_flow = ControlFlow::Exit;
            }
            _ => {}
        }
    });
}

/// All sites of a wiki have the same sessions, but a browser only sends a cookie to the site it is from. So this site
/// gets the session that was used last. If that fails, the user has to sign in, as without it.
fn share_session(webview: &WebView, site: &str, directory: &Path) {
    let Some(host) = site.split("://").last().and_then(|address| address.split(':').next()) else { return };
    // Only from sites that "wikijs view" has opened. Any website that was visited could have a cookie with this name.
    let known: Vec<String> = directory
        .parent()
        .and_then(|parent| fs::read_dir(parent).ok())
        .into_iter()
        .flatten()
        .flatten()
        .filter_map(|entry| entry.file_name().into_string().ok())
        .filter_map(|name| name.split('_').next().map(str::to_string))
        .collect();
    if let Some(session) = webview.cookies().ok().and_then(|cookies| newest_session(cookies, &known))
        && session.domain() != Some(host)
    {
        let mut session = session;
        session.set_domain(host.to_string());
        let _ = webview.set_cookie(&session);
    }
}

fn newest_session(cookies: Vec<Cookie<'static>>, known: &[String]) -> Option<Cookie<'static>> {
    cookies
        .into_iter()
        .filter(|cookie| cookie.name() == SESSION)
        .filter(|cookie| cookie.domain().is_some_and(|domain| known.iter().any(|name| name == domain)))
        .max_by_key(|cookie| cookie.expires_datetime())
}

/// "https://docs.example.com" of any address there, and nothing for what is not a website.
fn origin(url: &str) -> Option<&str> {
    let start = ["https://", "http://"].into_iter().find(|scheme| url.starts_with(scheme))?.len();
    let end = url[start..].find(['/', '?', '#']).map_or(url.len(), |index| start + index);
    (end > start && !url[start..end].contains('@')).then(|| &url[..end])
}

#[cfg(test)]
mod tests {
    use super::{newest_session, origin};
    use wry::cookie::Cookie;

    #[test]
    fn takes_the_newest_session_of_a_known_site() {
        let cookie = |text: &str| Cookie::parse(text.to_string()).unwrap();
        let cookies = vec![
            cookie("wikiSession=old; Domain=a.example.com; Expires=Fri, 01 Jan 2027 00:00:00 GMT"),
            cookie("wikiSession=new; Domain=b.example.com; Expires=Sat, 02 Jan 2027 00:00:00 GMT"),
            cookie("wikiSession=foreign; Domain=evil.example; Expires=Sun, 03 Jan 2027 00:00:00 GMT"),
            cookie("other=x; Domain=b.example.com; Expires=Sun, 03 Jan 2027 00:00:00 GMT"),
        ];
        let known = ["a.example.com".to_string(), "b.example.com".to_string()];
        assert_eq!(newest_session(cookies.clone(), &known).map(|found| found.value().to_string()), Some("new".into()));
        assert!(newest_session(cookies, &[]).is_none());
    }

    #[test]
    fn finds_the_origin() {
        assert_eq!(origin("https://a.example.com/en/home?x=1"), Some("https://a.example.com"));
        assert_eq!(origin("http://localhost:3000"), Some("http://localhost:3000"));
        assert_eq!(origin("https://a.example.com?x"), Some("https://a.example.com"));
        for other in ["file:///etc/passwd", "javascript:alert(1)", "https://", "https://a.example.com@evil.example"] {
            assert_eq!(origin(other), None);
        }
    }
}
