package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Turns a finished thumbnail made anywhere (Canva, Photoshop, a phone app) into a file YouTube
 * accepts: 1280x720 and a JPEG under the 2 MB upload limit. Nothing is drawn on it.
 */
@Service
public class YouTubeReadyService {

    public byte[] prepare(byte[] imageBytes, FitMode fit) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        return ThumbnailEncoder.encode(toCanvas(src, fit), ThumbnailFormat.JPEG);
    }

    /**
     * Returns {@code src} as is when it is already 1280x720, so a finished design isn't resampled;
     * otherwise fits it to 1280x720 with {@code fit}.
     */
    static BufferedImage toCanvas(BufferedImage src, FitMode fit) {
        if (src.getWidth() == ImageEnhancer.TARGET_WIDTH && src.getHeight() == ImageEnhancer.TARGET_HEIGHT) {
            return src;
        }
        return ImageEnhancer.fitToTarget(src, fit);
    }
}
