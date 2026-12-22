package com.thumbnailgen.service;

import java.awt.image.BufferedImage;

/**
 * How bright an image is overall and how much its light and dark areas differ, the two things
 * that decide whether a thumbnail stands out or looks muddy or flat in a feed of small images.
 *
 * @param brightness average brightness from 0 (black) to 255 (white)
 * @param contrast   spread of brightness around that average (standard deviation), from 0 (one flat tone)
 *                   to about 128 (half black, half white)
 */
public record ImageTone(int brightness, int contrast) {

    /** Below this average brightness a thumbnail looks muddy in the feed. */
    public static final int DARK_BELOW = 60;
    /** Above this average brightness a thumbnail fades into YouTube's white light-theme page. */
    public static final int BRIGHT_ABOVE = 215;
    /** Below this contrast a thumbnail looks flat next to punchier ones. */
    public static final int FLAT_BELOW = 32;
    /** At most this many pixels are sampled along each side, so huge uploads are measured quickly. */
    static final int MAX_SAMPLES_PER_SIDE = 256;

    /**
     * Measures {@code image}. Transparent pixels count as white, the way they look once the image is
     * saved as a JPEG for upload.
     */
    public static ImageTone measure(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int stepX = Math.max(1, (int) Math.ceil(width / (double) MAX_SAMPLES_PER_SIDE));
        int stepY = Math.max(1, (int) Math.ceil(height / (double) MAX_SAMPLES_PER_SIDE));
        double sum = 0;
        double sumOfSquares = 0;
        long count = 0;
        for (int y = 0; y < height; y += stepY) {
            for (int x = 0; x < width; x += stepX) {
                double luma = luma(image.getRGB(x, y));
                sum += luma;
                sumOfSquares += luma * luma;
                count++;
            }
        }
        double mean = sum / count;
        double variance = Math.max(0, sumOfSquares / count - mean * mean);
        return new ImageTone((int) Math.round(mean), (int) Math.round(Math.sqrt(variance)));
    }

    /** Perceived brightness of one pixel, with any transparency shown over white. */
    static double luma(int argb) {
        double alpha = ((argb >>> 24) & 255) / 255.0;
        double r = over((argb >> 16) & 255, alpha);
        double g = over((argb >> 8) & 255, alpha);
        double b = over(argb & 255, alpha);
        return 0.299 * r + 0.587 * g + 0.114 * b;
    }

    private static double over(int channel, double alpha) {
        return channel * alpha + 255 * (1 - alpha);
    }

    public boolean isDark() {
        return brightness < DARK_BELOW;
    }

    public boolean isBright() {
        return brightness > BRIGHT_ABOVE;
    }

    public boolean isFlat() {
        return contrast < FLAT_BELOW;
    }
}
