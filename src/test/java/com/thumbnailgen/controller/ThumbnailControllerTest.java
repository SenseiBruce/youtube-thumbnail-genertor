package com.thumbnailgen.controller;

import com.thumbnailgen.service.AIAssistantService;
import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.ImageService;
import com.thumbnailgen.service.PromptEnhancerService;
import com.thumbnailgen.service.ThumbnailFormat;
import com.thumbnailgen.service.ThumbnailOptions;
import com.thumbnailgen.service.TitleStyle;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ThumbnailController.class)
class ThumbnailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ImageService imageService;

    @MockBean
    private PromptEnhancerService promptEnhancerService;

    @MockBean
    private AIAssistantService aiAssistantService;

    @Test
    void generate_returnsPng() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults())))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_withEnhancePrompt_usesEnhancedTitle() throws Exception {
        when(promptEnhancerService.enhance("raw")).thenReturn("EPIC RAW");
        when(imageService.generateThumbnail(any(byte[].class), eq("EPIC RAW"), eq(ThumbnailOptions.defaults())))
                .thenReturn(new byte[]{9});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "raw")
                        .param("enhancePrompt", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void generate_withJpegFormat_returnsJpeg() throws Exception {
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG))))
                .thenReturn(jpegBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("format", "JPG"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(jpegBytes));
    }

    @Test
    void generate_withUnknownFormat_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("format", "gif"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"))
                .andExpect(jsonPath("$.message").value("format must be png or jpeg"));
    }

    @Test
    void aiGenerate_withJpegFormat_returnsJpeg() throws Exception {
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8};
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class)))
                .thenReturn(style);
        when(imageService.generateAIThumbnail(any(byte[].class), eq(style), eq(ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG))))
                .thenReturn(jpegBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{9, 9, 9});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(file)
                        .param("topic", "cooking")
                        .param("format", "jpeg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(jpegBytes));
    }

    @Test
    void generate_withCustomCta_passesTrimmedCta() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50};
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults().withCta("PART 2"))))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("cta", "  PART 2 "))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_withBlankCta_drawsNoCta() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x51};
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults().withCta(null))))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("cta", ""))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_withTooLongCta_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("cta", "SUBSCRIBE FOR MORE VIDEOS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("cta must be at most 20 characters"));
    }

    @Test
    void generateVariants_usesCustomCtaOnEveryVariant() throws Exception {
        when(promptEnhancerService.enhanceVariants("cooking", 2))
                .thenReturn(Arrays.asList("INSANE COOKING", "CRAZY COOKING"));
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(ThumbnailOptions.defaults().withCta("NEW"))))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "cooking")
                        .param("count", "2")
                        .param("cta", "NEW"))
                .andExpect(status().isOk());

        verify(imageService, times(2))
                .generateThumbnail(any(byte[].class), anyString(), eq(ThumbnailOptions.defaults().withCta("NEW")));
    }

    @Test
    void generate_withFitStretch_passesStretch() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50};
        when(imageService.generateThumbnail(
                any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults().withFit(FitMode.STRETCH))))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("fit", "Stretch"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_withUnknownFit_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("fit", "zoom"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("fit must be crop, pad or stretch"));
    }

    @Test
    void aiGenerate_withFitPad_passesPad() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50};
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class)))
                .thenReturn(style);
        when(imageService.generateAIThumbnail(
                any(byte[].class), eq(style), eq(ThumbnailOptions.defaults().withFit(FitMode.PAD))))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{9, 9, 9});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(file)
                        .param("topic", "cooking")
                        .param("fit", "pad"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generateVariants_usesFitOnEveryVariant() throws Exception {
        ThumbnailOptions padded = ThumbnailOptions.defaults().withFit(FitMode.PAD);
        when(promptEnhancerService.enhanceVariants("cooking", 2))
                .thenReturn(Arrays.asList("INSANE COOKING", "CRAZY COOKING"));
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(padded)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "cooking")
                        .param("count", "2")
                        .param("fit", "pad"))
                .andExpect(status().isOk());

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(padded));
    }

    @Test
    void generate_withPlacement_passesLowerCasePlacement() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50};
        when(imageService.generateThumbnail(
                any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults().withPlacement("bottom"))))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("placement", "Bottom"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_withAutoPlacement_usesDefaults() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50};
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults())))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("placement", "auto"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_withUnknownPlacement_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("placement", "middle"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("placement must be auto, top, bottom, left, right or center"));
    }

    @Test
    void aiGenerate_withPlacement_overridesAiPlacement() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50};
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class)))
                .thenReturn(style);
        when(imageService.generateAIThumbnail(
                any(byte[].class),
                argThat(s -> s != null && "left".equals(s.placement) && "AI TITLE".equals(s.title)),
                eq(ThumbnailOptions.defaults())))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{9, 9, 9});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(file)
                        .param("topic", "cooking")
                        .param("placement", "left"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generateVariants_usesPlacementOnEveryVariant() throws Exception {
        ThumbnailOptions topTitles = ThumbnailOptions.defaults().withPlacement("top");
        when(promptEnhancerService.enhanceVariants("cooking", 2))
                .thenReturn(Arrays.asList("INSANE COOKING", "CRAZY COOKING"));
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(topTitles)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "cooking")
                        .param("count", "2")
                        .param("placement", "top"))
                .andExpect(status().isOk());

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(topTitles));
    }

    @Test
    void generateVariants_withOwnTitles_usesThemInOrderWithoutHooks() throws Exception {
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(ThumbnailOptions.defaults())))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        byte[] zip = mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "I QUIT MY JOB\n\n  WHY I LEFT \nDAY ONE")
                        .param("count", "9"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        verify(promptEnhancerService, never()).enhanceVariants(anyString(), anyInt());
        verify(imageService).generateThumbnail(any(byte[].class), eq("I QUIT MY JOB"), eq(ThumbnailOptions.defaults()));
        verify(imageService).generateThumbnail(any(byte[].class), eq("WHY I LEFT"), eq(ThumbnailOptions.defaults()));
        verify(imageService).generateThumbnail(any(byte[].class), eq("DAY ONE"), eq(ThumbnailOptions.defaults()));

        Map<String, String> entries = unzipText(zip);
        assertEquals(List.of("variant-1.png", "variant-2.png", "variant-3.png", "titles.txt"),
                List.copyOf(entries.keySet()));
        assertEquals("I QUIT MY JOB\nWHY I LEFT\nDAY ONE", entries.get("titles.txt"));
    }

    @Test
    void generateVariants_withJpegFormat_zipsJpegFiles() throws Exception {
        ThumbnailOptions jpeg = ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG);
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(jpeg)))
                .thenReturn(new byte[]{(byte) 0xFF, (byte) 0xD8});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        byte[] zip = mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "I QUIT MY JOB\nDAY ONE")
                        .param("format", "jpeg"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(jpeg));
        assertEquals(List.of("variant-1.jpg", "variant-2.jpg", "titles.txt"),
                List.copyOf(unzipText(zip).keySet()));
    }

    @Test
    void generateVariants_withUnknownFormat_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "cooking")
                        .param("format", "gif"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("format must be png or jpeg"));

        verify(imageService, never()).generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class));
    }

    @Test
    void generate_withStyle_usesPresetColoursAndPlacement() throws Exception {
        ThumbnailOptions styled = ThumbnailOptions.defaults()
                .withStyle(TitleStyle.resolve("cinematic-red"))
                .withPlacement("bottom");
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(styled)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("style", "cinematic-red"))
                .andExpect(status().isOk());

        verify(imageService).generateThumbnail(any(byte[].class), eq("My Title"), eq(styled));
    }

    @Test
    void generate_withStyleAndPlacement_placementWins() throws Exception {
        TitleStyle style = TitleStyle.resolve("cinematic-red");
        when(imageService.generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("style", "cinematic-red")
                        .param("placement", "top"))
                .andExpect(status().isOk());
        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("style", "cinematic-red")
                        .param("placement", "auto"))
                .andExpect(status().isOk());

        verify(imageService).generateThumbnail(any(byte[].class), eq("My Title"),
                eq(ThumbnailOptions.defaults().withStyle(style).withPlacement("top")));
        verify(imageService).generateThumbnail(any(byte[].class), eq("My Title"),
                eq(ThumbnailOptions.defaults().withStyle(style)));
    }

    @Test
    void generate_withUnknownStyle_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("style", "neon"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("style must be one of bold-yellow, cinematic-red, minimal-white, fun-cyan"));

        verify(imageService, never()).generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class));
    }

    @Test
    void generateVariants_withStyle_appliesItToEveryVariant() throws Exception {
        ThumbnailOptions styled = ThumbnailOptions.defaults()
                .withStyle(TitleStyle.resolve("fun-cyan"))
                .withPlacement("top");
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(styled)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "I QUIT MY JOB\nDAY ONE")
                        .param("style", "fun-cyan"))
                .andExpect(status().isOk());

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(styled));
    }

    @Test
    void generate_withOwnColours_passesACustomStyle() throws Exception {
        ThumbnailOptions coloured = ThumbnailOptions.defaults()
                .withStyle(TitleStyle.resolve(null, "#FFD700", "#000000"));
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(coloured)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("color", "#FFD700")
                        .param("outline", "#000000"))
                .andExpect(status().isOk());

        verify(imageService).generateThumbnail(any(byte[].class), eq("My Title"), eq(coloured));
    }

    @Test
    void generate_withStyleAndColour_keepsPresetPlacement() throws Exception {
        ThumbnailOptions styled = ThumbnailOptions.defaults()
                .withStyle(TitleStyle.resolve("cinematic-red", "#FFFFFF", null))
                .withPlacement("bottom");
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(styled)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("style", "cinematic-red")
                        .param("color", "#FFFFFF"))
                .andExpect(status().isOk());

        verify(imageService).generateThumbnail(any(byte[].class), eq("My Title"), eq(styled));
    }

    @Test
    void generate_withBadColour_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("color", "gold"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("color must be a hex colour like #FFD700"));

        verify(imageService, never()).generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class));
    }

    @Test
    void generateVariants_withOwnColour_appliesItToEveryVariant() throws Exception {
        ThumbnailOptions coloured = ThumbnailOptions.defaults()
                .withStyle(TitleStyle.resolve(null, "#00FF00", null));
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(coloured)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "I QUIT MY JOB\nDAY ONE")
                        .param("color", "#00FF00"))
                .andExpect(status().isOk());

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(coloured));
    }

    @Test
    void generateVariants_withStyles_makesOneVariantPerPresetWithTheSameTitle() throws Exception {
        when(imageService.generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        byte[] zip = mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", " I QUIT MY *JOB* ")
                        .param("styles", "cinematic-red, fun-cyan"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        verify(imageService).generateThumbnail(any(byte[].class), eq("I QUIT MY *JOB*"),
                eq(ThumbnailOptions.defaults().withStyle(TitleStyle.resolve("cinematic-red")).withPlacement("bottom")));
        verify(imageService).generateThumbnail(any(byte[].class), eq("I QUIT MY *JOB*"),
                eq(ThumbnailOptions.defaults().withStyle(TitleStyle.resolve("fun-cyan")).withPlacement("top")));
        verify(promptEnhancerService, never()).enhanceVariants(anyString(), anyInt());
        Map<String, String> entries = unzipText(zip);
        assertEquals(List.of("variant-1.png", "variant-2.png", "titles.txt", "styles.txt"),
                List.copyOf(entries.keySet()));
        assertEquals("cinematic-red\nfun-cyan", entries.get("styles.txt"));
        assertEquals("I QUIT MY *JOB*\nI QUIT MY *JOB*", entries.get("titles.txt"));
    }

    @Test
    void generateVariants_withStylesAndPlacement_placementWinsOnEveryVariant() throws Exception {
        when(imageService.generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "DAY ONE")
                        .param("styles", "bold-yellow,minimal-white")
                        .param("placement", "left")
                        .param("format", "jpeg"))
                .andExpect(status().isOk());

        verify(imageService).generateThumbnail(any(byte[].class), eq("DAY ONE"),
                eq(ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG)
                        .withStyle(TitleStyle.resolve("bold-yellow")).withPlacement("left")));
        verify(imageService).generateThumbnail(any(byte[].class), eq("DAY ONE"),
                eq(ThumbnailOptions.defaults().withFormat(ThumbnailFormat.JPEG)
                        .withStyle(TitleStyle.resolve("minimal-white")).withPlacement("left")));
    }

    @Test
    void generateVariants_withStylesAndBadInput_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});
        Map<String, String[]> cases = new LinkedHashMap<>();
        cases.put("send titles or styles, not both",
                new String[]{"titles", "A\nB", "styles", "bold-yellow,fun-cyan"});
        cases.put("send style or styles, not both",
                new String[]{"title", "A", "style", "fun-cyan", "styles", "bold-yellow,fun-cyan"});
        cases.put("send color and outline or styles, not both",
                new String[]{"title", "A", "color", "#FFD700", "styles", "bold-yellow,fun-cyan"});
        cases.put("title is required with styles", new String[]{"styles", "bold-yellow,fun-cyan"});
        cases.put("styles must list 2 to 5 presets, separated by commas",
                new String[]{"title", "A", "styles", "bold-yellow"});
        cases.put("styles must not repeat a preset: fun-cyan",
                new String[]{"title", "A", "styles", "fun-cyan,fun-cyan"});

        for (Map.Entry<String, String[]> c : cases.entrySet()) {
            var request = multipart("/api/thumbnail/generate-variants").file(file);
            String[] params = c.getValue();
            for (int i = 0; i < params.length; i += 2) {
                request.param(params[i], params[i + 1]);
            }
            mockMvc.perform(request)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(c.getKey()));
        }

        verify(imageService, never()).generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class));
    }

    @Test
    void generate_withPop_passesItThrough() throws Exception {
        ThumbnailOptions popped = ThumbnailOptions.defaults().withPop(true);
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(popped)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("pop", "true"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{(byte) 0x89, 0x50}));
    }

    @Test
    void aiGenerate_withPop_passesItThrough() throws Exception {
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class))).thenReturn(style);
        when(imageService.generateAIThumbnail(any(byte[].class), any(AIAssistantService.ThumbnailStyle.class),
                eq(ThumbnailOptions.defaults().withPop(true))))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{9, 9, 9});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(file)
                        .param("topic", "cooking")
                        .param("pop", "true"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{(byte) 0x89, 0x50}));
    }

    @Test
    void generateVariants_withPop_appliesItToEveryVariant() throws Exception {
        ThumbnailOptions popped = ThumbnailOptions.defaults().withPop(true);
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(popped)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "I QUIT MY JOB\nDAY ONE")
                        .param("pop", "true"))
                .andExpect(status().isOk());

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(popped));
    }

    @Test
    void generate_withVignette_passesItThrough() throws Exception {
        ThumbnailOptions vignetted = ThumbnailOptions.defaults().withVignette(true);
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(vignetted)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title")
                        .param("vignette", "true"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{(byte) 0x89, 0x50}));
    }

    @Test
    void aiGenerate_withVignette_passesItThrough() throws Exception {
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class))).thenReturn(style);
        when(imageService.generateAIThumbnail(any(byte[].class), any(AIAssistantService.ThumbnailStyle.class),
                eq(ThumbnailOptions.defaults().withPop(true).withVignette(true))))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{9, 9, 9});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(file)
                        .param("topic", "cooking")
                        .param("pop", "true")
                        .param("vignette", "true"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{(byte) 0x89, 0x50}));
    }

    @Test
    void generateVariants_withVignette_appliesItToEveryVariant() throws Exception {
        ThumbnailOptions vignetted = ThumbnailOptions.defaults().withVignette(true);
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(vignetted)))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "I QUIT MY JOB\nDAY ONE")
                        .param("vignette", "true"))
                .andExpect(status().isOk());

        verify(imageService, times(2)).generateThumbnail(any(byte[].class), anyString(), eq(vignetted));
    }

    @Test
    void generateVariants_withoutTitleOrTitles_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("title or titles is required"));
    }

    @Test
    void generateVariants_withTooManyOwnTitles_returnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("titles", "A\nB\nC\nD\nE\nF"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("titles must list 2 to 5 titles, one per line"));
    }

    @Test
    void generate_withLogo_passesLogoToImageService() throws Exception {
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"),
                argThat((ThumbnailOptions o) -> o != null && o.logo() != null && o.logo().image().getWidth() == 40)))
                .thenReturn(new byte[]{7});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(new MockMultipartFile("file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1}))
                        .file(new MockMultipartFile("logo", "logo.png", MediaType.IMAGE_PNG_VALUE, pngOf(40, 20)))
                        .param("title", "My Title"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{7}));
    }

    @Test
    void generate_withEmptyLogo_usesNoLogo() throws Exception {
        when(imageService.generateThumbnail(any(byte[].class), eq("My Title"), eq(ThumbnailOptions.defaults())))
                .thenReturn(new byte[]{8});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(new MockMultipartFile("file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1}))
                        .file(new MockMultipartFile("logo", "logo.png", MediaType.IMAGE_PNG_VALUE, new byte[0]))
                        .param("title", "My Title"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{8}));
    }

    @Test
    void generate_withUnreadableLogo_returnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(new MockMultipartFile("file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1}))
                        .file(new MockMultipartFile("logo", "logo.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3}))
                        .param("title", "My Title"))
                .andExpect(status().isBadRequest());
        verify(imageService, never()).generateThumbnail(any(byte[].class), anyString(), any(ThumbnailOptions.class));
    }

    @Test
    void aiGenerate_withLogo_passesLogoToImageService() throws Exception {
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class))).thenReturn(style);
        when(imageService.generateAIThumbnail(any(byte[].class), eq(style), argThat((ThumbnailOptions o) -> o != null && o.logo() != null)))
                .thenReturn(new byte[]{5});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(new MockMultipartFile("file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1}))
                        .file(new MockMultipartFile("logo", "logo.png", MediaType.IMAGE_PNG_VALUE, pngOf(30, 30)))
                        .param("topic", "cooking"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{5}));
    }

    @Test
    void generateVariants_withLogo_stampsEveryVariant() throws Exception {
        when(imageService.generateThumbnail(any(byte[].class), anyString(), argThat((ThumbnailOptions o) -> o != null && o.logo() != null)))
                .thenReturn(new byte[]{4});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(new MockMultipartFile("file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1}))
                        .file(new MockMultipartFile("logo", "logo.png", MediaType.IMAGE_PNG_VALUE, pngOf(30, 30)))
                        .param("titles", "First title\nSecond title"))
                .andExpect(status().isOk());
        verify(imageService, times(2)).generateThumbnail(
                any(byte[].class), anyString(), argThat((ThumbnailOptions o) -> o != null && o.logo() != null));
    }

    private static byte[] pngOf(int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static Map<String, String> unzipText(byte[] zip) throws Exception {
        Map<String, String> entries = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entries;
    }

    @Test
    void aiStyle_returnsJsonFields() throws Exception {
        when(aiAssistantService.suggestThumbnailStyle(anyString()))
                .thenReturn(new AIAssistantService.ThumbnailStyle(
                        "EPIC TOPIC", "#FFFFFF", "#FFFF00", "Impact", "center"));

        mockMvc.perform(post("/api/thumbnail/ai-style").param("topic", "gaming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("EPIC TOPIC"))
                .andExpect(jsonPath("$.primaryColor").value("#FFFFFF"))
                .andExpect(jsonPath("$.placement").value("center"));
    }

    @Test
    void aiGenerate_returnsPngFromStyledPipeline() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A};
        AIAssistantService.ThumbnailStyle style = new AIAssistantService.ThumbnailStyle(
                "AI TITLE", "#FFFFFF", "#FFFF00", "Impact", "top");
        when(aiAssistantService.suggestThumbnailStyle(eq("cooking"), any(byte[].class)))
                .thenReturn(style);
        when(imageService.generateAIThumbnail(any(byte[].class), eq(style), eq(ThumbnailOptions.defaults())))
                .thenReturn(pngBytes);

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{9, 9, 9});

        mockMvc.perform(multipart("/api/thumbnail/ai-generate")
                        .file(file)
                        .param("topic", "cooking"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(pngBytes));
    }

    @Test
    void generate_missingFile_returnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/thumbnail/generate").param("title", "x"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void generate_rejectsNonImageContentType() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", MediaType.TEXT_PLAIN_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate")
                        .file(file)
                        .param("title", "My Title"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void generateVariants_returnsZipOfDistinctTitles() throws Exception {
        when(promptEnhancerService.enhanceVariants("cooking", 3))
                .thenReturn(Arrays.asList("INSANE COOKING", "CRAZY COOKING", "SHOCKING COOKING"));
        when(imageService.generateThumbnail(any(byte[].class), anyString(), eq(ThumbnailOptions.defaults())))
                .thenReturn(new byte[]{(byte) 0x89, 0x50});

        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "cooking")
                        .param("count", "3"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.parseMediaType("application/zip")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thumbnail-variants.zip\""));

        verify(imageService, times(3))
                .generateThumbnail(any(byte[].class), anyString(), eq(ThumbnailOptions.defaults()));
    }

    @Test
    void generateVariants_rejectsInvalidCount() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1});

        mockMvc.perform(multipart("/api/thumbnail/generate-variants")
                        .file(file)
                        .param("title", "cooking")
                        .param("count", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void validateTitle_returnsValidForShortTitle() throws Exception {
        mockMvc.perform(post("/api/thumbnail/validate-title").param("title", "Short hook"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Short hook"))
                .andExpect(jsonPath("$.length").value(10))
                .andExpect(jsonPath("$.maxLength").value(100))
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void validateTitle_returnsInvalidWhenOverLimit() throws Exception {
        String title = "x".repeat(101);
        mockMvc.perform(post("/api/thumbnail/validate-title").param("title", title))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.length").value(101))
                .andExpect(jsonPath("$.message").value("Title exceeds 100 characters"));
    }

    @Test
    void enhancePrompt_returnsOriginalAndEnhanced() throws Exception {
        when(promptEnhancerService.enhance("raw title")).thenReturn("INSANE TITLE");

        mockMvc.perform(post("/api/thumbnail/enhance-prompt").param("title", "raw title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.original").value("raw title"))
                .andExpect(jsonPath("$.enhanced").value("INSANE TITLE"));
    }
}
