package com.thumbnailgen.service;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Makes a whole series of thumbnails at once: one per CSV row, all on the same photo and in the
 * same look, zipped with a {@code thumbnails.csv} that says which file has which title.
 */
@Service
public class BatchThumbnailService {

    /** Name of the list of files and titles inside the zip. */
    public static final String MANIFEST = "thumbnails.csv";
    static final int MAX_SLUG_LENGTH = 40;

    /**
     * Settings sent with the batch that apply to every row unless the row sets its own.
     *
     * @param csv       the rows, see {@link TitleCsv}
     * @param style     style preset for rows without one, or null
     * @param color     title fill (hex) laid over every row's style, or null
     * @param outline   title outline (hex) laid over every row's style, or null
     * @param placement title placement for every row, or null to use each style's own or the automatic spot
     */
    public record BatchRequest(String csv, String style, String color, String outline, String placement) {
    }

    private final ImageService imageService;

    public BatchThumbnailService(ImageService imageService) {
        this.imageService = imageService;
    }

    /**
     * Zip of one thumbnail per row of {@code request.csv()}, named {@code 01-title-words.png} and
     * so on, plus {@value #MANIFEST}. {@code base} gives the format, call-to-action (for rows
     * without their own), fit, logo and pop for every row. Every row is checked before any
     * image is made.
     */
    public byte[] generateZip(byte[] imageBytes, BatchRequest request, ThumbnailOptions base) throws IOException {
        List<TitleCsv.Row> rows = TitleCsv.parse(request.csv());
        List<ThumbnailOptions> options = new ArrayList<>();
        for (TitleCsv.Row row : rows) {
            options.add(optionsFor(row, request, base));
        }
        String extension = base.format().getFileExtension();
        StringBuilder manifest = new StringBuilder("file,title\n");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (int i = 0; i < rows.size(); i++) {
                String title = rows.get(i).title();
                String name = fileName(i + 1, title, extension);
                zip.putNextEntry(new ZipEntry(name));
                zip.write(imageService.generateThumbnail(imageBytes, title, options.get(i)));
                zip.closeEntry();
                manifest.append(name).append(',').append(csvCell(title)).append('\n');
            }
            zip.putNextEntry(new ZipEntry(MANIFEST));
            zip.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    private static ThumbnailOptions optionsFor(TitleCsv.Row row, BatchRequest request, ThumbnailOptions base) {
        try {
            String presetId = row.style() != null ? row.style() : request.style();
            TitleStyle style = TitleStyle.resolve(presetId, request.color(), request.outline());
            boolean placementSent = request.placement() != null && !request.placement().isBlank();
            String placement = !placementSent && style != null
                    ? style.placement()
                    : TextPlacement.resolvePlacement(request.placement());
            ThumbnailOptions options = base.withStyle(style).withPlacement(placement);
            if (row.cta() != null) {
                options = options.withCta(ThumbnailTextRenderer.resolveCta(row.cta()));
            }
            return options;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("line " + row.line() + ": " + e.getMessage(), e);
        }
    }

    /** {@code 03-i-quit-my-job.png}: the row number, then the title's words. */
    static String fileName(int number, String title, String extension) {
        return String.format(Locale.ROOT, "%02d-%s.%s", number, slug(title), extension);
    }

    static String slug(String title) {
        String slug = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.length() > MAX_SLUG_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_LENGTH).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "thumbnail" : slug;
    }

    private static String csvCell(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
