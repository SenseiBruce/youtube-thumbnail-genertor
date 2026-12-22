package com.thumbnailgen.service;

import java.awt.image.BufferedImage;

/**
 * Darkens a photo gradually towards its edges and corners, a common thumbnail look that pulls
 * the eye to the subject in the middle and makes a bright title stand out.
 */
public final class Vignette {

    /** Distance from the centre, as a share of the way to a corner, where darkening starts. */
    static final double INNER = 0.45;
    /** How much of the brightness is taken away in the very corners. */
    static final double STRENGTH = 0.6;

    private Vignette() {
    }

    /**
     * Returns a copy of {@code src} with its edges darkened; {@code src} is not changed. The middle
     * stays exactly as it was, hues are kept and transparency is kept.
     */
    public static BufferedImage apply(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            src.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
                row[x] = darken(row[x], factor(x, y, w, h));
            }
            out.setRGB(0, y, w, 1, row, 0, w);
        }
        return out;
    }

    /**
     * Brightness kept at pixel ({@code x}, {@code y}) of a {@code w} x {@code h} image: 1 inside the
     * middle area, easing down to {@code 1 - STRENGTH} at the corners.
     */
    static double factor(int x, int y, int w, int h) {
        double nx = (x + 0.5 - w / 2.0) / (w / 2.0);
        double ny = (y + 0.5 - h / 2.0) / (h / 2.0);
        double distance = Math.min(1.0, Math.sqrt(nx * nx + ny * ny) / Math.sqrt(2.0));
        if (distance <= INNER) {
            return 1.0;
        }
        double t = (distance - INNER) / (1.0 - INNER);
        double eased = t * t * (3 - 2 * t);
        return 1.0 - STRENGTH * eased;
    }

    static int darken(int argb, double factor) {
        int a = (argb >>> 24) & 255;
        int r = (int) Math.round(((argb >> 16) & 255) * factor);
        int g = (int) Math.round(((argb >> 8) & 255) * factor);
        int b = (int) Math.round((argb & 255) * factor);
        return a << 24 | r << 16 | g << 8 | b;
    }
}
