package com.thumbnailgen.service;

import java.util.Locale;

/**
 * Image formats a generated thumbnail can be returned in.
 */
public enum ThumbnailFormat {
    PNG("png", "image/png"),
    JPEG("jpg", "image/jpeg");

    private final String fileExtension;
    private final String mediaType;

    ThumbnailFormat(String fileExtension, String mediaType) {
        this.fileExtension = fileExtension;
        this.mediaType = mediaType;
    }

    public String getFileExtension() {
        return fileExtension;
    }

    public String getMediaType() {
        return mediaType;
    }

    /**
     * Parses a request value such as {@code png}, {@code jpg} or {@code jpeg}, ignoring case.
     * A blank value means PNG, the long-standing default.
     */
    public static ThumbnailFormat parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return PNG;
        }
        switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "png":
                return PNG;
            case "jpg":
            case "jpeg":
                return JPEG;
            default:
                throw new IllegalArgumentException("format must be png or jpeg");
        }
    }
}
