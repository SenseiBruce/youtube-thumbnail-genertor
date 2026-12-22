package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageDimensionValidatorTest {

    private final ImageDimensionValidator validator = new ImageDimensionValidator();

    @Test
    void recommendedSizeIsOk() throws IOException {
        byte[] png = png(1280, 720);
        ImageDimensionValidator.ImageCheck check = validator.inspect(png);
        assertTrue(check.isOk());
        assertTrue(check.getWarnings().isEmpty());
        assertEquals(png.length, check.getFileSizeBytes());
    }

    @Test
    void fileOverTwoMegabytesWarns() throws IOException {
        byte[] png = noisePng(1280, 720);
        assertTrue(png.length > ImageDimensionValidator.MAX_FILE_BYTES, "noise PNG should be over 2 MB");

        ImageDimensionValidator.ImageCheck check = validator.inspect(png);

        assertFalse(check.isOk());
        assertEquals(png.length, check.getFileSizeBytes());
        assertEquals(1, check.getWarnings().size());
        assertTrue(check.getWarnings().get(0).startsWith("File is 2.6 MB;"), check.getWarnings().get(0));
        assertTrue(check.getWarnings().get(0).contains("over 2 MB"));
    }

    @Test
    void fileJustUnderLimitDoesNotWarnAboutSize() throws IOException {
        byte[] png = png(1280, 720);
        byte[] padded = Arrays.copyOf(png, (int) ImageDimensionValidator.MAX_FILE_BYTES);

        ImageDimensionValidator.ImageCheck check = validator.inspect(padded);

        assertTrue(check.isOk(), "exactly 2 MB is allowed, got " + check.getWarnings());
    }

    @Test
    void smallImageWarns() throws IOException {
        byte[] png = png(640, 360);
        ImageDimensionValidator.ImageCheck check = validator.inspect(png);
        assertFalse(check.isOk());
        assertTrue(check.getWarnings().stream().anyMatch(w -> w.contains("1280x720")));
    }

    @Test
    void reportsBrightnessAndContrast() throws IOException {
        ImageDimensionValidator.ImageCheck check = validator.inspect(png(1280, 720));

        assertTrue(Math.abs(check.getBrightness() - 128) <= 1, "brightness " + check.getBrightness());
        assertTrue(check.getContrast() > ImageTone.FLAT_BELOW, "contrast " + check.getContrast());
    }

    @Test
    void blackImageWarnsDarkAndFlat() throws IOException {
        ImageDimensionValidator.ImageCheck check = validator.inspect(solidPng(1280, 720, Color.BLACK));

        assertFalse(check.isOk());
        assertEquals(0, check.getBrightness());
        assertEquals(0, check.getContrast());
        assertEquals(2, check.getWarnings().size(), check.getWarnings().toString());
        assertTrue(check.getWarnings().get(0).startsWith("Image is very dark (brightness 0 of 255)"));
        assertTrue(check.getWarnings().get(1).startsWith("Image looks flat (contrast 0)"));
        assertTrue(check.getWarnings().get(1).contains("pop=true"));
    }

    @Test
    void whiteImageWarnsBrightAndFlat() throws IOException {
        ImageDimensionValidator.ImageCheck check = validator.inspect(solidPng(1280, 720, Color.WHITE));

        assertEquals(255, check.getBrightness());
        assertEquals(2, check.getWarnings().size(), check.getWarnings().toString());
        assertTrue(check.getWarnings().get(0).startsWith("Image is very bright (brightness 255 of 255)"));
        assertTrue(check.getWarnings().get(0).contains("light theme"));
    }

    @Test
    void midGreyImageWarnsOnlyFlat() throws IOException {
        ImageDimensionValidator.ImageCheck check = validator.inspect(solidPng(1280, 720, new Color(128, 128, 128)));

        assertEquals(128, check.getBrightness());
        assertEquals(1, check.getWarnings().size(), check.getWarnings().toString());
        assertTrue(check.getWarnings().get(0).startsWith("Image looks flat"));
    }

    @Test
    void toneWarningsAtThresholds() {
        assertTrue(ImageDimensionValidator.toneWarnings(
                new ImageTone(ImageTone.DARK_BELOW, ImageTone.FLAT_BELOW)).isEmpty());
        assertTrue(ImageDimensionValidator.toneWarnings(
                new ImageTone(ImageTone.BRIGHT_ABOVE, ImageTone.FLAT_BELOW)).isEmpty());
        assertEquals(1, ImageDimensionValidator.toneWarnings(
                new ImageTone(ImageTone.DARK_BELOW - 1, ImageTone.FLAT_BELOW)).size());
        assertEquals(1, ImageDimensionValidator.toneWarnings(
                new ImageTone(ImageTone.BRIGHT_ABOVE + 1, ImageTone.FLAT_BELOW)).size());
        assertEquals(1, ImageDimensionValidator.toneWarnings(
                new ImageTone(128, ImageTone.FLAT_BELOW - 1)).size());
    }

    @Test
    void unreadableBytesRejected() {
        assertThrows(IllegalArgumentException.class, () -> validator.inspect(new byte[]{1, 2, 3}));
    }

    private static byte[] noisePng(int width, int height) throws IOException {
        Random random = new Random(7);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, random.nextInt(0x1000000));
            }
        }
        return write(image);
    }

    /** A left-to-right black-to-white ramp: mid brightness and plenty of contrast, so no tone warning. */
    private static byte[] png(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < width; x++) {
            int v = x * 255 / (width - 1);
            int rgb = v << 16 | v << 8 | v;
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, rgb);
            }
        }
        return write(image);
    }

    private static byte[] solidPng(int width, int height, Color color) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return write(image);
    }

    private static byte[] write(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
