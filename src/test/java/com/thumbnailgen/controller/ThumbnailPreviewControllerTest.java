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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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

    @Test
    void compare_passesFilesInOrderWithOptions() throws Exception {
        MockMultipartFile a = new MockMultipartFile("files", "a.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1});
        MockMultipartFile b = new MockMultipartFile("files", "b.png", MediaType.IMAGE_PNG_VALUE, new byte[]{2});
        MockMultipartFile c = new MockMultipartFile("files", "c.png", MediaType.IMAGE_PNG_VALUE, new byte[]{3});
        when(previewService.renderComparison(
                argThat((List<byte[]> l) -> l.size() == 3 && l.get(0)[0] == 1 && l.get(1)[0] == 2 && l.get(2)[0] == 3),
                eq(PreviewTheme.LIGHT), eq("8:15"), eq(new FeedCaption("I quit my job", "My Channel"))))
                .thenReturn(new byte[]{6, 6});

        mockMvc.perform(multipart("/api/thumbnail/compare").file(a).file(b).file(c)
                        .param("theme", "light")
                        .param("duration", "8:15")
                        .param("videoTitle", "I quit my job")
                        .param("channel", "My Channel"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"thumbnail-compare.png\""))
                .andExpect(content().bytes(new byte[]{6, 6}));
    }

    @Test
    void compare_oneFileIsBadRequest() throws Exception {
        MockMultipartFile a = new MockMultipartFile("files", "a.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1});

        mockMvc.perform(multipart("/api/thumbnail/compare").file(a))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("send 2 to 3 thumbnails to compare as files"));
        verifyNoInteractions(previewService);
    }

    @Test
    void compare_fourFilesIsBadRequest() throws Exception {
        MockMultipartFile a = new MockMultipartFile("files", "a.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1});

        mockMvc.perform(multipart("/api/thumbnail/compare").file(a).file(a).file(a).file(a))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(previewService);
    }

    @Test
    void compare_missingFilesIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/compare").param("theme", "dark"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(previewService);
    }
}
