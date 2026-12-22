package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SocialPackServiceTest {

    private final SocialPackService service = new SocialPackService();

    @Test
    void pack_holdsEverySizeAsJpegUnderTwoMegabytes() throws IOException {
        byte[] zip = service.pack(png(twoTone(1280, 720)));

        List<String> names = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                byte[] bytes = in.readAllBytes();
                assertTrue(bytes.length <= ThumbnailEncoder.YOUTUBE_MAX_BYTES, entry.getName() + " too big");
                assertEquals((byte) 0xFF, bytes[0], entry.getName() + " is not a JPEG");
                assertEquals((byte) 0xD8, bytes[1], entry.getName() + " is not a JPEG");
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
                SocialPackService.PackSize size = sizeNamed(entry.getName());
                assertEquals(size.width(), image.getWidth(), entry.getName());
                assertEquals(size.height(), image.getHeight(), entry.getName());
                names.add(entry.getName());
            }
        }
        assertEquals(List.of("youtube-1280x720.jpg", "square-1080x1080.jpg", "portrait-1080x1350.jpg",
                "vertical-1080x1920.jpg"), names);
    }

    @Test
    void render_youtubeSizeKeepsA1280x720ThumbnailAsIs() {
        BufferedImage src = twoTone(1280, 720);

        BufferedImage out = SocialPackService.render(src, SocialPackService.SIZES.get(0));

        assertEquals(src.getRGB(10, 10), out.getRGB(10, 10));
        assertEquals(src.getRGB(1270, 710), out.getRGB(1270, 710));
    }

    @Test
    void padTo_showsTheWholeThumbnailCentredOnTheTallerShape() {
        BufferedImage src = twoTone(1280, 720);

        BufferedImage out = SocialPackService.padTo(src, 1080, 1920);

        assertEquals(1080, out.getWidth());
        assertEquals(1920, out.getHeight());
        // the thumbnail is scaled to the full 1080 width, 1080x608, centred vertically
        int top = (1920 - 608) / 2;
        assertClose(Color.RED, new Color(out.getRGB(20, top + 300)));
        assertClose(Color.BLUE, new Color(out.getRGB(1060, top + 300)));
        // above and below it is the darkened blurred copy, darker than the thumbnail itself
        Color above = new Color(out.getRGB(540, 100));
        assertTrue(brightness(above) < brightness(new Color(out.getRGB(20, top + 300))), "above " + above);
    }

    @Test
    void padTo_squareKeepsBothEdgesOfAWideThumbnail() {
        BufferedImage out = SocialPackService.padTo(twoTone(1280, 720), 1080, 1080);

        assertClose(Color.RED, new Color(out.getRGB(5, 540)));
        assertClose(Color.BLUE, new Color(out.getRGB(1074, 540)));
    }

    @Test
    void cropToAspect_trimsTheLongerSideEvenly() {
        BufferedImage wide = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);

        BufferedImage square = SocialPackService.cropToAspect(wide, 1080, 1080);
        BufferedImage tall = SocialPackService.cropToAspect(new BufferedImage(400, 1000, BufferedImage.TYPE_INT_RGB),
                1080, 1080);

        assertEquals(720, square.getWidth());
        assertEquals(720, square.getHeight());
        assertEquals(400, tall.getWidth());
        assertEquals(400, tall.getHeight());
    }

    @Test
    void pack_rejectsEmptyAndUnreadableUploads() {
        assertThrows(IllegalArgumentException.class, () -> service.pack(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> service.pack(new byte[]{1, 2, 3}));
    }

    private static SocialPackService.PackSize sizeNamed(String name) {
        return SocialPackService.SIZES.stream().filter(s -> s.fileName().equals(name)).findFirst().orElseThrow();
    }

    /** Left half red, right half blue, so both edges of the thumbnail can be found in the output. */
    private static BufferedImage twoTone(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, width / 2, height);
        g.setColor(Color.BLUE);
        g.fillRect(width / 2, 0, width - width / 2, height);
        g.dispose();
        return image;
    }

    private static void assertClose(Color expected, Color actual) {
        int diff = Math.abs(expected.getRed() - actual.getRed()) + Math.abs(expected.getGreen() - actual.getGreen())
                + Math.abs(expected.getBlue() - actual.getBlue());
        assertTrue(diff < 40, "expected " + expected + " got " + actual);
    }

    private static int brightness(Color c) {
        return c.getRed() + c.getGreen() + c.getBlue();
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
