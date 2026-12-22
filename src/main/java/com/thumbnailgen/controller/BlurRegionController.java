package com.thumbnailgen.controller;

import com.thumbnailgen.service.BlurRegionService;
import com.thumbnailgen.service.RegionBlur;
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

import java.awt.Rectangle;
import java.io.IOException;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class BlurRegionController {

    private final BlurRegionService blurRegionService;

    public BlurRegionController(BlurRegionService blurRegionService) {
        this.blurRegionService = blurRegionService;
    }

    @PostMapping(value = "/blur", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> blur(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "regions", required = false) String regions,
            @RequestParam(value = "mode", required = false) String mode,
            @RequestParam(value = "format", required = false, defaultValue = "png") String format
    ) throws IOException {
        ThumbnailFormat outputFormat = ThumbnailFormat.parse(format);
        RegionBlur.Mode hideMode = RegionBlur.Mode.parse(mode);
        List<Rectangle> areas = RegionBlur.parseRegions(regions);
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] image = blurRegionService.hide(file.getBytes(), areas, hideMode, outputFormat);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(outputFormat.getMediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"thumbnail-blurred." + outputFormat.getFileExtension() + "\"")
                .body(image);
    }
}
