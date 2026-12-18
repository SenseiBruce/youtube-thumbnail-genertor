package com.thumbnailgen.controller;

import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.YouTubeReadyService;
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
public class YouTubeReadyController {

    private final YouTubeReadyService youTubeReadyService;

    public YouTubeReadyController(YouTubeReadyService youTubeReadyService) {
        this.youTubeReadyService = youTubeReadyService;
    }

    @PostMapping(value = "/youtube-ready", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> youtubeReady(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "fit", required = false) String fit
    ) throws IOException {
        FitMode fitMode = FitMode.parse(fit);
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] jpeg = youTubeReadyService.prepare(file.getBytes(), fitMode);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thumbnail.jpg\"")
                .body(jpeg);
    }
}
