package com.thumbnailgen.service;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Draws a split thumbnail: two photos side by side on the 1280x720 canvas (before/after, this vs that),
 * with a white divider, an optional label at the top of each side and an optional VS badge in the middle.
 */
public final class SplitLayout {

    /** Longest label allowed on either side, so it fits across half the thumbnail. */
    public static final int MAX_LABEL_LENGTH = 14;

    /** How far the diagonal divider leans: its top is this far right of the middle, its bottom this far left. */
    static final int DIAGONAL_LEAN = 90;
    /** Width of the white divider line. */
    static final int DIVIDER_WIDTH = 10;
    /** Diameter of the VS badge. */
    static final int VS_DIAMETER = 170;
    /** Width of the white ring around the VS badge. */
    static final int VS_RING_WIDTH = 8;
    /** Fill of the VS badge. */
    static final Color VS_FILL = new Color(0xE5, 0x39, 0x35);
    /** Fill of the label pills: bright yellow, readable on any photo. */
    static final Color LABEL_FILL = new Color(0xFF, 0xD4, 0x00);
    /** Gap between a label pill and the top edge. */
    static final int LABEL_TOP = 28;
    /** Largest label font size; longer labels shrink to fit their side. */
    static final int LABEL_FONT_SIZE = 64;
    /** Smallest label font size before a label counts as too long. */
    static final int LABEL_MIN_FONT_SIZE = 28;
    /** Space left and right of the label text inside its pill. */
    static final int LABEL_PADDING = 22;
    /** Space kept between a label pill and the edges of its side, so a frame added later doesn't cover it. */
    static final int LABEL_SIDE_MARGIN = 36;

    private static final int WIDTH = ImageEnhancer.TARGET_WIDTH;
    private static final int HEIGHT = ImageEnhancer.TARGET_HEIGHT;
    private static final int MIDDLE = WIDTH / 2;

    /** Shape of the line between the two photos. */
    public enum Divider {
        /** Straight down the middle. */
        STRAIGHT("straight"),
        /** Leaning line from top right of the middle to bottom left of it. */
        DIAGONAL("diagonal");

        private final String value;

        Divider(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        /** Parses a request value; a missing or blank value means {@link #DIAGONAL}. */
        public static Divider parse(String requested) {
            if (requested == null || requested.isBlank()) {
                return DIAGONAL;
            }
            String key = requested.trim().toLowerCase(Locale.ROOT);
            for (Divider divider : values()) {
                if (divider.value.equals(key)) {
                    return divider;
                }
            }
            throw new IllegalArgumentException("divider must be straight or diagonal");
        }
    }

    private SplitLayout() {
    }

    /**
     * Puts {@code left} and {@code right} side by side on a 1280x720 canvas. Each photo is scaled to
     * cover its side and trimmed evenly, so neither is stretched. Labels are optional (null or blank
     * means none) and are drawn upper case.
     */
    public static BufferedImage render(BufferedImage left, BufferedImage right, Divider divider,
                                       String leftLabel, String rightLabel, boolean vs) {
        if (left == null || right == null) {
            throw new IllegalArgumentException("send two photos: left and right");
        }
        String leftText = normaliseLabel(leftLabel, "leftLabel");
        String rightText = normaliseLabel(rightLabel, "rightLabel");
        Divider shape = divider == null ? Divider.DIAGONAL : divider;
        int lean = shape == Divider.DIAGONAL ? DIAGONAL_LEAN : 0;

        BufferedImage out = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int topX = MIDDLE + lean;
            int bottomX = MIDDLE - lean;
            Polygon leftSide = new Polygon(new int[]{0, topX, bottomX, 0}, new int[]{0, 0, HEIGHT, HEIGHT}, 4);
            Polygon rightSide = new Polygon(new int[]{topX, WIDTH, WIDTH, bottomX},
                    new int[]{0, 0, HEIGHT, HEIGHT}, 4);

            drawCovering(g, left, leftSide, 0, MIDDLE + lean);
            drawCovering(g, right, rightSide, MIDDLE - lean, WIDTH);
            drawDivider(g, topX, bottomX);

            // Labels sit over the part of each side that is clear of the divider at every height.
            if (leftText != null) {
                drawLabel(g, leftText, 0, MIDDLE - lean - DIVIDER_WIDTH);
            }
            if (rightText != null) {
                drawLabel(g, rightText, MIDDLE + lean + DIVIDER_WIDTH, WIDTH);
            }
            if (vs) {
                drawVsBadge(g);
            }
        } finally {
            g.dispose();
        }
        return out;
    }

    /** Trims and upper-cases a label; null when missing or blank. */
    static String normaliseLabel(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String label = raw.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        if (label.length() > MAX_LABEL_LENGTH) {
            throw new IllegalArgumentException(field + " must be at most " + MAX_LABEL_LENGTH + " characters");
        }
        return label;
    }

