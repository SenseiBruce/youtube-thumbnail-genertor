# YouTube Thumbnail Generator

AI-powered YouTube thumbnail generator built with Spring Boot. Overlay catchy titles
on uploaded images with optional ChatGPT styling and HuggingFace-based text placement.

## Architecture

```
Client ──► ThumbnailController (@Validated)
              ├── PromptEnhancerService   (local title hooks)
              ├── ImageService + TextPlacement  (fit to 1280x720, draw text)
              ├── AIAssistantService      (OpenAI chat completions)
              ├── HuggingFaceService      (object detection → placement)
              └── ThumbnailMetrics        (Micrometer fallback counter)
```

| Layer | Responsibility |
|-------|----------------|
| Controller | Multipart upload endpoints with Bean Validation |
| Services | Prompt enhancement, image processing, AI clients |
| Exception handler | Typed JSON errors (`validation_error`, `ai_service_unavailable`, …) |
| Actuator | `/actuator/health` and `/actuator/metrics` |

## Prerequisites

- JDK 17+
- Maven 3.9+ **or** use the included Maven Wrapper (`./mvnw`)
- Optional: Docker / Docker Compose
- Optional: OpenAI and HuggingFace API keys for AI endpoints

## Configuration

Copy the example env file and set keys (never commit real secrets):

```bash
cp .env.example .env
# edit .env:
# OPENAI_API_KEY=...
# HUGGINGFACE_API_KEY=...
```

Keys and optional override URLs are bound via `src/main/resources/application.properties`:

```properties
openai.api.key=${OPENAI_API_KEY:}
huggingface.api.key=${HUGGINGFACE_API_KEY:}
```

If keys are unset, AI endpoints fall back to deterministic local styles and increment
`thumbnail.ai.fallback.count` (visible under `/actuator/metrics`).

See [SECURITY.md](SECURITY.md) for secret-handling policy and key rotation guidance.

## Install, build, and test

This is a **Maven / Java 17** project (not npm). From a fresh clone:

```bash
./mvnw -B test
```

Full gate (tests + JaCoCo ≥ 60% line coverage):

```bash
./mvnw -B verify
```

Lint:

```bash
./mvnw -B checkstyle:check
```

Makefile aliases: `make test`, `make lint`, `make verify`, `make build`.

Dependency lockfiles (`pom.lock`, `dependencies.lock`, `dependencies-lock.json`, `maven-dependencies.txt`) are committed. Refresh / check:

```bash
make lock
make lock-check
```

JaCoCo HTML report: `target/site/jacoco/index.html`  
Surefire reports: `target/surefire-reports/`

## Run locally

```bash
export OPENAI_API_KEY=your-key       # optional
export HUGGINGFACE_API_KEY=your-key  # optional
make run
# or: ./mvnw spring-boot:run
```

- API docs: http://localhost:8080/swagger-ui/index.html
- Health: http://localhost:8080/actuator/health
- Metrics: http://localhost:8080/actuator/metrics/thumbnail.ai.fallback.count

## Docker (one-command startup)

```bash
cp .env.example .env   # add keys if you want AI features
make docker-up
# or: docker compose up --build
```

