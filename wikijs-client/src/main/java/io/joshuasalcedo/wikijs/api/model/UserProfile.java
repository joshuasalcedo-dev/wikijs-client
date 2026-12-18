// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.UUID;

/// @param handle The name this user is mentioned by in a comment, without the `@`. An empty string for somebody who has not set one, who is therefore not mentionable — nothing is derived from a display name on anybody’s behalf.
/// @param locale The language the wiki writes to this user in — emails today. An empty string means the language of the site the mail is about.
/// @param timezone IANA time zone name, or an empty string to use the client time zone.
/// @param dateFormat Empty string means the locale default.
/// @param cvd Color vision deficiency to adjust the palette for.
/// @param reduceMotion Reduce motion whether or not the operating system asks for it. False follows the system setting.
/// @param underlineLinks Underline every link in page content, rather than only on hover.
/// @param collapseHeaderOnScroll On a desktop-width window, put the breadcrumbs away and shrink the page header while scrolling down a page. Phones and tablets always do.
/// @param contentTextSize How large page content is set. The interface around it is unaffected.
public record UserProfile(
        UUID id,
        String name,
        String email,
        Boolean hasAvatar,
        String handle,
        String location,
        String jobTitle,
        String pronouns,
        String locale,
        String timezone,
        String dateFormat,
        String timeFormat,
        String appearance,
        String cvd,
        Boolean reduceMotion,
        Boolean underlineLinks,
        Boolean collapseHeaderOnScroll,
        String contentTextSize
) {
}
