package com.thumbnailgen.controller;

import com.thumbnailgen.service.BorderService;
import com.thumbnailgen.service.ThumbnailBorder;
import com.thumbnailgen.service.ThumbnailFormat;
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

import java.awt.Color;
import java.io.IOException;

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class BorderController {

    private final BorderService borderService;

    public BorderController(BorderService borderService) {
        this.borderService = borderService;
    }

    @PostMapping(value = "/border", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> border(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "color", required = false) String color,
            @RequestParam(value = "color2", required = false) String color2,
            @RequestParam(value = "width", required = false) String width,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format
    ) throws IOException {
        ThumbnailFormat outputFormat = ThumbnailFormat.parse(format);
        Color fill = ThumbnailBorder.parseColor(color, "color");
        Color fade = ThumbnailBorder.parseColor(color2, "color2");
        int frameWidth = ThumbnailBorder.parseWidth(width);
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] image = borderService.frame(file.getBytes(), fill != null ? fill : ThumbnailBorder.DEFAULT_COLOR,
                fade, frameWidth, outputFormat);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(outputFormat.getMediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"thumbnail-border." + outputFormat.getFileExtension() + "\"")
                .body(image);
    }
}
