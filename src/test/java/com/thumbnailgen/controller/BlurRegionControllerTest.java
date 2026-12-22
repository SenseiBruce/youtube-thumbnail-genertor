package com.thumbnailgen.controller;

import com.thumbnailgen.service.BlurRegionService;
import com.thumbnailgen.service.RegionBlur;
import com.thumbnailgen.service.ThumbnailFormat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.awt.Rectangle;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BlurRegionController.class)
class BlurRegionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BlurRegionService blurRegionService;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "screen.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

    @Test
    void blur_passesAreasAndModeAndReturnsPng() throws Exception {
        List<Rectangle> areas = List.of(new Rectangle(10, 20, 30, 40), new Rectangle(50, 60, 70, 80));
        when(blurRegionService.hide(any(), eq(areas), eq(RegionBlur.Mode.PIXELATE), eq(ThumbnailFormat.PNG)))
                .thenReturn(new byte[]{9});

        mockMvc.perform(multipart("/api/thumbnail/blur").file(file)
                        .param("regions", "10,20,30,40;50,60,70,80").param("mode", "pixelate"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"thumbnail-blurred.png\""))
                .andExpect(content().bytes(new byte[]{9}));
    }

    @Test
    void blur_defaultsToBlurAndCanReturnJpeg() throws Exception {
        when(blurRegionService.hide(any(), any(), eq(RegionBlur.Mode.BLUR), eq(ThumbnailFormat.JPEG)))
                .thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/blur").file(file).param("regions", "0,0,10,10")
                        .param("format", "jpeg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void blur_withoutRegionsIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/blur").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("regions must list at least one area as x,y,w,h"));
        verifyNoInteractions(blurRegionService);
    }

    @Test
    void blur_badRegionOrModeIsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/blur").file(file).param("regions", "1,2,3"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/thumbnail/blur").file(file).param("regions", "0,0,10,10")
                        .param("mode", "smudge"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("mode must be blur or pixelate"));
        verifyNoInteractions(blurRegionService);
    }

    @Test
    void blur_emptyOrMissingFileIsBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "screen.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);
        mockMvc.perform(multipart("/api/thumbnail/blur").file(empty).param("regions", "0,0,10,10"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/thumbnail/blur").param("regions", "0,0,10,10"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(blurRegionService);
    }
}