## API

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/style-presets` | Named thumbnail palettes (`id`, colors, font, placement) |
| `GET` | `/api/fonts` | Overlay font catalog (`id`, `family`, `usage`) |
| `GET` | `/api/placements` | Overlay placement keys (`id`, `description`: top/bottom/left/right/center) |
| `GET` | `/api/canvas` | Output canvas size (`width`/`height`, 1280×720) |
| `GET` | `/api/output-format` | Generated image format (`format`, `mediaType`; PNG) |
| `GET` | `/api/defaults` | Canvas size, PNG output, recommended title max chars |
| `POST` | `/api/thumbnail/generate` | Basic thumbnail (`file`, `title`, optional `enhancePrompt`, optional `format`: `png` or `jpeg`, optional `cta`, optional `fit`, optional `placement`, optional `style`, optional `color`, optional `outline`, optional `pop`, optional `vignette`) |
| `POST` | `/api/thumbnail/validate-title` | Advisory title length check (`title`, max 100 chars) |
| `POST` | `/api/thumbnail/suggest-colors` | The photo's main colours and three title `color`/`outline` pairs that stand out against it (`file`) |
| `POST` | `/api/thumbnail/enhance-prompt` | Preview hook-enhanced title (`title`) without generating an image |
| `POST` | `/api/thumbnail/ai-generate` | AI title/colors + HF placement (`file`, `topic`, optional `format`: `png` or `jpeg`, optional `fit`, optional `placement`, optional `pop`, optional `vignette`) |
| `POST` | `/api/thumbnail/generate-variants` | ZIP of 2–5 variants (`file`, plus `title` for AI title hooks with optional `count`, or `titles` with your own, one per line, or `title` with `styles` to try one title in 2–5 looks; optional `format`: `png` or `jpeg`, optional `cta`, `fit`, `placement`, `style`, `color`, `outline`, `pop`, `vignette`) |
| `POST` | `/api/thumbnail/batch` | ZIP with one thumbnail per row of a CSV of titles, up to 25, on the same photo (`file`, `csv`; optional `format`, `cta`, `fit`, `placement`, `logo`, `style`, `color`, `outline`, `pop`) |
| `POST` | `/api/thumbnail/ai-style` | Style suggestions only (`topic`) |
| `POST` | `/api/thumbnail/validate-image` | Advisory size/aspect/file-size check plus brightness and contrast (`file`, 1280×720 / 16:9 / under 2 MB) |
| `POST` | `/api/thumbnail/preview` | PNG showing a finished thumbnail at three small sizes (`file`, optional `theme`: `dark` or `light`, optional `duration`, optional `videoTitle` and `channel`) |
| `POST` | `/api/thumbnail/overlay-check` | The thumbnail at 1280×720 with the spots YouTube covers marked: video-length badge, hover buttons, progress bar (`file`, optional `duration`, optional `fit`) |
| `POST` | `/api/thumbnail/social-pack` | ZIP of one finished thumbnail in four shapes for sharing: YouTube 1280×720, square, 4:5 portrait and 9:16 vertical (`file`) |
| `POST` | `/api/thumbnail/youtube-ready` | Any finished thumbnail as a 1280×720 JPEG under 2 MB, ready to upload (`file`, optional `fit`) |
| `POST` | `/api/thumbnail/compare` | PNG putting 2–3 finished thumbnails side by side at the three feed sizes (`files`, same options as `/preview`) |
| `POST` | `/api/thumbnail/stickers` | Adds a corner badge, an arrow and/or a ring to any thumbnail (`file`, at least one of `badge`, `arrow`, `circle`; optional `badgeCorner`, `badgeColor`, `color`, `format`) |
| `POST` | `/api/thumbnail/split` | Split thumbnail from two photos side by side (`left`, `right`, optional `leftLabel`, `rightLabel`, `vs`, `divider`: `diagonal` or `straight`, `format`) |
| `POST` | `/api/thumbnail/blur` | Blurs or pixelates up to 5 areas of an image, like an email or a number plate (`file`, `regions`, optional `mode`: `blur` or `pixelate`, `format`) |
| `POST` | `/api/thumbnail/border` | Coloured frame around any thumbnail (`file`, optional `color`, `color2` for a gradient, `width` 4–60, `format`) |
| `GET` | `/actuator/health` | Health probe |
| `GET` | `/actuator/metrics` | Micrometer metrics |

Read-only settings the generator uses are also exposed as small `GET /api/...` endpoints, grouped by area:

- **Canvas and uploads** (`CanvasConfigController`): `allowed-image-types`, `aspect-ratio`, `aspect-tolerance`, `recommended-dimensions`, `target-dimensions`, `safe-zone`, `text-placements`, `default-placement`
- **Text style** (`TextStyleConfigController`): `title-font`, `cta-font`, `default-cta`, `shadow-offset`, `title-shadow-offset`, `cta-shadow-offset`, `title-stroke`, `cta-stroke-width`, `font-shrink-step`, `min-font-size`, `overlay-alpha`, `overlay-threshold`
- **Titles and variants** (`PromptConfigController`): `hook-words`, `common-words`, `context-words`, `fallback-title`, `fallback-variant-tail`, `max-keyword-length`, `max-title-length`, `max-variant-count`, `min-variant-count`

### Output format

Thumbnails come back as PNG by default. Pass `format=jpeg` (or `jpg`) to `/generate`, `/ai-generate` or `/generate-variants` to get a JPEG instead: it is encoded at high quality and stepped down only as far as needed to stay under YouTube's 2 MB thumbnail limit, which a busy 1280×720 PNG can exceed.

### Checking an image before upload

`POST /api/thumbnail/validate-image` reports `width`, `height`, `aspectRatio` and `fileSizeBytes`, with a warning for each thing YouTube would object to: smaller than 1280×720, not 16:9, or a file over YouTube's 2 MB thumbnail limit. It also reports `brightness` (the image's average brightness, 0 for black to 255 for white) and `contrast` (how far its light and dark areas spread from that average), and warns when a thumbnail is likely to get lost in the feed:

- very dark (`brightness` under 60): it looks muddy at small sizes
- very bright (`brightness` over 215): it fades into YouTube's white light-theme page
- flat (`contrast` under 32): it looks dull next to punchier thumbnails; make it with `pop=true` or add contrast

`ok` is `true` when there are no warnings. The check is advisory: it never changes the image.

```bash
curl -F file=@thumbnail.png http://localhost:8080/api/thumbnail/validate-image
# {"width":1280,"height":720,"aspectRatio":1.777...,"fileSizeBytes":845210,"brightness":38,"contrast":24,"ok":false,
#  "warnings":["Image is very dark (brightness 38 of 255); ...","Image looks flat (contrast 24); ..."]}
```

### Small-size preview

Most viewers see a thumbnail far smaller than 1280×720. Send a finished thumbnail to `POST /api/thumbnail/preview` and you get back one PNG with it drawn at 360×202, 246×138 and 168×94, with rounded corners and a `12:34` video-length badge in the bottom-right corner, where YouTube puts one. It's a quick way to check that the title is still readable and that nothing important hides under the badge. Pass `theme=light` to see it on a white page; the default is dark. Pass your video's length as `duration`, like `duration=8:15` or `duration=1:02:03`, to see the badge at its real width: an hour-long video's badge covers more of the corner than `12:34` does.

A thumbnail is never seen alone: in the feed the video title sits right under it. Pass `videoTitle` (up to 100 characters, YouTube's limit) and `channel` to print them under each size the way the feed does, the title in bold on up to two lines and cut with `...` when longer, the channel name under it in grey. It shows whether the title and the thumbnail repeat each other, and how much of a long title survives at each size. Either one can be sent on its own.

```bash
curl -F file=@thumbnail.png -F videoTitle="I tried every budget phone for a month" -F channel="My Channel" \
  http://localhost:8080/api/thumbnail/preview -o preview.png
