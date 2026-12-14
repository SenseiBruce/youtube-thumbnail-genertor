package com.thumbnailgen.service;

import java.util.Objects;

/**
 * Output choices for one generated thumbnail.
 *
 * @param format    image format to encode
 * @param cta       call-to-action text, or null for no CTA
 * @param fit       how the source image is fitted to the canvas
 * @param placement title placement key from {@link TextPlacement#PLACEMENTS}, or null to place it automatically
 * @param logo      channel logo to stamp in the clearest corner, or null for no logo
 */
public record ThumbnailOptions(ThumbnailFormat format, String cta, FitMode fit, String placement, ChannelLogo logo) {

    public ThumbnailOptions {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(fit, "fit");
    }

    /** PNG, the default CTA, cropping to fit, automatic title placement and no logo. */
    public static ThumbnailOptions defaults() {
        return new ThumbnailOptions(ThumbnailFormat.PNG, ThumbnailTextRenderer.DEFAULT_CTA, FitMode.CROP, null, null);
    }

    public ThumbnailOptions withFormat(ThumbnailFormat newFormat) {
        return new ThumbnailOptions(newFormat, cta, fit, placement, logo);
    }

    public ThumbnailOptions withCta(String newCta) {
        return new ThumbnailOptions(format, newCta, fit, placement, logo);
    }

    public ThumbnailOptions withFit(FitMode newFit) {
        return new ThumbnailOptions(format, cta, newFit, placement, logo);
    }

    public ThumbnailOptions withPlacement(String newPlacement) {
        return new ThumbnailOptions(format, cta, fit, newPlacement, logo);
    }

    public ThumbnailOptions withLogo(ChannelLogo newLogo) {
        return new ThumbnailOptions(format, cta, fit, placement, newLogo);
    }
}
