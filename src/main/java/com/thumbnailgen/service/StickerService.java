package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Adds stickers (a corner badge, an arrow, a ring) to a finished thumbnail, at its own size.
 */
@Service
public class StickerService {

    public byte[] apply(byte[] imageBytes, StickerRequest request, ThumbnailFormat format) throws IOException {
        if (request == null || request.isEmpty()) {
            throw new IllegalArgumentException("send badge, arrow or circle");
        }
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (src == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        return ThumbnailEncoder.encode(Stickers.apply(src, request), format);
    }
}
