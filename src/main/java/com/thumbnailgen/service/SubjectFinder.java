package com.thumbnailgen.service;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Finds where the person in a photo is, from skin-tone pixels, so the title can be kept off
 * their face. Runs locally with no API key: it looks for the largest patch of skin-coloured
 * cells and returns its box, or null when the photo shows no clear person.
 */
public final class SubjectFinder {

    /** Cells across the image; rows follow from the aspect ratio. */
    static final int GRID_COLUMNS = 32;
    /** Pixels sampled per cell side. */
    static final int SAMPLES_PER_CELL_SIDE = 6;
    /** Share of a cell's samples that must be skin-coloured for the cell to count as skin. */
    static final double SKIN_CELL_SHARE = 0.35;
    /** Smallest patch, as a share of all cells, that counts as a person rather than noise. */
    static final double MIN_SUBJECT_SHARE = 0.015;
    /** Above this share of skin cells the photo is a skin-toned scene (sand, a wall), not a person. */
    static final double MAX_SKIN_SHARE = 0.6;
    /** Padding added on each side of the patch, as a share of its size, to cover hair and edges. */
    static final double PADDING = 0.15;

    private SubjectFinder() {
    }

    /**
     * Box around the largest skin-coloured patch in {@code img}, padded and clipped to the
     * image, or null when there is no clear person.
     */
    public static Rectangle find(BufferedImage img) {
        int width = img.getWidth();
        int height = img.getHeight();
        int cols = Math.min(GRID_COLUMNS, width);
        int rows = Math.max(1, Math.min(height, Math.round((float) cols * height / width)));
        boolean[][] skin = new boolean[rows][cols];
        int skinCells = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                skin[r][c] = isSkinCell(img, c * width / cols, r * height / rows,
                        (c + 1) * width / cols, (r + 1) * height / rows);
                if (skin[r][c]) {
                    skinCells++;
                }
            }
        }
        int totalCells = rows * cols;
        if (skinCells == 0 || skinCells > totalCells * MAX_SKIN_SHARE) {
            return null;
        }
        int[] best = largestPatch(skin, rows, cols);
        if (best == null || best[4] < totalCells * MIN_SUBJECT_SHARE) {
            return null;
        }
        int x0 = best[0] * width / cols;
        int y0 = best[1] * height / rows;
        int x1 = (best[2] + 1) * width / cols;
        int y1 = (best[3] + 1) * height / rows;
        int padX = (int) Math.round((x1 - x0) * PADDING);
        int padY = (int) Math.round((y1 - y0) * PADDING);
        Rectangle padded = new Rectangle(x0 - padX, y0 - padY, x1 - x0 + 2 * padX, y1 - y0 + 2 * padY);
        return padded.intersection(new Rectangle(0, 0, width, height));
    }

    /**
     * Share of {@code subject} that lies inside {@code area}, from 0 (none, or no subject) to 1.
     */
    public static double overlapShare(Rectangle area, Rectangle subject) {
        if (subject == null || subject.isEmpty()) {
            return 0;
        }
        Rectangle shared = area.intersection(subject);
        if (shared.isEmpty()) {
            return 0;
        }
        return (double) shared.width * shared.height / ((double) subject.width * subject.height);
    }

    /**
     * Whether a pixel's colour falls in the usual skin range, using the YCbCr rule that works
     * across light and dark skin tones.
     */
    static boolean isSkin(int rgb) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        double y = 0.299 * r + 0.587 * g + 0.114 * b;
        double cb = 128 - 0.168736 * r - 0.331264 * g + 0.5 * b;
        double cr = 128 + 0.5 * r - 0.418688 * g - 0.081312 * b;
        return y > 40 && cb >= 77 && cb <= 127 && cr >= 133 && cr <= 173;
    }

    private static boolean isSkinCell(BufferedImage img, int x0, int y0, int x1, int y1) {
        int samples = 0;
        int skin = 0;
        int stepX = Math.max(1, (x1 - x0) / SAMPLES_PER_CELL_SIDE);
        int stepY = Math.max(1, (y1 - y0) / SAMPLES_PER_CELL_SIDE);
        for (int y = y0 + stepY / 2; y < y1; y += stepY) {
            for (int x = x0 + stepX / 2; x < x1; x += stepX) {
                samples++;
                if (isSkin(img.getRGB(x, y))) {
                    skin++;
                }
            }
        }
        return samples > 0 && skin >= samples * SKIN_CELL_SHARE;
    }

    /** Bounds {minCol, minRow, maxCol, maxRow, cellCount} of the largest 4-connected patch. */
    private static int[] largestPatch(boolean[][] skin, int rows, int cols) {
        boolean[][] seen = new boolean[rows][cols];
        int[] best = null;
        Deque<int[]> queue = new ArrayDeque<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!skin[r][c] || seen[r][c]) {
                    continue;
                }
                int[] patch = {c, r, c, r, 0};
                seen[r][c] = true;
                queue.add(new int[]{r, c});
                while (!queue.isEmpty()) {
                    int[] cell = queue.poll();
                    patch[0] = Math.min(patch[0], cell[1]);
                    patch[1] = Math.min(patch[1], cell[0]);
                    patch[2] = Math.max(patch[2], cell[1]);
                    patch[3] = Math.max(patch[3], cell[0]);
                    patch[4]++;
                    int[][] next = {{cell[0] - 1, cell[1]}, {cell[0] + 1, cell[1]},
                        {cell[0], cell[1] - 1}, {cell[0], cell[1] + 1}};
                    for (int[] n : next) {
                        if (n[0] >= 0 && n[0] < rows && n[1] >= 0 && n[1] < cols
                                && skin[n[0]][n[1]] && !seen[n[0]][n[1]]) {
                            seen[n[0]][n[1]] = true;
                            queue.add(n);
                        }
                    }
                }
                if (best == null || patch[4] > best[4]) {
                    best = patch;
                }
            }
        }
        return best;
    }
}
