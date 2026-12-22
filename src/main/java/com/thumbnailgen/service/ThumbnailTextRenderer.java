package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws titles, CTAs, and overlays onto thumbnail canvases.
 */
@Service
public class ThumbnailTextRenderer {

    /** Font used for the main YouTube title overlay. */
    public static final String TITLE_FONT = "Impact";
    /** Font used for CTA overlays under the main title. */
    public static final String CTA_FONT = "Arial";
    public static final String DEFAULT_CTA = "WATCH NOW";
    /** Longest custom CTA accepted; longer text would shrink to the font floor. */
    public static final int MAX_CTA_LENGTH = 20;
    public static final int OVERLAY_VARIANCE_THRESHOLD = 50;
    public static final int TITLE_STROKE_WIDTH = 8;
    public static final int CTA_STROKE_WIDTH = 5;
    /** Drop-shadow offset in pixels for the main title. */
    public static final int TITLE_SHADOW_OFFSET = 6;

    /** Drop-shadow offset in pixels for the CTA overlay. */
    public static final int CTA_SHADOW_OFFSET = 4;
    /** Ending alpha (0-255) of the dark gradient overlay behind title text. */
    public static final int OVERLAY_END_ALPHA = 120;
    public static final int MIN_FONT_SIZE = 30;
    public static final int FONT_SHRINK_STEP = 6;
    /** Fill for words marked like {@code *THIS*} in a title. */
    public static final Color HIGHLIGHT_COLOR = new Color(255, 59, 48);
    /** Highlight fill used instead when the title sits on a mostly red background. */
    public static final Color HIGHLIGHT_ON_RED = new Color(0, 200, 255);
    /** How far (RGB distance) a highlight colour must be from a preset's title fill to stand out. */
    static final double MIN_HIGHLIGHT_DISTANCE = 120;
    /**
     * Added to a quarter's calm score for each share of the person in the photo it would cover,
     * so the automatic title spot keeps off their face unless every quarter covers them.
     */
    static final double SUBJECT_PENALTY = 200;

    public BufferedImage drawSmartTitle(BufferedImage img, String title) {
        return drawSmartTitle(img, title, defaultCta());
    }

    /**
     * Draws the title and, when {@code cta} is not null, the CTA in a second calm region.
     */
    public BufferedImage drawSmartTitle(BufferedImage img, String title, String cta) {
        return drawSmartTitle(img, title, cta, null);
    }

    /**
     * Draws the title at {@code placement} (a {@link TextPlacement} key), or in the calmest
     * quarter of the image that keeps clear of the person in it when it is null, and the CTA,
     * if any, in a calm area away from it.
     */
    public BufferedImage drawSmartTitle(BufferedImage img, String title, String cta, String placement) {
        return drawSmartTitle(img, title, cta, placement, null);
    }

    /**
     * Like {@link #drawSmartTitle(BufferedImage, String, String, String)}, with the title's
     * colours and font taken from {@code style}, or chosen from the background when it is null.
     */
    public BufferedImage drawSmartTitle(BufferedImage img, String title, String cta, String placement,
                                        TitleStyle style) {
        Canvas canvas = prepareCanvas(img);
        Rectangle safeZone = TextPlacement.safeZone(canvas.width, canvas.height);
        List<Rectangle> calmestFirst = rankRegionsByCalm(img, safeZone);
        Rectangle mainArea = placement == null
                ? calmestFirst.get(0)
                : TextPlacement.getPlacementArea(safeZone, placement);

        if (needsOverlay(img, mainArea)) {
            drawGradientOverlay(canvas.graphics, mainArea);
        }

        drawYouTubeText(canvas.graphics, img, title, mainArea, true, style);

        Rectangle ctaArea = ctaAreaAwayFrom(mainArea, calmestFirst);
        if (cta != null && ctaArea != null) {
            drawYouTubeText(canvas.graphics, img, cta, ctaArea, false, null);
        }

        return canvas.finish();
    }

