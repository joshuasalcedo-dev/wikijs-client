package io.joshuasalcedo.wikijs.client;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageHashTest {

    /** The hashes come from normalizePagePath and generatePathHash in Wiki.js 3.10.1. */
    @ParameterizedTest
    @CsvSource({"home,1867eaf483ceab", "'',1867eaf483ceab", "/engineering/snippets/,10f90c3b43eee7",
            "/Dök/ü-x/,12b5fd6b7e741f", "' My Page/a_b ',14d2166e513dcf", "a/😀,11167affe259dd"})
    void isTheSameAsInWikiJs(String path, String hash) {
        assertEquals(hash, PageHash.of(path));
    }
}
