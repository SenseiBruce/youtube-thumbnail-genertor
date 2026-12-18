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
 * @param style     title colours and font from a style preset, or null for the automatic colours
 * @param pop       whether to make the photo's colours bolder and its contrast stronger
 */
public record ThumbnailOptions(
        ThumbnailFormat format, String cta, FitMode fit, String placement, ChannelLogo logo, TitleStyle style,
        boolean pop) {

    public ThumbnailOptions {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(fit, "fit");
    }

    /**
     * PNG, the default CTA, cropping to fit, automatic title placement, no logo, automatic colours and the
     * photo's own colours.
     */
    public static ThumbnailOptions defaults() {
        return new ThumbnailOptions(
                ThumbnailFormat.PNG, ThumbnailTextRenderer.DEFAULT_CTA, FitMode.CROP, null, null, null, false);
    }

    public ThumbnailOptions withFormat(ThumbnailFormat newFormat) {
        return new ThumbnailOptions(newFormat, cta, fit, placement, logo, style, pop);
    }

    public ThumbnailOptions withCta(String newCta) {
        return new ThumbnailOptions(format, newCta, fit, placement, logo, style, pop);
    }

    public ThumbnailOptions withFit(FitMode newFit) {
        return new ThumbnailOptions(format, cta, newFit, placement, logo, style, pop);
    }

    public ThumbnailOptions withPlacement(String newPlacement) {
        return new ThumbnailOptions(format, cta, fit, newPlacement, logo, style, pop);
    }

    public ThumbnailOptions withLogo(ChannelLogo newLogo) {
        return new ThumbnailOptions(format, cta, fit, placement, newLogo, style, pop);
    }

    public ThumbnailOptions withStyle(TitleStyle newStyle) {
        return new ThumbnailOptions(format, cta, fit, placement, logo, newStyle, pop);
    }

    public ThumbnailOptions withPop(boolean newPop) {
        return new ThumbnailOptions(format, cta, fit, placement, logo, style, newPop);
    }
}
