package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FitModeTest {

    @Test
    void parse_missingOrBlank_isCrop() {
        assertEquals(FitMode.CROP, FitMode.parse(null));
        assertEquals(FitMode.CROP, FitMode.parse("  "));
    }

    @Test
    void parse_acceptsEachModeIgnoringCaseAndSpaces() {
        assertEquals(FitMode.CROP, FitMode.parse("crop"));
        assertEquals(FitMode.PAD, FitMode.parse(" PAD "));
        assertEquals(FitMode.STRETCH, FitMode.parse("Stretch"));
    }

    @Test
    void parse_unknownValue_throws() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> FitMode.parse("zoom"));
        assertEquals("fit must be crop, pad or stretch", e.getMessage());
    }
}
