package com.thumbnailgen.controller;

import com.thumbnailgen.dto.EnhancePromptResponse;
import com.thumbnailgen.dto.ThumbnailStyleResponse;
import com.thumbnailgen.dto.TitleValidationResponse;
import com.thumbnailgen.service.AIAssistantService;
import com.thumbnailgen.service.ChannelLogo;
import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.ImageService;
import com.thumbnailgen.service.PromptEnhancerService;
import com.thumbnailgen.service.TextPlacement;
import com.thumbnailgen.service.ThumbnailFormat;
import com.thumbnailgen.service.ThumbnailOptions;
import com.thumbnailgen.service.ThumbnailTextRenderer;
import com.thumbnailgen.service.TitleStyle;
import com.thumbnailgen.service.TitleValidator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class ThumbnailController {

    private final ImageService imageService;
    private final PromptEnhancerService promptEnhancerService;
    private final AIAssistantService aiAssistantService;

    public ThumbnailController(
            ImageService imageService,
            PromptEnhancerService promptEnhancerService,
            AIAssistantService aiAssistantService) {
        this.imageService = imageService;
        this.promptEnhancerService = promptEnhancerService;
        this.aiAssistantService = aiAssistantService;
    }

    @PostMapping(value = "/generate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> generate(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam("title") @NotBlank String title,
            @RequestParam(value = "enhancePrompt", required = false, defaultValue = "false") boolean enhancePrompt,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format,
            @RequestParam(value = "cta", required = false) String cta,
            @RequestParam(value = "fit", required = false) String fit,
            @RequestParam(value = "placement", required = false) String placement,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            @RequestParam(value = "style", required = false) String style,
            @RequestParam(value = "color", required = false) String color,
            @RequestParam(value = "outline", required = false) String outline,
            @RequestParam(value = "pop", required = false, defaultValue = "false") boolean pop,
            @RequestParam(value = "vignette", required = false, defaultValue = "false") boolean vignette
    ) throws IOException {
        requireNonEmptyUpload(file);
        ThumbnailOptions options = withStyle(ThumbnailOptions.defaults()
                .withFormat(ThumbnailFormat.parse(format))
                .withCta(ThumbnailTextRenderer.resolveCta(cta))
                .withFit(FitMode.parse(fit))
                .withLogo(readLogo(logo))
                .withPop(pop)
                .withVignette(vignette), TitleStyle.resolve(style, color, outline), placement);
        if (enhancePrompt) {
            title = promptEnhancerService.enhance(title);
        }

        byte[] result = imageService.generateThumbnail(file.getBytes(), title, options);
        return imageResponse(result, options.format());
    }

    @PostMapping(value = "/ai-generate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> generateAIThumbnail(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam("topic") @NotBlank String topic,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format,
            @RequestParam(value = "fit", required = false) String fit,
            @RequestParam(value = "placement", required = false) String placement,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            @RequestParam(value = "pop", required = false, defaultValue = "false") boolean pop,
            @RequestParam(value = "vignette", required = false, defaultValue = "false") boolean vignette
    ) throws IOException {
        requireNonEmptyUpload(file);
        ThumbnailOptions options = ThumbnailOptions.defaults()
                .withFormat(ThumbnailFormat.parse(format))
                .withFit(FitMode.parse(fit))
                .withLogo(readLogo(logo))
                .withPop(pop)
                .withVignette(vignette);
        String placementOverride = TextPlacement.resolvePlacement(placement);
        byte[] imageBytes = file.getBytes();
        AIAssistantService.ThumbnailStyle aiStyle = aiAssistantService.suggestThumbnailStyle(topic, imageBytes);
        if (placementOverride != null) {
            aiStyle = aiStyle.withPlacement(placementOverride);
        }
        byte[] result = imageService.generateAIThumbnail(imageBytes, aiStyle, options);
        return imageResponse(result, options.format());
    }

    @PostMapping(value = "/validate-title")
    public ResponseEntity<TitleValidationResponse> validateTitle(
            @RequestParam("title") @NotBlank String title
    ) {
        TitleValidator.TitleValidationResult result = TitleValidator.validate(title);
        return ResponseEntity.ok(new TitleValidationResponse(
                result.getTitle(),
                result.getLength(),
                result.getMaxLength(),
                result.isValid(),
                result.getMessage()));
    }

    @PostMapping(value = "/enhance-prompt")
    public ResponseEntity<EnhancePromptResponse> enhancePrompt(
            @RequestParam("title") @NotBlank String title
    ) {
        return ResponseEntity.ok(new EnhancePromptResponse(title, promptEnhancerService.enhance(title)));
    }

    @PostMapping(value = "/ai-style")
    public ResponseEntity<ThumbnailStyleResponse> getAIStyle(
            @RequestParam("topic") @NotBlank String topic
    ) {
        AIAssistantService.ThumbnailStyle style = aiAssistantService.suggestThumbnailStyle(topic);
        return ResponseEntity.ok(new ThumbnailStyleResponse(
                style.title,
                style.primaryColor,
                style.accentColor,
                style.font,
                style.placement));
    }

    @PostMapping(value = "/generate-variants", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> generateVariants(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "titles", required = false) String customTitles,
            @RequestParam(value = "styles", required = false) String styles,
            @RequestParam(value = "count", required = false, defaultValue = "3") int count,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format,
            @RequestParam(value = "cta", required = false) String cta,
            @RequestParam(value = "fit", required = false) String fit,
            @RequestParam(value = "placement", required = false) String placement,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            @RequestParam(value = "style", required = false) String style,
            @RequestParam(value = "color", required = false) String color,
            @RequestParam(value = "outline", required = false) String outline,
            @RequestParam(value = "pop", required = false, defaultValue = "false") boolean pop,
            @RequestParam(value = "vignette", required = false, defaultValue = "false") boolean vignette
    ) throws IOException {
        requireNonEmptyUpload(file);
        boolean stylesSent = styles != null && !styles.isBlank();
        boolean titlesSent = customTitles != null && !customTitles.isBlank();
        if (stylesSent && titlesSent) {
            throw new IllegalArgumentException("send titles or styles, not both");
        }
        if (stylesSent && isSent(style)) {
            throw new IllegalArgumentException("send style or styles, not both");
        }
        if (stylesSent && (isSent(color) || isSent(outline))) {
            throw new IllegalArgumentException("send color and outline or styles, not both");
        }
        ThumbnailOptions base = ThumbnailOptions.defaults()
                .withFormat(ThumbnailFormat.parse(format))
                .withCta(ThumbnailTextRenderer.resolveCta(cta))
                .withFit(FitMode.parse(fit))
                .withLogo(readLogo(logo))
                .withPop(pop)
                .withVignette(vignette);
        List<String> titles = new ArrayList<>();
        List<ThumbnailOptions> variantOptions = new ArrayList<>();
        List<String> presetIds = new ArrayList<>();
        if (stylesSent) {
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("title is required with styles");
            }
            for (TitleStyle preset : TitleStyle.resolveAll(styles)) {
                titles.add(title.trim());
                variantOptions.add(withStyle(base, preset, placement));
                presetIds.add(preset.presetId());
            }
        } else {
            ThumbnailOptions options = withStyle(base, TitleStyle.resolve(style, color, outline), placement);
            if (titlesSent) {
                titles.addAll(PromptEnhancerService.parseCustomVariants(customTitles));
            } else {
                if (title == null || title.isBlank()) {
                    throw new IllegalArgumentException("title or titles is required");
                }
                if (count < 2 || count > 5) {
                    throw new IllegalArgumentException("count must be between 2 and 5");
                }
                titles.addAll(promptEnhancerService.enhanceVariants(title, count));
            }
            for (int i = 0; i < titles.size(); i++) {
                variantOptions.add(options);
            }
        }
        byte[] imageBytes = file.getBytes();
        String extension = base.format().getFileExtension();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (int i = 0; i < titles.size(); i++) {
                byte[] image = imageService.generateThumbnail(imageBytes, titles.get(i), variantOptions.get(i));
                zos.putNextEntry(new ZipEntry("variant-" + (i + 1) + "." + extension));
                zos.write(image);
                zos.closeEntry();
            }
            zos.putNextEntry(new ZipEntry("titles.txt"));
            zos.write(String.join("\n", titles).getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            if (!presetIds.isEmpty()) {
                zos.putNextEntry(new ZipEntry("styles.txt"));
                zos.write(String.join("\n", presetIds).getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thumbnail-variants.zip\"")
                .body(baos.toByteArray());
    }

    private static ResponseEntity<byte[]> imageResponse(byte[] body, ThumbnailFormat format) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(format.getMediaType()))
                .body(body);
    }

    /**
     * Applies the title style, if any, and the placement: one sent in the request wins,
     * otherwise a preset's own placement is used, otherwise the title is placed automatically.
     */
    private static ThumbnailOptions withStyle(ThumbnailOptions options, TitleStyle titleStyle, String placement) {
        boolean placementSent = placement != null && !placement.isBlank();
        String resolvedPlacement = !placementSent && titleStyle != null
                ? titleStyle.placement()
                : TextPlacement.resolvePlacement(placement);
        return options.withStyle(titleStyle).withPlacement(resolvedPlacement);
    }

    private static boolean isSent(String value) {
        return value != null && !value.isBlank();
    }

    private static ChannelLogo readLogo(MultipartFile logo) throws IOException {
        if (logo == null || logo.isEmpty()) {
            return null;
        }
        return ChannelLogo.read(logo.getBytes());
    }

    private static void requireNonEmptyUpload(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        String contentType = file.getContentType();
        if (contentType != null
                && !contentType.startsWith("image/")
                && !MediaType.APPLICATION_OCTET_STREAM_VALUE.equals(contentType)) {
            throw new IllegalArgumentException("Uploaded file must be an image");
        }
    }
}
