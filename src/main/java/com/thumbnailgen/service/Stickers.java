package com.thumbnailgen.service;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Draws the stickers creators add by hand in an editor: a corner badge ("NEW", "PART 2"), an
 * arrow pointing at something and a ring around it. Sizes scale with the image's height so
 * they look the same on a 1280x720 thumbnail and on a smaller one.
 */
public final class Stickers {

    /** Longest badge text; longer text no longer reads as a badge at feed size. */
    public static final int MAX_BADGE_LENGTH = 12;
    /** Corners a badge may go in. Bottom-right is left out: YouTube puts the video length there. */
    public static final String[] CORNERS = {"top-left", "top-right", "bottom-left"};
    /** Default badge, arrow and ring colour: YouTube red. */
    public static final Color DEFAULT_COLOR = new Color(255, 0, 0);
    /** Height the sizes below are tuned for. */
    static final double REFERENCE_HEIGHT = 720;
    static final double MARGIN = 28;
    static final double BADGE_FONT_SIZE = 64;
    static final double ARROW_LENGTH = 210;
    static final double SHAFT_WIDTH = 30;
    static final double HEAD_LENGTH = 70;
    static final double HEAD_WIDTH = 84;
    static final double EDGE_WIDTH = 6;
    static final double SHADOW_OFFSET = 5;
    private static final Color SHADOW = new Color(0, 0, 0, 140);

    private Stickers() {
    }

    /** Copy of {@code src} with every sticker in {@code request} drawn on it. */
    public static BufferedImage apply(BufferedImage src, StickerRequest request) {
        int w = src.getWidth();
        int h = src.getHeight();
        Color color = orDefault(TitleStyle.parseHex(request.color(), "color"));
        Point arrowTarget = StickerRequest.isBlank(request.arrow()) ? null : parsePoint(request.arrow(), w, h);
        int[] ring = StickerRequest.isBlank(request.circle()) ? null : parseCircle(request.circle(), w, h);
        String badge = StickerRequest.isBlank(request.badge()) ? null : resolveBadge(request.badge());
        String corner = parseCorner(request.badgeCorner());
        Color badgeColor = orDefault(TitleStyle.parseHex(request.badgeColor(), "badgeColor"));

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double scale = h / REFERENCE_HEIGHT;
        if (ring != null) {
            drawRing(g, ring[0], ring[1], ring[2], color, scale);
        }
        if (arrowTarget != null) {
            drawArrow(g, arrowTarget, w, h, color, scale);
        }
        if (badge != null) {
            drawBadge(g, badge, corner, badgeColor, w, h, scale);
        }
        g.dispose();
        return out;
    }

    /** Trimmed badge text, checked for length. */
    static String resolveBadge(String raw) {
        String text = raw.trim();
        if (text.length() > MAX_BADGE_LENGTH) {
            throw new IllegalArgumentException("badge must be at most " + MAX_BADGE_LENGTH + " characters");
        }
        return text;
    }

    /** A corner from {@link #CORNERS}; missing or blank means top-left. */
    static String parseCorner(String raw) {
        if (StickerRequest.isBlank(raw)) {
            return CORNERS[0];
        }
        String key = raw.trim().toLowerCase(Locale.ROOT);
        if ("bottom-right".equals(key)) {
            throw new IllegalArgumentException(
                    "badgeCorner can't be bottom-right: YouTube shows the video length there");
        }
        for (String corner : CORNERS) {
            if (corner.equals(key)) {
                return corner;
            }
        }
        throw new IllegalArgumentException("badgeCorner must be top-left, top-right or bottom-left");
    }

    /** {@code x,y} inside a {@code w}x{@code h} image. */
    static Point parsePoint(String raw, int w, int h) {
        int[] values = parseInts(raw, 2, "arrow must be x,y in the image's pixels, like 640,360");
        requireInside(values[0], values[1], w, h, "arrow");
        return new Point(values[0], values[1]);
    }

    /** {@code x,y,r} with the centre inside a {@code w}x{@code h} image and a sensible radius. */
    static int[] parseCircle(String raw, int w, int h) {
        int[] values = parseInts(raw, 3, "circle must be x,y,r in the image's pixels, like 640,360,120");
        requireInside(values[0], values[1], w, h, "circle");
        int maxRadius = Math.min(w, h) / 2;
        if (values[2] < 10 || values[2] > maxRadius) {
            throw new IllegalArgumentException("circle radius must be between 10 and " + maxRadius);
        }
        return values;
    }

    /** Text colour that reads on {@code fill}: black on a light badge, white on a dark one. */
    static Color textColorOn(Color fill) {
        double luminance = (0.299 * fill.getRed() + 0.587 * fill.getGreen() + 0.114 * fill.getBlue()) / 255;
        return luminance > 0.6 ? Color.BLACK : Color.WHITE;
    }

