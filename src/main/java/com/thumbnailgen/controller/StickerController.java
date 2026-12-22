package com.thumbnailgen.controller;

import com.thumbnailgen.service.StickerRequest;
import com.thumbnailgen.service.StickerService;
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

import java.io.IOException;

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class StickerController {

    private final StickerService stickerService;

    public StickerController(StickerService stickerService) {
        this.stickerService = stickerService;
    }

    @PostMapping(value = "/stickers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> stickers(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "badge", required = false) String badge,
            @RequestParam(value = "badgeCorner", required = false) String badgeCorner,
            @RequestParam(value = "badgeColor", required = false) String badgeColor,
            @RequestParam(value = "arrow", required = false) String arrow,
            @RequestParam(value = "circle", required = false) String circle,
            @RequestParam(value = "color", required = false) String color,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format
    ) throws IOException {
        ThumbnailFormat outputFormat = ThumbnailFormat.parse(format);
        StickerRequest request = new StickerRequest(badge, badgeCorner, badgeColor, arrow, circle, color);
        if (request.isEmpty()) {
            throw new IllegalArgumentException("send badge, arrow or circle");
        }
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] image = stickerService.apply(file.getBytes(), request, outputFormat);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(outputFormat.getMediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"thumbnail-stickers." + outputFormat.getFileExtension() + "\"")
                .body(image);
    }
}
