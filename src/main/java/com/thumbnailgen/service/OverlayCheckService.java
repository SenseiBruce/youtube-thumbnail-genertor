package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Marks the parts of a thumbnail that YouTube draws over in the feed: the video-length badge, the
 * Watch later and Add to queue buttons that appear on hover, and the red progress bar shown once a
 * viewer has watched part of the video. Anything important under them gets hidden.
 */
@Service
public class OverlayCheckService {

    /** One area YouTube covers, in 1280x720 thumbnail pixels, and what covers it. */
    public record Zone(String label, Rectangle area) {
    }

    /**
     * YouTube's overlays are sized for the feed, not for the thumbnail: they are measured on the large
     * 360-wide feed thumbnail and scaled up by this much to 1280 wide.
     */
    static final double SCALE = (double) ImageEnhancer.TARGET_WIDTH / 360;
    /** Gap between an overlay and the thumbnail's edge. */
    static final int MARGIN = scaled(4);
    /** Side of each hover button. */
    static final int BUTTON_SIZE = scaled(28);
    /** Height of the watched progress bar along the bottom edge. */
    static final int PROGRESS_BAR_HEIGHT = scaled(3);
    static final int BADGE_FONT_SIZE = scaled(12);
    static final int BADGE_PAD_X = scaled(4);
    static final int BADGE_PAD_Y = scaled(2);

    static final String BADGE_LABEL = "Video length";
    static final String WATCH_LATER_LABEL = "Watch later (on hover)";
    static final String ADD_TO_QUEUE_LABEL = "Add to queue (on hover)";
    static final String PROGRESS_LABEL = "Progress bar (after watching)";

    static final Color ZONE_FILL = new Color(255, 0, 0, 70);
    static final Color ZONE_EDGE = new Color(255, 40, 40);
    static final Color OVERLAY_DARK = new Color(0, 0, 0, 204);
    static final Color PROGRESS_RED = new Color(255, 0, 0);
    static final int LABEL_FONT_SIZE = 24;

