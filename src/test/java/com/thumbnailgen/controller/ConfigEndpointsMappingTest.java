package com.thumbnailgen.controller;

import com.thumbnailgen.service.PromptEnhancerService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Guards the public read-only config URLs that used to live in one controller each.
 */
@WebMvcTest({CanvasConfigController.class, TextStyleConfigController.class, PromptConfigController.class})
@Import(PromptEnhancerService.class)
class ConfigEndpointsMappingTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/allowed-image-types", "/api/aspect-ratio", "/api/aspect-tolerance", "/api/canvas",
        "/api/recommended-dimensions", "/api/target-dimensions", "/api/safe-zone",
        "/api/text-placements", "/api/default-placement", "/api/output-format", "/api/defaults",
        "/api/title-font", "/api/cta-font", "/api/default-cta", "/api/shadow-offset",
        "/api/title-shadow-offset", "/api/cta-shadow-offset", "/api/title-stroke",
        "/api/cta-stroke-width", "/api/font-shrink-step", "/api/min-font-size",
        "/api/overlay-alpha", "/api/overlay-threshold",
        "/api/hook-words", "/api/common-words", "/api/context-words", "/api/fallback-title",
        "/api/fallback-variant-tail", "/api/max-keyword-length", "/api/max-title-length",
        "/api/max-variant-count", "/api/min-variant-count"
    })
    void everyConfigEndpointStillReturnsJson(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }
}
