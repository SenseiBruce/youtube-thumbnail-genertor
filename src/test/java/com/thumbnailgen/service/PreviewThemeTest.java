package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreviewThemeTest {

    @Test
    void parse_blankMeansDark() {
        assertEquals(PreviewTheme.DARK, PreviewTheme.parse(null));
        assertEquals(PreviewTheme.DARK, PreviewTheme.parse("  "));
    }

    @Test
    void parse_ignoresCaseAndSpaces() {
        assertEquals(PreviewTheme.LIGHT, PreviewTheme.parse(" Light "));
        assertEquals(PreviewTheme.DARK, PreviewTheme.parse("DARK"));
    }

    @Test
    void parse_rejectsUnknownTheme() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PreviewTheme.parse("sepia"));
        assertEquals("theme must be dark or light", ex.getMessage());
    }
}
