package com.thumbnailgen.service;

import com.thumbnailgen.dto.StylePreset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StylePresetServiceTest {

    @Test
    void listPresets_returnsFourNamedPalettes() {
        StylePresetService service = new StylePresetService();
        assertEquals(4, service.listPresets().size());
        assertFalse(service.listPresets().get(0).getId().isBlank());
        assertEquals("center", service.listPresets().get(0).getPlacement());
    }

    @Test
    void findPreset_matchesIdIgnoringCaseAndSpaces() {
        StylePreset preset = StylePresetService.findPreset("  Cinematic-RED ");
        assertEquals("cinematic-red", preset.getId());
        assertEquals("#FF2D2D", preset.getPrimaryColor());
    }

    @Test
    void findPreset_blankMeansNoPreset() {
        assertNull(StylePresetService.findPreset(null));
        assertNull(StylePresetService.findPreset("  "));
    }

    @Test
    void findPreset_unknownIdListsTheValidOnes() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class, () -> StylePresetService.findPreset("neon"));
        assertTrue(ex.getMessage().contains("bold-yellow"), ex.getMessage());
        assertTrue(ex.getMessage().contains("fun-cyan"), ex.getMessage());
    }

    @Test
    void styleFor_usesPresetColorsAndPlacementUnlessOverridden() {
        StylePreset preset = StylePresetService.findPreset("fun-cyan");
        AIAssistantService.ThumbnailStyle style = StylePresetService.styleFor(preset, "HELLO", null);
        assertEquals("HELLO", style.title);
        assertEquals("#00E5FF", style.primaryColor);
        assertEquals("#FF00AA", style.accentColor);
        assertEquals("Comic Sans MS", style.font);
        assertEquals("top", style.placement);
        assertEquals("left", StylePresetService.styleFor(preset, "HELLO", "left").placement);
    }
}
