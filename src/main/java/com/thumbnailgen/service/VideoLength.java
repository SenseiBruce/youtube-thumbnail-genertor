package com.thumbnailgen.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The video length printed on YouTube's corner badge, such as {@code 9:59} or {@code 1:02:03}.
 */
public final class VideoLength {

    /** Shown when no length is given. */
    public static final String DEFAULT = "12:34";

    private static final Pattern MINUTES_SECONDS = Pattern.compile("(\\d{1,2}):([0-5]\\d)");
    private static final Pattern HOURS_MINUTES_SECONDS = Pattern.compile("(\\d{1,2}):([0-5]\\d):([0-5]\\d)");

    private VideoLength() {
    }

    /**
     * Parses {@code m:ss}, {@code mm:ss} or {@code h:mm:ss} and returns it the way YouTube writes it,
     * without a leading zero on the first number ({@code 05:30} becomes {@code 5:30}).
     * A blank value means {@link #DEFAULT}.
     */
    public static String parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT;
        }
        String value = raw.trim();
        Matcher ms = MINUTES_SECONDS.matcher(value);
        if (ms.matches()) {
            return Integer.parseInt(ms.group(1)) + ":" + ms.group(2);
        }
        Matcher hms = HOURS_MINUTES_SECONDS.matcher(value);
        if (hms.matches()) {
            int hours = Integer.parseInt(hms.group(1));
            if (hours == 0) {
                return Integer.parseInt(hms.group(2)) + ":" + hms.group(3);
            }
            return hours + ":" + hms.group(2) + ":" + hms.group(3);
        }
        throw new IllegalArgumentException("duration must look like 9:59 or 1:02:03");
    }
}
