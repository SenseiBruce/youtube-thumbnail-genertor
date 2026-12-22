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
        return generateThumbnail(imageBytes, title, ThumbnailOptions.defaults());
    }

    public byte[] generateThumbnail(byte[] imageBytes, String title, ThumbnailFormat format) throws IOException {
        return generateThumbnail(imageBytes, title, ThumbnailOptions.defaults().withFormat(format));
    }

    /**
     * Generates a thumbnail with {@code cta} as the call-to-action, or with no CTA when it is null.
     */
    public byte[] generateThumbnail(byte[] imageBytes, String title, ThumbnailFormat format, String cta)
            throws IOException {
        return generateThumbnail(imageBytes, title, ThumbnailOptions.defaults().withFormat(format).withCta(cta));
    }

    public byte[] generateThumbnail(byte[] imageBytes, String title, ThumbnailOptions options) throws IOException {
        BufferedImage src = readImage(imageBytes);
        BufferedImage enhanced = prepareBackground(src, options);
        BufferedImage finalImage = textRenderer.drawSmartTitle(
                enhanced, title, options.cta(), options.placement(), options.style());
        return ThumbnailEncoder.encode(withLogo(enhanced, finalImage, options), options.format());
    }

    public byte[] generateAIThumbnail(byte[] imageBytes, AIAssistantService.ThumbnailStyle aiStyle) throws IOException {
        return generateAIThumbnail(imageBytes, aiStyle, ThumbnailOptions.defaults());
    }

    public byte[] generateAIThumbnail(
            byte[] imageBytes, AIAssistantService.ThumbnailStyle aiStyle, ThumbnailFormat format) throws IOException {
        return generateAIThumbnail(imageBytes, aiStyle, ThumbnailOptions.defaults().withFormat(format));
    }

    /**
     * Generates an AI-styled thumbnail; the CTA in {@code options} is not used here.
     */
    public byte[] generateAIThumbnail(
            byte[] imageBytes, AIAssistantService.ThumbnailStyle aiStyle, ThumbnailOptions options)
            throws IOException {
        BufferedImage src = readImage(imageBytes);
        BufferedImage enhanced = prepareBackground(src, options);
        BufferedImage finalImage = textRenderer.drawAIStyledTitle(enhanced, aiStyle);
        return ThumbnailEncoder.encode(withLogo(enhanced, finalImage, options), options.format());
    }

    private BufferedImage prepareBackground(BufferedImage src, ThumbnailOptions options) {
        BufferedImage enhanced = imageEnhancer.enhance(src, options.fit());
        BufferedImage popped = options.pop() ? ColorPop.apply(enhanced) : enhanced;
        return options.vignette() ? Vignette.apply(popped) : popped;
    }

    private static BufferedImage withLogo(BufferedImage beforeText, BufferedImage withText, ThumbnailOptions options) {
        ChannelLogo logo = options.logo();
        return logo == null ? withText : logo.stampOnto(beforeText, withText);
    }

    private static BufferedImage readImage(byte[] imageBytes) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IOException("Invalid image file");
        }
        return src;
    }
}
