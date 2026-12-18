// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// A category of the API and how far into it the token reaches. `write` includes `read`. Each route that a personal access token may call says which scope reaches it; every other route — the administration area, and the account’s own passwords, 2FA, passkeys and tokens — refuses personal tokens whatever their scopes.
public enum PersonalTokenScope {
    PAGES_READ("pages:read"),
    PAGES_WRITE("pages:write"),
    ASSETS_READ("assets:read"),
    ASSETS_WRITE("assets:write"),
    COMMENTS_READ("comments:read"),
    COMMENTS_WRITE("comments:write"),
    GLOSSARY_READ("glossary:read"),
    GLOSSARY_WRITE("glossary:write"),
    NAVIGATION_READ("navigation:read"),
    NAVIGATION_WRITE("navigation:write"),
    APPROVALS_READ("approvals:read"),
    APPROVALS_WRITE("approvals:write"),
    PROFILE_READ("profile:read"),
    PROFILE_WRITE("profile:write"),
    MCP_READ("mcp:read"),
    MCP_WRITE("mcp:write");

    private final String value;

    PersonalTokenScope(String value) {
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
