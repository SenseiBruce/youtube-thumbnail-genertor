package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailHighlightRenderTest {

    private final ThumbnailTextRenderer renderer = new ThumbnailTextRenderer();

    @Test
    void drawSmartTitle_paintsMarkedWordInHighlightColour() {
        BufferedImage out = renderer.drawSmartTitle(canvas(), "I QUIT MY *JOB*", null);

        assertTrue(countPixels(out, ThumbnailTextRenderer.HIGHLIGHT_COLOR) > 200,
                "expected highlight-coloured pixels");
    }

    @Test
    void drawSmartTitle_withoutMarkersUsesNoHighlightColour() {
        BufferedImage out = renderer.drawSmartTitle(canvas(), "I QUIT MY JOB", null);

        assertEquals(0, countPixels(out, ThumbnailTextRenderer.HIGHLIGHT_COLOR));
    }

    @Test
    void drawSmartTitle_markersAreNotDrawn() {
        BufferedImage marked = renderer.drawSmartTitle(canvas(), "*JOB*", null);
        BufferedImage plain = renderer.drawSmartTitle(canvas(), "JOB", null);

        assertEquals(changedColumns(canvas(), plain), changedColumns(canvas(), marked));
    }

    @Test
    void highlightColorFor_switchesToCyanOnRed() {
        assertEquals(ThumbnailTextRenderer.HIGHLIGHT_COLOR,
                ThumbnailTextRenderer.highlightColorFor(Color.DARK_GRAY));
        assertEquals(ThumbnailTextRenderer.HIGHLIGHT_ON_RED,
                ThumbnailTextRenderer.highlightColorFor(new Color(200, 30, 30)));
    }

    private static int countPixels(BufferedImage img, Color color) {
        int count = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) & 0xFFFFFF) == (color.getRGB() & 0xFFFFFF)) {
                    count++;
                }
            }
        }
        return count;
    }

    /** First and last columns the drawing touched, so a wider title shows up as a wider range. */
    private static String changedColumns(BufferedImage before, BufferedImage after) {
        int first = -1;
        int last = -1;
        for (int x = 0; x < before.getWidth(); x++) {
            for (int y = 0; y < before.getHeight(); y++) {
                if (before.getRGB(x, y) != after.getRGB(x, y)) {
                    if (first < 0) {
                        first = x;
                    }
                    last = x;
                    break;
                }
            }
        }
        return first + ".." + last;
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
