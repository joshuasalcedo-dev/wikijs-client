package io.joshuasalcedo.wikijs.client;

import java.text.Normalizer;
import java.util.Locale;

/** Wiki.js finds a page by its ID or by the hash of its path, not by the path itself. */
public final class PageHash {

    private PageHash() {
    }

    /**
     * The hash to pass to {@code pages().getPagesByPageIdOrHash(...)}. Must give the same as generatePathHash in
     * Wiki.js.
     *
     * @param path path of the page without the locale, such as "guides/install". Empty for the home page.
     */
    public static String of(String path) {
        // As normalizePagePath in Wiki.js does.
        String name = Normalizer.normalize(path.strip().replaceAll("^/+|/+$", "").replaceAll("(?U)\\s+", "-")
                .toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
        if (name.isEmpty()) {
            name = "home";
        }
        int h1 = 0xdeadbeef;
        int h2 = 0x41c6ce57;
        for (int i = 0; i < name.length(); i++) {
            h1 = (h1 ^ name.charAt(i)) * (int) 2654435761L;
            h2 = (h2 ^ name.charAt(i)) * 1597334677;
        }
        h1 = (h1 ^ (h1 >>> 16)) * (int) 2246822507L;
        h1 ^= (h2 ^ (h2 >>> 13)) * (int) 3266489909L;
        h2 = (h2 ^ (h2 >>> 16)) * (int) 2246822507L;
        h2 ^= (h1 ^ (h1 >>> 13)) * (int) 3266489909L;
        return Long.toHexString((h2 & 0x1fffffL) << 32 | Integer.toUnsignedLong(h1));
    }
}
