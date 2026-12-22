package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageToneTest {

    @Test
    void blackIsDarkAndFlat() {
        ImageTone tone = ImageTone.measure(solid(100, 50, Color.BLACK));

        assertEquals(new ImageTone(0, 0), tone);
        assertTrue(tone.isDark());
        assertFalse(tone.isBright());
        assertTrue(tone.isFlat());
    }

    @Test
    void whiteIsBrightAndFlat() {
        ImageTone tone = ImageTone.measure(solid(100, 50, Color.WHITE));

        assertEquals(new ImageTone(255, 0), tone);
        assertTrue(tone.isBright());
        assertFalse(tone.isDark());
    }

    @Test
    void halfBlackHalfWhiteHasMidBrightnessAndFullContrast() {
        BufferedImage image = solid(100, 50, Color.BLACK);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(50, 0, 50, 50);
        g.dispose();

        ImageTone tone = ImageTone.measure(image);

        assertEquals(128, tone.brightness());
        assertEquals(128, tone.contrast());
        assertFalse(tone.isDark());
        assertFalse(tone.isBright());
        assertFalse(tone.isFlat());
    }

    @Test
    void greenLooksBrighterThanBlue() {
        int green = ImageTone.measure(solid(10, 10, new Color(0, 200, 0))).brightness();
        int blue = ImageTone.measure(solid(10, 10, new Color(0, 0, 200))).brightness();

        assertTrue(green > blue, "green " + green + " vs blue " + blue);
    }

    @Test
    void transparentPixelsCountAsWhite() {
        BufferedImage image = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);

        ImageTone tone = ImageTone.measure(image);

        assertEquals(255, tone.brightness());
    }

    @Test
    void largeImageIsSampledButMeasuredTheSame() {
        BufferedImage image = new BufferedImage(4000, 3000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 2000, 3000);
        g.dispose();

        ImageTone tone = ImageTone.measure(image);

        assertTrue(Math.abs(tone.brightness() - 128) <= 2, "brightness " + tone.brightness());
        assertTrue(Math.abs(tone.contrast() - 128) <= 2, "contrast " + tone.contrast());
    }

    private static BufferedImage solid(int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }
}
