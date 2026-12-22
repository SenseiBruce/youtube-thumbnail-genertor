package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StickersTest {

    private static final Color BACKGROUND = new Color(30, 90, 60);

    @Test
    void parseCorner_defaultsToTopLeftAndIgnoresCase() {
        assertEquals("top-left", Stickers.parseCorner(null));
        assertEquals("top-left", Stickers.parseCorner(" "));
        assertEquals("top-right", Stickers.parseCorner("Top-Right"));
        assertEquals("bottom-left", Stickers.parseCorner(" bottom-left "));
    }

    @Test
    void parseCorner_refusesBottomRightBecauseOfTheLengthBadge() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Stickers.parseCorner("bottom-right"));
        assertTrue(ex.getMessage().contains("video length"));
        assertThrows(IllegalArgumentException.class, () -> Stickers.parseCorner("middle"));
    }

    @Test
    void resolveBadge_trimsAndLimitsLength() {
        assertEquals("PART 2", Stickers.resolveBadge("  PART 2 "));
        assertEquals("x".repeat(12), Stickers.resolveBadge("x".repeat(12)));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Stickers.resolveBadge("x".repeat(13)));
        assertEquals("badge must be at most 12 characters", ex.getMessage());
    }

    @Test
    void parsePoint_readsXyInsideTheImage() {
        assertEquals(new Point(640, 360), Stickers.parsePoint("640,360", 1280, 720));
        assertEquals(new Point(10, 20), Stickers.parsePoint(" 10 , 20 ", 1280, 720));
    }

    @Test
    void parsePoint_rejectsBadOrOutsidePoints() {
        assertThrows(IllegalArgumentException.class, () -> Stickers.parsePoint("640", 1280, 720));
        assertThrows(IllegalArgumentException.class, () -> Stickers.parsePoint("a,b", 1280, 720));
        assertThrows(IllegalArgumentException.class, () -> Stickers.parsePoint("1280,10", 1280, 720));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Stickers.parsePoint("-1,10", 1280, 720));
        assertEquals("arrow point -1,10 is outside the 1280x720 image", ex.getMessage());
    }

    @Test
    void parseCircle_checksRadius() {
        assertArrayEquals(new int[]{640, 360, 120}, Stickers.parseCircle("640,360,120", 1280, 720));
        assertThrows(IllegalArgumentException.class, () -> Stickers.parseCircle("640,360", 1280, 720));
        assertThrows(IllegalArgumentException.class, () -> Stickers.parseCircle("640,360,5", 1280, 720));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Stickers.parseCircle("640,360,361", 1280, 720));
        assertEquals("circle radius must be between 10 and 360", ex.getMessage());
    }

    @Test
    void textColorOn_isBlackOnLightAndWhiteOnDark() {
        assertEquals(Color.WHITE, Stickers.textColorOn(Stickers.DEFAULT_COLOR));
        assertEquals(Color.BLACK, Stickers.textColorOn(Color.YELLOW));
    }

    @Test
    void arrowTail_comesInFromTheMiddle() {
        Point tail = Stickers.arrowTail(new Point(100, 100), 1280, 720, 200);
        assertTrue(tail.x > 100 && tail.y > 100, "tail toward the middle: " + tail);
        assertEquals(200, tail.distance(100, 100), 1.0);

        Point fromCentre = Stickers.arrowTail(new Point(640, 360), 1280, 720, 200);
        assertTrue(fromCentre.x < 640 && fromCentre.y > 360, "centre target: tail lower-left " + fromCentre);
    }

    @Test
    void badgeBox_sitsInTheChosenCorner() {
        assertEquals(new Rectangle(28, 28, 200, 80), Stickers.badgeBox("top-left", 200, 80, 1280, 720, 28));
        assertEquals(new Rectangle(1052, 28, 200, 80), Stickers.badgeBox("top-right", 200, 80, 1280, 720, 28));
        assertEquals(new Rectangle(28, 612, 200, 80), Stickers.badgeBox("bottom-left", 200, 80, 1280, 720, 28));
    }

    @Test
    void apply_badgeDrawsOnlyInItsCorner() {
        BufferedImage src = solid(1280, 720);

        BufferedImage out = Stickers.apply(src, new StickerRequest("NEW", "top-right", null, null, null, null));

        assertTrue(changed(src, out, new Rectangle(900, 0, 380, 160)) > 2000);
        assertEquals(0, changed(src, out, new Rectangle(0, 0, 640, 720)));
        assertEquals(0, changed(src, out, new Rectangle(640, 360, 640, 360)));
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    @Test
    void apply_badgeUsesTheChosenColour() {
        BufferedImage out = Stickers.apply(solid(1280, 720),
                new StickerRequest("NEW", null, "#FFD700", null, null, null));

        assertTrue(countColor(out, new Rectangle(0, 0, 400, 200), new Color(255, 215, 0)) > 1000);
    }

    @Test
    void apply_arrowPointsAtTheTarget() {
        BufferedImage src = solid(1280, 720);

        BufferedImage out = Stickers.apply(src, new StickerRequest(null, null, null, "300,200", null, null));

        assertTrue(countColor(out, new Rectangle(290, 190, 40, 40), Stickers.DEFAULT_COLOR) > 0, "red at the tip");
        assertEquals(0, changed(src, out, new Rectangle(0, 400, 1280, 320)));
        assertEquals(0, changed(src, out, new Rectangle(700, 0, 580, 720)));
    }

    @Test
    void apply_circleDrawsARingAndLeavesTheMiddleClear() {
        BufferedImage src = solid(1280, 720);

        BufferedImage out = Stickers.apply(src, new StickerRequest(null, null, null, null, "640,360,150", "#00AAFF"));

        assertEquals(0, changed(src, out, new Rectangle(560, 280, 160, 160)));
        assertTrue(countColor(out, new Rectangle(780, 340, 30, 40), new Color(0, 170, 255)) > 0, "ring at r=150");
    }

    @Test
    void apply_scalesWithASmallerImage() {
        BufferedImage src = solid(320, 180);

        BufferedImage out = Stickers.apply(src, new StickerRequest("NEW", null, null, "160,90", "160,90,40", null));

        assertEquals(320, out.getWidth());
        assertEquals(180, out.getHeight());
        assertTrue(changed(src, out, new Rectangle(0, 0, 100, 40)) > 100);
    }

    @Test
    void apply_rejectsBadColour() {
        assertThrows(IllegalArgumentException.class, () -> Stickers.apply(solid(1280, 720),
                new StickerRequest("NEW", null, "red", null, null, null)));
    }

    private static BufferedImage solid(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    private static long changed(BufferedImage a, BufferedImage b, Rectangle area) {
        long count = 0;
        for (int y = area.y; y < area.y + area.height; y++) {
            for (int x = area.x; x < area.x + area.width; x++) {
                if ((a.getRGB(x, y) & 0xFFFFFF) != (b.getRGB(x, y) & 0xFFFFFF)) {
                    count++;
                }
            }
        }
        return count;
    }

    private static long countColor(BufferedImage img, Rectangle area, Color color) {
        long count = 0;
        for (int y = area.y; y < area.y + area.height; y++) {
            for (int x = area.x; x < area.x + area.width; x++) {
                if ((img.getRGB(x, y) & 0xFFFFFF) == (color.getRGB() & 0xFFFFFF)) {
                    count++;
                }
            }
        }
        return count;
    }
}
