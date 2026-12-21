package com.thumbnailgen.controller;

import com.thumbnailgen.service.FeedCaption;
import com.thumbnailgen.service.PreviewTheme;
import com.thumbnailgen.service.ThumbnailPreviewService;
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

@WebMvcTest(ThumbnailPreviewController.class)
class ThumbnailPreviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ThumbnailPreviewService previewService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "thumb.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void preview_defaultsToDarkTheme() throws Exception {
        when(previewService.renderPreview(any(), eq(PreviewTheme.DARK), eq("12:34"), eq(FeedCaption.NONE))).thenReturn(new byte[]{9, 8});

        mockMvc.perform(multipart("/api/thumbnail/preview").file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"thumbnail-preview.png\""))
                .andExpect(content().bytes(new byte[]{9, 8}));
    }

    @Test
    void preview_passesLightTheme() throws Exception {
        when(previewService.renderPreview(any(), eq(PreviewTheme.LIGHT), eq("12:34"), eq(FeedCaption.NONE))).thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/preview").file(file).param("theme", "Light"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void preview_passesVideoLengthForBadge() throws Exception {
        when(previewService.renderPreview(any(), eq(PreviewTheme.DARK), eq("1:02:03"), eq(FeedCaption.NONE))).thenReturn(new byte[]{5});

        mockMvc.perform(multipart("/api/thumbnail/preview").file(file).param("duration", "01:02:03"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{5}));
    }

    @Test
    void preview_passesVideoTitleAndChannel() throws Exception {
        when(previewService.renderPreview(any(), eq(PreviewTheme.DARK), eq("12:34"),
                eq(new FeedCaption("I quit my job", "My Channel")))).thenReturn(new byte[]{4});

        mockMvc.perform(multipart("/api/thumbnail/preview").file(file)
                        .param("videoTitle", " I quit my job ")
                        .param("channel", "My Channel"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{4}));
    }

    @Test
    void preview_tooLongVideoTitleIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/preview").file(file).param("videoTitle", "x".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("videoTitle must be at most 100 characters"));
        verifyNoInteractions(previewService);
    }

    @Test
    void preview_badDurationIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/preview").file(file).param("duration", "90 minutes"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("duration must look like 9:59 or 1:02:03"));
        verifyNoInteractions(previewService);
    }

    @Test
    void preview_unknownThemeIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/preview").file(file).param("theme", "sepia"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(previewService);
    }

    @Test
    void preview_emptyFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "thumb.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/preview").file(empty))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(previewService);
    }

    @Test
    void preview_missingFileIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/preview").param("theme", "dark"))
                .andExpect(status().isBadRequest());
    }
}