```

### Compare thumbnails side by side

Torn between two or three designs? Send them all to `POST /api/thumbnail/compare` as `files` (2–3, the most YouTube's Test & Compare takes) and you get one PNG with them next to each other, labelled `A`, `B` and `C` in the order you sent them, each at the same three feed sizes as the preview. At the small size it's usually obvious which title is still readable and which face still reads. `theme`, `duration`, `videoTitle` and `channel` work as on `/preview` and apply to every candidate, since they'd all be thumbnails for the same video.

```bash
curl -F files=@a.png -F files=@b.png -F files=@c.png -F videoTitle="I tried every budget phone for a month" \
  http://localhost:8080/api/thumbnail/compare -o compare.png
```

### Ready to upload

Made your thumbnail somewhere else, like Canva or Photoshop, and YouTube says it's too big? Send it to `POST /api/thumbnail/youtube-ready` and you get back `thumbnail.jpg`: 1280×720 and under YouTube's 2 MB limit. Nothing is drawn on it. A 1280×720 upload isn't resized; other sizes are fitted with `fit` (see [Fitting your image](#fitting-your-image), `crop` by default). Transparent areas turn white, since JPEG has no transparency.

```bash
curl -F file=@my-design.png http://localhost:8080/api/thumbnail/youtube-ready -o thumbnail.jpg
```

### What YouTube covers

YouTube draws over every thumbnail in the feed: the video-length badge in the bottom-right corner, the Watch later and Add to queue buttons in the top-right corner when someone hovers, and a red progress bar along the bottom once they've watched part of the video. A face, a number or the end of your title under any of them gets hidden.

Send a finished thumbnail to `POST /api/thumbnail/overlay-check` and you get it back at 1280×720 with each of those drawn where YouTube puts it, at the size it has in the feed scaled up to your thumbnail, shaded red and named. Pass your video's length as `duration`, like `duration=1:02:03`, to see the badge at its real width; the default is `12:34`. A thumbnail that isn't 1280×720 is fitted first with `fit` (see [Fitting your image](#fitting-your-image), `crop` by default).

```bash
curl -F file=@thumbnail.png -F duration=1:02:03 http://localhost:8080/api/thumbnail/overlay-check -o overlay-check.png
```

### Call-to-action text

`/generate` and `/generate-variants` draw a small call-to-action (`WATCH NOW` by default) in a second calm area of the image. Pass `cta` to change it, for example `cta=PART 2`, or send `cta=` (empty) to leave it off. Custom text is trimmed and can be up to 20 characters.

### Highlighting words

Wrap words in asterisks to draw them in an accent colour, for example `title=I QUIT MY *JOB*` or `title=THE *BIG WIN* TODAY`. The asterisks aren't drawn. Highlighted words are red, or cyan when the title sits on a mostly red background. A lone `*`, or one at the end of a word like `5*`, is drawn as written. Markers work on the title you send to `/generate`; titles rewritten by `enhancePrompt=true` or the variant pack's hooks come back without them.

### Long titles

A title that would have to shrink to fit on one line is broken at spaces onto two or three balanced lines when that lets it be drawn larger. Short titles that fit at full size stay on one line.

If a title still doesn't fit at the smallest size, even on three lines, it is cut after the last whole word that fits and ends with `...`, so nothing runs off the image. A title cut this way keeps at most its first 30 words. The AI title on `/ai-generate` is shortened the same way when it is too wide.

### Hiding private details

`POST /api/thumbnail/blur` hides parts of a photo or a finished thumbnail before you post it: an email address, a phone number, a number plate, a stranger's face. Send `regions` as `x,y,w,h` (left, top, width, height in the image's own pixels), up to 5 of them separated by `;`. `mode=blur` (default) smears each area heavily; `mode=pixelate` turns it into big blocks. The blocks are sized to the area so text inside can't be read back. The rest of the image is left exactly as it was, at its own size. An area partly off the image is trimmed to it; one that misses the image is refused, so a typo never leaves something showing. The result is a PNG, or a JPEG under 2 MB with `format=jpeg`.

```bash
curl -F file=@screen.png -F regions="80,110,330,55;790,290,320,220" -F mode=pixelate \
  http://localhost:8080/api/thumbnail/blur -o hidden.png
