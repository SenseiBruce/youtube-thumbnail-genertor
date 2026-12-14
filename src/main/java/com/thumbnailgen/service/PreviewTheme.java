package com.thumbnailgen.service;

import java.awt.Color;
import java.util.Locale;

/**
 * Page colours behind a size preview, matching YouTube's dark and light themes.
 */
public enum PreviewTheme {
    DARK(new Color(15, 15, 15), new Color(241, 241, 241), new Color(170, 170, 170)),
    LIGHT(Color.WHITE, new Color(15, 15, 15), new Color(96, 96, 96));

    private final Color background;
    private final Color text;
    private final Color mutedText;

    PreviewTheme(Color background, Color text, Color mutedText) {
        this.background = background;
        this.text = text;
        this.mutedText = mutedText;
    }

    public Color getBackground() {
        return background;
    }

    public Color getText() {
        return text;
    }

    public Color getMutedText() {
        return mutedText;
    }

    /**
     * Parses {@code dark} or {@code light}, ignoring case. A blank value means dark.
     */
    public static PreviewTheme parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return DARK;
        }
        switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "dark":
                return DARK;
            case "light":
                return LIGHT;
            default:
                throw new IllegalArgumentException("theme must be dark or light");
        }
    }
}
