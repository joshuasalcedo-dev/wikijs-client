// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.UUID;

/// A user as a picker shows one: what a page byline or a comment already shows, and nothing about the account behind it.
///
/// @param handle Without the `@`. An empty string for somebody who has not picked one.
/// @param hasAvatar Whether `/_user/{id}/avatar` has a picture to serve.
public record UserLookup(
        UUID id,
        String name,
        String handle,
        Boolean hasAvatar
) {
}
