// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// Where an idea stands. `open` is also what an idea nobody has moved yet is: creating one writes no status.
public enum FeedbackStatus {
    OPEN("open"),
    UNDER_REVIEW("underReview"),
    PLANNED("planned"),
    IN_PROGRESS("inProgress"),
    COMPLETED("completed"),
    CLOSED("closed");

    private final String value;

    FeedbackStatus(String value) {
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
