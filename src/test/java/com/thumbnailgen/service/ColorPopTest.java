package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorPopTest {

    @Test
    void popPixel_makesColoursBolder() {
        Color before = new Color(180, 120, 100);
        Color after = new Color(ColorPop.popPixel(before.getRGB()));

        assertTrue(spread(after) > spread(before), "expected channels further apart");
        assertTrue(after.getRed() > before.getRed(), "red should get stronger");
        assertTrue(after.getBlue() < before.getBlue(), "blue should get weaker");
    }

    @Test
    void popPixel_keepsGreysGreyAndMidGreyPut() {
        Color mid = new Color(ColorPop.popPixel(new Color(128, 128, 128).getRGB()));
        assertEquals(new Color(128, 128, 128), mid);

        Color dark = new Color(ColorPop.popPixel(new Color(60, 60, 60).getRGB()));
        assertEquals(dark.getRed(), dark.getGreen());
        assertEquals(dark.getGreen(), dark.getBlue());
        assertTrue(dark.getRed() < 60, "dark greys get darker");

        Color light = new Color(ColorPop.popPixel(new Color(200, 200, 200).getRGB()));
        assertTrue(light.getRed() > 200, "light greys get lighter");
    }

    @Test
    void popPixel_staysInRangeAndKeepsAlpha() {
        int popped = ColorPop.popPixel(new Color(255, 0, 10, 77).getRGB());
        Color after = new Color(popped, true);
        assertEquals(77, after.getAlpha());
        assertEquals(255, after.getRed());
        assertEquals(0, after.getGreen());
    }

    @Test
    void apply_returnsSameSizeCopyAndLeavesSourceAlone() {
        BufferedImage src = new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = src.createGraphics();
        g.setColor(new Color(180, 120, 100));
        g.fillRect(0, 0, 40, 20);
        g.dispose();

        BufferedImage out = ColorPop.apply(src);

        assertEquals(40, out.getWidth());
        assertEquals(20, out.getHeight());
        assertEquals(new Color(180, 120, 100).getRGB(), src.getRGB(5, 5));
        assertEquals(ColorPop.popPixel(src.getRGB(5, 5)), out.getRGB(5, 5));
    }

    private static int spread(Color c) {
        int max = Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue()));
        int min = Math.min(c.getRed(), Math.min(c.getGreen(), c.getBlue()));
        return max - min;
    }
}
