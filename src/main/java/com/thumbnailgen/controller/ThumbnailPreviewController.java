package com.thumbnailgen.controller;

import com.thumbnailgen.service.FeedCaption;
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
import java.util.ArrayList;
import java.util.List;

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
            @RequestParam(value = "duration", required = false) String duration,
            @RequestParam(value = "videoTitle", required = false) String videoTitle,
            @RequestParam(value = "channel", required = false) String channel
    ) throws IOException {
        PreviewTheme previewTheme = PreviewTheme.parse(theme);
        String videoLength = VideoLength.parse(duration);
        FeedCaption caption = FeedCaption.parse(videoTitle, channel);
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        byte[] sheet = previewService.renderPreview(file.getBytes(), previewTheme, videoLength, caption);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"thumbnail-preview.png\"")
                .body(sheet);
    }

    @PostMapping(value = "/compare", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> compare(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "theme", required = false, defaultValue = "dark") String theme,
            @RequestParam(value = "duration", required = false) String duration,
            @RequestParam(value = "videoTitle", required = false) String videoTitle,
            @RequestParam(value = "channel", required = false) String channel
    ) throws IOException {
        PreviewTheme previewTheme = PreviewTheme.parse(theme);
        String videoLength = VideoLength.parse(duration);
        FeedCaption caption = FeedCaption.parse(videoTitle, channel);
        if (files.size() < ThumbnailPreviewService.MIN_COMPARE || files.size() > ThumbnailPreviewService.MAX_COMPARE) {
            throw new IllegalArgumentException("send " + ThumbnailPreviewService.MIN_COMPARE + " to "
                    + ThumbnailPreviewService.MAX_COMPARE + " thumbnails to compare as files");
        }
        List<byte[]> thumbnails = new ArrayList<>();
        for (MultipartFile file : files) {
            thumbnails.add(file.getBytes());
        }
        byte[] sheet = previewService.renderComparison(thumbnails, previewTheme, videoLength, caption);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"thumbnail-compare.png\"")
                .body(sheet);
    }
}
