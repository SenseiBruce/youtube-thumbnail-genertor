package com.thumbnailgen.dto;

import java.util.List;

/**
 * Advisory image dimension, file size, brightness and contrast check for YouTube thumbnails.
 */
public class ImageValidationResponse {

    private final int width;
    private final int height;
    private final double aspectRatio;
    private final long fileSizeBytes;
    private final int brightness;
    private final int contrast;
    private final boolean ok;
    private final List<String> warnings;

    public ImageValidationResponse(
            int width,
            int height,
            double aspectRatio,
            long fileSizeBytes,
            int brightness,
            int contrast,
            boolean ok,
            List<String> warnings) {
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

    public int getBrightness() {
        return brightness;
    }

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
