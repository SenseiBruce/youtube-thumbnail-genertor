package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Automatic title placement keeps off the person in the photo. The photos here are busy grey
 * noise with one smooth oval in the top-left quarter: smooth means calm, so without the
 * person check the title would land on it.
 */
class ThumbnailSubjectPlacementTest {

    private static final Rectangle FACE = new Rectangle(100, 70, 520, 280);

    private final ThumbnailTextRenderer renderer = new ThumbnailTextRenderer();
    private final Rectangle zone = TextPlacement.safeZone(1280, 720);
    private final Rectangle topLeft = new Rectangle(zone.x, zone.y, zone.width / 2, zone.height / 2);

    @Test
    void calmGreyPatchStillAttractsTheTitle() {
        BufferedImage img = SubjectFinderTest.withFace(
                SubjectFinderTest.greyNoise(7), new Color(179, 179, 179), FACE);

        assertEquals(topLeft, renderer.rankRegionsByCalm(img, zone).get(0));
    }

    @Test
    void faceIsRankedLastEvenThoughItIsCalmest() {
        BufferedImage img = SubjectFinderTest.withFace(
                SubjectFinderTest.greyNoise(7), SubjectFinderTest.LIGHT_SKIN, FACE);

        List<Rectangle> ranked = renderer.rankRegionsByCalm(img, zone);

        assertNotEquals(topLeft, ranked.get(0));
        assertEquals(topLeft, ranked.get(3));
    }

    @Test
    void automaticTitleLeavesTheFaceUntouched() {
        BufferedImage img = SubjectFinderTest.withFace(
                SubjectFinderTest.greyNoise(7), SubjectFinderTest.DARK_SKIN, FACE);

        BufferedImage out = renderer.drawSmartTitle(img, "I QUIT MY JOB", null, null);

        assertEquals(0, changedPixels(img, out, FACE));
    }

    @Test
    void explicitPlacementStillWins() {
        BufferedImage img = SubjectFinderTest.withFace(
                SubjectFinderTest.greyNoise(7), SubjectFinderTest.LIGHT_SKIN, FACE);

        BufferedImage out = renderer.drawSmartTitle(img, "I QUIT MY JOB", null, "top");

        assertNotEquals(0, changedPixels(img, out, FACE));
    }

    private static long changedPixels(BufferedImage a, BufferedImage b, Rectangle area) {
        long changed = 0;
        for (int y = area.y; y < area.y + area.height; y++) {
            for (int x = area.x; x < area.x + area.width; x++) {
                if ((a.getRGB(x, y) & 0xFFFFFF) != (b.getRGB(x, y) & 0xFFFFFF)) {
                    changed++;
                }
            }
        }
        return changed;
    }
}
