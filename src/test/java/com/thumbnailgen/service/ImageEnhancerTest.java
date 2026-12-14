package com.thumbnailgen.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageEnhancerTest {

    private ImageEnhancer enhancer;

    @BeforeEach
    void setUp() {
        enhancer = new ImageEnhancer();
    }

    @Test
    void enhance_smallSource_returnsExactYoutubeDimensions() {
        BufferedImage src = solid(64, 48, Color.RED);
        BufferedImage out = enhancer.enhance(src);
        assertEquals(ImageEnhancer.TARGET_WIDTH, out.getWidth());
        assertEquals(ImageEnhancer.TARGET_HEIGHT, out.getHeight());
    }

    @Test
    void enhance_largeSource_returnsExactYoutubeDimensions() {
        BufferedImage src = solid(2400, 1600, Color.BLUE);
        BufferedImage out = enhancer.enhance(src);
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    @Test
    void enhance_everyFitMode_returnsExactYoutubeDimensions() {
        BufferedImage portrait = solid(300, 600, Color.GREEN);
        for (FitMode fit : FitMode.values()) {
            BufferedImage out = enhancer.enhance(portrait, fit);
            assertEquals(1280, out.getWidth(), fit.name());
            assertEquals(720, out.getHeight(), fit.name());
        }
    }

    @Test
    void cropToTargetAspect_trimsWideImageEvenlyFromBothSides() {
        BufferedImage cropped = ImageEnhancer.cropToTargetAspect(solid(3200, 720, Color.BLUE));
        assertEquals(1280, cropped.getWidth());
        assertEquals(720, cropped.getHeight());
        assertEquals(960, offsetX(cropped));
    }

    @Test
    void cropToTargetAspect_trimsTallImageToSixteenByNine() {
        BufferedImage cropped = ImageEnhancer.cropToTargetAspect(solid(400, 400, Color.BLUE));
        assertEquals(400, cropped.getWidth());
        assertEquals(225, cropped.getHeight());
    }

    @Test
    void fitToTarget_cropKeepsProportionsWhereStretchSquashes() {
        // Very wide image: red in the left quarter, blue elsewhere.
        BufferedImage wide = solid(3200, 720, Color.BLUE);
        Graphics2D g = wide.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 800, 720);
        g.dispose();

        BufferedImage stretched = ImageEnhancer.fitToTarget(wide, FitMode.STRETCH);
        BufferedImage cropped = ImageEnhancer.fitToTarget(wide, FitMode.CROP);

        assertTrue(isMostlyRed(stretched.getRGB(100, 360)), "stretch squashes the red band into view");
        assertTrue(isMostlyBlue(cropped.getRGB(100, 360)), "crop trims the red band off the left edge");
    }

    @Test
    void fitToTarget_padShowsWholeImageOverDarkenedBackground() {
        BufferedImage tall = solid(400, 800, new Color(0, 200, 0));

        BufferedImage padded = ImageEnhancer.fitToTarget(tall, FitMode.PAD);

        int centreGreen = (padded.getRGB(640, 360) >> 8) & 255;
        int edgeGreen = (padded.getRGB(40, 360) >> 8) & 255;
        assertTrue(centreGreen > 180, "image itself is shown at full brightness, got " + centreGreen);
        assertTrue(edgeGreen < centreGreen - 50, "side background is darkened, got " + edgeGreen);
    }

    private static int offsetX(BufferedImage subimage) {
        return subimage.getRaster().getSampleModelTranslateX() * -1;
    }

    private static boolean isMostlyRed(int rgb) {
        return ((rgb >> 16) & 255) > 150 && (rgb & 255) < 100;
    }

    private static boolean isMostlyBlue(int rgb) {
        return (rgb & 255) > 150 && ((rgb >> 16) & 255) < 100;
    }

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return image;
    }
}