    /**
     * Where an arrow pointing at {@code target} starts: toward the middle of the image, so the
     * arrow comes in from the side with the most room.
     */
    static Point arrowTail(Point target, int w, int h, double length) {
        double dx = w / 2.0 - target.x;
        double dy = h / 2.0 - target.y;
        double distance = Math.hypot(dx, dy);
        if (distance < 1) {
            dx = -1;
            dy = 1;
            distance = Math.sqrt(2);
        }
        return new Point(
                (int) Math.round(target.x + dx / distance * length),
                (int) Math.round(target.y + dy / distance * length));
    }

    /** Where the badge goes: its box inside {@code corner}, {@code margin} from the edges. */
    static Rectangle badgeBox(String corner, int boxWidth, int boxHeight, int w, int h, int margin) {
        int x = corner.endsWith("right") ? w - margin - boxWidth : margin;
        int y = corner.startsWith("bottom") ? h - margin - boxHeight : margin;
        return new Rectangle(x, y, boxWidth, boxHeight);
    }

    private static void drawBadge(Graphics2D g, String text, String corner, Color fill, int w, int h,
                                  double scale) {
        Font font = new Font("Arial", Font.BOLD, (int) Math.max(12, Math.round(BADGE_FONT_SIZE * scale)));
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int padX = (int) Math.round(font.getSize() * 0.45);
        int padY = (int) Math.round(font.getSize() * 0.2);
        int boxWidth = fm.stringWidth(text) + 2 * padX;
        int boxHeight = fm.getAscent() + fm.getDescent() + 2 * padY;
        Rectangle box = badgeBox(corner, boxWidth, boxHeight, w, h, (int) Math.round(MARGIN * scale));
        double arc = boxHeight * 0.45;
        Shape pill = new RoundRectangle2D.Double(box.x, box.y, box.width, box.height, arc, arc);
        drawWithEdge(g, pill, fill, scale);
        g.setColor(textColorOn(fill));
        g.drawString(text, box.x + padX, box.y + padY + fm.getAscent());
    }

    private static void drawArrow(Graphics2D g, Point target, int w, int h, Color color, double scale) {
        double length = ARROW_LENGTH * scale;
        Point tail = arrowTail(target, w, h, length);
        double half = SHAFT_WIDTH * scale / 2;
        double headLength = HEAD_LENGTH * scale;
        double headHalf = HEAD_WIDTH * scale / 2;
        // Drawn pointing right with the tip at the origin, then turned toward the target.
        Path2D.Double arrow = new Path2D.Double();
        arrow.moveTo(0, 0);
        arrow.lineTo(-headLength, -headHalf);
        arrow.lineTo(-headLength, -half);
        arrow.lineTo(-length, -half);
        arrow.lineTo(-length, half);
        arrow.lineTo(-headLength, half);
        arrow.lineTo(-headLength, headHalf);
        arrow.closePath();
        AffineTransform turn = new AffineTransform();
        turn.translate(target.x, target.y);
        turn.rotate(Math.atan2(target.y - tail.y, target.x - tail.x));
        drawWithEdge(g, turn.createTransformedShape(arrow), color, scale);
    }

    private static void drawRing(Graphics2D g, int x, int y, int radius, Color color, double scale) {
        float width = (float) Math.max(4, Math.max(EDGE_WIDTH * 2 * scale, radius / 8.0));
        float edge = (float) (EDGE_WIDTH * scale);
        int d = 2 * radius;
        int shadow = (int) Math.round(SHADOW_OFFSET * scale);
        g.setColor(SHADOW);
        g.setStroke(new BasicStroke(width + 2 * edge));
        g.drawOval(x - radius + shadow, y - radius + shadow, d, d);
        g.setColor(Color.WHITE);
        g.drawOval(x - radius, y - radius, d, d);
        g.setColor(color);
        g.setStroke(new BasicStroke(width));
        g.drawOval(x - radius, y - radius, d, d);
    }

    /** Fills {@code shape} with a drop shadow and a white edge so it stands out on any photo. */
    private static void drawWithEdge(Graphics2D g, Shape shape, Color fill, double scale) {
        double shadow = SHADOW_OFFSET * scale;
        g.setColor(SHADOW);
        g.fill(AffineTransform.getTranslateInstance(shadow, shadow).createTransformedShape(shape));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) (EDGE_WIDTH * 2 * scale), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.setColor(fill);
        g.fill(shape);
    }

    private static int[] parseInts(String raw, int count, String message) {
        String[] parts = raw.trim().split("\\s*,\\s*");
        if (parts.length != count) {
            throw new IllegalArgumentException(message);
        }
        int[] values = new int[count];
        try {
            for (int i = 0; i < count; i++) {
                values[i] = Integer.parseInt(parts[i].trim());
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(message);
        }
        return values;
    }

    private static void requireInside(int x, int y, int w, int h, String field) {
        if (x < 0 || y < 0 || x >= w || y >= h) {
            throw new IllegalArgumentException(
                    field + " point " + x + "," + y + " is outside the " + w + "x" + h + " image");
        }
    }

    private static Color orDefault(Color color) {
        return color == null ? DEFAULT_COLOR : color;
    }
}
