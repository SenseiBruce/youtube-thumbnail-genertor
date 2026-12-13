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

    private TitleLayout() {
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
