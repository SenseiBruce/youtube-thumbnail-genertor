package com.thumbnailgen.controller;

import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.YouTubeReadyService;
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

@WebMvcTest(YouTubeReadyController.class)
class YouTubeReadyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private YouTubeReadyService youTubeReadyService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "design.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void youtubeReady_returnsJpegAttachment() throws Exception {
        when(youTubeReadyService.prepare(any(), eq(FitMode.CROP))).thenReturn(new byte[]{9, 8});

        mockMvc.perform(multipart("/api/thumbnail/youtube-ready").file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail.jpg\""))
                .andExpect(content().bytes(new byte[]{9, 8}));
    }

    @Test
    void youtubeReady_passesFitMode() throws Exception {
        when(youTubeReadyService.prepare(any(), eq(FitMode.PAD))).thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/youtube-ready").file(file).param("fit", "Pad"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void youtubeReady_unknownFitIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/youtube-ready").file(file).param("fit", "zoom"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(youTubeReadyService);
    }

    @Test
    void youtubeReady_emptyFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "design.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/youtube-ready").file(empty))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(youTubeReadyService);
    }

    @Test
    void youtubeReady_missingFileIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/youtube-ready"))
                .andExpect(status().isBadRequest());
    }
}
