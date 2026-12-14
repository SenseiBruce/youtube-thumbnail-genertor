package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ThumbnailOptionsTest {

    @Test
    void defaults_arePngWithDefaultCtaAndCrop() {
        ThumbnailOptions options = ThumbnailOptions.defaults();
        assertEquals(ThumbnailFormat.PNG, options.format());
        assertEquals(ThumbnailTextRenderer.DEFAULT_CTA, options.cta());
        assertEquals(FitMode.CROP, options.fit());
        assertNull(options.placement());
    }

    @Test
    void withers_changeOnlyTheirOwnField() {
        ThumbnailOptions options = ThumbnailOptions.defaults()
                .withFormat(ThumbnailFormat.JPEG)
                .withCta(null)
                .withFit(FitMode.PAD)
                .withPlacement("left");
        assertEquals(ThumbnailFormat.JPEG, options.format());
        assertNull(options.cta());
        assertEquals(FitMode.PAD, options.fit());
        assertEquals("left", options.placement());
        assertEquals(ThumbnailOptions.defaults(), ThumbnailOptions.defaults());
    }

    @Test
    void missingFormatOrFit_isRejected() {
        assertThrows(NullPointerException.class, () -> ThumbnailOptions.defaults().withFormat(null));
        assertThrows(NullPointerException.class, () -> ThumbnailOptions.defaults().withFit(null));
    }
}
