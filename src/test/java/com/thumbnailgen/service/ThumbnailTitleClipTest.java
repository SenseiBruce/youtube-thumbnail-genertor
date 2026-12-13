package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThumbnailTitleClipTest {

    private final ThumbnailTextRenderer renderer = new ThumbnailTextRenderer();

    @Test
    void drawSmartTitle_unbrokenTitleStaysOffTheEdges() {
        BufferedImage img = canvas();

        BufferedImage out = renderer.drawSmartTitle(img, "W".repeat(150), null);

        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < 60; x++) {
                assertEquals(img.getRGB(x, y), out.getRGB(x, y), "left edge changed at " + x + "," + y);
                int right = img.getWidth() - 1 - x;
                assertEquals(img.getRGB(right, y), out.getRGB(right, y), "right edge changed at " + right + "," + y);
            }
        }
    }

    @Test
    void drawSmartTitle_longSentenceStaysOffTheEdges() {
        BufferedImage img = canvas();

        BufferedImage out = renderer.drawSmartTitle(img,
                "THIS IS A VERY LONG TITLE THAT GOES ON AND ON ABOUT HOW I BUILT A WHOLE HOUSE OUT OF CARDBOARD",
                null);

        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < 60; x++) {
                assertEquals(img.getRGB(x, y), out.getRGB(x, y), "left edge changed at " + x + "," + y);
                int right = img.getWidth() - 1 - x;
                assertEquals(img.getRGB(right, y), out.getRGB(right, y), "right edge changed at " + right + "," + y);
            }
        }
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
