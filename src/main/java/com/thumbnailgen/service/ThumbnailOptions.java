package com.thumbnailgen.service;

import java.util.Objects;

/**
 * Output choices for one generated thumbnail.
 *
 * @param format    image format to encode
 * @param cta       call-to-action text, or null for no CTA
 * @param fit       how the source image is fitted to the canvas
 * @param placement title placement key from {@link TextPlacement#PLACEMENTS}, or null to place it automatically
 */
public record ThumbnailOptions(ThumbnailFormat format, String cta, FitMode fit, String placement) {

    public ThumbnailOptions {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(fit, "fit");
    }

    /** PNG, the default CTA, cropping to fit, and automatic title placement. */
    public static ThumbnailOptions defaults() {
        return new ThumbnailOptions(ThumbnailFormat.PNG, ThumbnailTextRenderer.DEFAULT_CTA, FitMode.CROP, null);
    }

    public ThumbnailOptions withFormat(ThumbnailFormat newFormat) {
        return new ThumbnailOptions(newFormat, cta, fit, placement);
    }

    public ThumbnailOptions withCta(String newCta) {
        return new ThumbnailOptions(format, newCta, fit, placement);
    }

    public ThumbnailOptions withFit(FitMode newFit) {
        return new ThumbnailOptions(format, cta, newFit, placement);
    }

    public ThumbnailOptions withPlacement(String newPlacement) {
        return new ThumbnailOptions(format, cta, fit, newPlacement);
    }
}
