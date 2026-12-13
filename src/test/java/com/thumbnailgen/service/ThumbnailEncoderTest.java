package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailEncoderTest {

    @Test
    void png_isDecodableAtFullSize() throws IOException {
        BufferedImage decoded = decode(ThumbnailEncoder.encode(noise(1280, 720), ThumbnailFormat.PNG));

        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void jpeg_startsWithJpegMarkerAndDecodes() throws IOException {
        byte[] jpeg = ThumbnailEncoder.encode(noise(1280, 720), ThumbnailFormat.JPEG);

        assertEquals((byte) 0xFF, jpeg[0]);
        assertEquals((byte) 0xD8, jpeg[1]);
        BufferedImage decoded = decode(jpeg);
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void jpeg_fitsYouTubeLimitWhereNoisyPngDoesNot() throws IOException {
        BufferedImage busy = noise(1280, 720);

        byte[] png = ThumbnailEncoder.encode(busy, ThumbnailFormat.PNG);
        byte[] jpeg = ThumbnailEncoder.encode(busy, ThumbnailFormat.JPEG);

        assertTrue(png.length > ThumbnailEncoder.YOUTUBE_MAX_BYTES, "noise PNG should exceed 2 MB");
        assertTrue(jpeg.length <= ThumbnailEncoder.YOUTUBE_MAX_BYTES, "JPEG should fit 2 MB");
    }

    @Test
    void jpeg_lowersQualityUntilItFitsOrHitsFloor() throws IOException {
        BufferedImage busy = ThumbnailEncoder.toOpaqueRgb(noise(400, 300));
        byte[] firstTry = ThumbnailEncoder.writeJpeg(busy, ThumbnailEncoder.START_JPEG_QUALITY / 100f);
        byte[] floor = ThumbnailEncoder.writeJpeg(busy, ThumbnailEncoder.MIN_JPEG_QUALITY / 100f);

        byte[] squeezed = ThumbnailEncoder.encodeJpegWithinLimit(busy, 1);

        assertTrue(squeezed.length < firstTry.length, "quality should drop when over the limit");
        assertEquals(floor.length, squeezed.length, "impossible limit should stop at the quality floor");
    }

    @Test
    void jpeg_keepsStartQualityWhenAlreadySmallEnough() throws IOException {
        BufferedImage rgb = ThumbnailEncoder.toOpaqueRgb(noise(200, 100));
        byte[] firstTry = ThumbnailEncoder.writeJpeg(rgb, ThumbnailEncoder.START_JPEG_QUALITY / 100f);

        byte[] result = ThumbnailEncoder.encodeJpegWithinLimit(rgb, ThumbnailEncoder.YOUTUBE_MAX_BYTES);

        assertEquals(firstTry.length, result.length);
    }

    @Test
    void toOpaqueRgb_convertsArgbAndKeepsRgb() {
        BufferedImage argb = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        BufferedImage rgb = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);

        assertEquals(BufferedImage.TYPE_INT_RGB, ThumbnailEncoder.toOpaqueRgb(argb).getType());
        assertSame(rgb, ThumbnailEncoder.toOpaqueRgb(rgb));
    }

    private static BufferedImage noise(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(42);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                img.setRGB(x, y, 0xFF000000 | random.nextInt(0x1000000));
            }
        }
        return img;
    }

    private static BufferedImage decode(byte[] bytes) throws IOException {
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(decoded);
        return decoded;
    }
}
