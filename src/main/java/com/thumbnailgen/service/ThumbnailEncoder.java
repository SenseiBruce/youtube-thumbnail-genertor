package com.thumbnailgen.service;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Encodes finished thumbnails as PNG or as JPEG that fits YouTube's upload limit.
 */
public final class ThumbnailEncoder {

    /** YouTube rejects custom thumbnails larger than 2 MB. */
    public static final long YOUTUBE_MAX_BYTES = 2L * 1024 * 1024;

    /** JPEG quality tried first, in percent. */
    static final int START_JPEG_QUALITY = 92;
    /** Lowest JPEG quality tried before giving up on shrinking, in percent. */
    static final int MIN_JPEG_QUALITY = 52;
    /** How much JPEG quality drops between attempts, in percent. */
    static final int JPEG_QUALITY_STEP = 10;

    private ThumbnailEncoder() {
    }

    public static byte[] encode(BufferedImage image, ThumbnailFormat format) throws IOException {
        if (format == ThumbnailFormat.JPEG) {
            return encodeJpegWithinLimit(image, YOUTUBE_MAX_BYTES);
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }

    /**
     * Writes a JPEG, lowering quality step by step until it fits {@code maxBytes} or the
     * quality floor is reached; the smallest attempt is returned in that case.
     */
    static byte[] encodeJpegWithinLimit(BufferedImage image, long maxBytes) throws IOException {
        BufferedImage rgb = toOpaqueRgb(image);
        byte[] best = null;
        for (int quality = START_JPEG_QUALITY; quality >= MIN_JPEG_QUALITY; quality -= JPEG_QUALITY_STEP) {
            best = writeJpeg(rgb, quality / 100f);
            if (best.length <= maxBytes) {
                break;
            }
        }
        return best;
    }

    static byte[] writeJpeg(BufferedImage rgb, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG encoder available");
        }
        ImageWriter writer = writers.next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(rgb, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    /** JPEG has no alpha channel, so flatten onto white first. */
    static BufferedImage toOpaqueRgb(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_INT_RGB) {
            return image;
        }
        BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return rgb;
    }
}
