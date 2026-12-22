package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VignetteTest {

    @Test
    void factor_isOneInTheMiddleAndLowestInTheCorners() {
        assertEquals(1.0, Vignette.factor(640, 360, 1280, 720), 1e-9);
        assertEquals(1.0, Vignette.factor(800, 450, 1280, 720), 1e-9);
        assertEquals(1.0 - Vignette.STRENGTH, Vignette.factor(0, 0, 1280, 720), 0.01);
        assertEquals(1.0 - Vignette.STRENGTH, Vignette.factor(1279, 719, 1280, 720), 0.01);
    }

    @Test
    void factor_fallsSteadilyFromTheMiddleToTheCorner() {
        double previous = 1.0;
        for (int step = 0; step <= 10; step++) {
            int x = 640 - step * 64;
            int y = 360 - step * 36;
            double factor = Vignette.factor(Math.max(0, x), Math.max(0, y), 1280, 720);
            assertTrue(factor <= previous + 1e-9, "step " + step + ": " + factor + " > " + previous);
            previous = factor;
        }
        double edgeMiddle = Vignette.factor(0, 360, 1280, 720);
        assertTrue(edgeMiddle < 1.0 && edgeMiddle > 1.0 - Vignette.STRENGTH,
                "middle of the left edge should be darkened less than a corner: " + edgeMiddle);
    }

    @Test
    void apply_darkensCornersAndKeepsTheMiddle() {
        Color orange = new Color(240, 160, 40);
        BufferedImage src = solid(1280, 720, orange);

        BufferedImage out = Vignette.apply(src);

        assertEquals(orange.getRGB(), out.getRGB(640, 360));
        Color corner = new Color(out.getRGB(0, 0));
        assertTrue(corner.getRed() < 110 && corner.getGreen() < 75, "corner should be dark: " + corner);
        assertTrue(corner.getRed() > corner.getGreen() && corner.getGreen() > corner.getBlue(),
                "corner should keep its hue: " + corner);
        assertEquals(orange.getRGB(), src.getRGB(0, 0), "source image must not change");
    }

    @Test
    void apply_keepsTransparency() {
        BufferedImage src = new BufferedImage(40, 20, BufferedImage.TYPE_INT_ARGB);
        src.setRGB(0, 0, new Color(200, 200, 200, 77).getRGB());

        Color corner = new Color(Vignette.apply(src).getRGB(0, 0), true);

        assertEquals(77, corner.getAlpha());
        assertTrue(corner.getRed() < 200);
    }

    @Test
    void darken_scalesEachChannel() {
        int halved = Vignette.darken(new Color(200, 100, 50, 255).getRGB(), 0.5);
        assertEquals(new Color(100, 50, 25, 255).getRGB(), halved);
    }

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }
}