    public BufferedImage drawAIStyledTitle(BufferedImage img, AIAssistantService.ThumbnailStyle aiStyle) {
        Canvas canvas = prepareCanvas(img);
        Rectangle safeZone = TextPlacement.safeZone(canvas.width, canvas.height);
        Rectangle textArea = TextPlacement.getPlacementArea(safeZone, aiStyle.placement);

        if (needsOverlay(img, textArea)) {
            drawGradientOverlay(canvas.graphics, textArea);
        }

        drawAIText(canvas.graphics, aiStyle, textArea, canvas.height);
        return canvas.finish();
    }

    String defaultCta() {
        return DEFAULT_CTA;
    }

    /**
     * Turns a request's CTA value into the text to draw: missing means the default CTA,
     * blank means no CTA (returns null), anything else is trimmed and length-checked.
     */
    public static String resolveCta(String requested) {
        if (requested == null) {
            return DEFAULT_CTA;
        }
        String trimmed = requested.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_CTA_LENGTH) {
            throw new IllegalArgumentException("cta must be at most " + MAX_CTA_LENGTH + " characters");
        }
        return trimmed;
    }

    boolean needsOverlay(BufferedImage img, Rectangle area) {
        return brightnessVariance(img, area.x, area.y, area.width, area.height) > OVERLAY_VARIANCE_THRESHOLD;
    }

    private static Canvas prepareCanvas(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return new Canvas(out, g, w, h);
    }

    private static final class Canvas {
        private final BufferedImage image;
        private final Graphics2D graphics;
        private final int width;
        private final int height;

        private Canvas(BufferedImage image, Graphics2D graphics, int width, int height) {
            this.image = image;
            this.graphics = graphics;
            this.width = width;
            this.height = height;
        }

        private BufferedImage finish() {
            graphics.dispose();
            return image;
        }
    }

    private void drawAIText(Graphics2D g, AIAssistantService.ThumbnailStyle aiStyle, Rectangle area, int imgHeight) {
        int fontSize = Math.max(80, Math.min(area.width / 6, imgHeight / 5));
        Font font = new Font(aiStyle.font, Font.BOLD, fontSize);
        g.setFont(font);

        font = ensureFitsInArea(g, aiStyle.title, font, area, 0.9);
        g.setFont(font);

        FontMetrics fm = g.getFontMetrics();
        String title = TitleLayout.shortenToWidth(aiStyle.title, area.width, fm::stringWidth);
        Rectangle2D bounds = fm.getStringBounds(title, g);

        int x = area.x + (area.width - (int) bounds.getWidth()) / 2;
        int y = area.y + (area.height + fm.getAscent() - fm.getDescent()) / 2;

        Color primary = parseColor(aiStyle.primaryColor);
        Color accent = parseColor(aiStyle.accentColor);

        g.setColor(new Color(0, 0, 0, 180));
        g.drawString(title, x + 5, y + 5);

        g.setStroke(new BasicStroke(6));
        g.setColor(getContrastColor(primary));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (dx != 0 || dy != 0) {
                    g.drawString(title, x + dx, y + dy);
                }
            }
        }

        GradientPaint gp = new GradientPaint(0, y - 30, primary, 0, y + 10, accent);
        g.setPaint(gp);
        g.drawString(title, x, y);
    }

    Color parseColor(String colorStr) {
        try {
            if (colorStr != null && colorStr.startsWith("#")) {
                return Color.decode(colorStr);
            }
            return Color.WHITE;
        } catch (Exception e) {
            return Color.WHITE;
        }
    }

    private Color getContrastColor(Color color) {
        double brightness = (color.getRed() * 0.299 + color.getGreen() * 0.587 + color.getBlue() * 0.114) / 255.0;
        return brightness > 0.5 ? Color.BLACK : Color.WHITE;
    }

    private void drawYouTubeText(Graphics2D g, BufferedImage img, String rawText, Rectangle area,
                                 boolean isMainTitle, TitleStyle style) {
        TitleHighlight highlight = isMainTitle ? TitleHighlight.parse(rawText) : TitleHighlight.none(rawText);
        String text = highlight.plainText();
        int h = img.getHeight();
        int w = img.getWidth();

        int fontSize = isMainTitle
                ? Math.max(120, Math.min(w / 6, h / 4))
                : Math.max(60, Math.min(w / 12, h / 8));

        String titleFont = style != null ? style.font() : TITLE_FONT;
        String fontName = isMainTitle ? titleFont : CTA_FONT;
        Font font = new Font(fontName, Font.BOLD, fontSize);
        g.setFont(font);

        List<String> lines = List.of(text);
        font = ensureFitsInArea(g, text, font, area, 0.95);
        if (isMainTitle && font.getSize() < fontSize) {
            Font fullSize = new Font(fontName, Font.BOLD, fontSize);
            FontMetrics fullMetrics = g.getFontMetrics(fullSize);
            for (int count = 2; count <= TitleLayout.MAX_TITLE_LINES; count++) {
                List<String> wrapped = TitleLayout.splitInto(text, count, fullMetrics::stringWidth);
                if (wrapped.size() != count) {
                    break;
                }
                Font wrappedFont = ensureLinesFitInArea(g, wrapped, fullSize, area, 0.95);
                if (wrappedFont.getSize() > font.getSize()) {
                    font = wrappedFont;
                    lines = wrapped;
                }
            }
        }
        g.setFont(font);

        FontMetrics fm = g.getFontMetrics();
        int maxWidth = (int) (area.width * 0.95);
        if (widestLine(g, lines, font) > maxWidth) {
            int maxLines = isMainTitle ? TitleLayout.MAX_TITLE_LINES : 1;
            lines = TitleLayout.fitWithEllipsis(text, maxLines, maxWidth, fm::stringWidth);
        }
        int lineHeight = fm.getHeight();
        int firstBaseline = area.y
                + (area.height - (lines.size() - 1) * lineHeight + fm.getAscent() - fm.getDescent()) / 2;

        ColorScheme colors = style != null
                ? new ColorScheme(style.fill(), style.fill(), style.outline())
                : getYouTubeColors(img, area, isMainTitle);
        Color accent = highlight.hasHighlights()
                ? highlightColorFor(averageColorInArea(img, area), style == null ? null : style.fill())
                : null;
        int firstWord = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Rectangle2D bounds = fm.getStringBounds(line, g);
            int x = area.x + (area.width - (int) bounds.getWidth()) / 2;
            int y = firstBaseline + i * lineHeight;
            drawStyledLine(g, line, x, y, colors, isMainTitle);
            if (highlight.hasHighlights()) {
                fillHighlightedWords(g, line, x, y, highlight, firstWord, accent);
            }
            firstWord += line.split(" ").length;
        }
    }

    /**
     * Repaints the fill of each highlighted word in {@code line} in {@code accent}, leaving
     * the shadow and outline drawn by {@link #drawStyledLine} as they are.
     */
    private static void fillHighlightedWords(Graphics2D g, String line, int x, int y, TitleHighlight highlight,
                                             int firstWord, Color accent) {
        FontMetrics fm = g.getFontMetrics();
        g.setPaint(accent);
        int start = 0;
        int index = firstWord;
        while (start < line.length()) {
            int end = line.indexOf(' ', start);
            if (end < 0) {
                end = line.length();
            }
            if (highlight.isHighlighted(index)) {
                g.drawString(line.substring(start, end), x + fm.stringWidth(line.substring(0, start)), y);
            }
            index++;
            start = end + 1;
        }
    }

    /** Red, or cyan when the text sits on a mostly red background. */
    static Color highlightColorFor(Color background) {
        boolean reddish = background.getRed() > background.getGreen() + 60
                && background.getRed() > background.getBlue() + 60;
        return reddish ? HIGHLIGHT_ON_RED : HIGHLIGHT_COLOR;
    }

    /**
     * Like {@link #highlightColorFor(Color)}, but switches between red and cyan when the pick
     * is too close to the title's own {@code fill} to stand out from the other words.
     */
    static Color highlightColorFor(Color background, Color fill) {
        Color pick = highlightColorFor(background);
        if (fill != null && colorDistance(pick, fill) < MIN_HIGHLIGHT_DISTANCE) {
            return pick.equals(HIGHLIGHT_COLOR) ? HIGHLIGHT_ON_RED : HIGHLIGHT_COLOR;
        }
        return pick;
    }

    private static double colorDistance(Color a, Color b) {
        int dr = a.getRed() - b.getRed();
        int dg = a.getGreen() - b.getGreen();
        int db = a.getBlue() - b.getBlue();
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    private void drawStyledLine(Graphics2D g, String text, int x, int y, ColorScheme colors, boolean isMainTitle) {
        g.setColor(new Color(0, 0, 0, 180));
        int shadowOffset = isMainTitle ? TITLE_SHADOW_OFFSET : CTA_SHADOW_OFFSET;
        g.drawString(text, x + shadowOffset, y + shadowOffset);

        g.setStroke(new BasicStroke(isMainTitle ? TITLE_STROKE_WIDTH : CTA_STROKE_WIDTH));
        g.setColor(colors.outline);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                if (dx != 0 || dy != 0) {
                    g.drawString(text, x + dx, y + dy);
                }
            }
        }

        GradientPaint gp = new GradientPaint(0, y - 40, colors.primary, 0, y + 15, colors.secondary);
        g.setPaint(gp);
        g.drawString(text, x, y);
    }

    /**
     * Shrinks {@code font} until every line fits the width and all lines together fit the height.
     */
    Font ensureLinesFitInArea(Graphics2D g, List<String> lines, Font font, Rectangle area, double utilization) {
        while (!linesFit(g, lines, font, area, utilization) && font.getSize() > MIN_FONT_SIZE) {
            font = new Font(font.getName(), font.getStyle(), Math.max(MIN_FONT_SIZE, font.getSize() - FONT_SHRINK_STEP));
        }
        return font;
    }

    private static int widestLine(Graphics2D g, List<String> lines, Font font) {
        FontMetrics fm = g.getFontMetrics(font);
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, fm.stringWidth(line));
        }
        return widest;
    }

    private static boolean linesFit(Graphics2D g, List<String> lines, Font font, Rectangle area, double utilization) {
        FontMetrics fm = g.getFontMetrics(font);
        double widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, fm.getStringBounds(line, g).getWidth());
        }
        return widest <= area.width * utilization
                && (double) fm.getHeight() * lines.size() <= area.height * utilization;
    }

    Font ensureFitsInArea(Graphics2D g, String text, Font font, Rectangle area, double utilization) {
        FontMetrics fm = g.getFontMetrics(font);
        Rectangle2D bounds = fm.getStringBounds(text, g);

        while ((bounds.getWidth() > area.width * utilization || fm.getHeight() > area.height * utilization)
                && font.getSize() > MIN_FONT_SIZE) {
            int nextSize = Math.max(MIN_FONT_SIZE, font.getSize() - FONT_SHRINK_STEP);
            font = new Font(font.getName(), font.getStyle(), nextSize);
            fm = g.getFontMetrics(font);
            bounds = fm.getStringBounds(text, g);
            if (nextSize == MIN_FONT_SIZE) {
                break;
            }
        }

        return font;
    }

    private ColorScheme getYouTubeColors(BufferedImage img, Rectangle area, boolean isMainTitle) {
        Color avgColor = averageColorInArea(img, area);
        double brightness = (avgColor.getRed() * 0.299 + avgColor.getGreen() * 0.587 + avgColor.getBlue() * 0.114) / 255.0;

        if (isMainTitle) {
            if (brightness > 0.6) {
                return new ColorScheme(new Color(255, 255, 0), new Color(255, 255, 255), new Color(0, 0, 0));
            } else if (brightness < 0.3) {
                return new ColorScheme(new Color(255, 255, 255), new Color(255, 220, 0), new Color(0, 0, 0));
            }
            return new ColorScheme(new Color(255, 255, 255), new Color(255, 255, 0), new Color(0, 0, 0));
        }
        return new ColorScheme(new Color(255, 69, 0), new Color(255, 140, 0), new Color(255, 255, 255));
    }

    private Color averageColorInArea(BufferedImage img, Rectangle area) {
        long sumR = 0, sumG = 0, sumB = 0;
        int count = 0;

        for (int y = area.y; y < area.y + area.height; y += 10) {
            for (int x = area.x; x < area.x + area.width; x += 10) {
                if (x < img.getWidth() && y < img.getHeight()) {
                    int rgb = img.getRGB(x, y);
                    sumR += (rgb >> 16) & 255;
                    sumG += (rgb >> 8) & 255;
                    sumB += rgb & 255;
                    count++;
                }
            }
        }

        return count > 0 ? new Color((int) (sumR / count), (int) (sumG / count), (int) (sumB / count)) : Color.GRAY;
    }

    private void drawGradientOverlay(Graphics2D g, Rectangle area) {
        GradientPaint overlay = new GradientPaint(
                0, area.y, new Color(0, 0, 0, 0),
                0, area.y + area.height, new Color(0, 0, 0, OVERLAY_END_ALPHA));
        g.setPaint(overlay);
        g.fillRect(area.x, area.y, area.width, area.height);
    }

    /**
     * Quarters of the safe zone, best spot for text first: calm (little brightness variation)
     * and clear of the person that {@link SubjectFinder} finds in the photo.
     */
    List<Rectangle> rankRegionsByCalm(BufferedImage img, Rectangle safeZone) {
        int rows = 2, cols = 2;
        int cellW = safeZone.width / cols, cellH = safeZone.height / rows;
        Rectangle subject = SubjectFinder.find(img);

        List<RegionScore> regions = new ArrayList<>();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x0 = safeZone.x + c * cellW, y0 = safeZone.y + r * cellH;
                Rectangle quarter = new Rectangle(x0, y0, cellW, cellH);
                double score = brightnessVariance(img, x0, y0, cellW, cellH)
                        + SUBJECT_PENALTY * SubjectFinder.overlapShare(quarter, subject);
                regions.add(new RegionScore(quarter, score));
            }
        }

        regions.sort((a, b) -> Double.compare(a.score, b.score));

        List<Rectangle> result = new ArrayList<>();
        for (RegionScore region : regions) {
            result.add(region.rect);
        }
        return result;
    }

    /**
     * Lower half of the calmest quarter whose lower half stays clear of {@code mainArea},
     * or null if none does. Edges may touch; the areas may not overlap.
     */
    Rectangle ctaAreaAwayFrom(Rectangle mainArea, List<Rectangle> calmestFirst) {
        for (Rectangle candidate : calmestFirst) {
            Rectangle ctaArea = new Rectangle(
                    candidate.x, candidate.y + candidate.height / 2,
                    candidate.width, candidate.height / 2);
            if (!mainArea.intersects(ctaArea)) {
                return ctaArea;
            }
        }
        return null;
    }

    private static class ColorScheme {
        private final Color primary;
        private final Color secondary;
        private final Color outline;

        ColorScheme(Color primary, Color secondary, Color outline) {
            this.primary = primary;
            this.secondary = secondary;
            this.outline = outline;
        }
    }

    private static class RegionScore {
        private final Rectangle rect;
        private final double score;

        RegionScore(Rectangle rect, double score) {
            this.rect = rect;
            this.score = score;
        }
    }

    private double brightnessVariance(BufferedImage img, int x0, int y0, int w, int h) {
        double sum = 0, sq = 0;
        int count = 0;
        for (int y = y0; y < y0 + h; y += 10) {
            for (int x = x0; x < x0 + w; x += 10) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
                double br = (r + g + b) / 3.0;
                sum += br;
                sq += br * br;
                count++;
            }
        }
        double mean = sum / count;
        return Math.sqrt(sq / count - mean * mean);
    }
}
