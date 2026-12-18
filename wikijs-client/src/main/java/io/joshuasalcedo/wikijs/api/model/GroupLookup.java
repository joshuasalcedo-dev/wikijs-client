// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.UUID;

/// A group as a picker shows one: its name, and nothing about what it may do.
public record GroupLookup(
        UUID id,
        String name
) {
}
