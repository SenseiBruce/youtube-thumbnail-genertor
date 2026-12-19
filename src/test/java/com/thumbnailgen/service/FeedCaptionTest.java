package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeedCaptionTest {

    @Test
    void parse_trimsAndSquashesSpaces() {
        FeedCaption caption = FeedCaption.parse("  I quit my job   to  make videos ", " My Channel ");

        assertEquals("I quit my job to make videos", caption.videoTitle());
        assertEquals("My Channel", caption.channel());
        assertFalse(caption.isEmpty());
    }

    @Test
    void parse_blankValuesAreLeftOut() {
        assertSame(FeedCaption.NONE, FeedCaption.parse(null, "  "));
        assertTrue(FeedCaption.NONE.isEmpty());

        FeedCaption titleOnly = FeedCaption.parse("Day one", "");
        assertEquals("Day one", titleOnly.videoTitle());
        assertNull(titleOnly.channel());

        FeedCaption channelOnly = FeedCaption.parse(" ", "My Channel");
        assertNull(channelOnly.videoTitle());
        assertEquals("My Channel", channelOnly.channel());
    }

    @Test
    void parse_acceptsAHundredCharacterTitle() {
        String title = "x".repeat(FeedCaption.MAX_VIDEO_TITLE_LENGTH);

        assertEquals(title, FeedCaption.parse(title, null).videoTitle());
    }

    @Test
    void parse_rejectsTooLongValuesNamingTheField() {
        IllegalArgumentException title = assertThrows(IllegalArgumentException.class,
                () -> FeedCaption.parse("x".repeat(101), null));
        assertEquals("videoTitle must be at most 100 characters", title.getMessage());

        IllegalArgumentException channel = assertThrows(IllegalArgumentException.class,
                () -> FeedCaption.parse(null, "x".repeat(101)));
        assertEquals("channel must be at most 100 characters", channel.getMessage());
    }
}
