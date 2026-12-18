// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.Map;

/// @param key Directory name under `modules/authentication`.
/// @param useForm Whether logging in through it means submitting a username and password.
/// @param props The module configuration, declared in its `definition.yml`: each entry carries a `type`, `title`, `hint`, `default` and the display hints the admin area renders a control from. A `readOnly` prop is shown but cannot be changed, and is silently kept at its stored value when written to.
/// @param refs Read-only values the administrator needs to configure the other side, such as a callback URL. `{host}` and `{id}` are placeholders for the wiki origin and the strategy ID.
public record AuthModule(
        String key,
        String title,
        String description,
        String logo,
        String icon,
        String color,
        Boolean isAvailable,
        Boolean useForm,
        String usernameType,
        Map<String, Object> props,
        Map<String, Object> refs
) {
}
