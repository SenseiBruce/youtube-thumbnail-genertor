package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StickerServiceTest {

    private final StickerService service = new StickerService();
    private final StickerRequest badge = new StickerRequest("NEW", null, null, null, null, null);

    @Test
    void apply_keepsTheImageSizeAsPng() throws IOException {
        byte[] out = service.apply(png(640, 360), badge, ThumbnailFormat.PNG);

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(out));
        assertEquals(640, decoded.getWidth());
        assertEquals(360, decoded.getHeight());
    }

    @Test
    void apply_canReturnJpeg() throws IOException {
        byte[] out = service.apply(png(1280, 720), badge, ThumbnailFormat.JPEG);

        assertEquals((byte) 0xFF, out[0]);
        assertEquals((byte) 0xD8, out[1]);
    }

    @Test
    void apply_needsAtLeastOneSticker() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.apply(
                png(100, 100), new StickerRequest(" ", "top-right", "#FFF", null, "", "#000"), ThumbnailFormat.PNG));
        assertEquals("send badge, arrow or circle", ex.getMessage());
    }

    @Test
    void apply_rejectsUnreadableImage() {
        assertThrows(IllegalArgumentException.class,
                () -> service.apply(new byte[]{1, 2, 3}, badge, ThumbnailFormat.PNG));
        assertThrows(IllegalArgumentException.class,
                () -> service.apply(new byte[0], badge, ThumbnailFormat.PNG));
    }

    private static byte[] png(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }
}
