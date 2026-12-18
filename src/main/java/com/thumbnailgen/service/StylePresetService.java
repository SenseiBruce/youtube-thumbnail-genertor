package com.thumbnailgen.service;

import com.thumbnailgen.dto.StylePreset;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class StylePresetService {

    private static final List<StylePreset> PRESETS = List.of(
            new StylePreset("bold-yellow", "Bold Yellow", "#FFFF00", "#111111", "Impact", "center"),
            new StylePreset("cinematic-red", "Cinematic Red", "#FF2D2D", "#FFFFFF", "Montserrat", "bottom"),
            new StylePreset("minimal-white", "Minimal White", "#FFFFFF", "#111111", "Inter", "center"),
            new StylePreset("fun-cyan", "Fun Cyan", "#00E5FF", "#FF00AA", "Comic Sans MS", "top")
    );

    public List<StylePreset> listPresets() {
        return PRESETS;
    }

    /**
     * Finds a preset by id, ignoring case and surrounding spaces.
     *
     * @throws IllegalArgumentException naming the valid ids when there is no such preset
     */
    public static StylePreset findPreset(String id) {
        String key = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        for (StylePreset preset : PRESETS) {
            if (preset.getId().equals(key)) {
                return preset;
            }
        }
        String ids = PRESETS.stream().map(StylePreset::getId).collect(Collectors.joining(", "));
        throw new IllegalArgumentException("style must be one of " + ids);
    }
}
