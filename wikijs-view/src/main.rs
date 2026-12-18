//! The window of "wikijs view": `wikijs-view URL DIRECTORY`.
//!
//! It is a program of its own, so it stays open after the command has ended. The directory keeps the session, so
//! signing in once is enough, and the page and size of the window from the last time.

#![windows_subsystem = "windows"]

use std::error::Error;
use std::fs;
use std::path::{Path, PathBuf};

use serde_json::{Value, json};
use tao::dpi::LogicalSize;
use tao::event::{Event, WindowEvent};
use tao::event_loop::{ControlFlow, EventLoopBuilder};
use tao::window::WindowBuilder;
use wry::{NewWindowResponse, WebContext, WebViewBuilder};

fn main() {
    let arguments: Vec<String> = std::env::args().skip(1).collect();
    let [url, directory] = arguments.as_slice() else {
        eprintln!("Usage: wikijs-view URL DIRECTORY");
        std::process::exit(2);
    };
    let directory = PathBuf::from(directory);
    if let Err(error) = open(url, &directory) {
        // There is no terminal to print it to.
        let _ = fs::create_dir_all(&directory);
        let _ = fs::write(directory.join("error.log"), format!("{error}\n"));
        std::process::exit(1);
    }
}

fn open(url: &str, directory: &Path) -> Result<(), Box<dyn Error>> {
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

    let mut context = WebContext::new(Some(directory.join("browser")));
    let builder = WebViewBuilder::new_with_web_context(&mut context)
        .with_url(&start)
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

/// "https://docs.example.com" of any address there, and nothing for what is not a website.
fn origin(url: &str) -> Option<&str> {
    let start = ["https://", "http://"].into_iter().find(|scheme| url.starts_with(scheme))?.len();
    let end = url[start..].find(['/', '?', '#']).map_or(url.len(), |index| start + index);
    (end > start && !url[start..end].contains('@')).then(|| &url[..end])
}

#[cfg(test)]
mod tests {
    use super::origin;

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
