---
name: agnes-image-ai
description: Generate and edit images using Agnes Image 2.0 Flash API. Use when the user asks to generate an image from text (text-to-image / 文生图), transform or edit an existing image (image-to-image / 图生图), or compose multiple images. Triggers on prompts like "generate image", "create picture", "edit image", "transform photo", "文生图", "图生图", "生图", "画图", "生成图片", or mentions of Agnes image generation.
argument-hint: "[text prompt for image generation]"
---

# Agnes Image AI Skill

Generate and edit images via the Agnes Image 2.0 Flash API (OpenAI-compatible).

## Prerequisites

- Environment variable `AGNES_API_KEY` must be set with a valid API key.
- `curl` and `jq` must be available on the system.
- Client timeout: 60s-360s (image generation can take seconds to tens of seconds).

Read `references/api-details.md` when you need the full parameter table, response schema, error notes, or curl examples.

## Modes

### Text-to-Image (文生图)

Generate an image from a text prompt. No `image` field needed.

```bash
scripts/generate.sh --mode text --prompt "your prompt" --size "1024x1024" --output ./output.png
```

Example request body:
```json
{
  "model": "agnes-image-2.0-flash",
  "prompt": "A clean product photo of a glass cube on a white studio background, soft shadows, high detail",
  "size": "1024x768"
}
```

### Image-to-Image (图生图)

Transform or edit an existing image. Requires the `image` field with input image URLs or Data URIs.

```bash
scripts/generate.sh --mode image --prompt "your editing instruction" --size "1024x768" --input-images "https://example.com/input.png" --output ./output.png
```

Example request body:
```json
{
  "model": "agnes-image-2.0-flash",
  "prompt": "Transform this image into a cinematic cyberpunk style while preserving the main subject",
  "size": "1024x768",
  "image": ["https://example.com/input.png"]
}
```

For multi-image composition, pass multiple image URLs in the `image` array:
```json
{
  "model": "agnes-image-2.0-flash",
  "prompt": "Combine the two characters into an intense fantasy battle scene",
  "size": "1024x768",
  "image": ["https://example.com/character-1.png", "https://example.com/character-2.png"]
}
```

## Critical Gotchas

1. **`response_format` must be inside `extra_body`, NOT at the top level.** Putting it at the top level causes a 400 error.
   ```json
   { "extra_body": { "response_format": "url" } }
   ```
2. **`image` is a top-level field** for image-to-image requests. Do NOT put it inside `extra_body` (despite some curl examples showing otherwise; the parameter table and integration checklist confirm top-level placement).
3. **No `tags` field needed** for image-to-image. Do NOT add `"tags": ["img2img"]`.
4. **Input images** can be public HTTPS URLs or Data URI Base64 (`data:image/png;base64,...`).
5. **Timeout**: set client timeout to 60-360 seconds.

## Prompt Structure

### Text-to-image
`[Main subject] + [Scene/background] + [Style] + [Lighting] + [Composition] + [Quality requirements]`

Example: "A young explorer standing in an ancient temple, cinematic fantasy style, warm dramatic lighting, wide-angle composition, ultra detailed"

### Image-to-image
`[Editing instruction] + [Elements to preserve] + [Target style/scene] + [Lighting] + [Composition] + [Quality requirements]`

Example: "Change the background to a futuristic city at night while keeping the person's face, outfit, and pose unchanged, cinematic lighting, ultra detailed"

## Workflow

1. Determine mode: text-to-image (no input images) or image-to-image (has input images).
2. Craft a descriptive prompt following the prompt structure above.
3. Choose size: `1024x1024`, `1024x768`, or `768x1024`.
4. Run `scripts/generate.sh` with appropriate arguments, or use `curl` directly for advanced cases.
5. The script saves the generated image to the specified output path and prints the file path.
6. Inform the user of the saved image path and show the image if possible.

## Size Options

| Size | Aspect Ratio | Best For |
|------|-------------|----------|
| `1024x1024` | Square | Product photos, avatars, icons |
| `1024x768` | Landscape | Posters, banners, wide scenes |
| `768x1024` | Portrait | Social media, mobile content, stories |

## Output Formats

- **URL mode**: response contains `data[0].url` with a temporary image URL. The script downloads it automatically.
- **Base64 mode**: response contains `data[0].b64_json` with raw image data. The script decodes it automatically.
