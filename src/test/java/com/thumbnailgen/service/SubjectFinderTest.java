package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubjectFinderTest {

    static final Color LIGHT_SKIN = new Color(224, 172, 140);
    static final Color DARK_SKIN = new Color(141, 85, 36);

    @Test
    void isSkin_acceptsLightAndDarkSkinTones() {
        assertTrue(SubjectFinder.isSkin(LIGHT_SKIN.getRGB()));
        assertTrue(SubjectFinder.isSkin(DARK_SKIN.getRGB()));
    }

    @Test
    void isSkin_rejectsGreyBlueAndGreen() {
        assertFalse(SubjectFinder.isSkin(new Color(128, 128, 128).getRGB()));
        assertFalse(SubjectFinder.isSkin(new Color(30, 60, 200).getRGB()));
        assertFalse(SubjectFinder.isSkin(new Color(40, 180, 60).getRGB()));
        assertFalse(SubjectFinder.isSkin(Color.BLACK.getRGB()));
    }

    @Test
    void find_locatesAFaceOnTheLeft() {
        BufferedImage img = withFace(solid(new Color(20, 40, 120)), LIGHT_SKIN, new Rectangle(150, 150, 300, 400));

        Rectangle subject = SubjectFinder.find(img);

        assertNotNull(subject);
        assertTrue(subject.contains(300, 350));
        assertTrue(subject.x + subject.width < 640, "box stays on the left: " + subject);
    }

    @Test
    void find_locatesDarkSkinToo() {
        BufferedImage img = withFace(solid(new Color(20, 40, 120)), DARK_SKIN, new Rectangle(800, 100, 320, 420));

        Rectangle subject = SubjectFinder.find(img);

        assertNotNull(subject);
        assertTrue(subject.contains(960, 310));
        assertTrue(subject.x > 640, "box stays on the right: " + subject);
    }

    @Test
    void find_noSkinReturnsNull() {
        assertNull(SubjectFinder.find(greyNoise(1)));
    }

    @Test
    void find_skinToneSceneIsNotAPerson() {
        assertNull(SubjectFinder.find(solid(LIGHT_SKIN)));
    }

    @Test
    void find_tinySpeckIsIgnored() {
        BufferedImage img = withFace(solid(new Color(20, 40, 120)), LIGHT_SKIN, new Rectangle(600, 300, 30, 30));

        assertNull(SubjectFinder.find(img));
    }

    @Test
    void find_keepsTheBiggestPatch() {
        BufferedImage img = withFace(solid(new Color(20, 40, 120)), LIGHT_SKIN, new Rectangle(100, 100, 120, 120));
        img = withFace(img, LIGHT_SKIN, new Rectangle(800, 150, 320, 420));

        Rectangle subject = SubjectFinder.find(img);

        assertNotNull(subject);
        assertTrue(subject.x > 640, "picks the big face on the right: " + subject);
    }

    @Test
    void find_worksOnSmallImages() {
        BufferedImage small = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = small.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 20, 10);
        g.setColor(LIGHT_SKIN);
        g.fillRect(2, 2, 5, 5);
        g.dispose();

        Rectangle subject = SubjectFinder.find(small);

        assertNotNull(subject);
        assertTrue(new Rectangle(0, 0, 20, 10).contains(subject));
    }

    @Test
    void overlapShare_isTheShareOfTheSubjectInsideTheArea() {
        Rectangle subject = new Rectangle(0, 0, 100, 100);

        assertEquals(1.0, SubjectFinder.overlapShare(new Rectangle(0, 0, 200, 200), subject), 1e-9);
        assertEquals(0.25, SubjectFinder.overlapShare(new Rectangle(50, 50, 200, 200), subject), 1e-9);
        assertEquals(0.0, SubjectFinder.overlapShare(new Rectangle(100, 0, 50, 50), subject), 1e-9);
        assertEquals(0.0, SubjectFinder.overlapShare(new Rectangle(0, 0, 50, 50), null), 1e-9);
    }

    static BufferedImage solid(Color color) {
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 1280, 720);
        g.dispose();
        return img;
    }

    /** Grey pixels of random brightness: busy, but never skin-coloured. */
    static BufferedImage greyNoise(long seed) {
        Random random = new Random(seed);
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 720; y++) {
            for (int x = 0; x < 1280; x++) {
                int v = random.nextInt(256);
                img.setRGB(x, y, (v << 16) | (v << 8) | v);
            }
        }
        return img;
    }

    static BufferedImage withFace(BufferedImage img, Color color, Rectangle box) {
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillOval(box.x, box.y, box.width, box.height);
        g.dispose();
        return img;
    }
}
