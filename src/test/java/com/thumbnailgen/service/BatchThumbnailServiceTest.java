package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BatchThumbnailServiceTest {

    /** Records each call instead of drawing, so the options for every row can be checked. */
    private static final class RecordingImageService extends ImageService {
        private final List<String> titles = new ArrayList<>();
        private final List<ThumbnailOptions> options = new ArrayList<>();

        RecordingImageService() {
            super(new ImageEnhancer(), new ThumbnailTextRenderer());
        }

        @Override
        public byte[] generateThumbnail(byte[] imageBytes, String title, ThumbnailOptions opts) {
            titles.add(title);
            options.add(opts);
            return title.getBytes(StandardCharsets.UTF_8);
        }
    }

    private final RecordingImageService recorder = new RecordingImageService();
    private final BatchThumbnailService service = new BatchThumbnailService(recorder);

    @Test
    void generateZip_makesOneNumberedFilePerRowPlusManifest() throws IOException {
        Map<String, byte[]> zip = unzip(service.generateZip(new byte[]{1},
                request("Day 1 in Tokyo\n\"Day 2: \"\"Kyoto, at last\"\"\"\n", null, null), ThumbnailOptions.defaults()));

        assertEquals(List.of("01-day-1-in-tokyo.png", "02-day-2-kyoto-at-last.png", "thumbnails.csv"),
                new ArrayList<>(zip.keySet()));
        assertEquals("Day 1 in Tokyo", new String(zip.get("01-day-1-in-tokyo.png"), StandardCharsets.UTF_8));
        assertEquals("file,title\n01-day-1-in-tokyo.png,Day 1 in Tokyo\n"
                        + "02-day-2-kyoto-at-last.png,\"Day 2: \"\"Kyoto, at last\"\"\"\n",
                new String(zip.get("thumbnails.csv"), StandardCharsets.UTF_8));
    }

    @Test
    void generateZip_usesJpegNamesForJpeg() throws IOException {
        Map<String, byte[]> zip = unzip(service.generateZip(new byte[]{1}, request("One\nTwo", null, null),
                ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG)));

        assertTrue(zip.containsKey("01-one.jpg"));
        assertTrue(zip.containsKey("02-two.jpg"));
    }

    @Test
    void generateZip_rowCtaWinsOverTheRequestOne() throws IOException {
        service.generateZip(new byte[]{1}, request("title,cta\nA,PART 1\nB,", null, null),
                ThumbnailOptions.defaults().withCta(null));

        assertEquals("PART 1", recorder.options.get(0).cta());
        assertNull(recorder.options.get(1).cta());
    }

    @Test
    void generateZip_rowStyleWinsAndBringsItsPlacement() throws IOException {
        service.generateZip(new byte[]{1}, request("A,,cinematic-red\nB", "fun-cyan", null),
                ThumbnailOptions.defaults());

        assertEquals("cinematic-red", recorder.options.get(0).style().presetId());
        assertEquals("bottom", recorder.options.get(0).placement());
        assertEquals("fun-cyan", recorder.options.get(1).style().presetId());
        assertEquals("top", recorder.options.get(1).placement());
    }

    @Test
    void generateZip_requestPlacementAndColourApplyToEveryRow() throws IOException {
        service.generateZip(new byte[]{1},
                new BatchThumbnailService.BatchRequest("A,,cinematic-red\nB", null, "#FFD700", null, "left"),
                ThumbnailOptions.defaults());

        for (ThumbnailOptions opts : recorder.options) {
            assertEquals("left", opts.placement());
            assertEquals(new Color(255, 215, 0), opts.style().fill());
        }
        assertEquals("cinematic-red", recorder.options.get(0).style().presetId());
        assertEquals(TitleStyle.CUSTOM_ID, recorder.options.get(1).style().presetId());
    }

    @Test
    void generateZip_noStyleMeansAutomaticPlacement() throws IOException {
        service.generateZip(new byte[]{1}, request("A", null, null), ThumbnailOptions.defaults());

        assertNull(recorder.options.get(0).style());
        assertNull(recorder.options.get(0).placement());
    }

    @Test
    void generateZip_badRowFailsBeforeAnyImageIsMade() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.generateZip(
                new byte[]{1}, request("A\nB,,no-such-style", null, null), ThumbnailOptions.defaults()));

        assertTrue(ex.getMessage().startsWith("line 2: "), ex.getMessage());
        assertTrue(recorder.titles.isEmpty());
    }

    @Test
    void generateZip_rowCtaTooLongNamesTheLine() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.generateZip(
                new byte[]{1}, request("A," + "x".repeat(21), null, null), ThumbnailOptions.defaults()));

        assertEquals("line 1: cta must be at most 20 characters", ex.getMessage());
    }

    @Test
    void generateZip_withRealRenderingGivesYoutubeSizedImages() throws IOException {
        BatchThumbnailService real = new BatchThumbnailService(
                new ImageService(new ImageEnhancer(), new ThumbnailTextRenderer()));

        Map<String, byte[]> zip = unzip(real.generateZip(photo(), request("EP 1\nEP 2", null, null),
                ThumbnailOptions.defaults()));

        for (String name : List.of("01-ep-1.png", "02-ep-2.png")) {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(zip.get(name)));
            assertNotNull(image, name);
            assertEquals(1280, image.getWidth());
            assertEquals(720, image.getHeight());
        }
    }

    @Test
    void slug_keepsLettersAndDigitsOnly() {
        assertEquals("i-quit-my-job", BatchThumbnailService.slug("I *QUIT* my job!!"));
        assertEquals("thumbnail", BatchThumbnailService.slug("!!! ???"));
        assertEquals(40, BatchThumbnailService.slug("word ".repeat(20)).length() + 1);
        assertEquals("03-hi.png", BatchThumbnailService.fileName(3, "Hi", "png"));
    }

    private static BatchThumbnailService.BatchRequest request(String csv, String style, String placement) {
        return new BatchThumbnailService.BatchRequest(csv, style, null, null, placement);
    }

    private static Map<String, byte[]> unzip(byte[] zip) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                entries.put(entry.getName(), in.readAllBytes());
            }
        }
        return entries;
    }

    private static byte[] photo() throws IOException {
        BufferedImage img = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(30, 60, 110));
        g.fillRect(0, 0, 640, 360);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
