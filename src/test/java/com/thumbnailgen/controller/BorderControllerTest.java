package com.thumbnailgen.controller;

import com.thumbnailgen.service.BorderService;
import com.thumbnailgen.service.ThumbnailBorder;
import com.thumbnailgen.service.ThumbnailFormat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.awt.Color;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BorderController.class)
class BorderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BorderService borderService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "thumb.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void border_passesColoursAndWidthAndReturnsPng() throws Exception {
        when(borderService.frame(any(), eq(new Color(0xFF, 0xD7, 0x00)), eq(new Color(0xFF, 0x00, 0x66)),
                eq(24), eq(ThumbnailFormat.PNG))).thenReturn(new byte[]{9});

        mockMvc.perform(multipart("/api/thumbnail/border").file(file)
                        .param("color", "#FFD700").param("color2", "#FF0066").param("width", "24"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail-border.png\""))
                .andExpect(content().bytes(new byte[]{9}));
    }

    @Test
    void border_defaultsToAWhiteFrameAndCanReturnJpeg() throws Exception {
        when(borderService.frame(any(), eq(ThumbnailBorder.DEFAULT_COLOR), isNull(),
                eq(ThumbnailBorder.DEFAULT_WIDTH), eq(ThumbnailFormat.JPEG))).thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/border").file(file).param("format", "jpeg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void border_badWidthOrColourIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/border").file(file).param("width", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("width must be a whole number from 4 to 60"));
        mockMvc.perform(multipart("/api/thumbnail/border").file(file).param("color", "gold"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("color must be a hex colour like #FFD700"));
        verifyNoInteractions(borderService);
    }

    @Test
    void border_emptyOrMissingFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "thumb.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);
        mockMvc.perform(multipart("/api/thumbnail/border").file(empty))
                .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/thumbnail/border"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(borderService);
    }
}
