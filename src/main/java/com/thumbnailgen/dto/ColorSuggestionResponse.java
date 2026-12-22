package com.thumbnailgen.dto;

import java.util.List;

/**
 * A photo's main colours and title colours that stand out against them.
 *
 * @param palette     the photo's main colours, largest first
 * @param suggestions title fill and outline pairs, best first, ready to send as {@code color} and {@code outline}
 */
public record ColorSuggestionResponse(List<PaletteColor> palette, List<TitleColors> suggestions) {

    /**
     * One of the photo's main colours.
     *
     * @param color hex colour, like {@code #1A2B3C}
     * @param share how much of the photo it covers, in whole percent
     */
    public record PaletteColor(String color, int share) {
    }

    /**
     * A title colour suggestion.
     *
     * @param name     plain name of the colour, like {@code yellow}
     * @param color    title fill as hex
     * @param outline  outline as hex, black or white, whichever stands out against the fill
     * @param contrast contrast ratio of the fill against the photo's main colours, from 1 to 21
     */
    public record TitleColors(String name, String color, String outline, double contrast) {
    }
}
