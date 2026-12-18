// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ApiKeyExpiration {
    _7D("7d"),
    _30D("30d"),
    _90D("90d"),
    _180D("180d"),
    _1Y("1y"),
    _3Y("3y");

    private final String value;

    ApiKeyExpiration(String value) {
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
