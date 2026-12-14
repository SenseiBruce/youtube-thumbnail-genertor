package com.thumbnailgen.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailTextRendererTest {

    private ThumbnailTextRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new ThumbnailTextRenderer();
    }

    @Test
    void defaultCta_isWatchNow() {
        assertEquals("WATCH NOW", renderer.defaultCta());
    }

    @Test
    void resolveCta_missingMeansDefault() {
        assertEquals("WATCH NOW", ThumbnailTextRenderer.resolveCta(null));
    }

    @Test
    void resolveCta_blankMeansNoCta() {
        assertNull(ThumbnailTextRenderer.resolveCta(""));
        assertNull(ThumbnailTextRenderer.resolveCta("   "));
    }

    @Test
    void resolveCta_trimsCustomText() {
        assertEquals("PART 2", ThumbnailTextRenderer.resolveCta("  PART 2 "));
    }

    @Test
    void resolveCta_rejectsTextOverLimit() {
        String limit = "x".repeat(ThumbnailTextRenderer.MAX_CTA_LENGTH);
        assertEquals(limit, ThumbnailTextRenderer.resolveCta(limit));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ThumbnailTextRenderer.resolveCta(limit + "x"));
        assertEquals("cta must be at most 20 characters", ex.getMessage());
    }

    @Test
    void drawSmartTitle_defaultOverloadDrawsDefaultCta() {
        BufferedImage img = solid(1280, 720, Color.DARK_GRAY);

        BufferedImage implicit = renderer.drawSmartTitle(img, "TITLE");
        BufferedImage explicit = renderer.drawSmartTitle(img, "TITLE", ThumbnailTextRenderer.DEFAULT_CTA);

        assertTrue(samePixels(implicit, explicit));
    }

    @Test
    void drawSmartTitle_nullCtaLeavesCtaOut() {
        BufferedImage img = solid(1280, 720, Color.DARK_GRAY);

        BufferedImage withCta = renderer.drawSmartTitle(img, "TITLE", "WATCH NOW");
        BufferedImage withoutCta = renderer.drawSmartTitle(img, "TITLE", null);
        BufferedImage customCta = renderer.drawSmartTitle(img, "TITLE", "PART 2");

        assertFalse(samePixels(withCta, withoutCta));
        assertFalse(samePixels(withCta, customCta));
    }

    @Test
    void drawSmartTitle_nullPlacementMatchesThreeArgVersion() {
        BufferedImage img = solid(1280, 720, Color.DARK_GRAY);
        assertTrue(samePixels(
                renderer.drawSmartTitle(img, "TITLE", "WATCH NOW"),
                renderer.drawSmartTitle(img, "TITLE", "WATCH NOW", null)));
    }

    @Test
    void drawSmartTitle_bottomPlacementDrawsOnlyInBottomBand() {
        BufferedImage img = solid(1280, 720, Color.DARK_GRAY);

        BufferedImage out = renderer.drawSmartTitle(img, "TITLE", null, "bottom");

        assertEquals(0, changedPixels(img, out, 0, 0, 1280, 400), "top of the image is untouched");
        assertTrue(changedPixels(img, out, 0, 460, 1280, 260) > 0, "title is drawn in the bottom band");
    }

    @Test
    void ctaAreaAwayFrom_topTitlePutsCtaInLowerHalf() {
        Rectangle zone = TextPlacement.safeZone(1280, 720);
        Rectangle top = TextPlacement.getPlacementArea(zone, "top");
        List<Rectangle> quarters = List.of(
                new Rectangle(80, 60, 560, 300),
                new Rectangle(640, 60, 560, 300),
                new Rectangle(80, 360, 560, 300),
                new Rectangle(640, 360, 560, 300));

        Rectangle cta = renderer.ctaAreaAwayFrom(top, quarters);

        assertEquals(new Rectangle(80, 510, 560, 150), cta);
    }

    @Test
    void ctaAreaAwayFrom_centerTitleKeepsCtaClearOfIt() {
        Rectangle zone = TextPlacement.safeZone(1280, 720);
        Rectangle center = TextPlacement.getPlacementArea(zone, "center");
        List<Rectangle> quarters = List.of(
                new Rectangle(80, 60, 560, 300),
                new Rectangle(640, 60, 560, 300),
                new Rectangle(80, 360, 560, 300),
                new Rectangle(640, 360, 560, 300));

        Rectangle cta = renderer.ctaAreaAwayFrom(center, quarters);

        assertEquals(new Rectangle(80, 510, 560, 150), cta);
        assertFalse(center.intersects(cta));
    }

    @Test
    void ctaAreaAwayFrom_autoPlacementUsesNextCalmQuarter() {
        Rectangle calmest = new Rectangle(80, 60, 560, 300);
        List<Rectangle> quarters = List.of(
                calmest,
                new Rectangle(640, 60, 560, 300),
                new Rectangle(80, 360, 560, 300));

        assertEquals(new Rectangle(640, 210, 560, 150), renderer.ctaAreaAwayFrom(calmest, quarters));
    }

    @Test
    void ctaAreaAwayFrom_returnsNullWhenEveryQuarterOverlaps() {
        Rectangle whole = new Rectangle(0, 0, 1280, 720);
        assertNull(renderer.ctaAreaAwayFrom(whole, List.of(new Rectangle(0, 0, 640, 360))));
    }

    @Test
    void parseColor_hexAndInvalid() {
        assertEquals(Color.RED, renderer.parseColor("#FF0000"));
        assertEquals(Color.WHITE, renderer.parseColor("not-a-color"));
        assertEquals(Color.WHITE, renderer.parseColor(null));
    }

    @Test
    void needsOverlay_uniformArea_isFalse() {
        BufferedImage img = solid(200, 200, Color.GRAY);
        assertFalse(renderer.needsOverlay(img, new Rectangle(10, 10, 100, 100)));
    }

    @Test
    void needsOverlay_highVarianceArea_isTrue() {
        BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, 100, 200);
        g.setColor(Color.WHITE);
        g.fillRect(100, 0, 100, 200);
        g.dispose();
        assertTrue(renderer.needsOverlay(img, new Rectangle(0, 0, 200, 200)));
    }

    @Test
    void ensureFitsInArea_shrinksOversizedFont() {
        BufferedImage img = solid(200, 100, Color.DARK_GRAY);
        Graphics2D g = img.createGraphics();
        Font huge = new Font("Arial", Font.BOLD, 200);
        Font fitted = renderer.ensureFitsInArea(g, "HELLO WORLD TITLE", huge, new Rectangle(0, 0, 180, 80), 0.9);
        g.dispose();
        assertTrue(fitted.getSize() < huge.getSize());
        assertTrue(fitted.getSize() >= 30);
        assertTrue(fitted.getSize() <= 36);
    }

    @Test
    void drawAIStyledTitle_preservesCanvasSize() {
        BufferedImage src = solid(1280, 720, Color.BLUE);
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        BufferedImage out = renderer.drawAIStyledTitle(src, style);
        assertEquals(1280, out.getWidth());
        assertEquals(720, out.getHeight());
    }

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return image;
    }

    private static int changedPixels(BufferedImage before, BufferedImage after, int x0, int y0, int w, int h) {
        int changed = 0;
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                if ((before.getRGB(x, y) & 0xFFFFFF) != (after.getRGB(x, y) & 0xFFFFFF)) {
                    changed++;
                }
            }
        }
        return changed;
    }

    private static boolean samePixels(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
            return false;
        }
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }
}
