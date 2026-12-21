package com.thumbnailgen.service;

import com.thumbnailgen.dto.StylePreset;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Colours and font for the title, taken from a named style preset or from colours sent in a request.
 *
 * @param presetId  id of the preset this style came from, or {@link #CUSTOM_ID} for colours sent without one
 * @param fill      solid fill colour of the title letters
 * @param outline   colour of the outline around each letter
 * @param font      font family of the title
 * @param placement title placement key the preset suggests, or null to place the title automatically
 */
public record TitleStyle(String presetId, Color fill, Color outline, String font, String placement) {

    /** Preset id of a style made only from a request's own colours. */
    public static final String CUSTOM_ID = "custom";

    private static final Pattern HEX = Pattern.compile("#?([0-9a-fA-F]{3}|[0-9a-fA-F]{6})");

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

    /**
     * Like {@link #resolve(String)}, with the title's own {@code color} and {@code outline}
     * (hex such as {@code #FFD700}) laid over the preset, or over the default title look when
     * there is no preset. A colour that is missing keeps the preset's, except that setting only
     * {@code color} picks a black or white outline, whichever stands out against it, so the
     * letters never blend into their own outline. Setting only {@code outline} without a preset
     * fills the letters white. Returns null when neither a preset nor a colour is sent.
     */
    public static TitleStyle resolve(String requested, String color, String outline) {
        TitleStyle base = resolve(requested);
        Color fill = parseHex(color, "color");
        Color edge = parseHex(outline, "outline");
        if (fill == null && edge == null) {
            return base;
        }
        Color resolvedFill = fill != null ? fill : base != null ? base.fill() : Color.WHITE;
        Color resolvedOutline = edge != null ? edge
                : fill == null && base != null ? base.outline() : contrastingOutline(resolvedFill);
        return new TitleStyle(
                base != null ? base.presetId() : CUSTOM_ID,
                resolvedFill,
                resolvedOutline,
                base != null ? base.font() : ThumbnailTextRenderer.TITLE_FONT,
                base != null ? base.placement() : null);
    }

    /**
     * Parses {@code #RRGGBB} or {@code #RGB}, with or without the {@code #}; null when missing or blank.
     */
    static Color parseHex(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        if (!HEX.matcher(value).matches()) {
            throw new IllegalArgumentException(field + " must be a hex colour like #FFD700");
        }
        String digits = value.startsWith("#") ? value.substring(1) : value;
        if (digits.length() == 3) {
            digits = "" + digits.charAt(0) + digits.charAt(0) + digits.charAt(1) + digits.charAt(1)
                    + digits.charAt(2) + digits.charAt(2);
        }
        return new Color(Integer.parseInt(digits, 16));
    }

    /** Black for a light fill, white for a dark one. */
    static Color contrastingOutline(Color fill) {
        double brightness = (fill.getRed() * 0.299 + fill.getGreen() * 0.587 + fill.getBlue() * 0.114) / 255.0;
        return brightness > 0.5 ? Color.BLACK : Color.WHITE;
    }

    /**
     * Turns a request's {@code styles} value, preset ids separated by commas or new lines, into one
     * style per preset in the order given. There must be {@value PromptEnhancerService#MIN_VARIANT_COUNT}
     * to {@value PromptEnhancerService#MAX_VARIANT_COUNT} presets, none repeated.
     */
    public static List<TitleStyle> resolveAll(String requested) {
        List<TitleStyle> styles = new ArrayList<>();
        if (requested != null) {
            for (String id : requested.split("[,\\r\\n]+")) {
                if (id.isBlank()) {
                    continue;
                }
                TitleStyle style = resolve(id);
                for (TitleStyle earlier : styles) {
                    if (earlier.presetId().equals(style.presetId())) {
                        throw new IllegalArgumentException("styles must not repeat a preset: " + style.presetId());
                    }
                }
                styles.add(style);
            }
        }
        if (styles.size() < PromptEnhancerService.MIN_VARIANT_COUNT
                || styles.size() > PromptEnhancerService.MAX_VARIANT_COUNT) {
            throw new IllegalArgumentException("styles must list " + PromptEnhancerService.MIN_VARIANT_COUNT
                    + " to " + PromptEnhancerService.MAX_VARIANT_COUNT + " presets, separated by commas");
        }
        return styles;
    }
}
