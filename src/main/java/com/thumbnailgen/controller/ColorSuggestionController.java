package com.thumbnailgen.controller;

import com.thumbnailgen.dto.ColorSuggestionResponse;
import com.thumbnailgen.service.TitleColorAdvisor;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/thumbnail")
public class ColorSuggestionController {

    private final TitleColorAdvisor titleColorAdvisor;

    public ColorSuggestionController(TitleColorAdvisor titleColorAdvisor) {
        this.titleColorAdvisor = titleColorAdvisor;
    }

    @PostMapping(value = "/suggest-colors", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ColorSuggestionResponse> suggestColors(
            @RequestParam("file") @NotNull MultipartFile file
    ) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        TitleColorAdvisor.Advice advice = titleColorAdvisor.advise(file.getBytes());
        List<ColorSuggestionResponse.PaletteColor> palette = advice.palette().stream()
                .map(s -> new ColorSuggestionResponse.PaletteColor(s.hex(), s.percent()))
                .toList();
        List<ColorSuggestionResponse.TitleColors> suggestions = advice.suggestions().stream()
                .map(s -> new ColorSuggestionResponse.TitleColors(
                        s.name(), s.fillHex(), s.outlineHex(), s.contrast()))
                .toList();
        return ResponseEntity.ok(new ColorSuggestionResponse(palette, suggestions));
    }
}
