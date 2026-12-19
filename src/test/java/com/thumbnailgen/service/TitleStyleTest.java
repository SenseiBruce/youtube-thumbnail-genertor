package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.List;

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

    @Test
    void resolve_withColourOnly_usesItWithAContrastingOutlineAndTheDefaultFont() {
        TitleStyle style = TitleStyle.resolve(null, "#FFD700", null);

        assertEquals(TitleStyle.CUSTOM_ID, style.presetId());
        assertEquals(new Color(0xFF, 0xD7, 0x00), style.fill());
        assertEquals(Color.BLACK, style.outline());
        assertEquals(ThumbnailTextRenderer.TITLE_FONT, style.font());
        assertNull(style.placement());
        assertEquals(Color.WHITE, TitleStyle.resolve(null, "#1A1A80", null).outline());
    }

    @Test
    void resolve_withOutlineOnly_fillsWhite() {
        TitleStyle style = TitleStyle.resolve(null, null, "ff0000");

        assertEquals(Color.WHITE, style.fill());
        assertEquals(Color.RED, style.outline());
    }

    @Test
    void resolve_withPresetAndColour_keepsPresetFontAndPlacement() {
        TitleStyle style = TitleStyle.resolve("cinematic-red", "#FFFFFF", null);

        assertEquals("cinematic-red", style.presetId());
        assertEquals(Color.WHITE, style.fill());
        assertEquals(Color.BLACK, style.outline(), "a white title must not keep the preset's white outline");
        assertEquals("Montserrat", style.font());
        assertEquals("bottom", style.placement());
    }

    @Test
    void resolve_withPresetAndOutlineOnly_keepsPresetFill() {
        TitleStyle style = TitleStyle.resolve("bold-yellow", " ", "#00F");

        assertEquals(new Color(0xFF, 0xFF, 0x00), style.fill());
        assertEquals(Color.BLUE, style.outline());
    }

    @Test
    void resolve_withoutPresetOrColours_isNull() {
        assertNull(TitleStyle.resolve(null, null, null));
        assertNull(TitleStyle.resolve("", " ", ""));
    }

    @Test
    void resolve_withBothColours_usesBoth() {
        TitleStyle style = TitleStyle.resolve("fun-cyan", "#ffffff", "#000000");

        assertEquals(Color.WHITE, style.fill());
        assertEquals(Color.BLACK, style.outline());
        assertEquals("Comic Sans MS", style.font());
    }

    @Test
    void parseHex_acceptsShortAndLongFormsWithOrWithoutHash() {
        assertEquals(new Color(0xAA, 0xBB, 0xCC), TitleStyle.parseHex("#abc", "color"));
        assertEquals(new Color(0x12, 0x34, 0x56), TitleStyle.parseHex(" 123456 ", "color"));
    }

    @Test
    void parseHex_rejectsAnythingElseNamingTheField() {
        for (String bad : new String[]{"gold", "#12345", "#GGGGGG", "#1234567", "rgb(1,2,3)"}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> TitleStyle.parseHex(bad, "outline"));
            assertEquals("outline must be a hex colour like #FFD700", ex.getMessage());
        }
    }

    @Test
    void resolveAll_keepsTheOrderGivenAndAcceptsCommasOrNewLines() {
        List<TitleStyle> styles = TitleStyle.resolveAll(" Cinematic-Red , bold-yellow\nfun-cyan,");

        assertEquals(List.of("cinematic-red", "bold-yellow", "fun-cyan"),
                styles.stream().map(TitleStyle::presetId).toList());
        assertEquals("bottom", styles.get(0).placement());
    }

    @Test
    void resolveAll_needsTwoToFivePresets() {
        for (String requested : new String[]{null, "", "bold-yellow", "bold-yellow, ,"}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> TitleStyle.resolveAll(requested));
            assertEquals("styles must list 2 to 5 presets, separated by commas", ex.getMessage());
        }
    }

    @Test
    void resolveAll_rejectsARepeatedPreset() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> TitleStyle.resolveAll("bold-yellow,fun-cyan,BOLD-YELLOW"));
        assertEquals("styles must not repeat a preset: bold-yellow", ex.getMessage());
    }

    @Test
    void resolveAll_unknownPresetNamesTheValidOnes() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> TitleStyle.resolveAll("bold-yellow,neon"));
        assertEquals("style must be one of bold-yellow, cinematic-red, minimal-white, fun-cyan", ex.getMessage());
    }
}
