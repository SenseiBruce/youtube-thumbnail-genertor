package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BorderServiceTest {

    private final BorderService service = new BorderService();

    private static byte[] png(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void frame_keepsTheSizeAndDrawsTheFrame() throws IOException {
        byte[] bytes = service.frame(png(1280, 720), Color.YELLOW, null, 16, ThumbnailFormat.PNG);
        BufferedImage out = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
        assertEquals(Color.YELLOW.getRGB(), out.getRGB(3, 3));
    }

    @Test
    void frame_canReturnJpeg() throws IOException {
        byte[] bytes = service.frame(png(1280, 720), Color.RED, Color.BLUE, 30, ThumbnailFormat.JPEG);
        assertEquals((byte) 0xFF, bytes[0]);
        assertEquals((byte) 0xD8, bytes[1]);
    }

    @Test
    void frame_refusesEmptyOrUnreadableFiles() {
        assertThrows(IllegalArgumentException.class,
                () -> service.frame(new byte[0], Color.RED, null, 16, ThumbnailFormat.PNG));
        assertThrows(IllegalArgumentException.class,
                () -> service.frame(new byte[]{1, 2}, Color.RED, null, 16, ThumbnailFormat.PNG));
    }
}