```

### Fitting your image

YouTube thumbnails are 16:9. When your upload has a different shape, `fit` decides what happens:

- `crop` (default): fills the frame and trims the overflow evenly from both sides, so faces keep their proportions
- `pad`: shows the whole image, with a blurred, darkened copy of it filling the empty sides (good for portrait phone shots)
- `stretch`: squashes the image to fit, which is how every upload was handled before `fit` existed

`fit` works on `/generate`, `/ai-generate` and `/generate-variants`. A 16:9 upload looks the same in every mode.

### Before/after and versus thumbnails

`POST /api/thumbnail/split` puts two photos side by side on a 1280×720 thumbnail, the layout used for before/after, "this vs that" and comparison videos. Send them as `left` and `right`; each one is scaled to cover its side and trimmed evenly, never stretched. A white divider runs between them: `divider=diagonal` (default) leans it, `divider=straight` runs it down the middle.

`leftLabel` and `rightLabel` (up to 14 characters each, drawn in capitals) put a yellow label at the top of each side, like `BEFORE` and `AFTER`. `vs=true` adds a red VS badge in the middle. The result is a PNG, or a JPEG under 2 MB with `format=jpeg`. Add a title afterwards with `/generate` if you want one.

```bash
curl -F left=@before.jpg -F right=@after.jpg -F leftLabel=BEFORE -F rightLabel="AFTER 30 DAYS" \
  http://localhost:8080/api/thumbnail/split -o split.png
