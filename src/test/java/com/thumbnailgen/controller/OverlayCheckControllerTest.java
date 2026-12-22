package com.thumbnailgen.controller;

import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.OverlayCheckService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OverlayCheckController.class)
class OverlayCheckControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OverlayCheckService overlayCheckService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "thumbnail.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void overlayCheck_returnsInlinePngWithDefaultLengthAndCrop() throws Exception {
        when(overlayCheckService.render(any(), eq("12:34"), eq(FitMode.CROP))).thenReturn(new byte[]{5, 6});

        mockMvc.perform(multipart("/api/thumbnail/overlay-check").file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"overlay-check.png\""))
                .andExpect(content().bytes(new byte[]{5, 6}));
    }

    @Test
    void overlayCheck_passesDurationAndFit() throws Exception {
        when(overlayCheckService.render(any(), eq("1:02:03"), eq(FitMode.PAD))).thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/overlay-check").file(file)
                        .param("duration", "01:02:03").param("fit", "pad"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void overlayCheck_badDurationIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/overlay-check").file(file).param("duration", "ten minutes"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(overlayCheckService);
    }

    @Test
    void overlayCheck_unknownFitIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/overlay-check").file(file).param("fit", "zoom"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(overlayCheckService);
    }

    @Test
    void overlayCheck_emptyFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile(
                "file", "thumbnail.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/overlay-check").file(empty))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(overlayCheckService);
    }

    @Test
    void overlayCheck_missingFileIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/overlay-check"))
                .andExpect(status().isBadRequest());
    }
}
