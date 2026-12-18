// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum FeedbackSort {
    TOP("top"),
    NEWEST("newest"),
    RECENT("recent"),
    TRENDING("trending");

    private final String value;

    FeedbackSort(String value) {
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
