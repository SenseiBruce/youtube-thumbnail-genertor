package com.thumbnailgen.controller;

import com.thumbnailgen.service.BatchThumbnailService;
import com.thumbnailgen.service.ChannelLogo;
import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.ThumbnailFormat;
import com.thumbnailgen.service.ThumbnailOptions;
import com.thumbnailgen.service.ThumbnailTextRenderer;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class BatchThumbnailController {

    /** Largest CSV accepted; 25 rows of titles fit in far less. */
    static final long MAX_CSV_BYTES = 64 * 1024;

    private final BatchThumbnailService batchThumbnailService;

    public BatchThumbnailController(BatchThumbnailService batchThumbnailService) {
        this.batchThumbnailService = batchThumbnailService;
    }

    @PostMapping(value = "/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> batch(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam("csv") @NotNull MultipartFile csv,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format,
            @RequestParam(value = "cta", required = false) String cta,
            @RequestParam(value = "fit", required = false) String fit,
            @RequestParam(value = "placement", required = false) String placement,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            @RequestParam(value = "style", required = false) String style,
            @RequestParam(value = "color", required = false) String color,
            @RequestParam(value = "outline", required = false) String outline,
            @RequestParam(value = "pop", required = false, defaultValue = "false") boolean pop
    ) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        if (csv.isEmpty()) {
            throw new IllegalArgumentException("csv must not be empty");
        }
        if (csv.getSize() > MAX_CSV_BYTES) {
            throw new IllegalArgumentException("csv must be at most 64 KB");
        }
        ThumbnailOptions base = ThumbnailOptions.defaults()
                .withFormat(ThumbnailFormat.parse(format))
                .withCta(ThumbnailTextRenderer.resolveCta(cta))
                .withFit(FitMode.parse(fit))
                .withLogo(logo == null || logo.isEmpty() ? null : ChannelLogo.read(logo.getBytes()))
                .withPop(pop);
        BatchThumbnailService.BatchRequest request = new BatchThumbnailService.BatchRequest(
                new String(csv.getBytes(), StandardCharsets.UTF_8), style, color, outline, placement);
        byte[] zip = batchThumbnailService.generateZip(file.getBytes(), request, base);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thumbnail-batch.zip\"")
                .body(zip);
    }
}
