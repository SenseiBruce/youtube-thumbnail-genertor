package com.thumbnailgen.service;

/**
 * The video title and channel name YouTube prints under a thumbnail in the feed.
 *
 * @param videoTitle the video's title, or null to leave it out
 * @param channel    the channel name, or null to leave it out
 */
public record FeedCaption(String videoTitle, String channel) {

    /** Longest video title YouTube accepts. */
    public static final int MAX_VIDEO_TITLE_LENGTH = 100;
    /** Longest channel name accepted here. */
    public static final int MAX_CHANNEL_LENGTH = 100;

    /** No caption: the preview shows only the thumbnails and their size labels. */
    public static final FeedCaption NONE = new FeedCaption(null, null);

    /** Whether there is anything to print under the thumbnails. */
    public boolean isEmpty() {
        return videoTitle == null && channel == null;
    }

    /**
     * Trims both values and length-checks them. Blank values are left out, and when both are
     * blank this is {@link #NONE}.
     */
    public static FeedCaption parse(String videoTitle, String channel) {
        String title = clean(videoTitle, "videoTitle", MAX_VIDEO_TITLE_LENGTH);
        String name = clean(channel, "channel", MAX_CHANNEL_LENGTH);
        return title == null && name == null ? NONE : new FeedCaption(title, name);
    }

    private static String clean(String raw, String field, int maxLength) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().replaceAll("\\s+", " ");
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return value;
    }
}
