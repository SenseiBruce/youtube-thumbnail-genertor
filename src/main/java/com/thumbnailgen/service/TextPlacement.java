package com.thumbnailgen.service;

import java.awt.Rectangle;
import java.util.List;
import java.util.Locale;

/**
 * Pure placement math for thumbnail text regions within a safe zone.
 */
public final class TextPlacement {

    /** Default overlay zone when a style omits placement. */
    public static final String DEFAULT_PLACEMENT = "center";
    /** Request value that leaves the title where the image is calmest. */
    public static final String AUTO_PLACEMENT = "auto";
    /** Placement keys a request may name. */
    public static final List<String> PLACEMENTS = List.of("top", "bottom", "left", "right", "center");

    private TextPlacement() {
    }

    /**
     * Turns a request's placement into a key, or null for automatic placement
     * (missing, blank or {@value #AUTO_PLACEMENT}).
     */
    public static String resolvePlacement(String requested) {
        if (requested == null || requested.isBlank()) {
            return null;
        }
        String key = requested.trim().toLowerCase(Locale.ROOT);
        if (AUTO_PLACEMENT.equals(key)) {
            return null;
        }
        if (!PLACEMENTS.contains(key)) {
            throw new IllegalArgumentException("placement must be auto, top, bottom, left, right or center");
        }
        return key;
    }

    public static Rectangle safeZone(int width, int height) {
        return new Rectangle(80, 60, width - 160, height - 120);
    }

    public static Rectangle getPlacementArea(Rectangle safeZone, String placement) {
        String key = placement == null ? DEFAULT_PLACEMENT : placement.toLowerCase();
        switch (key) {
            case "top":
                return new Rectangle(safeZone.x, safeZone.y, safeZone.width, safeZone.height / 3);
            case "bottom":
                return new Rectangle(
                        safeZone.x,
                        safeZone.y + 2 * safeZone.height / 3,
                        safeZone.width,
                        safeZone.height / 3);
            case "left":
                return new Rectangle(safeZone.x, safeZone.y, safeZone.width / 2, safeZone.height);
            case "right":
                return new Rectangle(
                        safeZone.x + safeZone.width / 2,
                        safeZone.y,
                        safeZone.width / 2,
                        safeZone.height);
            default:
                return new Rectangle(
                        safeZone.x + safeZone.width / 4,
                        safeZone.y + safeZone.height / 4,
                        safeZone.width / 2,
                        safeZone.height / 2);
        }
    }
}
