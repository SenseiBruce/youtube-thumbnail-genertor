package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TitleStyleTest {

    @Test
    void resolve_turnsPresetColoursIntoFillAndOutline() {
        TitleStyle style = TitleStyle.resolve("fun-cyan");

        assertEquals("fun-cyan", style.presetId());
        assertEquals(new Color(0x00, 0xE5, 0xFF), style.fill());
        assertEquals(new Color(0xFF, 0x00, 0xAA), style.outline());
        assertEquals("Comic Sans MS", style.font());
        assertEquals("top", style.placement());
    }

    @Test
    void resolve_ignoresCaseAndSpaces() {
        assertEquals("cinematic-red", TitleStyle.resolve("  Cinematic-RED ").presetId());
    }

    @Test
    void resolve_missingOrBlankMeansNoStyle() {
        assertNull(TitleStyle.resolve(null));
        assertNull(TitleStyle.resolve("  "));
    }

    @Test
    void resolve_unknownPresetNamesTheValidOnes() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> TitleStyle.resolve("neon"));
        assertEquals("style must be one of bold-yellow, cinematic-red, minimal-white, fun-cyan", ex.getMessage());
    }

    @Test
    void everyListedPresetResolves() {
        for (var preset : new StylePresetService().listPresets()) {
            assertEquals(preset.getId(), TitleStyle.resolve(preset.getId()).presetId());
        }
    }
}
