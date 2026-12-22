# Changelog

All notable changes to this project are documented in this file.

## [Unreleased]

### Added
- `POST /api/thumbnail/border` draws a coloured frame around any thumbnail, in one colour or a two-colour gradient (`color`, `color2`, `width` 4–60)
- `POST /api/thumbnail/blur` blurs or pixelates up to 5 areas of an image (`regions` as `x,y,w,h`), to hide an email, a phone number, a number plate or a face before posting
- `POST /api/thumbnail/split` makes a before/after or versus thumbnail from two photos side by side, with a diagonal or straight divider, optional labels at the top of each side and an optional VS badge
- `POST /api/thumbnail/batch` makes a whole series of thumbnails from a CSV of titles (up to 25, with optional per-row `cta` and `style`) on one photo, zipped with a `thumbnails.csv` list
- `POST /api/thumbnail/stickers` adds a corner badge (`NEW`, `PART 2`), an arrow pointing at a spot and/or a ring around it to any thumbnail
- Automatic title placement on `POST /api/thumbnail/generate` and `/generate-variants` keeps the title and call-to-action off the person's face in the photo (found from skin tones on the server, no API key)
- `POST /api/thumbnail/social-pack` turns a finished thumbnail into a ZIP of four JPEGs for sharing: YouTube 1280×720, square 1080×1080, 4:5 portrait 1080×1350 and 9:16 vertical 1080×1920
- `POST /api/thumbnail/overlay-check` marks where YouTube covers a thumbnail (video-length badge, hover buttons, progress bar) so nothing important hides under them
- `POST /api/thumbnail/suggest-colors` reads a photo's main colours and suggests three title colours with outlines that stand out against it, ready to send as `color` and `outline`
- `vignette=true` on `POST /api/thumbnail/generate`, `/ai-generate` and `/generate-variants` darkens the photo towards its edges so the subject and title stand out
- `POST /api/thumbnail/compare` puts 2–3 finished thumbnails side by side at the three feed sizes, labelled A, B and C, to pick one before uploading or testing
- `POST /api/thumbnail/validate-image` reports `brightness` and `contrast` and warns when a thumbnail is very dark, very bright or flat, so it would get lost in the feed
- `videoTitle` and `channel` on `POST /api/thumbnail/preview` print the video title (up to two lines) and channel name under each size, the way the feed shows them
- `color` and `outline` on `POST /api/thumbnail/generate` and `/generate-variants` set the title's own fill and outline colours (hex like `#FFD700`), alone or on top of a `style` preset
- `styles` on `POST /api/thumbnail/generate-variants` makes one variant per style preset (2–5) with the same title, to A/B test looks; the zip adds `styles.txt`
- `pop=true` on `POST /api/thumbnail/generate`, `/ai-generate` and `/generate-variants` makes the photo's colours bolder and its contrast stronger before the title is drawn
- `style` on `POST /api/thumbnail/generate` and `/generate-variants` applies a preset from `GET /api/style-presets` (title colour, outline, font and placement)
- `format=jpeg` on `POST /api/thumbnail/generate-variants` zips JPEG variants, each under YouTube's 2 MB limit, ready for Test & Compare
- Words wrapped in asterisks in a `/generate` title, like `*JOB*`, are drawn in an accent colour
- `POST /api/thumbnail/preview` shows a finished thumbnail at three small sizes with a video-length badge, on a dark or light page
- `POST /api/thumbnail/youtube-ready` turns a thumbnail made anywhere into a 1280×720 JPEG under YouTube's 2 MB limit
- `logo` on `POST /api/thumbnail/generate`, `/ai-generate` and `/generate-variants` stamps your channel logo in the clearest corner, never bottom-right where YouTube shows the video length
- `duration` on `POST /api/thumbnail/preview` (like `1:02:03`) prints your video's real length on the badge, so you see how much of the corner a long video's badge covers
- `titles` on `POST /api/thumbnail/generate-variants` takes 2–5 of your own titles, one per line, instead of generated hooks
- `placement` on `POST /api/thumbnail/generate`, `/ai-generate` and `/generate-variants` puts the title at `top`, `bottom`, `left`, `right` or `center` instead of the automatic spot
- `fit` on `POST /api/thumbnail/generate`, `/ai-generate` and `/generate-variants` chooses how a non-16:9 upload fills the frame: `crop` (default), `pad` (blurred background) or `stretch`
- `cta` on `POST /api/thumbnail/generate` and `/generate-variants` sets custom call-to-action text (up to 20 characters) or, when empty, leaves it off
- `format=jpeg` on `POST /api/thumbnail/generate` and `/ai-generate` returns a JPEG kept under YouTube's 2 MB thumbnail limit (PNG stays the default)
- `GET /api/title-font` returns the main title overlay font (`Impact`)
- `GET /api/cta-font` returns the CTA overlay font (`Arial`)
- `GET /api/default-cta` returns the default overlay CTA (`WATCH NOW`)
- `GET /api/overlay-alpha` returns the ending alpha of the title gradient overlay
- `GET /api/min-font-size` returns the title shrink floor (`30`)
- `GET /api/max-title-length` returns the 100-character title cap
- `GET /api/font-shrink-step` returns the title shrink step (`6`)
- `GET /api/target-dimensions` returns the 1280x720 thumbnail canvas size
- `POST /api/thumbnail/generate-variants` returns a ZIP of 2–5 distinct title-hook thumbnails plus `titles.txt`
- `POST /api/thumbnail/validate-title` advisory 100-character title check
- `POST /api/thumbnail/enhance-prompt` returns original and hook-enhanced titles without generating an image
- `POST /api/thumbnail/validate-image` advisory 1280×720 / 16:9 check
- `POST /api/thumbnail/validate-image` also reports `fileSizeBytes` and warns when the file is over YouTube's 2 MB thumbnail limit
- `GET /api/style-presets` returns named thumbnail palettes (colors, font, placement)
- `GET /api/fonts` lists overlay font families used by the renderer and style presets
- `GET /api/placements` lists overlay placement keys used by `TextPlacement`
- `GET /api/canvas` reports the 1280×720 thumbnail canvas size
- `GET /api/output-format` reports PNG (`image/png`) as the generated thumbnail format
- Weekly scheduled OWASP Dependency-Check (`owasp-weekly.yml`) instead of blocking every PR
- `GET /api/defaults` reports canvas size, PNG output, and recommended title length
- `GET /api/aspect-ratio` reports the 16:9 / 1280×720 YouTube thumbnail canvas
- `GET /api/allowed-image-types` documents accepted thumbnail upload content types
- `GET /api/safe-zone` reports the title layout rectangle for 1280×720
- `GET /api/text-placements` returns top/bottom/left/right/center title rectangles
- `GET /api/default-placement` returns the default text overlay zone (`center`)
- MIT `LICENSE`, `.editorconfig`, GitHub issue templates, and pull request template
- README license and community doc links

