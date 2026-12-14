package com.thumbnailgen.service;

import com.thumbnailgen.dto.StylePreset;
import org.springframework.stereotype.Service;

import java.util.List;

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
     * Looks up a preset by its id, ignoring case and surrounding spaces. Returns null for a
     * missing or blank id, meaning no preset.
     *
     * @throws IllegalArgumentException when the id names no preset
     */
    public static StylePreset findPreset(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String wanted = id.trim();
        for (StylePreset preset : PRESETS) {
            if (preset.getId().equalsIgnoreCase(wanted)) {
                return preset;
            }
        }
        List<String> ids = PRESETS.stream().map(StylePreset::getId).toList();
        throw new IllegalArgumentException("preset must be one of " + String.join(", ", ids));
    }

    /**
     * Builds the drawing style for {@code title} in {@code preset}, with the title at
     * {@code placementOverride} when it is not null, or at the preset's own placement.
     */
    public static AIAssistantService.ThumbnailStyle styleFor(StylePreset preset, String title, String placementOverride) {
        String placement = placementOverride != null ? placementOverride : preset.getPlacement();
        return new AIAssistantService.ThumbnailStyle(
                title, preset.getPrimaryColor(), preset.getAccentColor(), preset.getFont(), placement);
    }
}
