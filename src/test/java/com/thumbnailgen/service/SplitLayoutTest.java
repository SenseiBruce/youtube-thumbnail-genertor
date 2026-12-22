package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SplitLayoutTest {

    private static final Color RED = new Color(200, 0, 0);
    private static final Color BLUE = new Color(0, 0, 200);

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    private static boolean near(int rgb, Color expected) {
        Color c = new Color(rgb);
        return Math.abs(c.getRed() - expected.getRed()) < 12
                && Math.abs(c.getGreen() - expected.getGreen()) < 12
                && Math.abs(c.getBlue() - expected.getBlue()) < 12;
    }

    private static boolean isYellowish(int rgb) {
        Color c = new Color(rgb);
        return c.getRed() > 220 && c.getGreen() > 180 && c.getBlue() < 60;
    }

    @Test
    void render_isAlways1280x720() {
        BufferedImage out = SplitLayout.render(solid(300, 900, RED), solid(2000, 400, BLUE),
                SplitLayout.Divider.STRAIGHT, null, null, false);
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    @Test
    void straight_putsLeftPhotoLeftAndRightPhotoRight() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                SplitLayout.Divider.STRAIGHT, null, null, false);
        assertTrue(near(out.getRGB(100, 360), RED));
        assertTrue(near(out.getRGB(600, 600), RED));
        assertTrue(near(out.getRGB(680, 100), BLUE));
        assertTrue(near(out.getRGB(1180, 600), BLUE));
    }

    @Test
    void divider_isWhiteDownTheMiddle() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                SplitLayout.Divider.STRAIGHT, null, null, false);
        assertTrue(near(out.getRGB(640, 200), Color.WHITE));
        assertTrue(near(out.getRGB(640, 700), Color.WHITE));
    }

    @Test
    void diagonal_leansFromTopRightToBottomLeft() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                SplitLayout.Divider.DIAGONAL, null, null, false);
        // Near the top the left photo reaches past the middle; near the bottom the right one does.
        assertTrue(near(out.getRGB(690, 10), RED));
        assertTrue(near(out.getRGB(590, 710), BLUE));
        assertTrue(near(out.getRGB(640, 360), Color.WHITE));
    }

    @Test
    void nullDivider_meansDiagonal() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                null, null, null, false);
        assertTrue(near(out.getRGB(690, 10), RED));
    }

    @Test
    void photos_coverTheirSideWithoutStretching() {
        // A wide photo, left half green, right half red: covering a 640-wide side trims the
        // edges evenly, so both colours stay and meet in the middle of the side.
        BufferedImage wide = new BufferedImage(1600, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = wide.createGraphics();
        g.setColor(Color.GREEN);
        g.fillRect(0, 0, 800, 400);
        g.setColor(RED);
        g.fillRect(800, 0, 800, 400);
        g.dispose();

        BufferedImage out = SplitLayout.render(wide, solid(640, 720, BLUE),
                SplitLayout.Divider.STRAIGHT, null, null, false);
        assertTrue(near(out.getRGB(250, 400), Color.GREEN));
        assertTrue(near(out.getRGB(390, 400), RED));
    }

    @Test
    void labels_drawYellowPillsAtTheTopOfEachSide() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                SplitLayout.Divider.STRAIGHT, "before", "after", false);
        assertTrue(countYellow(out, 0, 640) > 500, "left label");
        assertTrue(countYellow(out, 640, 1280) > 500, "right label");
        assertTrue(near(out.getRGB(300, 600), RED), "rest of the photo untouched");
    }

    @Test
    void longLabel_shrinksAndKeepsClearOfTheOuterEdges() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                SplitLayout.Divider.DIAGONAL, "WWWWWWWWWWWWWW", "WWWWWWWWWWWWWW", false);
        assertEquals(0, countYellow(out, 0, SplitLayout.LABEL_SIDE_MARGIN), "left edge");
        assertEquals(0, countYellow(out, 1280 - SplitLayout.LABEL_SIDE_MARGIN, 1280), "right edge");
        assertTrue(countYellow(out, 640, 1280) > 500, "label still drawn");
    }

    @Test
    void noLabels_drawNoPills() {
        BufferedImage out = SplitLayout.render(solid(640, 720, RED), solid(640, 720, BLUE),
                SplitLayout.Divider.STRAIGHT, " ", null, false);
        assertEquals(0, countYellow(out, 0, 1280));
    }

    @Test
    void labelTooLong_isRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SplitLayout.render(solid(10, 10, RED), solid(10, 10, BLUE),
                        SplitLayout.Divider.STRAIGHT, "a".repeat(SplitLayout.MAX_LABEL_LENGTH + 1), null, false));
        assertEquals("leftLabel must be at most 14 characters", e.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> SplitLayout.render(solid(10, 10, RED), solid(10, 10, BLUE),
                        SplitLayout.Divider.STRAIGHT, null, "b".repeat(15), false));
    }

    @Test
    void normaliseLabel_trimsAndUpperCases() {
        assertEquals("IPHONE 17", SplitLayout.normaliseLabel("  iPhone   17 ", "leftLabel"));
        assertEquals(null, SplitLayout.normaliseLabel("   ", "leftLabel"));
        assertEquals(null, SplitLayout.normaliseLabel(null, "leftLabel"));
    }

    @Test
    void vs_drawsARedBadgeWithAWhiteRingInTheMiddle() {
        BufferedImage out = SplitLayout.render(solid(640, 720, Color.GRAY), solid(640, 720, Color.GRAY),
                SplitLayout.Divider.STRAIGHT, null, null, true);
        int r = SplitLayout.VS_DIAMETER / 2;
        // Inside the disc, away from the letters and the divider.
        assertTrue(near(out.getRGB(640 - r + 12, 360), SplitLayout.VS_FILL));
        // On the white ring just outside the disc.
        assertTrue(near(out.getRGB(640 - r - 4, 360), Color.WHITE));
    }

    @Test
    void noVs_leavesTheMiddleToTheDivider() {
        BufferedImage out = SplitLayout.render(solid(640, 720, Color.GRAY), solid(640, 720, Color.GRAY),
                SplitLayout.Divider.STRAIGHT, null, null, false);
        int r = SplitLayout.VS_DIAMETER / 2;
        assertTrue(near(out.getRGB(640 - r + 12, 360), Color.GRAY));
    }

    @Test
    void missingPhoto_isRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitLayout.render(null, solid(10, 10, BLUE), SplitLayout.Divider.STRAIGHT, null, null, false));
    }

    @Test
    void dividerParse_acceptsBothShapesAndDefaultsToDiagonal() {
        assertEquals(SplitLayout.Divider.DIAGONAL, SplitLayout.Divider.parse(null));
        assertEquals(SplitLayout.Divider.DIAGONAL, SplitLayout.Divider.parse(" "));
        assertEquals(SplitLayout.Divider.STRAIGHT, SplitLayout.Divider.parse(" Straight "));
        assertEquals(SplitLayout.Divider.DIAGONAL, SplitLayout.Divider.parse("diagonal"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SplitLayout.Divider.parse("zigzag"));
        assertEquals("divider must be straight or diagonal", e.getMessage());
    }

    private static int countYellow(BufferedImage img, int fromX, int toX) {
        int count = 0;
        for (int y = 0; y < 160; y++) {
            for (int x = fromX; x < toX; x++) {
                if (isYellowish(img.getRGB(x, y))) {
                    count++;
                }
            }
        }
        return count;
    }
}
