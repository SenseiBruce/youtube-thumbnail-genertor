package com.thumbnailgen.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TextStyleConfigController.class)
class TextStyleConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void titleFont_isImpact() throws Exception {
        mockMvc.perform(get("/api/title-font"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.font").value("Impact"));
    }

    @Test
    void ctaFont_isArial() throws Exception {
        mockMvc.perform(get("/api/cta-font"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.font").value("Arial"));
    }

    @Test
    void defaultCta_isWatchNow() throws Exception {
        mockMvc.perform(get("/api/default-cta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cta").value("WATCH NOW"));
    }

    @Test
    void shadowOffset_matchesRendererConstants() throws Exception {
        mockMvc.perform(get("/api/shadow-offset"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(6))
                .andExpect(jsonPath("$.cta").value(4));
    }

    @Test
    void titleShadowOffset_isSix() throws Exception {
        mockMvc.perform(get("/api/title-shadow-offset"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titleShadowOffset").value(6));
    }

    @Test
    void ctaShadowOffset_isFour() throws Exception {
        mockMvc.perform(get("/api/cta-shadow-offset"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ctaShadowOffset").value(4));
    }

    @Test
    void titleStroke_matchesRendererConstants() throws Exception {
        mockMvc.perform(get("/api/title-stroke"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(8))
                .andExpect(jsonPath("$.cta").value(5));
    }

    @Test
    void ctaStrokeWidth_isFive() throws Exception {
        mockMvc.perform(get("/api/cta-stroke-width"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ctaStrokeWidth").value(5));
    }

    @Test
    void fontShrinkStep_matchesRendererConstant() throws Exception {
        mockMvc.perform(get("/api/font-shrink-step"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.step").value(6));
    }

    @Test
    void minFontSize_matchesRendererConstant() throws Exception {
        mockMvc.perform(get("/api/min-font-size"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minSize").value(30));
    }

    @Test
    void overlayAlpha_matchesRendererConstant() throws Exception {
        mockMvc.perform(get("/api/overlay-alpha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alpha").value(120));
    }

    @Test
    void overlayThreshold_matchesRendererConstant() throws Exception {
        mockMvc.perform(get("/api/overlay-threshold"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.threshold").value(50));
    }
}
