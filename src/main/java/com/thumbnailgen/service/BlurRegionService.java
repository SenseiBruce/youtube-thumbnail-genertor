package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

/**
 * Hides parts of an image (an email, a number plate, a face) before it becomes a thumbnail.
 */
@Service
public class BlurRegionService {

    public byte[] hide(byte[] imageBytes, List<Rectangle> regions, RegionBlur.Mode mode, ThumbnailFormat format)
            throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        return ThumbnailEncoder.encode(RegionBlur.apply(src, regions, mode), format);
    }
}
