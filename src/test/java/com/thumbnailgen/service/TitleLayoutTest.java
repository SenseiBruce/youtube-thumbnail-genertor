package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TitleLayoutTest {

    @Test
    void splitInto_twoLinesBalancesWidths() {
        assertEquals(List.of("ONE TWO", "THREE FOUR"),
                TitleLayout.splitInto("ONE TWO THREE FOUR", 2, String::length));
    }

    @Test
    void splitInto_putsALongWordOnItsOwnLine() {
        assertEquals(List.of("UNBELIEVABLE", "CAKE HACK"),
                TitleLayout.splitInto("UNBELIEVABLE CAKE HACK", 2, String::length));
    }

    @Test
    void splitInto_threeLinesKeepsWordOrder() {
        assertEquals(List.of("THE BEST", "HOMEMADE", "PIZZA EVER"),
                TitleLayout.splitInto("THE BEST HOMEMADE PIZZA EVER", 3, String::length));
    }

    @Test
    void splitInto_tooFewWordsStaysOneLine() {
        assertEquals(List.of("WOW"), TitleLayout.splitInto("WOW", 2, String::length));
        assertEquals(List.of("BIG NEWS"), TitleLayout.splitInto("BIG NEWS", 3, String::length));
    }

    @Test
    void splitInto_oneLineReturnsTextUnchanged() {
        assertEquals(List.of("BIG NEWS"), TitleLayout.splitInto("BIG NEWS", 1, String::length));
    }

    @Test
    void splitInto_ignoresExtraSpaces() {
        assertEquals(List.of("BIG", "NEWS"), TitleLayout.splitInto("  BIG    NEWS ", 2, String::length));
    }
}
