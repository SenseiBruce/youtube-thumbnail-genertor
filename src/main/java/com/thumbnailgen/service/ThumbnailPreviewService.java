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
import java.util.ArrayList;
import java.util.List;

/**
 * Draws a finished thumbnail at the small sizes viewers actually see it, side by side,
 * with a video-length badge in the corner where YouTube puts one and, when given, the
 * video title and channel name under each one, the way the feed shows them.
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
    /** Gap between a thumbnail and the caption under it. */
    static final int CAPTION_GAP = 10;
    /** Room under each thumbnail for a caption: two title lines and a channel line at the largest size. */
    static final int CAPTION_HEIGHT = 76;
    /** Most lines a video title takes under a thumbnail before it is cut with an ellipsis. */
    static final int MAX_CAPTION_TITLE_LINES = 2;
    /** Fewest thumbnails a comparison makes sense with. */
    public static final int MIN_COMPARE = 2;
    /** Most thumbnails compared at once: YouTube's Test & Compare takes up to three. */
    public static final int MAX_COMPARE = 3;

    public byte[] renderPreview(byte[] thumbnailBytes, PreviewTheme theme) throws IOException {
        return renderPreview(thumbnailBytes, theme, VideoLength.DEFAULT);
    }

    /**
     * Renders the preview sheet with {@code badgeText} (a video length such as {@code 1:02:03})
     * on the corner badge.
     */
    public byte[] renderPreview(byte[] thumbnailBytes, PreviewTheme theme, String badgeText) throws IOException {
        return renderPreview(thumbnailBytes, theme, badgeText, FeedCaption.NONE);
    }

    /**
     * Renders the preview sheet with {@code badgeText} on the corner badge and {@code caption}
     * (video title and channel name) printed under each thumbnail.
     */
    public byte[] renderPreview(byte[] thumbnailBytes, PreviewTheme theme, String badgeText, FeedCaption caption)
            throws IOException {
        if (thumbnailBytes == null || thumbnailBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage thumbnail = ImageIO.read(new ByteArrayInputStream(thumbnailBytes));
        if (thumbnail == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        BufferedImage sheet = renderSheet(thumbnail, theme, badgeText, caption);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(sheet, "png", out);
        return out.toByteArray();
    }

    /**
     * Renders 2 or 3 candidate thumbnails side by side, labelled A, B and C in the order given, each at
     * every feed size, so they can be compared the way viewers will see them. The badge and caption
     * are the same under every candidate, as they would be for one video.
     */
    public byte[] renderComparison(List<byte[]> thumbnailBytes, PreviewTheme theme, String badgeText,
            FeedCaption caption) throws IOException {
        if (thumbnailBytes == null || thumbnailBytes.size() < MIN_COMPARE || thumbnailBytes.size() > MAX_COMPARE) {
            throw new IllegalArgumentException(
                    "send " + MIN_COMPARE + " to " + MAX_COMPARE + " thumbnails to compare as files");
        }
        List<BufferedImage> thumbnails = new ArrayList<>();
        for (int i = 0; i < thumbnailBytes.size(); i++) {
            byte[] bytes = thumbnailBytes.get(i);
            String which = "Thumbnail " + candidateLetter(i);
            if (bytes == null || bytes.length == 0) {
                throw new IllegalArgumentException(which + " must not be empty");
            }
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new IllegalArgumentException(which + " must be a readable image");
            }
            thumbnails.add(image);
        }
        BufferedImage sheet = renderComparisonSheet(thumbnails, theme, badgeText, caption);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(sheet, "png", out);
        return out.toByteArray();
    }

    /** A, B, C: how the candidate at {@code index} is labelled on a comparison sheet. */
    static String candidateLetter(int index) {
        return String.valueOf((char) ('A' + index));
    }

    /** Width of a comparison sheet: one column, as wide as the largest size, per candidate. */
    static int comparisonWidth(int candidates) {
        return PADDING + candidates * (SIZES.get(0).getWidth() + PADDING);
    }

    /** Height of a comparison sheet: one row per size, each with its caption room and label. */
    static int comparisonHeight(FeedCaption caption) {
        return comparisonRowTop(SIZES.size(), caption);
    }

    /** Left edge of a candidate's column on a comparison sheet. */
    static int comparisonX(int candidate) {
        return PADDING + candidate * (SIZES.get(0).getWidth() + PADDING);
    }

    /** Top edge of the row for {@code SIZES.get(row)} on a comparison sheet; rows are a padding apart. */
    static int comparisonRowTop(int row, FeedCaption caption) {
        int y = PADDING;
        for (int i = 0; i < row; i++) {
            y += SIZES.get(i).getHeight() + captionHeight(caption) + LABEL_HEIGHT + PADDING;
        }
        return y;
    }

    static BufferedImage renderComparisonSheet(
            List<BufferedImage> thumbnails, PreviewTheme theme, String badgeText, FeedCaption caption) {
        BufferedImage sheet = new BufferedImage(
                comparisonWidth(thumbnails.size()), comparisonHeight(caption), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(theme.getBackground());
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            for (int row = 0; row < SIZES.size(); row++) {
                PreviewSize size = SIZES.get(row);
                int y = comparisonRowTop(row, caption);
                for (int c = 0; c < thumbnails.size(); c++) {
                    int x = comparisonX(c);
                    drawPreview(g, thumbnails.get(c), size, x, y, badgeText);
                    if (!caption.isEmpty()) {
                        drawCaption(g, caption, theme, size, x, y + size.getHeight() + CAPTION_GAP);
                    }
                    drawLabel(g, candidateLetter(c) + ": " + size.getLabel(), theme, x,
                            y + size.getHeight() + captionHeight(caption));
                }
            }
        } finally {
            g.dispose();
        }
        return sheet;
    }

    static int sheetWidth() {
        int width = PADDING;
        for (PreviewSize size : SIZES) {
            width += size.getWidth() + PADDING;
        }
        return width;
    }

    static int sheetHeight() {
        return sheetHeight(FeedCaption.NONE);
    }

    /** Sheet height, with room under every thumbnail for {@code caption} when it is not empty. */
    static int sheetHeight(FeedCaption caption) {
        return PADDING + tallest() + captionHeight(caption) + LABEL_HEIGHT + PADDING;
    }

    private static int tallest() {
        int tallest = 0;
        for (PreviewSize size : SIZES) {
            tallest = Math.max(tallest, size.getHeight());
        }
        return tallest;
    }

    private static int captionHeight(FeedCaption caption) {
        return caption.isEmpty() ? 0 : CAPTION_HEIGHT;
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
        return renderSheet(thumbnail, theme, badgeText, FeedCaption.NONE);
    }

    static BufferedImage renderSheet(
            BufferedImage thumbnail, PreviewTheme theme, String badgeText, FeedCaption caption) {
        BufferedImage sheet = new BufferedImage(sheetWidth(), sheetHeight(caption), BufferedImage.TYPE_INT_RGB);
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
                if (!caption.isEmpty()) {
                    drawCaption(g, caption, theme, size, x, PADDING + size.getHeight() + CAPTION_GAP);
                }
                drawLabel(g, size.getLabel(), theme, x, PADDING + size.getHeight() + captionHeight(caption));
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

    /** Title font size under a thumbnail of this width; bigger thumbnails get bigger text, as in the feed. */
    static int captionFontSize(PreviewSize size) {
        if (size.getWidth() >= 300) {
            return 16;
        }
        return size.getWidth() >= 200 ? 14 : 12;
    }

    /**
     * The video title on up to {@link #MAX_CAPTION_TITLE_LINES} lines no wider than the thumbnail,
     * cut with an ellipsis when longer, then the channel name on one line in muted text.
     */
    private static void drawCaption(
            Graphics2D g, FeedCaption caption, PreviewTheme theme, PreviewSize size, int x, int top) {
        int fontSize = captionFontSize(size);
        int y = top;
        if (caption.videoTitle() != null) {
            g.setFont(new Font("Arial", Font.BOLD, fontSize));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(theme.getText());
            for (String line : captionTitleLines(caption.videoTitle(), size.getWidth(), fm)) {
                g.drawString(line, x, y + fm.getAscent());
                y += fm.getHeight();
            }
            y += 2;
        }
        if (caption.channel() != null) {
            g.setFont(new Font("Arial", Font.PLAIN, fontSize - 2));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(theme.getMutedText());
            g.drawString(TitleLayout.shortenToWidth(caption.channel(), size.getWidth(), fm::stringWidth),
                    x, y + fm.getAscent());
        }
    }

    static List<String> captionTitleLines(String videoTitle, int maxWidth, FontMetrics fm) {
        return TitleLayout.fitWithEllipsis(videoTitle, MAX_CAPTION_TITLE_LINES, maxWidth, fm::stringWidth);
    }

    private static void drawLabel(Graphics2D g, String label, PreviewTheme theme, int x, int bottomOfImage) {
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(theme.getMutedText());
        g.drawString(label, x, bottomOfImage + (LABEL_HEIGHT + fm.getAscent()) / 2);
    }
}
