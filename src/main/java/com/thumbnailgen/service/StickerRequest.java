package com.thumbnailgen.service;

/**
 * Stickers to add to a thumbnail, as sent in a request. Every field may be null or blank.
 *
 * @param badge       corner badge text, like {@code NEW} or {@code PART 2}
 * @param badgeCorner {@code top-left} (default), {@code top-right} or {@code bottom-left}
 * @param badgeColor  badge fill as hex, red by default
 * @param arrow       {@code x,y}: the spot, in the image's pixels, an arrow points at
 * @param circle      {@code x,y,r}: the centre and radius, in the image's pixels, of a ring
 * @param color       arrow and ring colour as hex, red by default
 */
public record StickerRequest(
        String badge, String badgeCorner, String badgeColor, String arrow, String circle, String color) {

    /** Whether the request asks for no sticker at all. */
    public boolean isEmpty() {
        return isBlank(badge) && isBlank(arrow) && isBlank(circle);
    }

    static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
