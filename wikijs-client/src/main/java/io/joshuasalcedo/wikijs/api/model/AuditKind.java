// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum AuditKind {
    PAGE("page"),
    ASSET("asset"),
    COMMENT("comment"),
    GLOSSARY("glossary"),
    AUTH("auth"),
    PROFILE("profile"),
    ADMIN("admin");

    private final String value;

    AuditKind(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}
