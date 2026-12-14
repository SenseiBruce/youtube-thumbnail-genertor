package com.thumbnailgen.service;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

/**
 * A channel logo stamped into a corner of the finished thumbnail. The corner is the one the
 * title and CTA left clearest. The bottom-right corner is never used, because YouTube covers
 * it with the video-length badge.
 */
public final class ChannelLogo {

    /** Largest drawn logo width, in pixels of a 1280x720 thumbnail. */
    public static final int MAX_WIDTH = 200;
    /** Largest drawn logo height, in pixels of a 1280x720 thumbnail. */
    public static final int MAX_HEIGHT = 100;
    /** Gap between the logo and the edges of the thumbnail. */
    public static final int MARGIN = 24;
    /** How opaque the logo is drawn. */
    public static final float OPACITY = 0.9f;

    private final BufferedImage image;

    private ChannelLogo(BufferedImage image) {
        this.image = image;
    }

    /**
     * Reads an uploaded logo. PNG with transparency works best.
     */
    public static ChannelLogo read(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("logo must not be empty");
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        if (image == null) {
            throw new IllegalArgumentException("logo must be a readable image");
        }
        return new ChannelLogo(image);
    }

    public static ChannelLogo of(BufferedImage image) {
        return new ChannelLogo(image);
    }

    public BufferedImage image() {
        return image;
    }

    /** Size the logo is drawn at: scaled down to fit {@link #MAX_WIDTH} by {@link #MAX_HEIGHT}, never up. */
    public Dimension drawnSize() {
        double scale = Math.min(1.0, Math.min(
                (double) MAX_WIDTH / image.getWidth(), (double) MAX_HEIGHT / image.getHeight()));
        int w = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(image.getHeight() * scale));
        return new Dimension(w, h);
    }

    /** The three corners the logo may go in, in order of preference when they tie. */
    List<Rectangle> candidateCorners(int canvasWidth, int canvasHeight) {
        Dimension size = drawnSize();
        return List.of(
                new Rectangle(MARGIN, MARGIN, size.width, size.height),
                new Rectangle(canvasWidth - MARGIN - size.width, MARGIN, size.width, size.height),
                new Rectangle(MARGIN, canvasHeight - MARGIN - size.height, size.width, size.height));
    }

    /**
     * Picks the corner where {@code withText} differs least from {@code beforeText}, that is,
     * where the title and CTA drew least.
     */
    Rectangle clearestCorner(BufferedImage beforeText, BufferedImage withText) {
        Rectangle best = null;
        long fewest = Long.MAX_VALUE;
        for (Rectangle corner : candidateCorners(withText.getWidth(), withText.getHeight())) {
            long changed = changedPixels(beforeText, withText, corner);
            if (changed < fewest) {
                fewest = changed;
                best = corner;
            }
        }
        return best;
    }

    /**
     * Returns a copy of {@code withText} with the logo drawn in the clearest allowed corner.
     */
    public BufferedImage stampOnto(BufferedImage beforeText, BufferedImage withText) {
        Rectangle corner = clearestCorner(beforeText, withText);
        BufferedImage out = new BufferedImage(withText.getWidth(), withText.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        try {
            g.drawImage(withText, 0, 0, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, OPACITY));
            g.drawImage(image, corner.x, corner.y, corner.width, corner.height, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static long changedPixels(BufferedImage a, BufferedImage b, Rectangle area) {
        int maxX = Math.min(area.x + area.width, Math.min(a.getWidth(), b.getWidth()));
        int maxY = Math.min(area.y + area.height, Math.min(a.getHeight(), b.getHeight()));
        long changed = 0;
        for (int y = Math.max(0, area.y); y < maxY; y++) {
            for (int x = Math.max(0, area.x); x < maxX; x++) {
                if ((a.getRGB(x, y) & 0xFFFFFF) != (b.getRGB(x, y) & 0xFFFFFF)) {
                    changed++;
                }
            }
        }
        return changed;
    }
}
