package com.thumbnailgen.controller;

import com.thumbnailgen.service.PromptEnhancerService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PromptConfigController.class)
@Import(PromptEnhancerService.class)
class PromptConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void hookWords_matchesEnhancerVocabulary() throws Exception {
        mockMvc.perform(get("/api/hook-words"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hookWords", hasSize(9)))
                .andExpect(jsonPath("$.hookWords", hasItem("INSANE")))
                .andExpect(jsonPath("$.hookWords", hasItem("UNREAL")));
    }

    @Test
    void commonWords_matchesEnhancerVocabulary() throws Exception {
        mockMvc.perform(get("/api/common-words"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commonWords", hasSize(18)))
                .andExpect(jsonPath("$.commonWords", hasItem("the")))
                .andExpect(jsonPath("$.commonWords", hasItem("were")));
    }

    @Test
    void contextWords_matchesEnhancerVocabulary() throws Exception {
        mockMvc.perform(get("/api/context-words"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contextWords", hasSize(10)))
                .andExpect(jsonPath("$.contextWords", hasItem("TRUTH")))
                .andExpect(jsonPath("$.contextWords", hasItem("RESULT")));
    }

    @Test
    void fallbackTitle_isMustWatch() throws Exception {
        mockMvc.perform(get("/api/fallback-title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("MUST WATCH"));
    }

    @Test
    void fallbackVariantTail_isWatch() throws Exception {
        mockMvc.perform(get("/api/fallback-variant-tail"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tail").value("WATCH"));
    }

    @Test
    void maxKeywordLength_isTwelve() throws Exception {
        mockMvc.perform(get("/api/max-keyword-length"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxKeywordLength").value(12));
    }

    @Test
    void maxTitleLength_matchesValidatorConstant() throws Exception {
        mockMvc.perform(get("/api/max-title-length"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxLength").value(100));
    }

    @Test
    void maxVariantCount_isFive() throws Exception {
        mockMvc.perform(get("/api/max-variant-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxVariantCount").value(5));
    }

    @Test
    void minVariantCount_isTwo() throws Exception {
        mockMvc.perform(get("/api/min-variant-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minVariantCount").value(2));
    }
}
