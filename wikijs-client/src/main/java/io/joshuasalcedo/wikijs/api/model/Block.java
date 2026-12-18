// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param block Element suffix — the block renders as `<block-{block}>`.
/// @param version The block's version, `MAJOR.MINOR.PATCH`, as the installed code declares it: from the compiled manifest for a built-in block, which is always `1.0.0` since it ships with the wiki, and from the imported package for a custom one.
/// @param icon Blueprint icon name, resolved as `/_assets/icons/ultraviolet-{icon}.svg`.
/// @param isCustom False for blocks registered from the compiled block manifest. True for one imported as a `.wkblock` package, which is stored in the database and may be deleted.
/// @param isChild True for a block that only ever appears inside another one — `block-tab` inside `block-tabs`. It has no row of its own and nothing to switch on or off, since it is available wherever its parent is, and `isEnabled` is therefore always true for one. It is listed so that an editor can build a parameters form from the props it declares; a caller offering blocks to INSERT should leave it out.
/// @param inline True for a block that sits in a line of text rather than on a line of its own — `:block-color[#ff6600]{…}` in markdown, `block-color:[#ff6600, …]` in AsciiDoc. What goes between the brackets is its value, kept as the element's text so a reader without the component still sees it; `template` is the value an editor starts it with.
/// @param container True for a block whose body is always page content, edited in place — a tab, a spoiler, a list of steps — rather than a source the block reads. What an editor goes by when the body itself cannot say: an empty body, or one that is a single code block, reads the same as a source. False leaves the body to decide.
/// @param template Body the editor writes between the opening and closing lines when inserting the block, for a block whose content is other blocks. Empty for a block that takes none.
/// @param asciidocTemplate The same starter body written in AsciiDoc, for a block whose template spells structure that syntax writes differently — nested blocks, or a list with paragraphs attached to its items. Empty for almost every block: a body that is one fenced source is rewritten mechanically, and one that is plain prose reads the same in both syntaxes.
/// @param contentEditor Names an editor for the block's body, which the markdown editor offers as an "Edit Content" lens above the block alongside "Edit Block Parameters". A key the frontend resolves to a component, for a block whose body is a fenced source the props form cannot describe. Empty for a block that names none, which is most of them.
/// @param attributes Every attribute the block's component reads, the ones the wiki writes itself (a math block's `inline`) as well as the authorable ones in `props`. What a sanitizer lets through on the element, server and browser alike; not something to build a form from.
/// @param urlAttributes Those of `attributes` that hold an address — every `file` prop, and any other the block flags. A sanitizer refuses one whose scheme a link may not have, as it does for `href` and `src`.
/// @param props The block's authorable attributes, as its component declares them — what the editor's block picker turns into a form. Describes the code that is installed rather than a copy of it made when the block was registered: read from the compiled manifest for a built-in block, and from the definition stored with its package for an imported one.
public record Block(
        UUID id,
        String block,
        String version,
        String name,
        String description,
        String icon,
        Boolean isEnabled,
        Boolean isCustom,
        Boolean isChild,
        Boolean inline,
        Boolean container,
        Map<String, BlockConfigValueValue> config,
        String template,
        String asciidocTemplate,
        String contentEditor,
        List<String> attributes,
        List<String> urlAttributes,
        List<PropsItem> props
) {

    /// @param value A string, number or boolean, as the prop's type: what the editor starts the prop on when the block is inserted — or, when locked, the only value it may have. Empty stands for the block's own default.
    /// @param locked Whether authors may change it. A locked value is written onto every element of the block when a page is rendered, replacing whatever the source gave it.
    public record BlockConfigValueValue(
            Object value,
            Boolean locked
    ) {
    }

    /// @param name Attribute name, as written on the element.
    /// @param type What kind of field to offer for it. `file` is the address of a file, offered with the file manager; it is always one of `urlAttributes`. `page` is the path of a page on this wiki, without a leading slash, offered with the file manager too, and `folder` the path of a folder, empty for the site root.
    /// @param localeProp A `page` or `folder` prop only: the name of the block's prop that says which locale the page or folder is in. A pick fills it in too, left empty for one in the editing page's own locale.
    /// @param accept A `file` prop only: what the file manager lets an author pick, as HTML's `accept` attribute writes it — MIME types, whole kinds (`image/*`) and extensions (`.cast`), comma-separated. Absent takes any file. A typed address is not held to it.
    /// @param options The choices a `select` offers. A plain string where the value IS the wording; an object where they differ — a tab's header level is offered as "Heading 3" and written as `3`.
    /// @param default_ Value the field starts on, and the one worth leaving out of the markup.
    public record PropsItem(
            String name,
            Type type,
            String label,
            String hint,
            Boolean required,
            String localeProp,
            String accept,
            List<Object> options,
            @JsonProperty("default") Object default_
    ) {

        /// What kind of field to offer for it. `file` is the address of a file, offered with the file manager; it is always one of `urlAttributes`. `page` is the path of a page on this wiki, without a leading slash, offered with the file manager too, and `folder` the path of a folder, empty for the site root.
        public enum Type {
            STRING("string"),
            NUMBER("number"),
            BOOLEAN("boolean"),
            SELECT("select"),
            ICON("icon"),
            FILE("file"),
            PAGE("page"),
            FOLDER("folder");

            private final String value;

            Type(String value) {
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
    }
}
