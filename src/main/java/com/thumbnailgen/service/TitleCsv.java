package com.thumbnailgen.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads the titles for a batch of thumbnails from CSV: one row per thumbnail, with a title and
 * optionally a call-to-action and a style preset. The first row may be a header naming the
 * columns ({@code title}, {@code cta}, {@code style}, in any order); it counts as a header when one
 * of its cells is {@code title}. Without one the columns are title, cta, style in that order. Quoted cells may hold commas, quotes ({@code ""}) and line
 * breaks, as spreadsheets write them.
 */
public final class TitleCsv {

    /** Most thumbnails one batch makes. */
    public static final int MAX_ROWS = 25;
    /** Column names a header row may use. */
    public static final List<String> COLUMNS = List.of("title", "cta", "style");

    /**
     * One thumbnail to make.
     *
     * @param line  line of the CSV the row starts on, for error messages
     * @param title the title, trimmed
     * @param cta   the row's call-to-action, or null when the cell is missing or empty
     * @param style the row's style preset id, or null when the cell is missing or empty
     */
    public record Row(int line, String title, String cta, String style) {
    }

    private TitleCsv() {
    }

    public static List<Row> parse(String csv) {
        List<Record> records = split(csv == null ? "" : stripBom(csv));
        int[] columns = {0, 1, 2};
        int first = 0;
        if (!records.isEmpty() && isHeader(records.get(0))) {
            columns = mapHeader(records.get(0));
            first = 1;
        }
        List<Row> rows = new ArrayList<>();
        for (int i = first; i < records.size(); i++) {
            Record record = records.get(i);
            if (record.isBlank()) {
                continue;
            }
            if (first == 0 && record.cells.size() > COLUMNS.size()) {
                throw new IllegalArgumentException("line " + record.line
                        + " has more than 3 cells; columns are title, cta, style");
            }
            String title = cell(record, columns[0]);
            if (title == null) {
                throw new IllegalArgumentException("line " + record.line + ": title is empty");
            }
            if (title.length() > TitleValidator.MAX_LENGTH) {
                throw new IllegalArgumentException("line " + record.line + ": title is over "
                        + TitleValidator.MAX_LENGTH + " characters");
            }
            rows.add(new Row(record.line, title, cell(record, columns[1]), cell(record, columns[2])));
        }
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("csv has no titles");
        }
        if (rows.size() > MAX_ROWS) {
            throw new IllegalArgumentException(
                    "csv has " + rows.size() + " titles; a batch makes at most " + MAX_ROWS);
        }
        return List.copyOf(rows);
    }

    /** The first row is a header when one of its cells is the word {@code title}. */
    private static boolean isHeader(Record record) {
        for (String c : record.cells) {
            if ("title".equals(c.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /** Index of each of title, cta, style in the header, or -1 when it has no such column. */
    private static int[] mapHeader(Record header) {
        int[] columns = {-1, -1, -1};
        for (int i = 0; i < header.cells.size(); i++) {
            String name = header.cells.get(i).trim().toLowerCase(Locale.ROOT);
            if (name.isEmpty()) {
                continue;
            }
            int known = COLUMNS.indexOf(name);
            if (known < 0) {
                throw new IllegalArgumentException("unknown column '" + header.cells.get(i).trim()
                        + "'; use title, cta and style");
            }
            if (columns[known] >= 0) {
                throw new IllegalArgumentException("column '" + name + "' appears twice");
            }
            columns[known] = i;
        }
        return columns;
    }

    private static String cell(Record record, int column) {
        if (column < 0 || column >= record.cells.size()) {
            return null;
        }
        String value = record.cells.get(column).trim();
        return value.isEmpty() ? null : value;
    }

    private static String stripBom(String csv) {
        return csv.startsWith("\uFEFF") ? csv.substring(1) : csv;
    }

    /** Splits CSV text into records of cells, keeping the line each record starts on. */
    static List<Record> split(String csv) {
        List<Record> records = new ArrayList<>();
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        int line = 1;
        int recordLine = 1;
        for (int i = 0; i < csv.length(); i++) {
            char c = csv.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    cell.append(c);
                }
            } else if (c == '"' && cell.toString().isBlank()) {
                cell.setLength(0);
                quoted = true;
            } else if (c == ',') {
                cells.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                    i++;
                }
                cells.add(cell.toString());
                records.add(new Record(recordLine, cells));
                cells = new ArrayList<>();
                cell.setLength(0);
                line++;
                recordLine = line;
            } else {
                cell.append(c);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("line " + recordLine + " has a quote that is never closed");
        }
        if (cell.length() > 0 || !cells.isEmpty()) {
            cells.add(cell.toString());
            records.add(new Record(recordLine, cells));
        }
        return records;
    }

    static final class Record {
        private final int line;
        private final List<String> cells;

        Record(int line, List<String> cells) {
            this.line = line;
            this.cells = cells;
        }

        int line() {
            return line;
        }

        List<String> cells() {
            return cells;
        }

        private boolean isBlank() {
            for (String c : cells) {
                if (!c.isBlank()) {
                    return false;
                }
            }
            return true;
        }
    }
}
