package com.thumbnailgen.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CanvasConfigController.class)
class CanvasConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allowedImageTypes_listsAcceptedContentTypes() throws Exception {
        mockMvc.perform(get("/api/allowed-image-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentTypes[0]").value("image/*"))
                .andExpect(jsonPath("$.contentTypes[1]").value("application/octet-stream"))
                .andExpect(jsonPath("$.note").isNotEmpty());
    }

    @Test
    void aspectRatio_returnsYouTubeCanvas() throws Exception {
        mockMvc.perform(get("/api/aspect-ratio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratio").value("16:9"))
                .andExpect(jsonPath("$.width").value(1280))
                .andExpect(jsonPath("$.height").value(720));
    }

    @Test
    void simplifyRatio_reducesCommonFactors() {
        assertEquals("16:9", CanvasConfigController.simplifyRatio(1280, 720));
        assertEquals("1:1", CanvasConfigController.simplifyRatio(0, 0));
    }

    @Test
    void aspectTolerance_matchesValidatorConstant() throws Exception {
        mockMvc.perform(get("/api/aspect-tolerance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tolerance").value(0.05));
    }

    @Test
    void canvas_returnsYouTubeThumbnailDimensions() throws Exception {
        mockMvc.perform(get("/api/canvas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.width").value(1280))
                .andExpect(jsonPath("$.height").value(720));
    }

    @Test
    void recommendedDimensions_matchImageDimensionValidator() throws Exception {
        mockMvc.perform(get("/api/recommended-dimensions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.width").value(1280))
                .andExpect(jsonPath("$.height").value(720));
    }

    @Test
    void targetDimensions_matchImageEnhancerCanvas() throws Exception {
        mockMvc.perform(get("/api/target-dimensions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.width").value(1280))
                .andExpect(jsonPath("$.height").value(720));
    }

    @Test
    void safeZone_matchesTextPlacementOnYouTubeCanvas() throws Exception {
        mockMvc.perform(get("/api/safe-zone"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.x").value(80))
                .andExpect(jsonPath("$.y").value(60))
                .andExpect(jsonPath("$.width").value(1120))
                .andExpect(jsonPath("$.height").value(600));
    }

    @Test
    void textPlacements_matchesTextPlacementMath() throws Exception {
        mockMvc.perform(get("/api/text-placements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placements.length()").value(5))
                .andExpect(jsonPath("$.placements[0].name").value("top"))
                .andExpect(jsonPath("$.placements[0].x").value(80))
                .andExpect(jsonPath("$.placements[0].y").value(60))
                .andExpect(jsonPath("$.placements[0].width").value(1120))
                .andExpect(jsonPath("$.placements[0].height").value(200))
                .andExpect(jsonPath("$.placements[4].name").value("center"))
                .andExpect(jsonPath("$.placements[4].x").value(360))
                .andExpect(jsonPath("$.placements[4].y").value(210))
                .andExpect(jsonPath("$.placements[4].width").value(560))
                .andExpect(jsonPath("$.placements[4].height").value(300));
    }

    @Test
    void defaultPlacement_isCenter() throws Exception {
        mockMvc.perform(get("/api/default-placement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placement").value("center"));
    }

    @Test
    void outputFormat_returnsPngMediaType() throws Exception {
        mockMvc.perform(get("/api/output-format"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.format").value("png"))
                .andExpect(jsonPath("$.mediaType").value("image/png"));
    }

    @Test
    void defaults_returnsCanvasAndTitleDefaults() throws Exception {
        mockMvc.perform(get("/api/defaults"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.2.0"))
                .andExpect(jsonPath("$.canvasWidth").value(1280))
                .andExpect(jsonPath("$.canvasHeight").value(720))
                .andExpect(jsonPath("$.outputFormat").value("png"))
                .andExpect(jsonPath("$.mediaType").value("image/png"))
                .andExpect(jsonPath("$.recommendedTitleMaxChars").value(60));
    }
}