    public byte[] render(byte[] imageBytes, String badgeText, FitMode fit) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        BufferedImage marked = renderOverlay(YouTubeReadyService.toCanvas(src, fit), badgeText);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(marked, "png", out);
        return out.toByteArray();
    }

    /**
     * The areas YouTube covers on a 1280x720 thumbnail, with the length badge sized for {@code badgeText}:
     * an hour-long video's badge is wider than a ten-minute one's.
     */
    static List<Zone> zones(String badgeText) {
        int width = ImageEnhancer.TARGET_WIDTH;
        int height = ImageEnhancer.TARGET_HEIGHT;
        FontMetrics fm = badgeMetrics();
        int badgeWidth = fm.stringWidth(badgeText) + BADGE_PAD_X * 2;
        int badgeHeight = fm.getAscent() + fm.getDescent() + BADGE_PAD_Y * 2;
        int buttonX = width - MARGIN - BUTTON_SIZE;
        return List.of(
                new Zone(BADGE_LABEL, new Rectangle(
                        width - MARGIN - badgeWidth, height - MARGIN - badgeHeight, badgeWidth, badgeHeight)),
                new Zone(WATCH_LATER_LABEL, new Rectangle(buttonX, MARGIN, BUTTON_SIZE, BUTTON_SIZE)),
                new Zone(ADD_TO_QUEUE_LABEL, new Rectangle(
                        buttonX, MARGIN * 2 + BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE)),
                new Zone(PROGRESS_LABEL, new Rectangle(
                        0, height - PROGRESS_BAR_HEIGHT, width, PROGRESS_BAR_HEIGHT)));
    }

    /** A copy of the 1280x720 {@code canvas} with every overlay drawn as YouTube shows it, shaded and named. */
    static BufferedImage renderOverlay(BufferedImage canvas, String badgeText) {
        BufferedImage out = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.drawImage(canvas, 0, 0, null);
            List<Zone> zones = zones(badgeText);
            drawProgressBar(g, zones.get(3).area());
            drawBadge(g, zones.get(0).area(), badgeText);
            drawButton(g, zones.get(1).area(), true);
            drawButton(g, zones.get(2).area(), false);
            for (Zone zone : zones) {
                shade(g, zone.area());
            }
            labelAbove(g, BADGE_LABEL, zones.get(0).area(), zones.get(0).area().x + zones.get(0).area().width);
            labelLeftOf(g, WATCH_LATER_LABEL, zones.get(1).area());
            labelLeftOf(g, ADD_TO_QUEUE_LABEL, zones.get(2).area());
            labelAbove(g, PROGRESS_LABEL, zones.get(3).area(), -1);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static void drawProgressBar(Graphics2D g, Rectangle bar) {
        g.setColor(PROGRESS_RED);
        g.fillRect(bar.x, bar.y, bar.width * 2 / 3, bar.height);
    }

    private static void drawBadge(Graphics2D g, Rectangle badge, String badgeText) {
        g.setColor(OVERLAY_DARK);
        g.fillRoundRect(badge.x, badge.y, badge.width, badge.height, scaled(4), scaled(4));
        g.setFont(badgeFont());
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(badgeText, badge.x + BADGE_PAD_X, badge.y + BADGE_PAD_Y + fm.getAscent());
    }

    /** A dark rounded button with a simple clock (Watch later) or list (Add to queue) icon. */
    private static void drawButton(Graphics2D g, Rectangle button, boolean clock) {
        g.setColor(OVERLAY_DARK);
        g.fillRoundRect(button.x, button.y, button.width, button.height, scaled(4), scaled(4));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(Math.max(2f, (float) SCALE * 1.5f)));
        int cx = button.x + button.width / 2;
        int cy = button.y + button.height / 2;
        int r = button.width / 4;
        if (clock) {
            g.drawOval(cx - r, cy - r, r * 2, r * 2);
            g.drawLine(cx, cy, cx, cy - r * 2 / 3);
            g.drawLine(cx, cy, cx + r / 2, cy);
        } else {
            for (int i = -1; i <= 1; i++) {
                g.drawLine(cx - r, cy + i * r / 2, cx + r / 3, cy + i * r / 2);
            }
            g.fillPolygon(new int[]{cx + r / 2, cx + r / 2, cx + r}, new int[]{cy - r / 3, cy + r / 3, cy}, 3);
        }
    }

    private static void shade(Graphics2D g, Rectangle area) {
        g.setColor(ZONE_FILL);
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(ZONE_EDGE);
        g.setStroke(new BasicStroke(3f));
        g.drawRect(area.x, area.y, area.width - 1, area.height - 1);
    }

    /** Puts a label just above {@code area}, its right edge at {@code rightEdge}, or at the area's left when -1. */
    private static void labelAbove(Graphics2D g, String text, Rectangle area, int rightEdge) {
        g.setFont(new Font("Arial", Font.BOLD, LABEL_FONT_SIZE));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 16;
        int h = fm.getHeight() + 8;
        int x = rightEdge < 0 ? area.x + MARGIN : rightEdge - w;
        drawLabel(g, text, x, area.y - h - 6, w, h, fm);
    }

    private static void labelLeftOf(Graphics2D g, String text, Rectangle area) {
        g.setFont(new Font("Arial", Font.BOLD, LABEL_FONT_SIZE));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 16;
        int h = fm.getHeight() + 8;
        drawLabel(g, text, area.x - w - 10, area.y + (area.height - h) / 2, w, h, fm);
    }

    private static void drawLabel(Graphics2D g, String text, int x, int y, int w, int h, FontMetrics fm) {
        g.setColor(OVERLAY_DARK);
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.setColor(ZONE_EDGE);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 10, 10);
        g.setColor(Color.WHITE);
        g.drawString(text, x + 8, y + 4 + fm.getAscent());
    }

    private static Font badgeFont() {
        return new Font("Arial", Font.BOLD, BADGE_FONT_SIZE);
    }

    private static FontMetrics badgeMetrics() {
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scratch.createGraphics();
        try {
            g.setFont(badgeFont());
            return g.getFontMetrics();
        } finally {
            g.dispose();
        }
    }

    private static int scaled(int feedPixels) {
        return (int) Math.round(feedPixels * SCALE);
    }
}
