package com.thumbnailgen.controller;

import com.thumbnailgen.service.SplitLayout;
import com.thumbnailgen.service.SplitThumbnailService;
import com.thumbnailgen.service.ThumbnailFormat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SplitThumbnailController.class)
class SplitThumbnailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SplitThumbnailService splitThumbnailService;

    private final MockMultipartFile left = new MockMultipartFile(
            "left", "before.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});
    private final MockMultipartFile right = new MockMultipartFile(
            "right", "after.png", MediaType.IMAGE_PNG_VALUE, new byte[]{4, 5, 6});

    @Test
    void split_passesEveryFieldAndReturnsPng() throws Exception {
        when(splitThumbnailService.split(eq(new byte[]{1, 2, 3}), eq(new byte[]{4, 5, 6}),
                eq(SplitLayout.Divider.STRAIGHT), eq("before"), eq("after"), eq(true), eq(ThumbnailFormat.PNG)))
                .thenReturn(new byte[]{9});

        mockMvc.perform(multipart("/api/thumbnail/split").file(left).file(right)
                        .param("leftLabel", "before").param("rightLabel", "after")
                        .param("vs", "true").param("divider", "straight"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail-split.png\""))
                .andExpect(content().bytes(new byte[]{9}));
    }

    @Test
    void split_defaultsToDiagonalWithoutVsAndCanReturnJpeg() throws Exception {
        when(splitThumbnailService.split(any(), any(), eq(SplitLayout.Divider.DIAGONAL), any(), any(),
                eq(false), eq(ThumbnailFormat.JPEG))).thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/split").file(left).file(right).param("format", "jpeg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail-split.jpg\""))
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void split_badDividerIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/split").file(left).file(right).param("divider", "zigzag"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("divider must be straight or diagonal"));
        verifyNoInteractions(splitThumbnailService);
    }

    @Test
    void split_badFormatIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/split").file(left).file(right).param("format", "gif"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(splitThumbnailService);
    }

    @Test
    void split_emptyPhotoIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("right", "after.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/split").file(left).file(empty))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("right photo must not be empty"));
        verifyNoInteractions(splitThumbnailService);
    }

    @Test
    void split_missingPhotoIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/split").file(left))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(splitThumbnailService);
    }
}
