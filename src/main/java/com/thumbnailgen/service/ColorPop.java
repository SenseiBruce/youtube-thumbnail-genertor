package com.thumbnailgen.service;

import java.awt.image.BufferedImage;

/**
 * Makes a photo's colours bolder and its contrast stronger, the punchy look most
 * YouTube thumbnails use so they stand out in a feed of small images.
 */
public final class ColorPop {

    /** How much further each channel is pushed from the pixel's grey level. */
    static final double SATURATION_BOOST = 1.35;
    /** How much further each channel is pushed from mid-grey. */
    static final double CONTRAST_BOOST = 1.12;
    private static final double MID_GREY = 128.0;

    private ColorPop() {
    }

    /**
     * Returns a copy of {@code src} with saturation and contrast raised; {@code src} is not changed.
     * Greys stay grey, mid-grey stays put, and transparency is kept.
     */
    public static BufferedImage apply(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            src.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
                row[x] = popPixel(row[x]);
            }
            out.setRGB(0, y, w, 1, row, 0, w);
        }
        return out;
    }

    static int popPixel(int argb) {
        int a = (argb >>> 24) & 255;
        int r = (argb >> 16) & 255;
        int g = (argb >> 8) & 255;
        int b = argb & 255;
        double grey = 0.299 * r + 0.587 * g + 0.114 * b;
        return a << 24
                | popChannel(r, grey) << 16
                | popChannel(g, grey) << 8
                | popChannel(b, grey);
    }

    private static int popChannel(int value, double grey) {
        double saturated = grey + (value - grey) * SATURATION_BOOST;
        double contrasted = MID_GREY + (saturated - MID_GREY) * CONTRAST_BOOST;
        return (int) Math.round(Math.max(0, Math.min(255, contrasted)));
    }
}
