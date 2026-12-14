package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleHighlightTest {

    @Test
    void parse_textWithoutAsterisksIsUntouched() {
        String title = "I  QUIT MY JOB";
        TitleHighlight parsed = TitleHighlight.parse(title);

        assertSame(title, parsed.plainText());
        assertFalse(parsed.hasHighlights());
    }

    @Test
    void parse_marksOneWord() {
        TitleHighlight parsed = TitleHighlight.parse("I QUIT MY *JOB*");

        assertEquals("I QUIT MY JOB", parsed.plainText());
        assertTrue(parsed.hasHighlights());
        assertFalse(parsed.isHighlighted(2));
        assertTrue(parsed.isHighlighted(3));
    }

    @Test
    void parse_marksARunOfWords() {
        TitleHighlight parsed = TitleHighlight.parse("THE *BIG WIN* TODAY");

        assertEquals("THE BIG WIN TODAY", parsed.plainText());
        assertFalse(parsed.isHighlighted(0));
        assertTrue(parsed.isHighlighted(1));
        assertTrue(parsed.isHighlighted(2));
        assertFalse(parsed.isHighlighted(3));
    }

    @Test
    void parse_unclosedMarkerRunsToTheEnd() {
        TitleHighlight parsed = TitleHighlight.parse("WAIT FOR *IT AT THE END");

        assertEquals("WAIT FOR IT AT THE END", parsed.plainText());
        assertTrue(parsed.isHighlighted(5));
        assertFalse(parsed.isHighlighted(1));
    }

    @Test
    void parse_leavesLoneAndTrailingAsterisksAlone() {
        TitleHighlight parsed = TitleHighlight.parse("TOP 5* HOTELS * RANKED");

        assertEquals("TOP 5* HOTELS * RANKED", parsed.plainText());
        assertFalse(parsed.hasHighlights());
    }

    @Test
    void isHighlighted_outOfRangeIsFalse() {
        TitleHighlight parsed = TitleHighlight.parse("*ONE*");

        assertTrue(parsed.isHighlighted(0));
        assertFalse(parsed.isHighlighted(-1));
        assertFalse(parsed.isHighlighted(1));
    }

    @Test
    void none_keepsTextAsIs() {
        TitleHighlight none = TitleHighlight.none("*CTA*");

        assertEquals("*CTA*", none.plainText());
        assertFalse(none.hasHighlights());
    }
}
