package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailBorderTest {

    private static final Color PHOTO = new Color(40, 120, 200);

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    private static Color at(BufferedImage img, int x, int y) {
        return new Color(img.getRGB(x, y));
    }

    @Test
    void apply_keepsTheSizeAndFillsTheEdgesWithTheColour() {
        BufferedImage out = ThumbnailBorder.apply(solid(1280, 720, PHOTO), Color.YELLOW, null, 16);
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
        assertEquals(Color.YELLOW, at(out, 0, 0));
        assertEquals(Color.YELLOW, at(out, 15, 360));
        assertEquals(Color.YELLOW, at(out, 640, 719));
        assertEquals(Color.YELLOW, at(out, 1279 - 15, 100));
    }

    @Test
    void apply_leavesTheMiddleOfThePhotoAlone() {
        BufferedImage out = ThumbnailBorder.apply(solid(1280, 720, PHOTO), Color.YELLOW, null, 16);
        assertEquals(PHOTO, at(out, 640, 360));
        assertEquals(PHOTO, at(out, 40, 40));
    }

    @Test
    void apply_drawsAThinDarkLineInsideTheFrame() {
        BufferedImage out = ThumbnailBorder.apply(solid(1280, 720, Color.WHITE), Color.WHITE, null, 16);
        Color line = at(out, 17, 360);
        assertTrue(line.getRed() < 200, "inner line darkens the photo edge: " + line);
        assertEquals(Color.WHITE, at(out, 30, 360));
    }

    @Test
    void apply_scalesTheWidthWithTheImage() {
        BufferedImage out = ThumbnailBorder.apply(solid(640, 360, PHOTO), Color.RED, null, 20);
        assertEquals(10, ThumbnailBorder.scaledWidth(20, 640));
        assertEquals(Color.RED, at(out, 9, 180));
        assertTrue(!Color.RED.equals(at(out, 11, 180)));
    }

    @Test
    void apply_gradientFadesFromTopLeftToBottomRight() {
        BufferedImage out = ThumbnailBorder.apply(solid(1280, 720, PHOTO), Color.RED, Color.BLUE, 30);
        Color topLeft = at(out, 2, 2);
        Color bottomRight = at(out, 1277, 717);
        assertTrue(topLeft.getRed() > 240 && topLeft.getBlue() < 15, "starts red: " + topLeft);
        assertTrue(bottomRight.getBlue() > 240 && bottomRight.getRed() < 15, "ends blue: " + bottomRight);
    }

    @Test
    void apply_nullColourMeansWhite() {
        BufferedImage out = ThumbnailBorder.apply(solid(1280, 720, PHOTO), null, null, 16);
        assertEquals(Color.WHITE, at(out, 5, 5));
    }

    @Test
    void apply_neverCoversMoreThanAQuarterOfASmallImage() {
        BufferedImage out = ThumbnailBorder.apply(solid(40, 40, PHOTO), Color.RED, null, 60);
        assertEquals(PHOTO, at(out, 20, 20));
    }

    @Test
    void apply_doesNotChangeTheOriginal() {
        BufferedImage src = solid(200, 100, PHOTO);
        ThumbnailBorder.apply(src, Color.RED, null, 16);
        assertEquals(PHOTO, at(src, 0, 0));
    }

    @Test
    void parseWidth_defaultsAndLimits() {
        assertEquals(ThumbnailBorder.DEFAULT_WIDTH, ThumbnailBorder.parseWidth(null));
        assertEquals(ThumbnailBorder.DEFAULT_WIDTH, ThumbnailBorder.parseWidth(" "));
        assertEquals(4, ThumbnailBorder.parseWidth("4"));
        assertEquals(60, ThumbnailBorder.parseWidth(" 60 "));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ThumbnailBorder.parseWidth("3"));
        assertEquals("width must be a whole number from 4 to 60", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> ThumbnailBorder.parseWidth("61"));
        assertThrows(IllegalArgumentException.class, () -> ThumbnailBorder.parseWidth("thick"));
    }

    @Test
    void parseColor_readsHexAndNamesTheField() {
        assertEquals(new Color(0xFF, 0xD7, 0x00), ThumbnailBorder.parseColor("#FFD700", "color"));
        assertEquals(null, ThumbnailBorder.parseColor(" ", "color"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ThumbnailBorder.parseColor("gold", "color2"));
        assertEquals("color2 must be a hex colour like #FFD700", e.getMessage());
    }
}
