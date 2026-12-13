package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ThumbnailFormatTest {

    @Test
    void parse_defaultsToPngWhenBlank() {
        assertEquals(ThumbnailFormat.PNG, ThumbnailFormat.parse(null));
        assertEquals(ThumbnailFormat.PNG, ThumbnailFormat.parse(" "));
    }

    @Test
    void parse_acceptsNamesInAnyCase() {
        assertEquals(ThumbnailFormat.PNG, ThumbnailFormat.parse("PNG"));
        assertEquals(ThumbnailFormat.JPEG, ThumbnailFormat.parse("jpg"));
        assertEquals(ThumbnailFormat.JPEG, ThumbnailFormat.parse(" JPEG "));
    }

    @Test
    void parse_rejectsOtherFormats() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ThumbnailFormat.parse("gif"));
        assertEquals("format must be png or jpeg", ex.getMessage());
    }

    @Test
    void mediaTypesAndExtensions() {
        assertEquals("image/png", ThumbnailFormat.PNG.getMediaType());
        assertEquals("image/jpeg", ThumbnailFormat.JPEG.getMediaType());
        assertEquals("jpg", ThumbnailFormat.JPEG.getFileExtension());
    }
}
