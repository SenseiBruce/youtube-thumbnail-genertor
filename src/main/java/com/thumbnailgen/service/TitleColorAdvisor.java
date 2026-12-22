package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Reads a photo's main colours and suggests title colours that stand out against them, each with an
 * outline, ready to send as {@code color} and {@code outline} to the generate endpoints.
 */
@Service
public class TitleColorAdvisor {

    /** One of the photo's main colours and how much of the photo it covers. */
    public record Swatch(Color color, double share) {

        public String hex() {
            return toHex(color);
        }

        /** Share of the photo in whole percent. */
        public int percent() {
            return (int) Math.round(share * 100);
        }
    }

    /** A title fill and outline, with how strongly the fill stands out against the photo. */
    public record Suggestion(String name, Color fill, Color outline, double contrast) {

        public String fillHex() {
            return toHex(fill);
        }

        public String outlineHex() {
            return toHex(outline);
        }
    }

    /** What the advisor found: the photo's main colours, largest first, and title colours, best first. */
    public record Advice(List<Swatch> palette, List<Suggestion> suggestions) {
    }

    /** Bold colours that read well as thumbnail titles, in the order used to break ties. */
    static final List<Suggestion> CANDIDATES = List.of(
            candidate("yellow", 0xFFFF00),
            candidate("white", 0xFFFFFF),
            candidate("red", 0xFF2D2D),
            candidate("cyan", 0x00E5FF),
            candidate("lime", 0x76FF03),
            candidate("orange", 0xFF9100),
            candidate("pink", 0xFF00AA),
            candidate("black", 0x111111));

    /** Most main colours reported. */
    static final int PALETTE_SIZE = 5;
    /** Most title colours suggested. */
    static final int SUGGESTION_COUNT = 3;
    /** Photos are sampled on a grid at most this many points wide, which is plenty to find main colours. */
    static final int SAMPLE_WIDTH = 160;
    /** Bits kept per colour channel when grouping similar colours together. */
    static final int BITS_PER_CHANNEL = 3;
    /** A candidate this close (RGB distance) to one of the photo's main colours would blend into it. */
    static final double BLEND_DISTANCE = 120;
    /** Main colours covering at least this share of the photo count when checking for blending. */
    static final double BLEND_MIN_SHARE = 0.10;
    /** How much a candidate that blends into the photo is marked down. */
    static final double BLEND_PENALTY = 0.5;
    /** Pixels more transparent than this are ignored. */
    static final int MIN_ALPHA = 128;

    public Advice advise(byte[] imageBytes) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (image == null) {
            throw new IllegalArgumentException("Uploaded file must be a readable image");
        }
        List<Swatch> palette = palette(image);
        return new Advice(palette, suggest(palette));
    }

    /**
     * The photo's main colours, largest first: similar colours are grouped and each group is reported
     * as its average colour, with the share of the photo's visible pixels it covers.
     */
    static List<Swatch> palette(BufferedImage image) {
        int buckets = 1 << (BITS_PER_CHANNEL * 3);
        long[] counts = new long[buckets];
        long[] reds = new long[buckets];
        long[] greens = new long[buckets];
        long[] blues = new long[buckets];
        int step = Math.max(1, (int) Math.ceil((double) image.getWidth() / SAMPLE_WIDTH));
        long total = 0;
        for (int y = step / 2; y < image.getHeight(); y += step) {
            for (int x = step / 2; x < image.getWidth(); x += step) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) < MIN_ALPHA) {
                    continue;
                }
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                int shift = 8 - BITS_PER_CHANNEL;
                int bucket = ((r >> shift) << (BITS_PER_CHANNEL * 2)) | ((g >> shift) << BITS_PER_CHANNEL) | (b >> shift);
                counts[bucket]++;
                reds[bucket] += r;
                greens[bucket] += g;
                blues[bucket] += b;
                total++;
            }
        }
        if (total == 0) {
            throw new IllegalArgumentException("Image has no visible pixels to read colours from");
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < buckets; i++) {
            if (counts[i] > 0) {
                order.add(i);
            }
        }
        order.sort(Comparator.comparingLong((Integer i) -> counts[i]).reversed().thenComparing(i -> i));
        List<Swatch> palette = new ArrayList<>();
        for (int i : order.subList(0, Math.min(PALETTE_SIZE, order.size()))) {
            Color average = new Color(
                    (int) Math.round((double) reds[i] / counts[i]),
                    (int) Math.round((double) greens[i] / counts[i]),
                    (int) Math.round((double) blues[i] / counts[i]));
            palette.add(new Swatch(average, (double) counts[i] / total));
        }
        return palette;
    }

    /**
     * Title colours that stand out best against {@code palette}, best first. Each candidate is scored by
     * its contrast ratio against the main colours, weighted by how much of the photo each covers, and
     * marked down when it is close to a large main colour, since it would blend into that part of the photo.
     */
    static List<Suggestion> suggest(List<Swatch> palette) {
        double covered = 0;
        for (Swatch swatch : palette) {
            covered += swatch.share();
        }
        List<Suggestion> scored = new ArrayList<>();
        List<Double> scores = new ArrayList<>();
        for (Suggestion candidate : CANDIDATES) {
            double weighted = 0;
            boolean blends = false;
            for (Swatch swatch : palette) {
                weighted += swatch.share() * contrastRatio(candidate.fill(), swatch.color());
                if (swatch.share() >= BLEND_MIN_SHARE && distance(candidate.fill(), swatch.color()) < BLEND_DISTANCE) {
                    blends = true;
                }
            }
            double contrast = weighted / covered;
            scored.add(new Suggestion(candidate.name(), candidate.fill(), candidate.outline(),
                    Math.round(contrast * 10) / 10.0));
            scores.add(blends ? contrast * BLEND_PENALTY : contrast);
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < scored.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingDouble((Integer i) -> scores.get(i)).reversed().thenComparing(i -> i));
        List<Suggestion> best = new ArrayList<>();
        for (int i : order.subList(0, SUGGESTION_COUNT)) {
            best.add(scored.get(i));
        }
        return best;
    }

    /** WCAG contrast ratio between two colours, from 1 (same) to 21 (black on white). */
    static double contrastRatio(Color a, Color b) {
        double la = relativeLuminance(a);
        double lb = relativeLuminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    static double relativeLuminance(Color c) {
        return 0.2126 * linear(c.getRed()) + 0.7152 * linear(c.getGreen()) + 0.0722 * linear(c.getBlue());
    }

    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static double distance(Color a, Color b) {
        int dr = a.getRed() - b.getRed();
        int dg = a.getGreen() - b.getGreen();
        int db = a.getBlue() - b.getBlue();
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    private static Suggestion candidate(String name, int rgb) {
        Color fill = new Color(rgb);
        return new Suggestion(name, fill, TitleStyle.contrastingOutline(fill), 0);
    }

    static String toHex(Color c) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }
}
