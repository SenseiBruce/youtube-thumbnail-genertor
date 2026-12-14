package com.thumbnailgen.service;

import java.util.Locale;

/**
 * How an uploaded image is fitted to the 16:9 thumbnail canvas.
 */
public enum FitMode {
    /** Scale to cover the canvas and trim the overflow evenly from both sides. */
    CROP("crop"),
    /** Show the whole image, filling the empty sides with a blurred, darkened copy of it. */
    PAD("pad"),
    /** Squash or stretch the image to the canvas, ignoring its aspect ratio. */
    STRETCH("stretch");

    private final String value;

    FitMode(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * Parses a request value; a missing or blank value means {@link #CROP}.
     */
    public static FitMode parse(String requested) {
        if (requested == null || requested.isBlank()) {
            return CROP;
        }
        String key = requested.trim().toLowerCase(Locale.ROOT);
        for (FitMode mode : values()) {
            if (mode.value.equals(key)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("fit must be crop, pad or stretch");
    }
}
