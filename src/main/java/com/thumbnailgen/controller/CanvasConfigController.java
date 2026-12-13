package com.thumbnailgen.controller;

import com.thumbnailgen.dto.AllowedImageTypesResponse;
import com.thumbnailgen.dto.AspectRatioResponse;
import com.thumbnailgen.dto.AspectToleranceResponse;
import com.thumbnailgen.dto.CanvasSize;
import com.thumbnailgen.dto.DefaultPlacementResponse;
import com.thumbnailgen.dto.OutputFormat;
import com.thumbnailgen.dto.PlacementRectResponse;
import com.thumbnailgen.dto.RecommendedDimensionsResponse;
import com.thumbnailgen.dto.SafeZoneResponse;
import com.thumbnailgen.dto.TargetDimensionsResponse;
import com.thumbnailgen.dto.TextPlacementsResponse;
import com.thumbnailgen.dto.ThumbnailDefaults;
import com.thumbnailgen.service.ImageDimensionValidator;
import com.thumbnailgen.service.ImageEnhancer;
import com.thumbnailgen.service.TextPlacement;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only canvas, upload and layout settings used by thumbnail generation.
 */
@RestController
@RequestMapping("/api")
public class CanvasConfigController {

    static final List<String> CONTENT_TYPES = List.of(
            "image/*",
            MediaType.APPLICATION_OCTET_STREAM_VALUE);

    private static final String[] PLACEMENT_NAMES = {"top", "bottom", "left", "right", "center"};

    /** Upload content types the thumbnail API accepts. */
    @GetMapping("/allowed-image-types")
    public AllowedImageTypesResponse allowedImageTypes() {
        return new AllowedImageTypesResponse(
                CONTENT_TYPES,
                "Uploads must be non-empty images (image/*) or unlabeled binary (application/octet-stream).");
    }

    /** Fixed YouTube thumbnail canvas and its simplified ratio. */
    @GetMapping("/aspect-ratio")
    public AspectRatioResponse aspectRatio() {
        int width = ImageEnhancer.TARGET_WIDTH;
        int height = ImageEnhancer.TARGET_HEIGHT;
        return new AspectRatioResponse(simplifyRatio(width, height), width, height);
    }

    /** How far an upload may stray from 16:9 before a warning is raised. */
    @GetMapping("/aspect-tolerance")
    public AspectToleranceResponse aspectTolerance() {
        return new AspectToleranceResponse(ImageDimensionValidator.ASPECT_TOLERANCE);
    }

    /** The 1280x720 thumbnail canvas used for generation. */
    @GetMapping("/canvas")
    public CanvasSize canvas() {
        return new CanvasSize(ImageEnhancer.TARGET_WIDTH, ImageEnhancer.TARGET_HEIGHT);
    }

    /** Recommended size for uploaded thumbnail images. */
    @GetMapping("/recommended-dimensions")
    public RecommendedDimensionsResponse recommendedDimensions() {
        return new RecommendedDimensionsResponse(
                ImageDimensionValidator.RECOMMENDED_WIDTH,
                ImageDimensionValidator.RECOMMENDED_HEIGHT);
    }

    /** Output size every generated thumbnail is scaled to. */
    @GetMapping("/target-dimensions")
    public TargetDimensionsResponse targetDimensions() {
        return new TargetDimensionsResponse(ImageEnhancer.TARGET_WIDTH, ImageEnhancer.TARGET_HEIGHT);
    }

    /** Title safe zone for the 1280x720 canvas. */
    @GetMapping("/safe-zone")
    public SafeZoneResponse safeZone() {
        Rectangle zone = TextPlacement.safeZone(ImageEnhancer.TARGET_WIDTH, ImageEnhancer.TARGET_HEIGHT);
        return new SafeZoneResponse(zone.x, zone.y, zone.width, zone.height);
    }

    /** Named title placement rectangles inside the safe zone. */
    @GetMapping("/text-placements")
    public TextPlacementsResponse textPlacements() {
        Rectangle safe = TextPlacement.safeZone(ImageEnhancer.TARGET_WIDTH, ImageEnhancer.TARGET_HEIGHT);
        List<PlacementRectResponse> placements = new ArrayList<>();
        for (String name : PLACEMENT_NAMES) {
            Rectangle rect = TextPlacement.getPlacementArea(safe, name);
            placements.add(new PlacementRectResponse(name, rect.x, rect.y, rect.width, rect.height));
        }
        return new TextPlacementsResponse(placements);
    }

    /** Text placement used when a request names none. */
    @GetMapping("/default-placement")
    public DefaultPlacementResponse defaultPlacement() {
        return new DefaultPlacementResponse(TextPlacement.DEFAULT_PLACEMENT);
    }

    /** Image format returned by the generation endpoints. */
    @GetMapping("/output-format")
    public OutputFormat outputFormat() {
        return new OutputFormat("png", MediaType.IMAGE_PNG_VALUE);
    }

    /** Summary of the generator's defaults. */
    @GetMapping("/defaults")
    public ThumbnailDefaults defaults() {
        return new ThumbnailDefaults(
                "1.2.0",
                ImageEnhancer.TARGET_WIDTH,
                ImageEnhancer.TARGET_HEIGHT,
                "png",
                MediaType.IMAGE_PNG_VALUE,
                60);
    }

    static String simplifyRatio(int width, int height) {
        if (width <= 0 || height <= 0) {
            return "1:1";
        }
        int divisor = gcd(width, height);
        return (width / divisor) + ":" + (height / divisor);
    }

    private static int gcd(int a, int b) {
        int x = Math.abs(a);
        int y = Math.abs(b);
        while (y != 0) {
            int next = x % y;
            x = y;
            y = next;
        }
        return x == 0 ? 1 : x;
    }
}
