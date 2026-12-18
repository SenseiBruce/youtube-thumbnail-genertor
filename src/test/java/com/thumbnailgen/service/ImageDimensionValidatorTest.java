package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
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
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static byte[] png(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