### Changed
- Titles too long to fit, even on three lines at the smallest size, are cut after the last whole word that fits and end with `...` instead of running off the image
- Long titles now wrap onto up to three lines at a larger size instead of shrinking on one line; short titles that already fit are drawn exactly as before
- Uploads that aren't 16:9 are now cropped to fill the frame instead of stretched; pass `fit=stretch` for the old behaviour
- Read-only config endpoints now live in three controllers (`CanvasConfigController`, `TextStyleConfigController`, `PromptConfigController`) instead of 32 one-endpoint classes; URLs and JSON are unchanged
- README: removed duplicated API rows and CI paragraph
- PR CI uses Trivy (minutes) instead of OWASP NVD download (hours); drop duplicate `mvn test` before `verify`; cancel in-progress runs; run push CI on `main` only
- `GET /api/overlay-threshold` returns the brightness-variance cutoff for title overlays
- `GET /api/title-stroke` returns title and CTA outline stroke widths
- `GET /api/shadow-offset` returns title and CTA drop-shadow pixel offsets
## [1.2.1] - 2026-08-21

### Removed
- `package.json` / `package-lock.json` npm shim (this is a Maven project)

### Changed
- CI `lint`/`test` jobs invoke `./mvnw -B checkstyle:check`, `./mvnw -B test`, and `./mvnw -B verify` directly
- Actuator health details always exposed; MockMvc test asserts `/actuator/health` is UP

## [1.2.0] - 2026-08-21


### Added
- `ImageEnhancer` and `ThumbnailTextRenderer` collaborators with dedicated tests
- DTO package (`ThumbnailStyleResponse`, `AiStyleRequest`) and image content-type checks
- `scripts/run-tests.sh`, `scripts/lock-deps.sh --check`, `dependencies-lock.json`, `package-lock.json`
- CI lockfile drift check and Surefire report artifacts
- `SECURITY.md`

### Changed
- `ImageService` is a thin facade over enhancer + text renderer
- README test/lock commands made explicit for fresh-clone buyers

## [1.1.0] - 2026-08-21

### Added
- `TextPlacement` helper with exhaustive placement region tests
- WireMock-backed OpenAI and HuggingFace integration tests (no live network)
- JaCoCo line-coverage gate (60%) bound to `./mvnw verify`
- Micrometer fallback counter `thumbnail.ai.fallback.count`
- Typed `AiIntegrationException` mapped to `ai_service_unavailable`
- Bean Validation (`@NotBlank` / `@NotNull`) on controller inputs
- Root `dependencies.lock` / `pom.lock` plus Makefile `test`/`lint`/`verify` targets
- CONTRIBUTING guide and split CI jobs named `lint` and `test`

### Changed
- Thumbnail output forced to exact 1280×720 via `Scalr.Mode.FIT_EXACT`
- AI provider URLs are configurable for local/stub testing

## [1.0.0] - 2025-11

### Added
- Initial Spring Boot thumbnail generator with ChatGPT + HuggingFace integration
- Docker Compose, Actuator health, Checkstyle, and base unit tests
