package com.thumbnailgen.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VideoLengthTest {

    @ParameterizedTest
    @CsvSource({
            "0:45, 0:45",
            "9:59, 9:59",
            "05:30, 5:30",
            "12:34, 12:34",
            "1:02:03, 1:02:03",
            "01:02:03, 1:02:03",
            "10:00:00, 10:00:00",
            "0:07:30, 7:30",
            "' 3:15 ', 3:15"
    })
    void parse_writesLengthTheWayYouTubeDoes(String raw, String expected) {
        assertEquals(expected, VideoLength.parse(raw));
    }

    @Test
    void parse_blankMeansDefault() {
        assertEquals(VideoLength.DEFAULT, VideoLength.parse(null));
        assertEquals(VideoLength.DEFAULT, VideoLength.parse("  "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"90", "1:5", "1:60", "123:00", "1:2:03", "1:02:60", "abc", "1:02:03:04", "-1:00"})
    void parse_rejectsAnythingElse(String raw) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> VideoLength.parse(raw));
        assertEquals("duration must look like 9:59 or 1:02:03", ex.getMessage());
    }
}
