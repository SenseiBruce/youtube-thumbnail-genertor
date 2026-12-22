package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlurRegionServiceTest {

    private final BlurRegionService service = new BlurRegionService();

    private static byte[] png(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void hide_keepsTheImageSize() throws IOException {
        byte[] bytes = service.hide(png(320, 180), List.of(new Rectangle(10, 10, 50, 50)),
                RegionBlur.Mode.BLUR, ThumbnailFormat.PNG);
        BufferedImage out = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(320, out.getWidth());
        assertEquals(180, out.getHeight());
    }

    @Test
    void hide_canReturnJpeg() throws IOException {
        byte[] bytes = service.hide(png(320, 180), List.of(new Rectangle(10, 10, 50, 50)),
                RegionBlur.Mode.PIXELATE, ThumbnailFormat.JPEG);
        assertEquals((byte) 0xFF, bytes[0]);
        assertEquals((byte) 0xD8, bytes[1]);
    }

    @Test
    void hide_refusesEmptyUnreadableOrOutsideAreas() throws IOException {
        List<Rectangle> one = List.of(new Rectangle(0, 0, 10, 10));
        assertThrows(IllegalArgumentException.class,
                () -> service.hide(new byte[0], one, RegionBlur.Mode.BLUR, ThumbnailFormat.PNG));
        assertThrows(IllegalArgumentException.class,
                () -> service.hide(new byte[]{1, 2}, one, RegionBlur.Mode.BLUR, ThumbnailFormat.PNG));
        assertThrows(IllegalArgumentException.class, () -> service.hide(png(50, 50),
                List.of(new Rectangle(60, 60, 10, 10)), RegionBlur.Mode.BLUR, ThumbnailFormat.PNG));
    }
}
