package com.thumbnailgen.service;

import org.imgscalr.Scalr;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Draws a finished thumbnail at the small sizes viewers actually see it, side by side,
 * with a video-length badge in the corner where YouTube puts one.
 */
@Service
public class ThumbnailPreviewService {

    /** One size the thumbnail is shown at, with the label printed under it. */
    public static final class PreviewSize {
        private final String label;
        private final int width;
        private final int height;

        PreviewSize(String label, int width, int height) {
            this.label = label;
            this.width = width;
            this.height = height;
        }

        public String getLabel() {
            return label;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }
    }

    public static final List<PreviewSize> SIZES = List.of(
            new PreviewSize("Large 360x202", 360, 202),
            new PreviewSize("Medium 246x138", 246, 138),
            new PreviewSize("Small 168x94", 168, 94));

    static final int PADDING = 24;
    static final int LABEL_HEIGHT = 32;
    static final int CORNER_RADIUS = 8;
    static final Color BADGE_COLOR = new Color(0, 0, 0, 204);
    static final int BADGE_MARGIN = 4;
    static final int BADGE_PAD_X = 4;
    static final int BADGE_PAD_Y = 2;

    public byte[] renderPreview(byte[] thumbnailBytes, PreviewTheme theme) throws IOException {
        return renderPreview(thumbnailBytes, theme, VideoLength.DEFAULT);
    }

    /**
     * Renders the preview sheet with {@code badgeText} (a video length such as {@code 1:02:03})
     * on the corner badge.
     */
    public byte[] renderPreview(byte[] thumbnailBytes, PreviewTheme theme, String badgeText) throws IOException {
        if (thumbnailBytes == null || thumbnailBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage thumbnail = ImageIO.read(new ByteArrayInputStream(thumbnailBytes));
        if (thumbnail == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        BufferedImage sheet = renderSheet(thumbnail, theme, badgeText);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(sheet, "png", out);
        return out.toByteArray();
    }

    static int sheetWidth() {
        int width = PADDING;
        for (PreviewSize size : SIZES) {
            width += size.getWidth() + PADDING;
        }
        return width;
    }

    static int sheetHeight() {
        int tallest = 0;
        for (PreviewSize size : SIZES) {
            tallest = Math.max(tallest, size.getHeight());
        }
        return PADDING + tallest + LABEL_HEIGHT + PADDING;
    }

    /** Left edge of each preview, in the order of {@link #SIZES}. */
    static int xOf(int index) {
        int x = PADDING;
        for (int i = 0; i < index; i++) {
            x += SIZES.get(i).getWidth() + PADDING;
        }
        return x;
    }

    static BufferedImage renderSheet(BufferedImage thumbnail, PreviewTheme theme) {
        return renderSheet(thumbnail, theme, VideoLength.DEFAULT);
    }

    static BufferedImage renderSheet(BufferedImage thumbnail, PreviewTheme theme, String badgeText) {
        BufferedImage sheet = new BufferedImage(sheetWidth(), sheetHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(theme.getBackground());
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            for (int i = 0; i < SIZES.size(); i++) {
                PreviewSize size = SIZES.get(i);
                int x = xOf(i);
                drawPreview(g, thumbnail, size, x, PADDING, badgeText);
                drawLabel(g, size.getLabel(), theme, x, PADDING + size.getHeight());
            }
        } finally {
            g.dispose();
        }
        return sheet;
    }

    private static void drawPreview(
            Graphics2D g, BufferedImage thumbnail, PreviewSize size, int x, int y, String badgeText) {
        BufferedImage scaled = Scalr.resize(thumbnail, Scalr.Method.ULTRA_QUALITY, Scalr.Mode.FIT_EXACT,
                size.getWidth(), size.getHeight());
        BufferedImage rounded = new BufferedImage(size.getWidth(), size.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D r = rounded.createGraphics();
        try {
            r.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            r.setColor(Color.WHITE);
            r.fillRoundRect(0, 0, size.getWidth(), size.getHeight(), CORNER_RADIUS * 2, CORNER_RADIUS * 2);
            r.setComposite(AlphaComposite.SrcIn);
            r.drawImage(scaled, 0, 0, null);
        } finally {
            r.dispose();
        }
        g.drawImage(rounded, x, y, null);
        drawLengthBadge(g, x, y, size, badgeText);
    }

    private static void drawLengthBadge(Graphics2D g, int x, int y, PreviewSize size, String badgeText) {
        int fontSize = Math.max(9, size.getHeight() / 16);
        g.setFont(new Font("Arial", Font.BOLD, fontSize));
        FontMetrics fm = g.getFontMetrics();
        int badgeWidth = fm.stringWidth(badgeText) + BADGE_PAD_X * 2;
        int badgeHeight = fm.getAscent() + fm.getDescent() + BADGE_PAD_Y * 2;
        int badgeX = x + size.getWidth() - BADGE_MARGIN - badgeWidth;
        int badgeY = y + size.getHeight() - BADGE_MARGIN - badgeHeight;
        g.setColor(BADGE_COLOR);
        g.fillRoundRect(badgeX, badgeY, badgeWidth, badgeHeight, 4, 4);
        g.setColor(Color.WHITE);
        g.drawString(badgeText, badgeX + BADGE_PAD_X, badgeY + BADGE_PAD_Y + fm.getAscent());
    }

    private static void drawLabel(Graphics2D g, String label, PreviewTheme theme, int x, int bottomOfImage) {
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(theme.getMutedText());
        g.drawString(label, x, bottomOfImage + (LABEL_HEIGHT + fm.getAscent()) / 2);
    }
}
