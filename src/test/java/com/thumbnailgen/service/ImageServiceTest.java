package com.thumbnailgen.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageServiceTest {

    private ImageService imageService;

    @BeforeEach
    void setUp() {
        imageService = new ImageService(new ImageEnhancer(), new ThumbnailTextRenderer());
    }

    @Test
    void generateThumbnail_withPadFit_returnsYoutubeSizedImageFromPortraitUpload() throws IOException {
        byte[] portrait = solidColorPng(360, 640, Color.ORANGE);

        byte[] output = imageService.generateThumbnail(
                portrait, "TEST TITLE", ThumbnailOptions.defaults().withFit(FitMode.PAD));

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        assertNotNull(decoded);
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void generateAIThumbnail_withJpegOptions_returnsJpeg() throws IOException {
        byte[] inputPng = solidColorPng(320, 180, Color.BLUE);
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "EPIC CLIP", "#FFFFFF", "#FFFF00", "Impact", "bottom");

        byte[] output = imageService.generateAIThumbnail(
                inputPng, style, ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG).withFit(FitMode.STRETCH));

        assertEquals((byte) 0xFF, output[0]);
        assertEquals((byte) 0xD8, output[1]);
    }

    @Test
    void generateThumbnail_withPop_makesTheBackgroundBolder() throws IOException {
        byte[] photo = solidColorPng(640, 360, new Color(150, 110, 90));

        BufferedImage plain = ImageIO.read(new ByteArrayInputStream(imageService.generateThumbnail(
                photo, "HI", ThumbnailOptions.defaults().withCta(null).withPlacement("top"))));
        BufferedImage popped = ImageIO.read(new ByteArrayInputStream(imageService.generateThumbnail(
                photo, "HI", ThumbnailOptions.defaults().withCta(null).withPlacement("top").withPop(true))));

        Color plainCorner = new Color(plain.getRGB(20, 700));
        Color poppedCorner = new Color(popped.getRGB(20, 700));
        assertTrue(poppedCorner.getRed() - poppedCorner.getBlue() > plainCorner.getRed() - plainCorner.getBlue(),
                "expected a bolder colour with pop: " + plainCorner + " vs " + poppedCorner);
    }

    @Test
    void generateThumbnail_withVignette_darkensTheCornersOnly() throws IOException {
        byte[] photo = solidColorPng(640, 360, new Color(150, 110, 90));
        ThumbnailOptions base = ThumbnailOptions.defaults().withCta(null).withPlacement("top");

        BufferedImage plain = ImageIO.read(new ByteArrayInputStream(imageService.generateThumbnail(
                photo, "HI", base)));
        BufferedImage vignetted = ImageIO.read(new ByteArrayInputStream(imageService.generateThumbnail(
                photo, "HI", base.withVignette(true))));

        Color plainCorner = new Color(plain.getRGB(5, 715));
        Color vignettedCorner = new Color(vignetted.getRGB(5, 715));
        assertTrue(vignettedCorner.getRed() < plainCorner.getRed() - 40,
                "expected a darker corner with vignette: " + plainCorner + " vs " + vignettedCorner);
        Color plainMiddle = new Color(plain.getRGB(640, 450));
        Color vignettedMiddle = new Color(vignetted.getRGB(640, 450));
        assertTrue(Math.abs(plainMiddle.getRed() - vignettedMiddle.getRed()) <= 3,
                "middle should stay as it was: " + plainMiddle + " vs " + vignettedMiddle);
    }

    @Test
    void generateAIThumbnail_withPop_returnsYoutubeSizedPng() throws IOException {
        byte[] photo = solidColorPng(320, 180, Color.BLUE);
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "EPIC CLIP", "#FFFFFF", "#FFFF00", "Impact", "bottom");

        BufferedImage out = ImageIO.read(new ByteArrayInputStream(
                imageService.generateAIThumbnail(photo, style, ThumbnailOptions.defaults().withPop(true))));

        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    @Test
    void generateThumbnail_fromInMemoryImage_returnsDecodablePng() throws IOException {
        byte[] inputPng = solidColorPng(640, 360, Color.DARK_GRAY);

        byte[] output = imageService.generateThumbnail(inputPng, "TEST TITLE");

        assertNotNull(output);
        assertTrue(output.length > 0, "thumbnail bytes should be non-empty");

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        assertNotNull(decoded, "output should be a decodable PNG");
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void generateAIThumbnail_appliesStyleAndReturnsYoutubeSizedPng() throws IOException {
        byte[] inputPng = solidColorPng(320, 180, Color.BLUE);
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "EPIC CLIP", "#FFFFFF", "#FFFF00", "Impact", "bottom");

        byte[] output = imageService.generateAIThumbnail(inputPng, style);

        assertNotNull(output);
        assertTrue(output.length > 0);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        assertNotNull(decoded);
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void generateThumbnail_asJpeg_returnsYoutubeSizedJpeg() throws IOException {
        byte[] inputPng = solidColorPng(640, 360, Color.DARK_GRAY);

        byte[] output = imageService.generateThumbnail(inputPng, "TEST TITLE", ThumbnailFormat.JPEG);

        assertEquals((byte) 0xFF, output[0]);
        assertEquals((byte) 0xD8, output[1]);
        assertTrue(output.length <= ThumbnailEncoder.YOUTUBE_MAX_BYTES);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        assertNotNull(decoded);
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void generateAIThumbnail_asJpeg_returnsJpeg() throws IOException {
        byte[] inputPng = solidColorPng(320, 180, Color.BLUE);
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "EPIC CLIP", "#FFFFFF", "#FFFF00", "Impact", "bottom");

        byte[] output = imageService.generateAIThumbnail(inputPng, style, ThumbnailFormat.JPEG);

        assertEquals((byte) 0xFF, output[0]);
        assertEquals((byte) 0xD8, output[1]);
    }

    @Test
    void generateThumbnail_withoutCta_returnsYoutubeSizedPng() throws IOException {
        byte[] inputPng = solidColorPng(640, 360, Color.DARK_GRAY);

        byte[] output = imageService.generateThumbnail(inputPng, "TEST TITLE", ThumbnailFormat.PNG, null);

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        assertNotNull(decoded);
        assertEquals(1280, decoded.getWidth());
        assertEquals(720, decoded.getHeight());
    }

    @Test
    void generateThumbnail_rejectsInvalidBytes() {
        assertThrows(IOException.class, () -> imageService.generateThumbnail(new byte[]{1, 2, 3}, "x"));
    }

    @Test
    void generateAIThumbnail_supportsEachPlacement() throws IOException {
        byte[] inputPng = solidColorPng(400, 300, Color.GRAY);
        for (String placement : new String[]{"top", "bottom", "left", "right", "center"}) {
            AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                    "TITLE", "#FFFFFF", "#00FF00", "Impact", placement);
            byte[] output = imageService.generateAIThumbnail(inputPng, style);
            BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
            assertEquals(1280, decoded.getWidth(), "placement=" + placement);
            assertEquals(720, decoded.getHeight(), "placement=" + placement);
        }
    }

    @Test
    void generateThumbnail_withLogo_stampsItInACornerButNotBottomRight() throws IOException {
        byte[] inputPng = solidColorPng(1280, 720, Color.GRAY);
        BufferedImage logoImage = new BufferedImage(100, 50, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = logoImage.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 100, 50);
        g.dispose();

        byte[] output = imageService.generateThumbnail(inputPng, "TEST TITLE",
                ThumbnailOptions.defaults().withLogo(ChannelLogo.of(logoImage)));

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        int m = ChannelLogo.MARGIN;
        int stamped = 0;
        for (int[] corner : new int[][]{{m, m}, {1280 - m - 100, m}, {m, 720 - m - 50}}) {
            if (isReddish(decoded.getRGB(corner[0] + 50, corner[1] + 25))) {
                stamped++;
            }
        }
        assertEquals(1, stamped, "the logo should be in exactly one allowed corner");
        assertTrue(!isReddish(decoded.getRGB(1280 - m - 50, 720 - m - 25)), "bottom-right stays clear");
    }

    @Test
    void generateAIThumbnail_withLogoAsJpeg_returnsJpeg() throws IOException {
        byte[] inputPng = solidColorPng(320, 180, Color.BLUE);
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "EPIC CLIP", "#FFFFFF", "#FFFF00", "Impact", "bottom");

        byte[] output = imageService.generateAIThumbnail(inputPng, style, ThumbnailOptions.defaults()
                .withFormat(ThumbnailFormat.JPEG)
                .withLogo(ChannelLogo.of(new BufferedImage(40, 40, BufferedImage.TYPE_INT_ARGB))));

        assertEquals((byte) 0xFF, output[0]);
        assertEquals((byte) 0xD8, output[1]);
    }

    private static boolean isReddish(int rgb) {
        Color c = new Color(rgb);
        return c.getRed() > 180 && c.getGreen() < 80 && c.getBlue() < 80;
    }

    private static byte[] solidColorPng(int width, int height, Color color) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }
}