```

### A/B test variants with your own titles

`/generate-variants` normally writes 2–5 hook titles from your `title`. To test titles you wrote yourself, for example in YouTube's Test & Compare, send `titles` instead, one title per line (2–5 titles, up to 100 characters each). You get one PNG per title, in the order you gave them, plus `titles.txt`.

Test & Compare, like any custom thumbnail upload, turns away files over 2 MB, and a busy PNG can be bigger than that. Add `format=jpeg` to get `variant-1.jpg`, `variant-2.jpg` and so on instead, each kept under 2 MB.

### Make the colours pop

Phone shots and screen recordings often look flat next to other thumbnails in a feed. Add `pop=true` to `/generate`, `/ai-generate` or `/generate-variants` to make the photo's colours bolder and its contrast stronger before the title is drawn. Greys stay grey and the title, CTA and logo keep their own colours. It is off by default, so existing requests look the same.

```bash
curl -F file=@photo.jpg -F title="I QUIT MY JOB" -F pop=true \
  http://localhost:8080/api/thumbnail/generate -o thumbnail.png
```

### Darken the edges

Add `vignette=true` to `/generate`, `/ai-generate` or `/generate-variants` to darken the photo gradually towards its edges and corners, a look many creators use to pull the eye to the face or object in the middle and make a bright title stand out. The middle of the photo is left exactly as it was and colours keep their hue; the corners lose up to 60% of their brightness. It is applied after `pop`, before the title, CTA and logo are drawn, so those keep their own colours. It is off by default.

```bash
curl -F file=@photo.jpg -F title="I QUIT MY JOB" -F vignette=true \
  http://localhost:8080/api/thumbnail/generate -o thumbnail.png
```

### Stickers: badge, arrow and ring

`POST /api/thumbnail/stickers` adds the things creators usually add by hand in an editor to any finished thumbnail (one made here or anywhere else), at its own size:

| Field | What it draws |
|-------|---------------|
| `badge` | A rounded label like `NEW`, `PART 2` or `EP 12` (up to 12 characters) in a corner. `badgeCorner` is `top-left` (default), `top-right` or `bottom-left`; bottom-right is refused because YouTube puts the video length there. `badgeColor` sets the fill (hex, red by default); the text turns black on a light fill. |
| `arrow` | A thick arrow whose tip touches the spot `x,y`, coming in from the middle of the image. |
| `circle` | A ring around `x,y` with radius `r`, sent as `x,y,r`. |

`x`, `y` and `r` are in the uploaded image's own pixels (for a 1280×720 thumbnail, `640,360` is the middle). `color` sets the arrow and ring colour (hex, red by default). Every sticker gets a white edge and a soft shadow so it stands out on any photo. Send at least one of `badge`, `arrow` or `circle`; you can send all three. The result is a PNG, or a JPEG under 2 MB with `format=jpeg`.

```bash
curl -F file=@thumbnail.png -F badge="PART 2" -F arrow=820,330 -F circle=950,350,120 \
  http://localhost:8080/api/thumbnail/stickers -o with-stickers.png
```

### A whole series from a CSV

`POST /api/thumbnail/batch` makes the thumbnails for a series in one go: send one photo as `file` and a CSV of titles as `csv` (export it from a spreadsheet), and you get back a ZIP with one thumbnail per row, all in the same look, named `01-day-1-in-tokyo.png`, `02-…` and so on, plus `thumbnails.csv` listing which file has which title.

```csv
title,cta,style
Day 1 in Tokyo,PART 1,
Day 2 in Kyoto,PART 2,
"Day 3: Osaka, finally",PART 3,cinematic-red
```

- The header row is optional and its columns can come in any order. Without one, the columns are `title`, `cta`, `style`.
- `cta` and `style` cells are optional. An empty cell uses the batch's own `cta` or `style` (send `cta=` to leave the call-to-action off rows that don't set one).
- `format`, `fit`, `placement`, `logo`, `color`, `outline` and `pop` work as on `/generate` and apply to every row. Titles can use `*highlighted*` words.
- Up to 25 rows; titles up to 100 characters. Every row is checked before any image is made, and an error names the CSV line, like `line 3: title is empty`.

```bash
curl -F file=@photo.jpg -F csv=@titles.csv -F style=bold-yellow \
  http://localhost:8080/api/thumbnail/batch -o series.zip
