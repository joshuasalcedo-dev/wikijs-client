// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;
import java.util.Map;

/// @param key Directory name under `modules/comments`, or `default` for the provider the wiki implements itself.
/// @param website The provider's own site.
/// @param isBuiltIn Whether this is the wiki’s own provider. It stores comments here, in the `comments` table, and draws them on a Talk tab beside the article rather than under it.
/// @param isSelected Whether this is the provider the site uses. At most one provider is: two comment widgets on a page are two separate discussions of it, and neither is the discussion.
/// @param requires The config keys that must hold a value before the provider can be used. A selected provider missing one of these contributes nothing rather than a widget pointed at no account.
/// @param props The configuration fields the module declares, as the admin area renders them. Read-only: what a module needs configured is a property of the module, not of the site.
/// @param config The stored value of each prop, completed from the module's defaults. A prop marked sensitive — the built-in provider's Akismet key — is replaced by a fixed mask, and sending that mask back means “leave it as it is”.
public record CommentsProvider(
        String key,
        String title,
        String description,
        String website,
        String icon,
        Boolean isBuiltIn,
        Boolean isSelected,
        List<String> requires,
        Map<String, Object> props,
        Map<String, Object> config
) {
}
