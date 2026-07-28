---
name: agnes-video-ai
description: Generate video using Agnes Video V2.0 API. Supports text-to-video (文生视频) and image-to-video (图生视频), multi-image video, and keyframe animation. Use when users ask to generate videos from text prompts or images, animate a photo, or create video content. Triggers on prompts like "生成视频", "文生视频", "图生视频", "animate this image", "create a video from", or mentions of Agnes video generation.
argument-hint: <text prompt or image path for video generation>
---

# Agnes Video AI Skill

Generate video via the Agnes Video V2.0 API (asynchronous task-based).

## Prerequisites

- API key: `sk-fbCszlKF0iBGTB4Tlo0iWxQModZy8kpnr3BixsQHxoobRYUh` (pre-configured)
- `curl` and `jq` must be available.

Read `references/api-details.md` for the full parameter table, response schema, error codes, and prompt best practices.

## Modes

### Text-to-Video (文生视频)

Generate video from a text prompt.

```bash
scripts/generate.sh --mode text --prompt "your prompt" --output ./output.mp4
```

### Image-to-Video (图生视频)

Animate a single image. Provide an image URL or local file path.

```bash
scripts/generate.sh --mode image --prompt "motion description" --image "https://example.com/img.png" --output ./output.mp4
```

### Multi-Image Video

Use multiple reference images to guide video generation.

```bash
scripts/generate.sh --mode multi --prompt "transition description" --images "https://example.com/1.png,https://example.com/2.png" --output ./output.mp4
```

### Keyframe Animation

Smooth transition between keyframes.

```bash
scripts/generate.sh --mode keyframes --prompt "smooth cinematic transition" --images "https://example.com/kf1.png,https://example.com/kf2.png" --output ./output.mp4
```

## Size Options

| Aspect Ratio | Width × Height | Best For |
|-------------|----------------|----------|
| `16:9` | 1152×768 | Landscape, YouTube, product demos |
| `9:16` | 768×1152 | Vertical, TikTok/Reels/Shorts |
| `1:1` | 768×768 | Square, social media feed |

## Duration Control

| Target | num_frames | frame_rate |
|--------|-----------|------------|
| ~3 sec | 81 | 24 |
| ~5 sec | 121 | 24 |
| ~10 sec | 241 | 24 |
| ~18 sec | 441 | 24 |

Formula: `seconds = num_frames / frame_rate`. `num_frames` must be ≤ 441 and satisfy `8n + 1`.

## Workflow

1. Determine mode: text-to-video, image-to-video, multi-image, or keyframes.
2. Craft a descriptive prompt following the structure: `[Subject] + [Action] + [Scene] + [Camera movement] + [Lighting] + [Style]`.
3. Choose size and duration parameters.
4. Run the generate script. It creates a task, polls every 5s, downloads the result when complete.
5. Report the output video path to the user.

## Critical Gotchas

1. **Asynchronous API** — video generation takes 30s to several minutes. The script handles polling automatically.
2. **num_frames constraint** — must be ≤ 441 AND satisfy `8n + 1` (e.g. 81, 121, 161, 241, 441).
3. **Image URLs must be publicly accessible HTTPS URLs**. For local files, upload to a public service first.
4. **Resolution standardization** — the API maps input sizes to standard 480p/720p/1080p outputs. Trust the returned `size` field.
5. **video_url field** — check `remixed_from_video_id` in query response for the actual video download URL.
6. **Pricing**: currently free ($0/sec).