```

### Title placement

By default `/generate` and `/generate-variants` put the title in the calmest quarter of the image that keeps clear of the person in it: the generator looks for the face and skin in the photo (on the server, no API key needed) and won't cover them with the title or the call-to-action unless every quarter would. It works for light and dark skin; a photo that is mostly skin-coloured, like sand or a beige wall, is treated as having no person in it. Pass `placement` to choose instead: `top`, `bottom`, `left`, `right` or `center` (the same areas `GET /api/text-placements` describes), or `auto` for the default. The call-to-action then goes in a calm area clear of the title. On `/ai-generate`, `placement` overrides the spot the AI picked.

### Style presets

`GET /api/style-presets` lists named looks. Pass one as `style` to `/generate` or `/generate-variants` to use it instead of the automatic colours: the title is filled with the preset's `primaryColor`, outlined in its `accentColor`, set in its `font` (if that font is installed on the server; otherwise a bold system font is used) and placed at its `placement`.

| `style` | Title | Placement |
|---------|-------|-----------|
| `bold-yellow` | yellow, dark outline | center |
| `cinematic-red` | red, white outline | bottom |
| `minimal-white` | white, dark outline | center |
| `fun-cyan` | cyan, pink outline | top |

A `placement` you send still wins over the preset's (`placement=auto` puts the title in the calmest area). Highlighted `*words*` switch to cyan when the preset's title is red, and to red when it is cyan, so they still stand out. Every variant in a `/generate-variants` pack gets the same style. An unknown `style` returns 400 and lists the valid ones.

```bash
curl -F file=@photo.jpg -F title="I QUIT MY *JOB*" -F style=cinematic-red \
  http://localhost:8080/api/thumbnail/generate -o thumbnail.png
```

### Coloured frame

`POST /api/thumbnail/border` draws a frame around any finished thumbnail (one made here or anywhere else), at its own size, so it stands out from the thumbnails next to it in the feed. `color` sets the frame colour (hex, white by default); add `color2` and the frame fades from `color` at the top-left corner to `color2` at the bottom-right. `width` is the thickness in pixels on a 1280×720 thumbnail, 4 to 60 (16 by default); it scales with smaller or larger images. A thin dark line inside the frame keeps it apart from a bright photo. The result is a PNG, or a JPEG under 2 MB with `format=jpeg`.

```bash
curl -F file=@thumbnail.png -F color=#FFD700 -F color2=#FF0066 -F width=24 \
  http://localhost:8080/api/thumbnail/border -o framed.png
```

### Your own title colours

Pass `color` to fill the title in your own colour and `outline` to choose the colour around each letter, as hex like `#FFD700` (the `#` is optional, and short forms like `#FC0` work too). They work on `/generate` and `/generate-variants`, on their own or on top of a `style`: a preset keeps its font and placement and takes your colours instead of its own.

If you send only `color`, the outline is black or white, whichever stands out against it, so a white title never gets a white outline. If you send only `outline`, the letters keep the preset's colour, or are white without a preset. Highlighted `*words*` still switch between red and cyan to stand out from your colour. A colour that isn't hex returns 400.

```bash
curl -F file=@photo.jpg -F title="I QUIT MY *JOB*" -F color=#FFD700 -F outline=#000000 \
  http://localhost:8080/api/thumbnail/generate -o thumbnail.png
```

### Which title colour stands out?

Not sure which colour to put on your photo? Send the photo to `POST /api/thumbnail/suggest-colors` before you generate. You get its main colours (`palette`, up to five, largest first, with the `share` of the photo each covers in percent) and three title colours that stand out against them (`suggestions`, best first). Each suggestion has a `color` and an `outline` you can pass straight to `/generate` or `/generate-variants`, and a `contrast` from 1 to 21: how far the colour stands apart from the photo, where 4.5 and up reads well even small.

