package com.thumbnailgen.service;

import org.imgscalr.Scalr;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.awt.image.RescaleOp;

/**
 * Resizes and enhances source images to YouTube thumbnail dimensions.
 */
@Service
public class ImageEnhancer {

    public static final int TARGET_WIDTH = 1280;
    public static final int TARGET_HEIGHT = 720;
    /** Width of the tiny copy that {@link FitMode#PAD} scales back up to blur the background. */
    static final int PAD_BLUR_WIDTH = 32;
    /** Alpha (0-255) of the black wash over the blurred {@link FitMode#PAD} background. */
    static final int PAD_DARKEN_ALPHA = 110;

    /** Crops to fit, which keeps the image's proportions. */
    public BufferedImage enhance(BufferedImage src) {
        return enhance(src, FitMode.CROP);
    }

    public BufferedImage enhance(BufferedImage src, FitMode fit) {
        BufferedImage resized = fitToTarget(src, fit);
        RescaleOp rescale = new RescaleOp(1.05f, 5f, null);
        BufferedImage bright = new BufferedImage(resized.getWidth(), resized.getHeight(), BufferedImage.TYPE_INT_ARGB);
        rescale.filter(resized, bright);
        float[] sharpen = {0f, -1f, 0f, -1f, 5f, -1f, 0f, -1f, 0f};
        return new ConvolveOp(new Kernel(3, 3, sharpen)).filter(bright, null);
    }

    /**
     * Returns a {@value #TARGET_WIDTH}x{@value #TARGET_HEIGHT} copy of {@code src} fitted by {@code fit}.
     */
    static BufferedImage fitToTarget(BufferedImage src, FitMode fit) {
        switch (fit) {
            case STRETCH:
                return scale(src, TARGET_WIDTH, TARGET_HEIGHT);
            case PAD:
                return pad(src);
            default:
                return scale(cropToTargetAspect(src), TARGET_WIDTH, TARGET_HEIGHT);
        }
    }

    /**
     * Trims the longer side of {@code src} evenly so that what is left is 16:9.
     */
    static BufferedImage cropToTargetAspect(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        long widthAtFullHeight = Math.round((double) h * TARGET_WIDTH / TARGET_HEIGHT);
        if (widthAtFullHeight < w) {
            int cropW = (int) Math.max(1, widthAtFullHeight);
            return src.getSubimage((w - cropW) / 2, 0, cropW, h);
        }
        int cropH = (int) Math.max(1, Math.min(h, Math.round((double) w * TARGET_HEIGHT / TARGET_WIDTH)));
        return src.getSubimage(0, (h - cropH) / 2, w, cropH);
    }

    private static BufferedImage pad(BufferedImage src) {
        BufferedImage cover = scale(cropToTargetAspect(src), TARGET_WIDTH, TARGET_HEIGHT);
        int blurHeight = Math.max(1, PAD_BLUR_WIDTH * TARGET_HEIGHT / TARGET_WIDTH);
        BufferedImage tiny = scale(cover, PAD_BLUR_WIDTH, blurHeight);

        double ratio = Math.min((double) TARGET_WIDTH / src.getWidth(), (double) TARGET_HEIGHT / src.getHeight());
        int fgW = Math.max(1, Math.min(TARGET_WIDTH, (int) Math.round(src.getWidth() * ratio)));
        int fgH = Math.max(1, Math.min(TARGET_HEIGHT, (int) Math.round(src.getHeight() * ratio)));
        BufferedImage foreground = scale(src, fgW, fgH);

        BufferedImage out = new BufferedImage(TARGET_WIDTH, TARGET_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(tiny, 0, 0, TARGET_WIDTH, TARGET_HEIGHT, null);
        g.setColor(new Color(0, 0, 0, PAD_DARKEN_ALPHA));
        g.fillRect(0, 0, TARGET_WIDTH, TARGET_HEIGHT);
        g.drawImage(foreground, (TARGET_WIDTH - fgW) / 2, (TARGET_HEIGHT - fgH) / 2, null);
        g.dispose();
        return out;
    }

    private static BufferedImage scale(BufferedImage src, int width, int height) {
        return Scalr.resize(src, Scalr.Method.QUALITY, Scalr.Mode.FIT_EXACT, width, height, Scalr.OP_ANTIALIAS);
    }
}
