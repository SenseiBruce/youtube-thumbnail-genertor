package com.thumbnailgen.service;

import org.imgscalr.Scalr;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Turns one finished thumbnail into the sizes a creator needs to share a new video: YouTube itself,
 * a square for Community posts and Instagram, a 4:5 portrait for the Instagram feed and a 9:16 vertical
 * for Shorts, Stories and Reels. Nothing is cut off: on the other shapes the whole thumbnail sits in the
 * middle over a blurred, darkened copy of itself.
 */
@Service
public class SocialPackService {

    /** One image in the pack. */
    public record PackSize(String fileName, int width, int height) {
    }

    public static final List<PackSize> SIZES = List.of(
            new PackSize("youtube-1280x720.jpg", ImageEnhancer.TARGET_WIDTH, ImageEnhancer.TARGET_HEIGHT),
            new PackSize("square-1080x1080.jpg", 1080, 1080),
            new PackSize("portrait-1080x1350.jpg", 1080, 1350),
            new PackSize("vertical-1080x1920.jpg", 1080, 1920));

    /** Width of the tiny copy that is scaled back up to blur the background. */
    static final int BLUR_WIDTH = 32;
    /** Alpha (0-255) of the black wash over the blurred background, so the thumbnail stands out. */
    static final int DARKEN_ALPHA = 110;

    /** A ZIP holding one JPEG per entry in {@link #SIZES}, each under YouTube's 2 MB limit. */
    public byte[] pack(byte[] imageBytes) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        ByteArrayOutputStream zip = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(zip)) {
            for (PackSize size : SIZES) {
                zos.putNextEntry(new ZipEntry(size.fileName()));
                zos.write(ThumbnailEncoder.encode(render(src, size), ThumbnailFormat.JPEG));
                zos.closeEntry();
            }
        }
        return zip.toByteArray();
    }

    /**
     * {@code src} at {@code size}: the YouTube size is made as by {@code /youtube-ready} (cropped to fit),
     * every other shape shows the whole thumbnail over a blurred copy of it.
     */
    static BufferedImage render(BufferedImage src, PackSize size) {
        if (size.width() == ImageEnhancer.TARGET_WIDTH && size.height() == ImageEnhancer.TARGET_HEIGHT) {
            return YouTubeReadyService.toCanvas(src, FitMode.CROP);
        }
        return padTo(src, size.width(), size.height());
    }

    /** The whole of {@code src}, as large as fits, centred on a blurred, darkened copy filling {@code width}x{@code height}. */
    static BufferedImage padTo(BufferedImage src, int width, int height) {
        BufferedImage cover = cropToAspect(src, width, height);
        int blurHeight = Math.max(1, (int) Math.round((double) BLUR_WIDTH * height / width));
        BufferedImage tiny = scale(cover, BLUR_WIDTH, blurHeight);

        double ratio = Math.min((double) width / src.getWidth(), (double) height / src.getHeight());
        int fgW = Math.max(1, Math.min(width, (int) Math.round(src.getWidth() * ratio)));
        int fgH = Math.max(1, Math.min(height, (int) Math.round(src.getHeight() * ratio)));
        BufferedImage foreground = scale(src, fgW, fgH);

        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
            g.drawImage(tiny, 0, 0, width, height, null);
            g.setColor(new Color(0, 0, 0, DARKEN_ALPHA));
            g.fillRect(0, 0, width, height);
            g.drawImage(foreground, (width - fgW) / 2, (height - fgH) / 2, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    /** Trims the longer side of {@code src} evenly so what is left has the shape of {@code width}x{@code height}. */
    static BufferedImage cropToAspect(BufferedImage src, int width, int height) {
        int w = src.getWidth();
        int h = src.getHeight();
        long widthAtFullHeight = Math.round((double) h * width / height);
        if (widthAtFullHeight < w) {
            int cropW = (int) Math.max(1, widthAtFullHeight);
            return src.getSubimage((w - cropW) / 2, 0, cropW, h);
        }
        int cropH = (int) Math.max(1, Math.min(h, Math.round((double) w * height / width)));
        return src.getSubimage(0, (h - cropH) / 2, w, cropH);
    }

    private static BufferedImage scale(BufferedImage src, int width, int height) {
        return Scalr.resize(src, Scalr.Method.QUALITY, Scalr.Mode.FIT_EXACT, width, height, Scalr.OP_ANTIALIAS);
    }
}
