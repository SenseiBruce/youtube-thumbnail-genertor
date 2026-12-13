package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

@Service
public class ImageService {

    private final ImageEnhancer imageEnhancer;
    private final ThumbnailTextRenderer textRenderer;

    public ImageService(ImageEnhancer imageEnhancer, ThumbnailTextRenderer textRenderer) {
        this.imageEnhancer = imageEnhancer;
        this.textRenderer = textRenderer;
    }

    public byte[] generateThumbnail(byte[] imageBytes, String title) throws IOException {
        return generateThumbnail(imageBytes, title, ThumbnailFormat.PNG);
    }

    public byte[] generateThumbnail(byte[] imageBytes, String title, ThumbnailFormat format) throws IOException {
        return generateThumbnail(imageBytes, title, format, ThumbnailTextRenderer.DEFAULT_CTA);
    }

    /**
     * Generates a thumbnail with {@code cta} as the call-to-action, or with no CTA when it is null.
     */
    public byte[] generateThumbnail(byte[] imageBytes, String title, ThumbnailFormat format, String cta)
            throws IOException {
        BufferedImage src = readImage(imageBytes);
        BufferedImage enhanced = imageEnhancer.enhance(src);
        BufferedImage finalImage = textRenderer.drawSmartTitle(enhanced, title, cta);
        return ThumbnailEncoder.encode(finalImage, format);
    }

    public byte[] generateAIThumbnail(byte[] imageBytes, AIAssistantService.ThumbnailStyle aiStyle) throws IOException {
        return generateAIThumbnail(imageBytes, aiStyle, ThumbnailFormat.PNG);
    }

    public byte[] generateAIThumbnail(
            byte[] imageBytes, AIAssistantService.ThumbnailStyle aiStyle, ThumbnailFormat format) throws IOException {
        BufferedImage src = readImage(imageBytes);
        BufferedImage enhanced = imageEnhancer.enhance(src);
        BufferedImage finalImage = textRenderer.drawAIStyledTitle(enhanced, aiStyle);
        return ThumbnailEncoder.encode(finalImage, format);
    }

    private static BufferedImage readImage(byte[] imageBytes) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IOException("Invalid image file");
        }
        return src;
    }
}
