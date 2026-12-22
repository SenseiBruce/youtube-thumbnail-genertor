package com.thumbnailgen.controller;

import com.thumbnailgen.service.StickerRequest;
import com.thumbnailgen.service.StickerService;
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

@WebMvcTest(StickerController.class)
class StickerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StickerService stickerService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "thumb.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void stickers_passesEveryFieldAndReturnsPng() throws Exception {
        StickerRequest expected = new StickerRequest("NEW", "top-right", "#FFD700", "300,200", "640,360,120", "#00F");
        when(stickerService.apply(any(), eq(expected), eq(ThumbnailFormat.PNG))).thenReturn(new byte[]{9});

        mockMvc.perform(multipart("/api/thumbnail/stickers").file(file)
                        .param("badge", "NEW").param("badgeCorner", "top-right").param("badgeColor", "#FFD700")
                        .param("arrow", "300,200").param("circle", "640,360,120").param("color", "#00F"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail-stickers.png\""))
                .andExpect(content().bytes(new byte[]{9}));
    }

    @Test
    void stickers_canReturnJpeg() throws Exception {
        when(stickerService.apply(any(), any(), eq(ThumbnailFormat.JPEG))).thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/stickers").file(file).param("arrow", "1,1").param("format", "jpeg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void stickers_withoutAnyStickerIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/stickers").file(file).param("badgeColor", "#FFF"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("send badge, arrow or circle"));
        verifyNoInteractions(stickerService);
    }

    @Test
    void stickers_badFormatIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/stickers").file(file).param("badge", "NEW").param("format", "gif"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(stickerService);
    }

    @Test
    void stickers_emptyFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "thumb.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/stickers").file(empty).param("badge", "NEW"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(stickerService);
    }

    @Test
    void stickers_missingFileIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/stickers").param("badge", "NEW"))
                .andExpect(status().isBadRequest());
    }
}
