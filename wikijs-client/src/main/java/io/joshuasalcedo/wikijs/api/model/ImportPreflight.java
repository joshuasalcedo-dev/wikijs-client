// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;

/// @param ok False when `errors` is non-empty.
/// @param errors Reasons the package cannot be imported at all.
/// @param warnings Things the import will carry on past, including anything the exporter itself reported it could not represent.
public record ImportPreflight(
        Boolean ok,
        List<String> errors,
        List<String> warnings
) {
}
