package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.util.Collections;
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
    void splitInto_wrapsUpToTheWordCap() {
        String thirty = String.join(" ", Collections.nCopies(TitleLayout.MAX_WRAP_WORDS, "AB"));
        assertEquals(3, TitleLayout.splitInto(thirty, 3, String::length).size());
    }

    @Test
    void splitInto_leavesVeryLongTextOnOneLine() {
        String longText = String.join(" ", Collections.nCopies(5000, "AB"));
        assertEquals(List.of(longText), TitleLayout.splitInto(longText, 3, String::length));
    }

    @Test
    void fitWithEllipsis_keepsWholeTextWhenItFits() {
        assertEquals(List.of("BIG NEWS TODAY"), TitleLayout.fitWithEllipsis("BIG NEWS TODAY", 3, 20, String::length));
    }

    @Test
    void fitWithEllipsis_wrapsBeforeCuttingWords() {
        assertEquals(List.of("BIG NEWS", "TODAY"), TitleLayout.fitWithEllipsis("BIG NEWS TODAY", 3, 8, String::length));
    }

    @Test
    void fitWithEllipsis_dropsWordsFromTheEndOnlyOnce() {
        List<String> lines = TitleLayout.fitWithEllipsis(
                "ONE TWO THREE FOUR FIVE SIX SEVEN EIGHT NINE TEN", 2, 12, String::length);

        assertEquals(List.of("ONE TWO", "THREE..."), lines);
    }

    @Test
    void fitWithEllipsis_cutsOneLongWord() {
        assertEquals(List.of("SUPERCA..."), TitleLayout.fitWithEllipsis("SUPERCALIFRAGILISTIC DAY", 3, 10, String::length));
    }

    @Test
    void shortenToWidth_keepsLineThatFits() {
        assertEquals("BIG NEWS", TitleLayout.shortenToWidth("BIG NEWS", 8, String::length));
    }

    @Test
    void shortenToWidth_dropsWholeWordsFirst() {
        assertEquals("THE BEST...", TitleLayout.shortenToWidth("THE BEST PIZZA EVER", 12, String::length));
    }

    @Test
    void shortenToWidth_cutsLettersOfOneLongWord() {
        assertEquals("SUPERCA...", TitleLayout.shortenToWidth("SUPERCALIFRAGILISTIC", 10, String::length));
    }

    @Test
    void shortenToWidth_returnsEllipsisWhenNothingElseFits() {
        assertEquals("...", TitleLayout.shortenToWidth("WOW", 2, String::length));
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
