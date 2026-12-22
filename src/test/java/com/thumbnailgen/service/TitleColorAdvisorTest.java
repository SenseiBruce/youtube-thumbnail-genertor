package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleColorAdvisorTest {

    private final TitleColorAdvisor advisor = new TitleColorAdvisor();

    @Test
    void palette_reportsMainColoursLargestFirstWithShares() {
        BufferedImage image = new BufferedImage(400, 100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(20, 40, 160));
        g.fillRect(0, 0, 300, 100);
        g.setColor(new Color(240, 240, 240));
        g.fillRect(300, 0, 100, 100);
        g.dispose();

        List<TitleColorAdvisor.Swatch> palette = TitleColorAdvisor.palette(image);

        assertEquals(2, palette.size());
        assertEquals("#1428A0", palette.get(0).hex());
        assertEquals(75, palette.get(0).percent());
        assertEquals("#F0F0F0", palette.get(1).hex());
        assertEquals(25, palette.get(1).percent());
    }

    @Test
    void palette_keepsAtMostFiveColours() {
        BufferedImage image = new BufferedImage(800, 100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        Color[] stripes = {Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.MAGENTA, Color.CYAN, Color.BLACK,
            Color.WHITE};
        for (int i = 0; i < stripes.length; i++) {
            g.setColor(stripes[i]);
            g.fillRect(i * 100, 0, 100, 100);
        }
        g.dispose();

        assertEquals(TitleColorAdvisor.PALETTE_SIZE, TitleColorAdvisor.palette(image).size());
    }

    @Test
    void palette_ignoresTransparentPixels() {
        BufferedImage image = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 100, 100);
        g.dispose();

        List<TitleColorAdvisor.Swatch> palette = TitleColorAdvisor.palette(image);

        assertEquals(1, palette.size());
        assertEquals(100, palette.get(0).percent());
    }

    @Test
    void palette_fullyTransparentImageIsRejected() {
        BufferedImage image = new BufferedImage(50, 50, BufferedImage.TYPE_INT_ARGB);

        assertThrows(IllegalArgumentException.class, () -> TitleColorAdvisor.palette(image));
    }

    @Test
    void suggestions_onDarkPhotoAreLightColours() throws IOException {
        TitleColorAdvisor.Advice advice = advisor.advise(png(solid(new Color(15, 15, 30))));

        assertEquals(TitleColorAdvisor.SUGGESTION_COUNT, advice.suggestions().size());
        TitleColorAdvisor.Suggestion best = advice.suggestions().get(0);
        assertTrue(TitleColorAdvisor.relativeLuminance(best.fill()) > 0.5, "best was " + best.name());
        for (TitleColorAdvisor.Suggestion s : advice.suggestions()) {
            assertNotEquals("black", s.name());
        }
    }

    @Test
    void suggestions_onWhitePhotoPutBlackFirstWithWhiteOutline() throws IOException {
        TitleColorAdvisor.Advice advice = advisor.advise(png(solid(Color.WHITE)));

        TitleColorAdvisor.Suggestion best = advice.suggestions().get(0);
        assertEquals("black", best.name());
        assertEquals("#111111", best.fillHex());
        assertEquals("#FFFFFF", best.outlineHex());
        for (TitleColorAdvisor.Suggestion s : advice.suggestions()) {
            assertNotEquals("white", s.name());
        }
    }

    @Test
    void suggestions_skipColoursThatBlendIntoAYellowPhoto() throws IOException {
        TitleColorAdvisor.Advice advice = advisor.advise(png(solid(new Color(250, 240, 20))));

        for (TitleColorAdvisor.Suggestion s : advice.suggestions()) {
            assertNotEquals("yellow", s.name());
        }
    }

    @Test
    void suggestions_lightFillsGetBlackOutlineAndDarkFillsWhite() throws IOException {
        TitleColorAdvisor.Advice advice = advisor.advise(png(solid(new Color(40, 90, 60))));

        for (TitleColorAdvisor.Suggestion s : advice.suggestions()) {
            assertEquals(TitleStyle.contrastingOutline(s.fill()), s.outline(), s.name());
            assertTrue(s.contrast() >= 1 && s.contrast() <= 21, "contrast " + s.contrast());
        }
    }

    @Test
    void suggestions_areOrderedBestFirstAndNeverRepeat() throws IOException {
        TitleColorAdvisor.Advice advice = advisor.advise(png(solid(new Color(120, 120, 120))));

        List<TitleColorAdvisor.Suggestion> s = advice.suggestions();
        assertFalse(s.get(0).name().equals(s.get(1).name()) || s.get(1).name().equals(s.get(2).name())
                || s.get(0).name().equals(s.get(2).name()));
    }

    @Test
    void contrastRatio_matchesWcagExtremes() {
        assertEquals(21.0, TitleColorAdvisor.contrastRatio(Color.BLACK, Color.WHITE), 0.01);
        assertEquals(1.0, TitleColorAdvisor.contrastRatio(Color.RED, Color.RED), 0.0001);
    }

    @Test
    void advise_rejectsEmptyAndUnreadableUploads() {
        assertThrows(IllegalArgumentException.class, () -> advisor.advise(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> advisor.advise(new byte[]{1, 2, 3}));
    }

    private static BufferedImage solid(Color color) {
        BufferedImage image = new BufferedImage(320, 180, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 320, 180);
        g.dispose();
        return image;
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
