package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SplitThumbnailServiceTest {

    private final SplitThumbnailService service = new SplitThumbnailService();

    private static byte[] png(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void split_returnsA1280x720Png() throws IOException {
        byte[] bytes = service.split(png(800, 600), png(400, 400), SplitLayout.Divider.DIAGONAL,
                "before", "after", true, ThumbnailFormat.PNG);
        BufferedImage out = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    @Test
    void split_canReturnAJpegUnderTwoMegabytes() throws IOException {
        byte[] bytes = service.split(png(800, 600), png(400, 400), SplitLayout.Divider.STRAIGHT,
                null, null, false, ThumbnailFormat.JPEG);
        assertEquals((byte) 0xFF, bytes[0]);
        assertEquals((byte) 0xD8, bytes[1]);
        assertTrue(bytes.length <= ThumbnailEncoder.YOUTUBE_MAX_BYTES);
    }

    @Test
    void split_namesTheSideThatIsEmptyOrUnreadable() throws IOException {
        IllegalArgumentException empty = assertThrows(IllegalArgumentException.class,
                () -> service.split(new byte[0], png(10, 10), null, null, null, false, ThumbnailFormat.PNG));
        assertEquals("left photo must not be empty", empty.getMessage());
        IllegalArgumentException junk = assertThrows(IllegalArgumentException.class,
                () -> service.split(png(10, 10), new byte[]{1, 2, 3}, null, null, null, false, ThumbnailFormat.PNG));
        assertEquals("right photo must be a readable image", junk.getMessage());
    }
}
