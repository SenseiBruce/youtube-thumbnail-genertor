package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Adds a coloured frame to a finished thumbnail, at its own size.
 */
@Service
public class BorderService {

    public byte[] frame(byte[] imageBytes, Color color, Color color2, int width, ThumbnailFormat format)
            throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        return ThumbnailEncoder.encode(ThumbnailBorder.apply(src, color, color2, width), format);
    }
}
