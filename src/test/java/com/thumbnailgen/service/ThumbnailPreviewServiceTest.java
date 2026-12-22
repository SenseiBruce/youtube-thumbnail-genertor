package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailPreviewServiceTest {

    private final ThumbnailPreviewService service = new ThumbnailPreviewService();

    @Test
    void renderPreview_returnsPngSheetWithAllThreeSizes() throws IOException {
        byte[] png = service.renderPreview(solidPng(1280, 720, Color.RED), PreviewTheme.DARK);

        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(sheet);
        assertEquals(24 + 360 + 24 + 246 + 24 + 168 + 24, sheet.getWidth());
        assertEquals(24 + 202 + 32 + 24, sheet.getHeight());
    }

    @Test
    void renderSheet_drawsEachThumbnailOnThemeBackground() {
        BufferedImage sheet = ThumbnailPreviewService.renderSheet(solid(1280, 720, Color.RED), PreviewTheme.DARK);

        assertEquals(PreviewTheme.DARK.getBackground().getRGB(), sheet.getRGB(2, 2));
        for (int i = 0; i < ThumbnailPreviewService.SIZES.size(); i++) {
            ThumbnailPreviewService.PreviewSize size = ThumbnailPreviewService.SIZES.get(i);
            int centreX = ThumbnailPreviewService.xOf(i) + size.getWidth() / 2;
            int centreY = ThumbnailPreviewService.PADDING + size.getHeight() / 2;
            Color c = new Color(sheet.getRGB(centreX, centreY));
            assertTrue(c.getRed() > 200 && c.getGreen() < 40 && c.getBlue() < 40,
                    "preview " + size.getLabel() + " should show the thumbnail, got " + c);
        }
    }

    @Test
    void renderSheet_lightThemeUsesWhitePage() {
        BufferedImage sheet = ThumbnailPreviewService.renderSheet(solid(640, 360, Color.BLUE), PreviewTheme.LIGHT);

        assertEquals(Color.WHITE.getRGB(), sheet.getRGB(2, 2));
    }

    @Test
    void renderSheet_coversBottomRightCornerWithLengthBadge() {
        BufferedImage sheet = ThumbnailPreviewService.renderSheet(solid(1280, 720, Color.WHITE), PreviewTheme.DARK);

        ThumbnailPreviewService.PreviewSize large = ThumbnailPreviewService.SIZES.get(0);
        int x = ThumbnailPreviewService.xOf(0) + large.getWidth() - ThumbnailPreviewService.BADGE_MARGIN - 6;
        int y = ThumbnailPreviewService.PADDING + large.getHeight() - ThumbnailPreviewService.BADGE_MARGIN - 4;
        Color corner = new Color(sheet.getRGB(x, y));
        assertTrue(corner.getRed() < 100, "badge should darken the corner, got " + corner);
    }

    @Test
    void renderSheet_longVideoLengthMakesWiderBadge() {
        BufferedImage white = solid(1280, 720, Color.WHITE);

        int defaultWidth = badgeWidth(ThumbnailPreviewService.renderSheet(white, PreviewTheme.DARK));
        int hourLongWidth = badgeWidth(ThumbnailPreviewService.renderSheet(white, PreviewTheme.DARK, "1:02:03"));

        assertTrue(defaultWidth > 10, "default badge should be drawn, width " + defaultWidth);
        assertTrue(hourLongWidth > defaultWidth + 5,
                "1:02:03 badge (" + hourLongWidth + "px) should be wider than 12:34 (" + defaultWidth + "px)");
    }

    @Test
    void renderPreview_withVideoLengthReturnsSameSizeSheet() throws IOException {
        byte[] png = service.renderPreview(solidPng(1280, 720, Color.RED), PreviewTheme.LIGHT, "0:45");

        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(png));
        assertEquals(ThumbnailPreviewService.sheetWidth(), sheet.getWidth());
        assertEquals(ThumbnailPreviewService.sheetHeight(), sheet.getHeight());
    }

    @Test
    void renderPreview_withCaptionMakesRoomUnderTheThumbnails() throws IOException {
        byte[] png = service.renderPreview(solidPng(1280, 720, Color.RED), PreviewTheme.DARK, "12:34",
                new FeedCaption("I quit my job", "My Channel"));

        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(png));
        assertEquals(ThumbnailPreviewService.sheetWidth(), sheet.getWidth());
        assertEquals(ThumbnailPreviewService.sheetHeight() + ThumbnailPreviewService.CAPTION_HEIGHT, sheet.getHeight());
    }

    @Test
    void renderSheet_withCaptionPrintsTitleUnderEachThumbnail() {
        BufferedImage red = solid(1280, 720, Color.RED);
        FeedCaption caption = new FeedCaption("I QUIT MY JOB", null);

        BufferedImage captioned = ThumbnailPreviewService.renderSheet(red, PreviewTheme.DARK, "12:34", caption);
        BufferedImage plain = ThumbnailPreviewService.renderSheet(red, PreviewTheme.DARK, "12:34");

        for (int i = 0; i < ThumbnailPreviewService.SIZES.size(); i++) {
            ThumbnailPreviewService.PreviewSize size = ThumbnailPreviewService.SIZES.get(i);
            int top = ThumbnailPreviewService.PADDING + size.getHeight() + ThumbnailPreviewService.CAPTION_GAP;
            int bright = countBrightPixels(captioned, ThumbnailPreviewService.xOf(i), top, size.getWidth(), 20);
            assertTrue(bright > 20, "title text expected under " + size.getLabel() + ", got " + bright);
        }
        int top = ThumbnailPreviewService.PADDING + ThumbnailPreviewService.SIZES.get(0).getHeight()
                + ThumbnailPreviewService.CAPTION_GAP;
        assertEquals(0, countBrightPixels(plain, ThumbnailPreviewService.xOf(0), top, 360, 20),
                "no caption means nothing printed under the thumbnail but its size label");
    }

    @Test
    void renderSheet_longTitleStaysInsideItsColumn() {
        String longTitle = "I tried every single budget phone under ten thousand rupees for a whole month "
                + "and here is the winner";
        BufferedImage sheet = ThumbnailPreviewService.renderSheet(solid(1280, 720, Color.RED), PreviewTheme.DARK,
                "12:34", new FeedCaption(longTitle, "A Very Long Channel Name That Keeps Going And Going"));

        int captionTop = ThumbnailPreviewService.PADDING + ThumbnailPreviewService.SIZES.get(2).getHeight();
        int height = sheet.getHeight() - captionTop;
        for (int i = 0; i < ThumbnailPreviewService.SIZES.size() - 1; i++) {
            int gapStart = ThumbnailPreviewService.xOf(i) + ThumbnailPreviewService.SIZES.get(i).getWidth() + 2;
            int gapWidth = ThumbnailPreviewService.PADDING - 4;
            assertEquals(0, countBrightPixels(sheet, gapStart, captionTop, gapWidth, height),
                    "caption of column " + i + " should not spill into the gap");
        }
    }

    @Test
    void captionTitleLines_cutsALongTitleToTwoLinesWithEllipsis() {
        Graphics2D g = solid(10, 10, Color.BLACK).createGraphics();
        FontMetrics fm = g.getFontMetrics(new Font("Arial", Font.BOLD, 12));
        g.dispose();

        List<String> lines = ThumbnailPreviewService.captionTitleLines(
                "I tried every single budget phone under ten thousand rupees for a whole month", 168, fm);

        assertEquals(2, lines.size());
        assertTrue(lines.get(1).endsWith("..."), "cut title should end with an ellipsis: " + lines);
        for (String line : lines) {
            assertTrue(fm.stringWidth(line) <= 168, "line too wide: " + line);
        }
    }

    @Test
    void renderSheet_roundsThumbnailCorners() {
        BufferedImage sheet = ThumbnailPreviewService.renderSheet(solid(1280, 720, Color.WHITE), PreviewTheme.DARK);

        int left = ThumbnailPreviewService.xOf(0);
        int top = ThumbnailPreviewService.PADDING;
        assertEquals(PreviewTheme.DARK.getBackground().getRGB(), sheet.getRGB(left, top));
    }

    @Test
    void renderPreview_rejectsEmptyUpload() {
        assertThrows(IllegalArgumentException.class, () -> service.renderPreview(new byte[0], PreviewTheme.DARK));
    }

    @Test
    void renderPreview_rejectsUnreadableImage() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.renderPreview(new byte[]{1, 2, 3}, PreviewTheme.DARK));
        assertEquals("Uploaded file must be a readable image", ex.getMessage());
    }

    @Test
    void renderComparison_putsCandidatesSideBySideAtEverySize() throws IOException {
        byte[] png = service.renderComparison(
                List.of(solidPng(1280, 720, Color.RED), solidPng(1280, 720, Color.GREEN),
                        solidPng(1280, 720, Color.BLUE)),
                PreviewTheme.DARK, "12:34", FeedCaption.NONE);

        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(png));
        assertEquals(24 + 3 * (360 + 24), sheet.getWidth());
        assertEquals(24 + (202 + 32 + 24) + (138 + 32 + 24) + (94 + 32 + 24), sheet.getHeight());
    }

    @Test
    void renderComparisonSheet_drawsEachCandidateInItsOwnColumnInOrder() {
        Color[] colours = {Color.RED, Color.GREEN, Color.BLUE};
        BufferedImage sheet = ThumbnailPreviewService.renderComparisonSheet(
                List.of(solid(1280, 720, colours[0]), solid(1280, 720, colours[1]), solid(1280, 720, colours[2])),
                PreviewTheme.DARK, "12:34", FeedCaption.NONE);

        for (int row = 0; row < ThumbnailPreviewService.SIZES.size(); row++) {
            ThumbnailPreviewService.PreviewSize size = ThumbnailPreviewService.SIZES.get(row);
            int centreY = ThumbnailPreviewService.comparisonRowTop(row, FeedCaption.NONE) + size.getHeight() / 2;
            for (int c = 0; c < colours.length; c++) {
                int centreX = ThumbnailPreviewService.comparisonX(c) + size.getWidth() / 2;
                Color got = new Color(sheet.getRGB(centreX, centreY));
                Color want = colours[c];
                assertTrue(Math.abs(got.getRed() - want.getRed()) < 40
                                && Math.abs(got.getGreen() - want.getGreen()) < 40
                                && Math.abs(got.getBlue() - want.getBlue()) < 40,
                        "candidate " + ThumbnailPreviewService.candidateLetter(c) + " at " + size.getLabel()
                                + " should be " + want + ", got " + got);
            }
        }
    }

    @Test
    void renderComparisonSheet_twoCandidatesMakeANarrowerSheetWithCaptionRoom() {
        FeedCaption caption = new FeedCaption("I QUIT MY JOB", "My Channel");
        BufferedImage sheet = ThumbnailPreviewService.renderComparisonSheet(
                List.of(solid(1280, 720, Color.RED), solid(640, 480, Color.BLUE)), PreviewTheme.LIGHT, "1:02:03",
                caption);

        assertEquals(ThumbnailPreviewService.comparisonWidth(2), sheet.getWidth());
        assertEquals(24 + (202 + 76 + 32 + 24) + (138 + 76 + 32 + 24) + (94 + 76 + 32 + 24), sheet.getHeight());
        assertEquals(Color.WHITE.getRGB(), sheet.getRGB(2, 2));
    }

    @Test
    void renderComparisonSheet_printsTheCaptionUnderEveryCandidate() {
        FeedCaption caption = new FeedCaption("I QUIT MY JOB", null);
        BufferedImage sheet = ThumbnailPreviewService.renderComparisonSheet(
                List.of(solid(1280, 720, Color.RED), solid(1280, 720, Color.BLUE)), PreviewTheme.DARK, "12:34",
                caption);

        ThumbnailPreviewService.PreviewSize large = ThumbnailPreviewService.SIZES.get(0);
        int top = ThumbnailPreviewService.comparisonRowTop(0, caption) + large.getHeight()
                + ThumbnailPreviewService.CAPTION_GAP;
        for (int c = 0; c < 2; c++) {
            int bright = countBrightPixels(sheet, ThumbnailPreviewService.comparisonX(c), top, large.getWidth(), 20);
            assertTrue(bright > 20, "title text expected under candidate " + c + ", got " + bright);
        }
    }

    @Test
    void candidateLetter_labelsInOrder() {
        assertEquals("A", ThumbnailPreviewService.candidateLetter(0));
        assertEquals("B", ThumbnailPreviewService.candidateLetter(1));
        assertEquals("C", ThumbnailPreviewService.candidateLetter(2));
    }

    @Test
    void renderComparison_needsTwoOrThreeThumbnails() throws IOException {
        byte[] one = solidPng(1280, 720, Color.RED);

        IllegalArgumentException tooFew = assertThrows(IllegalArgumentException.class,
                () -> service.renderComparison(List.of(one), PreviewTheme.DARK, "12:34", FeedCaption.NONE));
        assertEquals("send 2 to 3 thumbnails to compare as files", tooFew.getMessage());
        assertThrows(IllegalArgumentException.class, () -> service.renderComparison(
                List.of(one, one, one, one), PreviewTheme.DARK, "12:34", FeedCaption.NONE));
    }

    @Test
    void renderComparison_namesTheUnreadableOne() throws IOException {
        byte[] good = solidPng(1280, 720, Color.RED);

        IllegalArgumentException unreadable = assertThrows(IllegalArgumentException.class,
                () -> service.renderComparison(List.of(good, new byte[]{1, 2, 3}), PreviewTheme.DARK, "12:34",
                        FeedCaption.NONE));
        assertEquals("Thumbnail B must be a readable image", unreadable.getMessage());
        IllegalArgumentException empty = assertThrows(IllegalArgumentException.class,
                () -> service.renderComparison(List.of(new byte[0], good), PreviewTheme.DARK, "12:34",
                        FeedCaption.NONE));
        assertEquals("Thumbnail A must not be empty", empty.getMessage());
    }

    /** Dark pixels running left from the right edge of the large preview, along the badge's bottom padding. */
    private static int badgeWidth(BufferedImage sheet) {
        ThumbnailPreviewService.PreviewSize large = ThumbnailPreviewService.SIZES.get(0);
        int right = ThumbnailPreviewService.xOf(0) + large.getWidth() - ThumbnailPreviewService.BADGE_MARGIN - 3;
        int y = ThumbnailPreviewService.PADDING + large.getHeight() - ThumbnailPreviewService.BADGE_MARGIN - 2;
        int width = 0;
        for (int x = right; x > ThumbnailPreviewService.xOf(0); x--) {
            if (new Color(sheet.getRGB(x, y)).getRed() >= 100) {
                break;
            }
            width++;
        }
        return width;
    }

    /** Pixels much brighter than the dark page, such as caption text. */
    private static int countBrightPixels(BufferedImage sheet, int x0, int y0, int w, int h) {
        int count = 0;
        for (int y = y0; y < Math.min(sheet.getHeight(), y0 + h); y++) {
            for (int x = x0; x < Math.min(sheet.getWidth(), x0 + w); x++) {
                Color c = new Color(sheet.getRGB(x, y));
                if (c.getRed() > 200 && c.getGreen() > 200 && c.getBlue() > 200) {
                    count++;
                }
            }
        }
        return count;
    }

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    private static byte[] solidPng(int w, int h, Color color) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(solid(w, h, color), "png", out);
        return out.toByteArray();
    }
}
