package com.thumbnailgen.service;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;

/**
 * Draws a coloured frame around a thumbnail, in one colour or a two-colour gradient, so it stands
 * out from the thumbnails next to it in the feed.
 */
public final class ThumbnailBorder {

    /** Frame width used when none is sent, in pixels on a 1280-wide thumbnail. */
    public static final int DEFAULT_WIDTH = 16;
    /** Thinnest frame allowed, in pixels on a 1280-wide thumbnail. */
    public static final int MIN_WIDTH = 4;
    /** Thickest frame allowed, in pixels on a 1280-wide thumbnail. */
    public static final int MAX_WIDTH = 60;
    /** Frame colour used when none is sent. */
    public static final Color DEFAULT_COLOR = Color.WHITE;

    /** Opacity of the thin dark line inside the frame that keeps it apart from a bright photo. */
    static final float INNER_LINE_ALPHA = 0.35f;
    /** Width of that line, in pixels on a 1280-wide thumbnail. */
    static final int INNER_LINE_WIDTH = 3;

    private static final double REFERENCE_WIDTH = ImageEnhancer.TARGET_WIDTH;

    private ThumbnailBorder() {
    }

    /**
     * Parses a request's {@code width}; a missing or blank value means {@value #DEFAULT_WIDTH}.
     */
    public static int parseWidth(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_WIDTH;
        }
        int width;
        try {
            width = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(widthMessage());
        }
        if (width < MIN_WIDTH || width > MAX_WIDTH) {
            throw new IllegalArgumentException(widthMessage());
        }
        return width;
    }

    private static String widthMessage() {
        return "width must be a whole number from " + MIN_WIDTH + " to " + MAX_WIDTH;
    }

    /** Parses a frame colour (hex like {@code #FFD700}); null when missing or blank. */
    public static Color parseColor(String raw, String field) {
        return TitleStyle.parseHex(raw, field);
    }

    /** Frame width in this image's pixels: {@code width} is for a 1280-wide thumbnail, so it scales with the image. */
    static int scaledWidth(int width, int imageWidth) {
        return Math.max(1, (int) Math.round(width * imageWidth / REFERENCE_WIDTH));
    }

    /**
     * Returns a copy of {@code src}, same size, with a frame {@code width} pixels thick (on a
     * 1280-wide thumbnail) drawn over its edges. {@code color} fills the frame; with {@code color2}
     * it fades from {@code color} at the top-left corner to {@code color2} at the bottom-right.
     */
    public static BufferedImage apply(BufferedImage src, Color color, Color color2, int width) {
        int w = src.getWidth();
        int h = src.getHeight();
        int edge = Math.min(scaledWidth(width, w), Math.min(w, h) / 4);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        try {
            g.drawImage(src, 0, 0, null);
            if (edge < 1) {
                return out;
            }
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color from = color == null ? DEFAULT_COLOR : color;

            int line = Math.max(1, Math.min(edge, scaledWidth(INNER_LINE_WIDTH, w)));
            Area shade = new Area(new Rectangle(0, 0, w, h));
            shade.subtract(new Area(new Rectangle(edge + line, edge + line, w - 2 * (edge + line),
                    h - 2 * (edge + line))));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, INNER_LINE_ALPHA));
            g.setColor(Color.BLACK);
            g.fill(shade);

            Area frame = new Area(new Rectangle(0, 0, w, h));
            frame.subtract(new Area(new Rectangle(edge, edge, w - 2 * edge, h - 2 * edge)));
            g.setComposite(AlphaComposite.SrcOver);
            g.setPaint(color2 == null ? from : new GradientPaint(0, 0, from, w, h, color2));
            g.fill(frame);
        } finally {
            g.dispose();
        }
        return out;
    }
}
