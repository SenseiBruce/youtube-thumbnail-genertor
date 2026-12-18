package com.thumbnailgen.controller;

import com.thumbnailgen.service.PreviewTheme;
import com.thumbnailgen.service.ThumbnailPreviewService;
import com.thumbnailgen.service.VideoLength;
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

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class ThumbnailPreviewController {

    private final ThumbnailPreviewService previewService;

    public ThumbnailPreviewController(ThumbnailPreviewService previewService) {
        this.previewService = previewService;
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> preview(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "theme", required = false, defaultValue = "dark") String theme,
            @RequestParam(value = "duration", required = false) String duration
    ) throws IOException {
        PreviewTheme previewTheme = PreviewTheme.parse(theme);
        String videoLength = VideoLength.parse(duration);
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] sheet = previewService.renderPreview(file.getBytes(), previewTheme, videoLength);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"thumbnail-preview.png\"")
                .body(sheet);
    }
}
