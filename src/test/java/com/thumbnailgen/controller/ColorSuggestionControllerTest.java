package com.thumbnailgen.controller;

import com.thumbnailgen.service.TitleColorAdvisor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.awt.Color;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ColorSuggestionController.class)
class ColorSuggestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TitleColorAdvisor titleColorAdvisor;

    @Test
    void suggestColors_returnsPaletteAndSuggestionsAsHex() throws Exception {
        when(titleColorAdvisor.advise(any())).thenReturn(new TitleColorAdvisor.Advice(
                List.of(new TitleColorAdvisor.Swatch(new Color(20, 40, 160), 0.75)),
                List.of(new TitleColorAdvisor.Suggestion("yellow", Color.YELLOW, Color.BLACK, 8.4))));
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/suggest-colors").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.palette[0].color").value("#1428A0"))
                .andExpect(jsonPath("$.palette[0].share").value(75))
                .andExpect(jsonPath("$.suggestions[0].name").value("yellow"))
                .andExpect(jsonPath("$.suggestions[0].color").value("#FFFF00"))
                .andExpect(jsonPath("$.suggestions[0].outline").value("#000000"))
                .andExpect(jsonPath("$.suggestions[0].contrast").value(8.4));
    }

    @Test
    void suggestColors_unreadableImageIsBadRequest() throws Exception {
        when(titleColorAdvisor.advise(any()))
                .thenThrow(new IllegalArgumentException("Uploaded file must be a readable image"));
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/suggest-colors").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void suggestColors_emptyFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "photo.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/thumbnail/suggest-colors").file(empty))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(titleColorAdvisor);
    }

    @Test
    void suggestColors_missingFileIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/suggest-colors"))
                .andExpect(status().isBadRequest());
    }
}
