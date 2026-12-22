package com.thumbnailgen.controller;

import com.thumbnailgen.service.FitMode;
import com.thumbnailgen.service.OverlayCheckService;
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
public class OverlayCheckController {

    private final OverlayCheckService overlayCheckService;

    public OverlayCheckController(OverlayCheckService overlayCheckService) {
        this.overlayCheckService = overlayCheckService;
    }

    @PostMapping(value = "/overlay-check", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> overlayCheck(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "duration", required = false) String duration,
            @RequestParam(value = "fit", required = false) String fit
    ) throws IOException {
        String videoLength = VideoLength.parse(duration);
        FitMode fitMode = FitMode.parse(fit);
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] png = overlayCheckService.render(file.getBytes(), videoLength, fitMode);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"overlay-check.png\"")
                .body(png);
    }
}
