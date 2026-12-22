package com.thumbnailgen.service;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hides parts of a thumbnail (an email address, a number plate, a stranger's face) with a heavy blur
 * or with big pixel blocks. The rest of the image is left exactly as it was.
 */
public final class RegionBlur {

    /** Most areas one request can hide. */
    public static final int MAX_REGIONS = 5;
    /** Smallest width or height of an area, in pixels. */
    public static final int MIN_REGION_SIZE = 4;

    /** Smallest block, in pixels, so even a tiny area loses its detail. */
    static final int MIN_BLOCK = 12;
    /** Blocks per short side of an area: fewer means coarser, so text inside can't be read back. */
    static final int BLOCKS_PER_SHORT_SIDE = 4;

    /** How an area is hidden. */
    public enum Mode {
        /** Smooth, heavy blur. */
        BLUR("blur"),
        /** Big square blocks of one colour each. */
        PIXELATE("pixelate");

        private final String value;

        Mode(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        /** Parses a request value; a missing or blank value means {@link #BLUR}. */
        public static Mode parse(String requested) {
            if (requested == null || requested.isBlank()) {
                return BLUR;
            }
            String key = requested.trim().toLowerCase(Locale.ROOT);
            for (Mode mode : values()) {
                if (mode.value.equals(key)) {
                    return mode;
                }
            }
            throw new IllegalArgumentException("mode must be blur or pixelate");
        }
    }

    private RegionBlur() {
    }

    /**
     * Parses {@code x,y,w,h} areas separated by {@code ;} or new lines, in the image's own pixels.
     * At least one and at most {@value #MAX_REGIONS} areas; each must be at least
     * {@value #MIN_REGION_SIZE} pixels wide and high. Shape checks only: see {@link #clip}.
     */
    public static List<Rectangle> parseRegions(String raw) {
        List<Rectangle> regions = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split("[;\\r\\n]+")) {
                if (part.isBlank()) {
                    continue;
                }
                regions.add(parseRegion(part.trim()));
            }
        }
        if (regions.isEmpty()) {
            throw new IllegalArgumentException("regions must list at least one area as x,y,w,h");
        }
        if (regions.size() > MAX_REGIONS) {
            throw new IllegalArgumentException("regions must list at most " + MAX_REGIONS + " areas");
        }
        return regions;
    }

    private static Rectangle parseRegion(String part) {
        String[] numbers = part.split("\\s*,\\s*");
        if (numbers.length != 4) {
            throw new IllegalArgumentException("each region must be x,y,w,h, got \"" + part + "\"");
        }
        int[] v = new int[4];
        for (int i = 0; i < 4; i++) {
            try {
                v[i] = Integer.parseInt(numbers[i].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("each region must be x,y,w,h in whole pixels, got \"" + part + "\"");
            }
        }
        if (v[2] < MIN_REGION_SIZE || v[3] < MIN_REGION_SIZE) {
            throw new IllegalArgumentException("each region must be at least " + MIN_REGION_SIZE
                    + " pixels wide and high, got \"" + part + "\"");
        }
        return new Rectangle(v[0], v[1], v[2], v[3]);
    }

    /**
     * Trims an area to the image. An area that ends up smaller than {@value #MIN_REGION_SIZE} pixels
     * either way, because it lies (almost) outside the image, is refused, so a typo doesn't quietly
     * leave something visible.
     */
    static Rectangle clip(Rectangle region, int width, int height) {
        Rectangle inside = region.intersection(new Rectangle(0, 0, width, height));
        if (inside.width < MIN_REGION_SIZE || inside.height < MIN_REGION_SIZE) {
            throw new IllegalArgumentException("region " + region.x + "," + region.y + "," + region.width + ","
                    + region.height + " is outside the " + width + "x" + height + " image");
        }
        return inside;
    }

    /** Returns a copy of {@code src} with every area hidden. */
    public static BufferedImage apply(BufferedImage src, List<Rectangle> regions, Mode mode) {
        List<Rectangle> clipped = new ArrayList<>();
        for (Rectangle region : regions) {
            clipped.add(clip(region, src.getWidth(), src.getHeight()));
        }
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int[] all = src.getRGB(0, 0, src.getWidth(), src.getHeight(), null, 0, src.getWidth());
        out.setRGB(0, 0, src.getWidth(), src.getHeight(), all, 0, src.getWidth());
        for (Rectangle area : clipped) {
            hide(out, area, mode == null ? Mode.BLUR : mode);
        }
        return out;
    }

    /** Block size for an area: coarse enough that nothing inside it can be read. */
    static int blockSize(Rectangle area) {
        return Math.max(MIN_BLOCK, Math.min(area.width, area.height) / BLOCKS_PER_SHORT_SIDE);
    }

    private static void hide(BufferedImage img, Rectangle area, Mode mode) {
        int block = blockSize(area);
        int cols = (area.width + block - 1) / block;
        int rows = (area.height + block - 1) / block;
        int[] pixels = img.getRGB(area.x, area.y, area.width, area.height, null, 0, area.width);
        double[][] cells = averageCells(pixels, area.width, area.height, block, cols, rows);

        for (int y = 0; y < area.height; y++) {
            for (int x = 0; x < area.width; x++) {
                double[] c = mode == Mode.PIXELATE
                        ? cells[y / block * cols + x / block]
                        : interpolate(cells, cols, rows, (x + 0.5) / block - 0.5, (y + 0.5) / block - 0.5);
                pixels[y * area.width + x] = pack(c);
            }
        }
        img.setRGB(area.x, area.y, area.width, area.height, pixels, 0, area.width);
    }

    /** Mean alpha, red, green and blue of each block, row by row. */
    private static double[][] averageCells(int[] pixels, int w, int h, int block, int cols, int rows) {
        double[][] cells = new double[cols * rows][4];
        int[] counts = new int[cols * rows];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y / block * cols + x / block;
                int argb = pixels[y * w + x];
                cells[i][0] += (argb >>> 24) & 0xFF;
                cells[i][1] += (argb >> 16) & 0xFF;
                cells[i][2] += (argb >> 8) & 0xFF;
                cells[i][3] += argb & 0xFF;
                counts[i]++;
            }
        }
        for (int i = 0; i < cells.length; i++) {
            for (int k = 0; k < 4; k++) {
                cells[i][k] /= counts[i];
            }
        }
        return cells;
    }

    /** Smoothly blends the four block colours around a point given in block units. */
    private static double[] interpolate(double[][] cells, int cols, int rows, double cx, double cy) {
        double fx = Math.max(0, Math.min(cols - 1, cx));
        double fy = Math.max(0, Math.min(rows - 1, cy));
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(cols - 1, x0 + 1);
        int y1 = Math.min(rows - 1, y0 + 1);
        double tx = fx - x0;
        double ty = fy - y0;
        double[] out = new double[4];
        for (int k = 0; k < 4; k++) {
            double top = cells[y0 * cols + x0][k] * (1 - tx) + cells[y0 * cols + x1][k] * tx;
            double bottom = cells[y1 * cols + x0][k] * (1 - tx) + cells[y1 * cols + x1][k] * tx;
            out[k] = top * (1 - ty) + bottom * ty;
        }
        return out;
    }

    private static int pack(double[] argb) {
        int a = (int) Math.round(argb[0]);
        int r = (int) Math.round(argb[1]);
        int g = (int) Math.round(argb[2]);
        int b = (int) Math.round(argb[3]);
        return a << 24 | r << 16 | g << 8 | b;
    }
}
