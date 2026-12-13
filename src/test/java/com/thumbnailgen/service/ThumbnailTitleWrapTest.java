package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailTitleWrapTest {

    private static final String LONG_TITLE = "THE BEST HOMEMADE PIZZA EVER";

    private final ThumbnailTextRenderer renderer = new ThumbnailTextRenderer();

    @Test
    void twoLinesFitALargerFontThanOneLineForLongTitle() {
        Graphics2D g = canvas().createGraphics();
        Rectangle quarter = new Rectangle(80, 60, 560, 300);
        Font full = new Font(ThumbnailTextRenderer.TITLE_FONT, Font.BOLD, 180);

        Font oneLine = renderer.ensureFitsInArea(g, LONG_TITLE, full, quarter, 0.95);
        List<String> lines = TitleLayout.splitInto(LONG_TITLE, 2, g.getFontMetrics(full)::stringWidth);
        Font twoLines = renderer.ensureLinesFitInArea(g, lines, full, quarter, 0.95);
        g.dispose();

        assertEquals(2, lines.size());
        assertTrue(twoLines.getSize() > oneLine.getSize(),
                "two lines at " + twoLines.getSize() + " should beat one line at " + oneLine.getSize());
    }

    @Test
    void ensureLinesFitInArea_neverGoesBelowMinimumSize() {
        Graphics2D g = canvas().createGraphics();
        Font font = renderer.ensureLinesFitInArea(
                g, List.of("WAY TOO LONG FOR THIS BOX", "AND A SECOND LINE"),
                new Font(ThumbnailTextRenderer.TITLE_FONT, Font.BOLD, 180), new Rectangle(0, 0, 40, 20), 0.95);
        g.dispose();

        assertEquals(ThumbnailTextRenderer.MIN_FONT_SIZE, font.getSize());
    }

    @Test
    void drawSmartTitle_longTitleUsesMoreHeightThanOneShrunkLine() {
        BufferedImage img = canvas();

        BufferedImage out = renderer.drawSmartTitle(img, LONG_TITLE, null);

        int[] rows = changedRowRange(img, out);
        assertTrue(rows[1] - rows[0] > 150, "wrapped title should span over 150px, spanned " + (rows[1] - rows[0]));
    }

    private static int[] changedRowRange(BufferedImage before, BufferedImage after) {
        int first = -1;
        int last = -1;
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                if ((before.getRGB(x, y) & 0xFFFFFF) != (after.getRGB(x, y) & 0xFFFFFF)) {
                    if (first < 0) {
                        first = y;
                    }
                    last = y;
                    break;
                }
            }
        }
        return new int[]{first, last};
    }

    private static BufferedImage canvas() {
        BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 1280, 720);
        g.dispose();
        return image;
    }
}
