package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionBlurTest {

    /** Black and white 2x2 checks: fine detail, like small text. */
    private static BufferedImage checks(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, (x / 2 + y / 2) % 2 == 0 ? 0x000000 : 0xFFFFFF);
            }
        }
        return img;
    }

    private static int red(int rgb) {
        return (rgb >> 16) & 255;
    }

    @Test
    void parseRegions_readsOneOrMoreAreas() {
        assertEquals(List.of(new Rectangle(10, 20, 30, 40)), RegionBlur.parseRegions("10,20,30,40"));
        assertEquals(List.of(new Rectangle(1, 2, 30, 40), new Rectangle(5, 6, 70, 80)),
                RegionBlur.parseRegions(" 1, 2, 30, 40 ;\n5,6,70,80; "));
    }

    @Test
    void parseRegions_refusesMissingMalformedTinyOrTooMany() {
        assertEquals("regions must list at least one area as x,y,w,h",
                assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions(null)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions(" ; "));
        assertEquals("each region must be x,y,w,h, got \"1,2,3\"",
                assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions("1,2,3")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions("a,b,c,d"));
        assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions("1.5,2,30,40"));
        assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions("0,0,3,40"));
        assertThrows(IllegalArgumentException.class, () -> RegionBlur.parseRegions("0,0,40,-5"));
        assertEquals("regions must list at most 5 areas", assertThrows(IllegalArgumentException.class,
                () -> RegionBlur.parseRegions("0,0,9,9;0,0,9,9;0,0,9,9;0,0,9,9;0,0,9,9;0,0,9,9")).getMessage());
    }

    @Test
    void clip_trimsToTheImageAndRefusesAreasOutsideIt() {
        assertEquals(new Rectangle(0, 0, 50, 30), RegionBlur.clip(new Rectangle(-10, -10, 60, 40), 100, 100));
        assertEquals(new Rectangle(90, 90, 10, 10), RegionBlur.clip(new Rectangle(90, 90, 500, 500), 100, 100));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> RegionBlur.clip(new Rectangle(200, 10, 50, 50), 100, 100));
        assertEquals("region 200,10,50,50 is outside the 100x100 image", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> RegionBlur.clip(new Rectangle(98, 0, 50, 50), 100, 100));
    }

    @Test
    void blur_washesOutDetailInsideTheArea() {
        BufferedImage src = checks(200, 120);
        BufferedImage out = RegionBlur.apply(src, List.of(new Rectangle(40, 20, 120, 80)), RegionBlur.Mode.BLUR);
        for (int y = 30; y < 90; y++) {
            for (int x = 50; x < 150; x++) {
                int v = red(out.getRGB(x, y));
                assertTrue(v > 100 && v < 155, "pixel " + x + "," + y + " still sharp: " + v);
            }
        }
    }

    @Test
    void blur_leavesEverythingOutsideTheAreaUntouched() {
        BufferedImage src = checks(200, 120);
        BufferedImage out = RegionBlur.apply(src, List.of(new Rectangle(40, 20, 120, 80)), RegionBlur.Mode.BLUR);
        for (int y = 0; y < 120; y++) {
            for (int x = 0; x < 200; x++) {
                if (!new Rectangle(40, 20, 120, 80).contains(x, y)) {
                    assertEquals(src.getRGB(x, y), out.getRGB(x, y), "pixel " + x + "," + y);
                }
            }
        }
    }

    @Test
    void blur_doesNotChangeTheOriginal() {
        BufferedImage src = checks(60, 60);
        int before = src.getRGB(10, 10);
        RegionBlur.apply(src, List.of(new Rectangle(0, 0, 60, 60)), RegionBlur.Mode.BLUR);
        assertEquals(before, src.getRGB(10, 10));
    }

    @Test
    void blur_keepsAreaColoursRoughly() {
        BufferedImage src = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 100; y++) {
            for (int x = 0; x < 100; x++) {
                src.setRGB(x, y, x < 50 ? Color.RED.getRGB() : Color.BLUE.getRGB());
            }
        }
        BufferedImage out = RegionBlur.apply(src, List.of(new Rectangle(0, 0, 100, 100)), RegionBlur.Mode.BLUR);
        Color left = new Color(out.getRGB(5, 50));
        Color right = new Color(out.getRGB(95, 50));
        assertTrue(left.getRed() > 200 && left.getBlue() < 50);
        assertTrue(right.getBlue() > 200 && right.getRed() < 50);
    }

    @Test
    void pixelate_fillsEachBlockWithOneColour() {
        BufferedImage src = checks(240, 240);
        Rectangle area = new Rectangle(0, 0, 240, 240);
        int block = RegionBlur.blockSize(area);
        assertEquals(60, block);
        BufferedImage out = RegionBlur.apply(src, List.of(area), RegionBlur.Mode.PIXELATE);
        int corner = out.getRGB(0, 0);
        for (int y = 0; y < block; y++) {
            for (int x = 0; x < block; x++) {
                assertEquals(corner, out.getRGB(x, y));
            }
        }
        int v = red(corner);
        assertTrue(v > 100 && v < 155, "block is the average grey: " + v);
    }

    @Test
    void blockSize_isNeverTooFine() {
        assertEquals(RegionBlur.MIN_BLOCK, RegionBlur.blockSize(new Rectangle(0, 0, 400, 20)));
        assertEquals(25, RegionBlur.blockSize(new Rectangle(0, 0, 400, 100)));
    }

    @Test
    void apply_hidesSeveralAreasAndClipsAtTheEdges() {
        BufferedImage src = checks(100, 100);
        BufferedImage out = RegionBlur.apply(src,
                List.of(new Rectangle(-20, -20, 50, 50), new Rectangle(70, 70, 100, 100)), RegionBlur.Mode.PIXELATE);
        assertEquals(100, out.getWidth());
        assertEquals(out.getRGB(0, 0), out.getRGB(5, 5));
        assertEquals(out.getRGB(99, 99), out.getRGB(95, 95));
        assertEquals(src.getRGB(50, 50), out.getRGB(50, 50));
    }

    @Test
    void apply_tinyAreaStillWorks() {
        BufferedImage out = RegionBlur.apply(checks(20, 20), List.of(new Rectangle(2, 2, 4, 4)), RegionBlur.Mode.BLUR);
        assertEquals(out.getRGB(2, 2), out.getRGB(5, 5));
    }

    @Test
    void apply_keepsTransparency() {
        BufferedImage src = new BufferedImage(40, 40, BufferedImage.TYPE_INT_ARGB);
        BufferedImage out = RegionBlur.apply(src, List.of(new Rectangle(0, 0, 40, 40)), RegionBlur.Mode.BLUR);
        assertEquals(0, out.getRGB(20, 20) >>> 24);
    }

    @Test
    void modeParse_acceptsBothAndDefaultsToBlur() {
        assertEquals(RegionBlur.Mode.BLUR, RegionBlur.Mode.parse(null));
        assertEquals(RegionBlur.Mode.BLUR, RegionBlur.Mode.parse(""));
        assertEquals(RegionBlur.Mode.PIXELATE, RegionBlur.Mode.parse(" Pixelate "));
        assertEquals("mode must be blur or pixelate",
                assertThrows(IllegalArgumentException.class, () -> RegionBlur.Mode.parse("smudge")).getMessage());
    }
}
