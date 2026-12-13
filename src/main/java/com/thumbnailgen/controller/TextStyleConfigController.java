package com.thumbnailgen.controller;

import com.thumbnailgen.dto.CtaFontResponse;
import com.thumbnailgen.dto.CtaShadowOffsetResponse;
import com.thumbnailgen.dto.CtaStrokeWidthResponse;
import com.thumbnailgen.dto.DefaultCtaResponse;
import com.thumbnailgen.dto.FontShrinkStepResponse;
import com.thumbnailgen.dto.MinFontSizeResponse;
import com.thumbnailgen.dto.OverlayAlphaResponse;
import com.thumbnailgen.dto.OverlayThresholdResponse;
import com.thumbnailgen.dto.ShadowOffsetResponse;
import com.thumbnailgen.dto.TitleFontResponse;
import com.thumbnailgen.dto.TitleShadowOffsetResponse;
import com.thumbnailgen.dto.TitleStrokeResponse;
import com.thumbnailgen.service.ThumbnailTextRenderer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only font, stroke, shadow and overlay settings used when drawing title and CTA text.
 */
@RestController
@RequestMapping("/api")
public class TextStyleConfigController {

    /** Impact font used for main thumbnail titles. */
    @GetMapping("/title-font")
    public TitleFontResponse titleFont() {
        return new TitleFontResponse(ThumbnailTextRenderer.TITLE_FONT);
    }

    /** Arial font used for CTA overlays. */
    @GetMapping("/cta-font")
    public CtaFontResponse ctaFont() {
        return new CtaFontResponse(ThumbnailTextRenderer.CTA_FONT);
    }

    /** Default CTA overlay string. */
    @GetMapping("/default-cta")
    public DefaultCtaResponse defaultCta() {
        return new DefaultCtaResponse(ThumbnailTextRenderer.DEFAULT_CTA);
    }

    /** Drop-shadow offsets for title and CTA text. */
    @GetMapping("/shadow-offset")
    public ShadowOffsetResponse shadowOffset() {
        return new ShadowOffsetResponse(
                ThumbnailTextRenderer.TITLE_SHADOW_OFFSET,
                ThumbnailTextRenderer.CTA_SHADOW_OFFSET);
    }

    /** Main title drop-shadow offset. */
    @GetMapping("/title-shadow-offset")
    public TitleShadowOffsetResponse titleShadowOffset() {
        return new TitleShadowOffsetResponse(ThumbnailTextRenderer.TITLE_SHADOW_OFFSET);
    }

    /** CTA drop-shadow offset. */
    @GetMapping("/cta-shadow-offset")
    public CtaShadowOffsetResponse ctaShadowOffset() {
        return new CtaShadowOffsetResponse(ThumbnailTextRenderer.CTA_SHADOW_OFFSET);
    }

    /** Outline stroke widths for title and CTA text. */
    @GetMapping("/title-stroke")
    public TitleStrokeResponse titleStroke() {
        return new TitleStrokeResponse(
                ThumbnailTextRenderer.TITLE_STROKE_WIDTH,
                ThumbnailTextRenderer.CTA_STROKE_WIDTH);
    }

    /** CTA outline stroke width. */
    @GetMapping("/cta-stroke-width")
    public CtaStrokeWidthResponse ctaStrokeWidth() {
        return new CtaStrokeWidthResponse(ThumbnailTextRenderer.CTA_STROKE_WIDTH);
    }

    /** Step used when shrinking title text to fit a region. */
    @GetMapping("/font-shrink-step")
    public FontShrinkStepResponse fontShrinkStep() {
        return new FontShrinkStepResponse(ThumbnailTextRenderer.FONT_SHRINK_STEP);
    }

    /** Shrink floor used when fitting title text into a region. */
    @GetMapping("/min-font-size")
    public MinFontSizeResponse minFontSize() {
        return new MinFontSizeResponse(ThumbnailTextRenderer.MIN_FONT_SIZE);
    }

    /** Ending alpha of the title-area gradient overlay. */
    @GetMapping("/overlay-alpha")
    public OverlayAlphaResponse overlayAlpha() {
        return new OverlayAlphaResponse(ThumbnailTextRenderer.OVERLAY_END_ALPHA);
    }

    /** Brightness-variance cutoff above which a title overlay is drawn. */
    @GetMapping("/overlay-threshold")
    public OverlayThresholdResponse overlayThreshold() {
        return new OverlayThresholdResponse(ThumbnailTextRenderer.OVERLAY_VARIANCE_THRESHOLD);
    }
}