    /** Scales {@code photo} to cover the strip from {@code fromX} to {@code toX} and draws it clipped to {@code side}. */
    private static void drawCovering(Graphics2D g, BufferedImage photo, Shape side, int fromX, int toX) {
        int boxWidth = toX - fromX;
        double scale = Math.max((double) boxWidth / photo.getWidth(), (double) HEIGHT / photo.getHeight());
        int drawWidth = (int) Math.ceil(photo.getWidth() * scale);
        int drawHeight = (int) Math.ceil(photo.getHeight() * scale);
        int x = fromX + (boxWidth - drawWidth) / 2;
        int y = (HEIGHT - drawHeight) / 2;
        Shape oldClip = g.getClip();
        g.setClip(side);
        g.drawImage(photo, x, y, drawWidth, drawHeight, null);
        g.setClip(oldClip);
    }

    private static void drawDivider(Graphics2D g, int topX, int bottomX) {
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(DIVIDER_WIDTH + 8f));
        g.drawLine(topX, -DIVIDER_WIDTH, bottomX, HEIGHT + DIVIDER_WIDTH);
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(DIVIDER_WIDTH));
        g.drawLine(topX, -DIVIDER_WIDTH, bottomX, HEIGHT + DIVIDER_WIDTH);
    }

    /** Draws {@code text} in a yellow pill centred between {@code fromX} and {@code toX}, near the top. */
    private static void drawLabel(Graphics2D g, String text, int fromX, int toX) {
        int room = toX - fromX - 2 * LABEL_PADDING - 2 * LABEL_SIDE_MARGIN;
        int size = LABEL_FONT_SIZE;
        Font font = labelFont(size);
        FontMetrics fm = g.getFontMetrics(font);
        while (fm.stringWidth(text) > room && size > LABEL_MIN_FONT_SIZE) {
            size -= 2;
            font = labelFont(size);
            fm = g.getFontMetrics(font);
        }
        int textWidth = Math.min(fm.stringWidth(text), room);
        int pillWidth = textWidth + 2 * LABEL_PADDING;
        int pillHeight = fm.getAscent() + fm.getDescent() + 12;
        int pillX = fromX + (toX - fromX - pillWidth) / 2;
        RoundRectangle2D pill = new RoundRectangle2D.Double(pillX, LABEL_TOP, pillWidth, pillHeight,
                pillHeight * 0.5, pillHeight * 0.5);

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        g.setColor(Color.BLACK);
        g.fill(AffineTransform.getTranslateInstance(5, 5).createTransformedShape(pill));
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(LABEL_FILL);
        g.fill(pill);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(4));
        g.draw(pill);

        Shape oldClip = g.getClip();
        g.clip(pill);
        g.setFont(font);
        int textX = pillX + (pillWidth - textWidth) / 2;
        int textY = LABEL_TOP + 6 + fm.getAscent();
        g.drawString(text, textX, textY);
        g.setClip(oldClip);
    }

    private static Font labelFont(int size) {
        return new Font(ThumbnailTextRenderer.TITLE_FONT, Font.BOLD, size);
    }

    /** Red disc with a white ring and an outlined "VS" in the middle of the thumbnail. */
    private static void drawVsBadge(Graphics2D g) {
        int r = VS_DIAMETER / 2;
        int x = MIDDLE - r;
        int y = HEIGHT / 2 - r;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        g.setColor(Color.BLACK);
        g.fillOval(x + 6, y + 6, VS_DIAMETER, VS_DIAMETER);
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(Color.WHITE);
        g.fillOval(x - VS_RING_WIDTH, y - VS_RING_WIDTH, VS_DIAMETER + 2 * VS_RING_WIDTH,
                VS_DIAMETER + 2 * VS_RING_WIDTH);
        g.setColor(VS_FILL);
        g.fillOval(x, y, VS_DIAMETER, VS_DIAMETER);

        Font font = new Font(ThumbnailTextRenderer.TITLE_FONT, Font.BOLD, 84);
        FontRenderContext frc = g.getFontRenderContext();
        TextLayout layout = new TextLayout("VS", font, frc);
        double textWidth = layout.getBounds().getWidth();
        double textHeight = layout.getBounds().getHeight();
        double tx = MIDDLE - textWidth / 2 - layout.getBounds().getX();
        double ty = HEIGHT / 2.0 + textHeight / 2 - (layout.getBounds().getHeight() + layout.getBounds().getY());
        Shape outline = layout.getOutline(AffineTransform.getTranslateInstance(tx, ty));
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
        g.setColor(Color.WHITE);
        g.fill(outline);
    }
}
