package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Advisory YouTube thumbnail check: 1280x720, 16:9, a file under YouTube's 2 MB upload limit, and
 * whether the image is so dark, so bright or so flat that it will get lost in the feed.
 */
@Service
public class ImageDimensionValidator {

    public static final int RECOMMENDED_WIDTH = 1280;
    public static final int RECOMMENDED_HEIGHT = 720;
    private static final double TARGET_ASPECT = 16.0 / 9.0;
    public static final double ASPECT_TOLERANCE = 0.05;
    /** YouTube rejects custom thumbnails larger than this. */
    public static final long MAX_FILE_BYTES = ThumbnailEncoder.YOUTUBE_MAX_BYTES;

    public ImageCheck inspect(byte[] imageBytes) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (image == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        int width = image.getWidth();
        int height = image.getHeight();
        double aspect = height == 0 ? 0 : (double) width / (double) height;
        List<String> warnings = new ArrayList<>();
        if (width < RECOMMENDED_WIDTH || height < RECOMMENDED_HEIGHT) {
            warnings.add("YouTube recommends at least 1280x720");
        }
        if (Math.abs(aspect - TARGET_ASPECT) > ASPECT_TOLERANCE) {
            warnings.add("Aspect ratio is not 16:9");
        }
        if (imageBytes.length > MAX_FILE_BYTES) {
            warnings.add(String.format(Locale.ROOT,
                    "File is %.1f MB; YouTube rejects thumbnails over 2 MB, so save it as a JPEG",
                    imageBytes.length / (1024.0 * 1024.0)));
        }
        ImageTone tone = ImageTone.measure(image);
        warnings.addAll(toneWarnings(tone));
        boolean ok = warnings.isEmpty();
        return new ImageCheck(width, height, aspect, imageBytes.length, tone.brightness(), tone.contrast(), ok,
                warnings);
    }

    static List<String> toneWarnings(ImageTone tone) {
        List<String> warnings = new ArrayList<>();
        if (tone.isDark()) {
            warnings.add(String.format(Locale.ROOT,
                    "Image is very dark (brightness %d of 255); it will look muddy at small sizes, so brighten it",
                    tone.brightness()));
        } else if (tone.isBright()) {
            warnings.add(String.format(Locale.ROOT,
                    "Image is very bright (brightness %d of 255); it will fade into YouTube's white light theme",
                    tone.brightness()));
        }
        if (tone.isFlat()) {
            warnings.add(String.format(Locale.ROOT,
                    "Image looks flat (contrast %d); add contrast, or make it with pop=true, so it stands out",
                    tone.contrast()));
        }
        return warnings;
    }

    public static final class ImageCheck {
        private final int width;
        private final int height;
        private final double aspectRatio;
        private final long fileSizeBytes;
        private final int brightness;
        private final int contrast;
        private final boolean ok;
        private final List<String> warnings;

        public ImageCheck(
                int width, int height, double aspectRatio, long fileSizeBytes, int brightness, int contrast,
                boolean ok, List<String> warnings) {
            this.width = width;
            this.height = height;
            this.aspectRatio = aspectRatio;
            this.fileSizeBytes = fileSizeBytes;
            this.brightness = brightness;
            this.contrast = contrast;
            this.ok = ok;
            this.warnings = warnings;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        public double getAspectRatio() {
            return aspectRatio;
        }

        public long getFileSizeBytes() {
            return fileSizeBytes;
        }

        /** Average brightness, 0 (black) to 255 (white). */
        public int getBrightness() {
            return brightness;
        }

        /** Spread of brightness around the average; low means the image looks flat. */
        public int getContrast() {
            return contrast;
        }

        public boolean isOk() {
            return ok;
        }

        public List<String> getWarnings() {
            return warnings;
        }
    }
}
