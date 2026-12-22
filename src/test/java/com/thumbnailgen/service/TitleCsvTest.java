package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TitleCsvTest {

    @Test
    void parse_plainTitlesOnePerLine() {
        List<TitleCsv.Row> rows = TitleCsv.parse("Day 1 in Tokyo\nDay 2 in Kyoto\n");

        assertEquals(2, rows.size());
        assertEquals(new TitleCsv.Row(1, "Day 1 in Tokyo", null, null), rows.get(0));
        assertEquals(new TitleCsv.Row(2, "Day 2 in Kyoto", null, null), rows.get(1));
    }

    @Test
    void parse_positionalCtaAndStyle() {
        List<TitleCsv.Row> rows = TitleCsv.parse("I QUIT,PART 1,bold-yellow\nI'M BACK,,fun-cyan");

        assertEquals(new TitleCsv.Row(1, "I QUIT", "PART 1", "bold-yellow"), rows.get(0));
        assertEquals(new TitleCsv.Row(2, "I'M BACK", null, "fun-cyan"), rows.get(1));
    }

    @Test
    void parse_headerInAnyOrderAndCase() {
        List<TitleCsv.Row> rows = TitleCsv.parse("Style,Title\r\ncinematic-red,Episode 1\r\n,Episode 2\r\n");

        assertEquals(new TitleCsv.Row(2, "Episode 1", null, "cinematic-red"), rows.get(0));
        assertEquals(new TitleCsv.Row(3, "Episode 2", null, null), rows.get(1));
    }

    @Test
    void parse_quotedCellsKeepCommasQuotesAndLineBreaks() {
        List<TitleCsv.Row> rows = TitleCsv.parse(
                "title,cta\n\"Cheap, fast, good\",\"SAY \"\"HI\"\"\"\n\"Two\nlines\",x\nlast\n");

        assertEquals(new TitleCsv.Row(2, "Cheap, fast, good", "SAY \"HI\"", null), rows.get(0));
        assertEquals(new TitleCsv.Row(3, "Two\nlines", "x", null), rows.get(1));
        assertEquals(5, rows.get(2).line());
    }

    @Test
    void parse_skipsBlankLinesAndByteOrderMark() {
        List<TitleCsv.Row> rows = TitleCsv.parse("\uFEFFtitle\n\nOne\n , \nTwo");

        assertEquals(2, rows.size());
        assertEquals("One", rows.get(0).title());
        assertEquals("Two", rows.get(1).title());
    }

    @Test
    void parse_trimsCells() {
        TitleCsv.Row row = TitleCsv.parse("  Hello world  ,  WATCH  ").get(0);

        assertEquals("Hello world", row.title());
        assertEquals("WATCH", row.cta());
        assertNull(row.style());
    }

    @Test
    void parse_rejectsEmptyTitleNamingTheLine() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> TitleCsv.parse("title,cta\nOne,A\n,B\n"));
        assertEquals("line 3: title is empty", ex.getMessage());
    }

    @Test
    void parse_rejectsLongTitle() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> TitleCsv.parse("ok\n" + "x".repeat(101)));
        assertEquals("line 2: title is over 100 characters", ex.getMessage());
    }

    @Test
    void parse_rejectsNoTitlesAndTooMany() {
        assertEquals("csv has no titles",
                assertThrows(IllegalArgumentException.class, () -> TitleCsv.parse("title\n\n")).getMessage());
        assertEquals("csv has no titles",
                assertThrows(IllegalArgumentException.class, () -> TitleCsv.parse(null)).getMessage());
        StringBuilder many = new StringBuilder();
        for (int i = 1; i <= 26; i++) {
            many.append("Title ").append(i).append('\n');
        }
        assertEquals("csv has 26 titles; a batch makes at most 25",
                assertThrows(IllegalArgumentException.class, () -> TitleCsv.parse(many.toString())).getMessage());
        assertEquals(25, TitleCsv.parse(many.substring(0, many.lastIndexOf("Title 26"))).size());
    }

    @Test
    void parse_rejectsUnknownOrRepeatedColumns() {
        assertEquals("unknown column 'thumbnail'; use title, cta and style",
                assertThrows(IllegalArgumentException.class,
                        () -> TitleCsv.parse("title,thumbnail\nA,b")).getMessage());
        assertEquals("column 'cta' appears twice",
                assertThrows(IllegalArgumentException.class,
                        () -> TitleCsv.parse("title,cta,CTA\nA,b,c")).getMessage());
    }

    @Test
    void parse_rejectsTooManyCellsWithoutHeader() {
        assertEquals("line 1 has more than 3 cells; columns are title, cta, style",
                assertThrows(IllegalArgumentException.class, () -> TitleCsv.parse("a,b,c,d")).getMessage());
    }

    @Test
    void parse_rejectsUnclosedQuote() {
        assertEquals("line 2 has a quote that is never closed",
                assertThrows(IllegalArgumentException.class, () -> TitleCsv.parse("ok\n\"never")).getMessage());
    }
}
