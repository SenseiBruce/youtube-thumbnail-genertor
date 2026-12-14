package com.thumbnailgen.service;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads {@code *word*} markers in a title: the words between asterisks are drawn in an
 * accent colour. Markers can span several words, as in {@code *BIG WIN*}.
 */
public final class TitleHighlight {

    private final String plainText;
    private final List<Boolean> highlighted;

    private TitleHighlight(String plainText, List<Boolean> highlighted) {
        this.plainText = plainText;
        this.highlighted = highlighted;
    }

    /**
     * Strips the markers. Text with no asterisks comes back unchanged with nothing highlighted.
     * A marker that is never closed highlights to the end of the title.
     */
    public static TitleHighlight parse(String text) {
        if (text == null || text.indexOf('*') < 0) {
            return none(text);
        }
        String[] tokens = text.trim().split("\\s+");
        List<String> words = new ArrayList<>(tokens.length);
        List<Boolean> marks = new ArrayList<>(tokens.length);
        boolean inside = false;
        for (String token : tokens) {
            boolean opens = !inside && token.length() > 1 && token.startsWith("*");
            String word = opens ? token.substring(1) : token;
            boolean on = inside || opens;
            boolean closes = on && word.length() > 1 && word.endsWith("*");
            if (closes) {
                word = word.substring(0, word.length() - 1);
            }
            words.add(word);
            marks.add(on);
            inside = on && !closes;
        }
        return new TitleHighlight(String.join(" ", words), List.copyOf(marks));
    }

    public static TitleHighlight none(String text) {
        return new TitleHighlight(text, List.of());
    }

    /** The title without markers, as it is measured and drawn. */
    public String plainText() {
        return plainText;
    }

    public boolean hasHighlights() {
        return highlighted.contains(Boolean.TRUE);
    }

    /** Whether the word at {@code index} (counting words of {@link #plainText()}) is highlighted. */
    public boolean isHighlighted(int index) {
        return index >= 0 && index < highlighted.size() && highlighted.get(index);
    }
}
