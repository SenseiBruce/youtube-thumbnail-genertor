package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailStyleRenderTest {

    private static final Color CYAN_FILL = new Color(0x00, 0xE5, 0xFF);

    private final ThumbnailTextRenderer renderer = new ThumbnailTextRenderer();

    @Test
    void drawSmartTitle_withStyle_fillsTitleInPresetColour() {
        BufferedImage out = renderer.drawSmartTitle(
                canvas(), "I QUIT MY JOB", null, "center", TitleStyle.resolve("fun-cyan"));

        assertTrue(countPixels(out, CYAN_FILL) > 200, "expected preset-coloured title pixels");
    }

    @Test
    void drawSmartTitle_withOwnColour_fillsTitleInThatColour() {
        Color gold = new Color(0xFF, 0xD7, 0x00);
        BufferedImage out = renderer.drawSmartTitle(
                canvas(), "I QUIT MY JOB", null, "center", TitleStyle.resolve(null, "#FFD700", null));

        assertTrue(countPixels(out, gold) > 200, "expected title pixels in the requested colour");
    }

    @Test
    void drawSmartTitle_withoutStyle_keepsAutomaticColours() {
        BufferedImage out = renderer.drawSmartTitle(canvas(), "I QUIT MY JOB", null, "center", null);

        assertEquals(0, countPixels(out, CYAN_FILL));
    }

    @Test
    void drawSmartTitle_highlightStandsOutFromRedPresetFill() {
        BufferedImage out = renderer.drawSmartTitle(
                canvas(), "I QUIT MY *JOB*", null, "center", TitleStyle.resolve("cinematic-red"));

        assertTrue(countPixels(out, ThumbnailTextRenderer.HIGHLIGHT_ON_RED) > 200,
                "expected the highlight to switch to cyan on a red title");
    }

    @Test
    void highlightColorFor_switchesAwayFromAFillItWouldMatch() {
        assertEquals(ThumbnailTextRenderer.HIGHLIGHT_ON_RED,
                ThumbnailTextRenderer.highlightColorFor(Color.DARK_GRAY, new Color(0xFF, 0x2D, 0x2D)));
        assertEquals(ThumbnailTextRenderer.HIGHLIGHT_COLOR,
                ThumbnailTextRenderer.highlightColorFor(new Color(200, 30, 30), CYAN_FILL));
        assertEquals(ThumbnailTextRenderer.HIGHLIGHT_COLOR,
                ThumbnailTextRenderer.highlightColorFor(Color.DARK_GRAY, Color.WHITE));
        assertEquals(ThumbnailTextRenderer.HIGHLIGHT_COLOR,
                ThumbnailTextRenderer.highlightColorFor(Color.DARK_GRAY, null));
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

    private static BufferedImage canvas() {
        BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 1280, 720);
        g.dispose();
        return image;
    }
}
