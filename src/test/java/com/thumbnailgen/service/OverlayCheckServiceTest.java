package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayCheckServiceTest {

    private static final Rectangle CANVAS = new Rectangle(0, 0, 1280, 720);

    private final OverlayCheckService service = new OverlayCheckService();

    @Test
    void zones_coverBadgeHoverButtonsAndProgressBarInsideTheCanvas() {
        List<OverlayCheckService.Zone> zones = OverlayCheckService.zones("12:34");

        assertEquals(List.of(OverlayCheckService.BADGE_LABEL, OverlayCheckService.WATCH_LATER_LABEL,
                        OverlayCheckService.ADD_TO_QUEUE_LABEL, OverlayCheckService.PROGRESS_LABEL),
                zones.stream().map(OverlayCheckService.Zone::label).toList());
        for (OverlayCheckService.Zone zone : zones) {
            assertTrue(CANVAS.contains(zone.area()), zone.label() + " " + zone.area());
        }
    }

    @Test
    void zones_badgeSitsInBottomRightCorner() {
        Rectangle badge = OverlayCheckService.zones("12:34").get(0).area();

        assertEquals(1280 - OverlayCheckService.MARGIN, badge.x + badge.width);
        assertEquals(720 - OverlayCheckService.MARGIN, badge.y + badge.height);
        assertTrue(badge.x > 1280 / 2 && badge.y > 720 / 2, "badge " + badge);
    }

    @Test
    void zones_longerVideoGetsWiderBadge() {
        int shortBadge = OverlayCheckService.zones("9:59").get(0).area().width;
        int hourBadge = OverlayCheckService.zones("1:02:03").get(0).area().width;

        assertTrue(hourBadge > shortBadge, shortBadge + " vs " + hourBadge);
    }

    @Test
    void zones_hoverButtonsStackInTopRightCorner() {
        List<OverlayCheckService.Zone> zones = OverlayCheckService.zones("12:34");
        Rectangle watchLater = zones.get(1).area();
        Rectangle queue = zones.get(2).area();

        assertEquals(1280 - OverlayCheckService.MARGIN, watchLater.x + watchLater.width);
        assertEquals(OverlayCheckService.MARGIN, watchLater.y);
        assertEquals(watchLater.x, queue.x);
        assertTrue(queue.y >= watchLater.y + watchLater.height, "buttons overlap");
        assertEquals(watchLater.width, watchLater.height);
    }

    @Test
    void zones_progressBarSpansTheBottomEdge() {
        Rectangle bar = OverlayCheckService.zones("12:34").get(3).area();

        assertEquals(new Rectangle(0, 720 - OverlayCheckService.PROGRESS_BAR_HEIGHT, 1280,
                OverlayCheckService.PROGRESS_BAR_HEIGHT), bar);
    }

    @Test
    void renderOverlay_marksZonesAndLeavesTheMiddleAlone() {
        BufferedImage canvas = solid(1280, 720, new Color(30, 140, 60));

        BufferedImage out = OverlayCheckService.renderOverlay(canvas, "12:34");

        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
        assertEquals(canvas.getRGB(640, 360), out.getRGB(640, 360));
        Rectangle watchLater = OverlayCheckService.zones("12:34").get(1).area();
        assertNotEquals(canvas.getRGB(watchLater.x + 3, watchLater.y + 3),
                out.getRGB(watchLater.x + 3, watchLater.y + 3));
        Color barPixel = new Color(out.getRGB(20, 718));
        assertTrue(barPixel.getRed() > 200 && barPixel.getGreen() < 80, "bar " + barPixel);
    }

    @Test
    void render_fitsOtherSizesTo1280x720() throws IOException {
        byte[] result = service.render(png(solid(800, 800, Color.BLUE)), "12:34", FitMode.CROP);

        BufferedImage out = ImageIO.read(new ByteArrayInputStream(result));
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    @Test
    void render_rejectsEmptyAndUnreadableUploads() {
        assertThrows(IllegalArgumentException.class, () -> service.render(new byte[0], "12:34", FitMode.CROP));
        assertThrows(IllegalArgumentException.class,
                () -> service.render(new byte[]{1, 2, 3}, "12:34", FitMode.CROP));
    }

    private static BufferedImage solid(int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
