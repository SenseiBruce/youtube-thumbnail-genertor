package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChannelLogoTest {

    @Test
    void drawnSize_scalesDownToFitButNeverUp() {
        assertEquals(new Dimension(100, 100), logo(400, 400).drawnSize());
        assertEquals(new Dimension(200, 20), logo(1000, 100).drawnSize());
        assertEquals(new Dimension(50, 50), logo(50, 50).drawnSize());
    }

    @Test
    void candidateCorners_leaveOutBottomRight() {
        List<Rectangle> corners = logo(100, 50).candidateCorners(1280, 720);
        int m = ChannelLogo.MARGIN;
        assertEquals(List.of(
                new Rectangle(m, m, 100, 50),
                new Rectangle(1280 - m - 100, m, 100, 50),
                new Rectangle(m, 720 - m - 50, 100, 50)), corners);
    }

    @Test
    void clearestCorner_avoidsTheCornerWhereTextWasDrawn() {
        BufferedImage before = solid(1280, 720, Color.GRAY);
        BufferedImage withText = copyOf(before);
        Graphics2D g = withText.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 640, 200);
        g.dispose();

        Rectangle corner = logo(100, 50).clearestCorner(before, withText);

        assertEquals(new Rectangle(1280 - ChannelLogo.MARGIN - 100, ChannelLogo.MARGIN, 100, 50), corner);
    }

    @Test
    void clearestCorner_prefersTopLeftWhenAllAreClear() {
        BufferedImage before = solid(1280, 720, Color.GRAY);
        Rectangle corner = logo(100, 50).clearestCorner(before, copyOf(before));
        assertEquals(new Rectangle(ChannelLogo.MARGIN, ChannelLogo.MARGIN, 100, 50), corner);
    }

    @Test
    void stampOnto_drawsTheLogoAndLeavesTheInputAlone() {
        BufferedImage before = solid(1280, 720, Color.GRAY);
        BufferedImage withText = copyOf(before);
        ChannelLogo logo = ChannelLogo.of(solid(100, 50, Color.RED));

        BufferedImage out = logo.stampOnto(before, withText);

        assertNotSame(withText, out);
        Color stamped = new Color(out.getRGB(ChannelLogo.MARGIN + 50, ChannelLogo.MARGIN + 25));
        assertTrue(stamped.getRed() > 200 && stamped.getGreen() < 60, "logo pixel " + stamped);
        assertEquals(Color.GRAY.getRGB(), withText.getRGB(ChannelLogo.MARGIN + 50, ChannelLogo.MARGIN + 25));
        assertEquals(Color.GRAY.getRGB(), out.getRGB(1280 - ChannelLogo.MARGIN - 50, 720 - ChannelLogo.MARGIN - 25));
    }

    @Test
    void read_acceptsPngBytes() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(solid(30, 20, Color.BLUE), "png", bytes);
        ChannelLogo logo = ChannelLogo.read(bytes.toByteArray());
        assertEquals(30, logo.image().getWidth());
        assertEquals(20, logo.image().getHeight());
    }

    @Test
    void read_rejectsEmptyAndUnreadableBytes() {
        assertThrows(IllegalArgumentException.class, () -> ChannelLogo.read(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> ChannelLogo.read(null));
        assertThrows(IllegalArgumentException.class, () -> ChannelLogo.read(new byte[]{1, 2, 3}));
    }

    private static ChannelLogo logo(int width, int height) {
        return ChannelLogo.of(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
    }

    private static BufferedImage solid(int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    private static BufferedImage copyOf(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return copy;
    }
}