A colour close to a big part of the photo, like yellow on a yellow wall, is ranked lower, because the title would blend into it.

```bash
curl -F file=@photo.jpg http://localhost:8080/api/thumbnail/suggest-colors
# {"palette":[{"color":"#1C2A4E","share":61},...],
#  "suggestions":[{"name":"yellow","color":"#FFFF00","outline":"#000000","contrast":11.2},...]}
curl -F file=@photo.jpg -F title="I QUIT MY *JOB*" -F color=#FFFF00 -F outline=#000000 \
  http://localhost:8080/api/thumbnail/generate -o thumbnail.png
```

### A/B test looks instead of titles

Not sure which look works? Send one `title` and a list of presets as `styles` to `/generate-variants`, like `styles=bold-yellow,cinematic-red,fun-cyan`: you get one thumbnail per preset, in the order you listed them, all with the same title, ready for Test & Compare. List 2–5 presets, separated by commas, without repeats. The title is used exactly as you wrote it, so `*highlighted*` words work, and the zip has a `styles.txt` naming the preset of each `variant-N` file next to `titles.txt`.

A `placement` you send applies to every variant; otherwise each preset uses its own. `format`, `cta`, `fit`, `logo` and `pop` work as usual. `styles` can't be combined with `titles`, `style`, `color` or `outline`.

```bash
curl -F file=@photo.jpg -F title="I QUIT MY *JOB*" -F styles=bold-yellow,cinematic-red,fun-cyan -F format=jpeg \
  http://localhost:8080/api/thumbnail/generate-variants -o looks.zip
```

### Channel logo

Add a `logo` file (PNG with transparency works best) to `POST /api/thumbnail/generate`, `/ai-generate` or `/generate-variants` to stamp your channel logo on every thumbnail. It is scaled down to fit 200x100 (never scaled up), drawn at 90% opacity, and placed in whichever of the top-left, top-right or bottom-left corners the title and CTA left clearest. The bottom-right corner is never used, because YouTube covers it with the video-length badge. A logo that isn't a readable image returns 400.

```bash
curl -F file=@photo.jpg -F title="I QUIT MY JOB" -F logo=@logo.png \
  http://localhost:8080/api/thumbnail/generate -o thumbnail.png
```

### Share it everywhere

A new video gets shared beyond YouTube: a Community post, Instagram, Shorts, Stories. Send the finished thumbnail to `POST /api/thumbnail/social-pack` and you get `thumbnail-social-pack.zip` with four JPEGs, each under 2 MB:

| File | Size | For |
|------|------|-----|
| `youtube-1280x720.jpg` | 1280×720 | YouTube, made the same way as `/youtube-ready` |
| `square-1080x1080.jpg` | 1080×1080 | Community posts, Instagram |
| `portrait-1080x1350.jpg` | 1080×1350 | the Instagram feed (4:5) |
| `vertical-1080x1920.jpg` | 1080×1920 | Shorts, Stories and Reels (9:16) |

Nothing is cut off: on the square, portrait and vertical ones the whole thumbnail sits in the middle, as wide as fits, over a blurred and darkened copy of itself, so the title stays in the picture.

```bash
curl -F file=@thumbnail.png http://localhost:8080/api/thumbnail/social-pack -o social-pack.zip
```

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs **`lint`**, **`test`**, and **`dependency-audit`**:
Checkstyle, `./mvnw verify` (tests + JaCoCo), and a Trivy filesystem scan. OWASP Dependency-Check
(NVD) is weekly (`owasp-weekly.yml`), not on every PR — that NVD download was taking 1–3 hours.
Dependabot watches Maven and GitHub Actions weekly. See [CONTRIBUTING.md](CONTRIBUTING.md) and
[CHANGELOG.md](CHANGELOG.md).

## License

Released under the [MIT License](LICENSE). See also [CONTRIBUTING.md](CONTRIBUTING.md), [CHANGELOG.md](CHANGELOG.md), and [SECURITY.md](SECURITY.md).
