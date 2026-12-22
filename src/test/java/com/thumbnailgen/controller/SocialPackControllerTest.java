package com.thumbnailgen.controller;

import com.thumbnailgen.service.SocialPackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SocialPackController.class)
class SocialPackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SocialPackService socialPackService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "thumbnail.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void socialPack_returnsZipAttachment() throws Exception {
        when(socialPackService.pack(any())).thenReturn(new byte[]{0x50, 0x4B});

        mockMvc.perform(multipart("/api/thumbnail/social-pack").file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"thumbnail-social-pack.zip\""))
                .andExpect(content().bytes(new byte[]{0x50, 0x4B}));
    }

    @Test
    void socialPack_unreadableImageIsBadRequest() throws Exception {
        when(socialPackService.pack(any()))
                .thenThrow(new IllegalArgumentException("Uploaded file must be a readable image"));

        mockMvc.perform(multipart("/api/thumbnail/social-pack").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void socialPack_emptyFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile(
                "file", "thumbnail.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/social-pack").file(empty))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(socialPackService);
    }

    @Test
    void socialPack_missingFileIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/social-pack"))
                .andExpect(status().isBadRequest());
    }
}
