package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YouTubeReadyServiceTest {

    private final YouTubeReadyService service = new YouTubeReadyService();

    @Test
    void prepare_turnsBusyPngOverLimitIntoJpegUnderLimit() throws IOException {
        byte[] png = encode(noise(1280, 720), "png");
        assertTrue(png.length > ThumbnailEncoder.YOUTUBE_MAX_BYTES, "noise PNG should start over 2 MB");

        byte[] jpeg = service.prepare(png, FitMode.CROP);

        assertEquals((byte) 0xFF, jpeg[0]);
        assertEquals((byte) 0xD8, jpeg[1]);
        assertTrue(jpeg.length <= ThumbnailEncoder.YOUTUBE_MAX_BYTES, "got " + jpeg.length + " bytes");
        BufferedImage decoded = decode(jpeg);
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void prepare_resizesOtherSizesTo1280x720() throws IOException {
        BufferedImage decoded = decode(service.prepare(encode(solid(1920, 1080, Color.BLUE), "png"), FitMode.CROP));

        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
        Color centre = new Color(decoded.getRGB(640, 360));
        assertTrue(centre.getBlue() > 200 && centre.getRed() < 40, "got " + centre);
    }

    @Test
    void prepare_padKeepsWholePortraitImage() throws IOException {
        BufferedImage decoded = decode(service.prepare(encode(solid(720, 1280, Color.WHITE), "png"), FitMode.PAD));

        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
        Color centre = new Color(decoded.getRGB(640, 360));
        assertTrue(centre.getRed() > 230, "portrait image should sit in the middle, got " + centre);
        Color side = new Color(decoded.getRGB(20, 360));
        assertTrue(side.getRed() < 230, "sides should be the darkened blur, got " + side);
    }

    @Test
    void prepare_flattensTransparencyOntoWhite() throws IOException {
        BufferedImage clear = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);

        BufferedImage decoded = decode(service.prepare(encode(clear, "png"), FitMode.CROP));

        Color c = new Color(decoded.getRGB(640, 360));
        assertTrue(c.getRed() > 240 && c.getGreen() > 240 && c.getBlue() > 240, "got " + c);
    }

    @Test
    void toCanvas_leavesExactSizeImageUntouched() {
        BufferedImage exact = solid(1280, 720, Color.RED);

        assertSame(exact, YouTubeReadyService.toCanvas(exact, FitMode.STRETCH));
    }

    @Test
    void prepare_rejectsEmptyUpload() {
        assertThrows(IllegalArgumentException.class, () -> service.prepare(new byte[0], FitMode.CROP));
    }

    @Test
    void prepare_rejectsUnreadableImage() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.prepare(new byte[]{1, 2, 3}, FitMode.CROP));
        assertEquals("Uploaded file must be a readable image", ex.getMessage());
    }

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    private static BufferedImage noise(int w, int h) {
        Random random = new Random(42);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, random.nextInt(0x1000000));
            }
        }
        return img;
    }

    private static byte[] encode(BufferedImage image, String format) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    private static BufferedImage decode(byte[] bytes) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image);
        return image;
    }
}
