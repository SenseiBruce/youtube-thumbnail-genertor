package com.thumbnailgen.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Pure line-breaking math for thumbnail titles.
 */
public final class TitleLayout {

    /** Most lines a main title is broken into. */
    public static final int MAX_TITLE_LINES = 3;

    /**
     * Most words a title can have and still be wrapped. Break points are searched
     * exhaustively, so longer text is left on one line rather than tying up the request.
     */
    public static final int MAX_WRAP_WORDS = 30;

    /** Marks a line that was shortened to fit. */
    public static final String ELLIPSIS = "...";

    private TitleLayout() {
    }

    /**
     * Returns {@code line} unchanged when it is at most {@code maxWidth} wide. Otherwise drops
     * whole words from the end, then letters if one word is still too wide, and adds
     * {@link #ELLIPSIS}, so the result fits. Returns the ellipsis alone when nothing else fits.
     */
    public static String shortenToWidth(String line, int maxWidth, ToIntFunction<String> width) {
        if (width.applyAsInt(line) <= maxWidth) {
            return line;
        }
        String kept = line.trim();
        while (kept.contains(" ") && width.applyAsInt(kept + ELLIPSIS) > maxWidth) {
            kept = kept.substring(0, kept.lastIndexOf(' ')).trim();
        }
        while (!kept.isEmpty() && width.applyAsInt(kept + ELLIPSIS) > maxWidth) {
            kept = kept.substring(0, kept.length() - 1).trim();
        }
        return kept + ELLIPSIS;
    }

    /**
     * Lays {@code text} out on at most {@code maxLines} lines no wider than {@code maxWidth}.
     * Uses the whole text when it fits; otherwise keeps as many leading words as fit and ends
     * with {@link #ELLIPSIS}. A single word too wide for a line is cut letter by letter.
     */
    public static List<String> fitWithEllipsis(String text, int maxLines, int maxWidth,
                                               ToIntFunction<String> width) {
        String[] words = text.trim().split("\\s+");
        int start = Math.min(words.length, MAX_WRAP_WORDS);
        for (int kept = start; kept >= 1; kept--) {
            String candidate = String.join(" ", Arrays.copyOfRange(words, 0, kept))
                    + (kept < words.length ? ELLIPSIS : "");
            for (int lines = 1; lines <= maxLines; lines++) {
                List<String> laidOut = lines == 1 ? List.of(candidate) : splitInto(candidate, lines, width);
                if (laidOut.size() == lines && widest(laidOut, width) <= maxWidth) {
                    return laidOut;
                }
            }
        }
        return List.of(shortenToWidth(words[0], maxWidth, width));
    }

    private static int widest(List<String> lines, ToIntFunction<String> width) {
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, width.applyAsInt(line));
        }
        return widest;
    }

    /**
     * Breaks {@code text} at spaces into exactly {@code lineCount} lines whose widest line is as
     * narrow as possible, measuring with {@code width}. Returns one line holding the whole text
     * when it has fewer words than {@code lineCount} or more than {@link #MAX_WRAP_WORDS}.
     */
    public static List<String> splitInto(String text, int lineCount, ToIntFunction<String> width) {
        String[] words = text.trim().split("\\s+");
        if (lineCount < 2 || words.length < lineCount || words.length > MAX_WRAP_WORDS) {
            return List.of(text);
        }
        Best best = new Best();
        search(words, 0, lineCount, new ArrayList<>(), 0, width, best);
        return best.lines;
    }

    private static void search(String[] words, int from, int linesLeft, List<String> soFar, int widestSoFar,
                               ToIntFunction<String> width, Best best) {
        if (widestSoFar >= best.widest) {
            return;
        }
        if (linesLeft == 1) {
            String last = String.join(" ", Arrays.copyOfRange(words, from, words.length));
            int widest = Math.max(widestSoFar, width.applyAsInt(last));
            if (widest < best.widest) {
                List<String> lines = new ArrayList<>(soFar);
                lines.add(last);
                best.widest = widest;
                best.lines = List.copyOf(lines);
            }
            return;
        }
        for (int end = from + 1; end <= words.length - (linesLeft - 1); end++) {
            String line = String.join(" ", Arrays.copyOfRange(words, from, end));
            soFar.add(line);
            search(words, end, linesLeft - 1, soFar, Math.max(widestSoFar, width.applyAsInt(line)), width, best);
            soFar.remove(soFar.size() - 1);
        }
    }

    private static final class Best {
        private int widest = Integer.MAX_VALUE;
        private List<String> lines;
    }
}
