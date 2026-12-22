package com.thumbnailgen.controller;

import com.thumbnailgen.service.SplitLayout;
import com.thumbnailgen.service.SplitThumbnailService;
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
public class SplitThumbnailController {

    private final SplitThumbnailService splitThumbnailService;

    public SplitThumbnailController(SplitThumbnailService splitThumbnailService) {
        this.splitThumbnailService = splitThumbnailService;
    }

    @PostMapping(value = "/split", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> split(
            @RequestParam("left") @NotNull MultipartFile left,
            @RequestParam("right") @NotNull MultipartFile right,
            @RequestParam(value = "leftLabel", required = false) String leftLabel,
            @RequestParam(value = "rightLabel", required = false) String rightLabel,
            @RequestParam(value = "vs", required = false, defaultValue = "false") boolean vs,
            @RequestParam(value = "divider", required = false) String divider,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format
    ) throws IOException {
        ThumbnailFormat outputFormat = ThumbnailFormat.parse(format);
        SplitLayout.Divider shape = SplitLayout.Divider.parse(divider);
        if (left.isEmpty()) {
            throw new IllegalArgumentException("left photo must not be empty");
        }
        if (right.isEmpty()) {
            throw new IllegalArgumentException("right photo must not be empty");
        }
        byte[] image = splitThumbnailService.split(left.getBytes(), right.getBytes(), shape,
                leftLabel, rightLabel, vs, outputFormat);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(outputFormat.getMediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"thumbnail-split." + outputFormat.getFileExtension() + "\"")
                .body(image);
    }
}
