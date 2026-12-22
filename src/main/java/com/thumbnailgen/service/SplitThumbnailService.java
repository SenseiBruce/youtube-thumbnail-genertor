package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Makes a split thumbnail (before/after, this vs that) from two photos.
 */
@Service
public class SplitThumbnailService {

    public byte[] split(byte[] leftBytes, byte[] rightBytes, SplitLayout.Divider divider,
                        String leftLabel, String rightLabel, boolean vs, ThumbnailFormat format) throws IOException {
        BufferedImage left = read(leftBytes, "left");
        BufferedImage right = read(rightBytes, "right");
        return ThumbnailEncoder.encode(SplitLayout.render(left, right, divider, leftLabel, rightLabel, vs), format);
    }

    private static BufferedImage read(byte[] bytes, String field) throws IOException {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException(field + " photo must not be empty");
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        if (image == null) {
            throw new IllegalArgumentException(field + " photo must be a readable image");
        }
        return image;
    }
}
