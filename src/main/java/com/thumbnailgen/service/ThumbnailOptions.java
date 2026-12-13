package com.thumbnailgen.service;

import java.util.Objects;

/**
 * Output choices for one generated thumbnail.
 *
 * @param format image format to encode
 * @param cta    call-to-action text, or null for no CTA
 * @param fit    how the source image is fitted to the canvas
 */
public record ThumbnailOptions(ThumbnailFormat format, String cta, FitMode fit) {

    public ThumbnailOptions {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(fit, "fit");
    }

    /** PNG, the default CTA, and cropping to fit. */
    public static ThumbnailOptions defaults() {
        return new ThumbnailOptions(ThumbnailFormat.PNG, ThumbnailTextRenderer.DEFAULT_CTA, FitMode.CROP);
    }

    public ThumbnailOptions withFormat(ThumbnailFormat newFormat) {
        return new ThumbnailOptions(newFormat, cta, fit);
    }

    public ThumbnailOptions withCta(String newCta) {
        return new ThumbnailOptions(format, newCta, fit);
    }

    public ThumbnailOptions withFit(FitMode newFit) {
        return new ThumbnailOptions(format, cta, newFit);
    }
}
