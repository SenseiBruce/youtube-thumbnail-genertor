package com.thumbnailgen.service;

import com.thumbnailgen.dto.StylePreset;

import java.awt.Color;
import java.util.Objects;

/**
 * Colours and font for the title, taken from a named style preset.
 *
 * @param presetId  id of the preset this style came from
 * @param fill      solid fill colour of the title letters
 * @param outline   colour of the outline around each letter
 * @param font      font family of the title
 * @param placement title placement key the preset suggests
 */
public record TitleStyle(String presetId, Color fill, Color outline, String font, String placement) {

    public TitleStyle {
        Objects.requireNonNull(presetId, "presetId");
        Objects.requireNonNull(fill, "fill");
        Objects.requireNonNull(outline, "outline");
        Objects.requireNonNull(font, "font");
    }

    /** The preset's primary colour fills the letters and its accent colour outlines them. */
    public static TitleStyle from(StylePreset preset) {
        return new TitleStyle(
                preset.getId(),
                Color.decode(preset.getPrimaryColor()),
                Color.decode(preset.getAccentColor()),
                preset.getFont(),
                preset.getPlacement());
    }

    /**
     * Turns a request's {@code style} value into a style, or null when it is missing or blank.
     */
    public static TitleStyle resolve(String requested) {
        if (requested == null || requested.isBlank()) {
            return null;
        }
        return from(StylePresetService.findPreset(requested));
    }
}
