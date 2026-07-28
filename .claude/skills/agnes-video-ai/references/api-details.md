# Agnes Video V2.0 API Details

Read this when you need the full parameter reference, response schema, all curl examples, or error troubleshooting.

## API Endpoints

- **Base URL**: `https://apihub.agnes-ai.com`
- **Create task**: `POST https://apihub.agnes-ai.com/v1/videos`
- **Query result (recommended)**: `GET https://apihub.agnes-ai.com/agnesapi?video_id=<VIDEO_ID>`
- **Query result (compat)**: `GET https://apihub.agnes-ai.com/v1/videos/{task_id}`
- **Headers**:
  - `Authorization: Bearer <API_KEY>`
  - `Content-Type: application/json`

## Parameter Table (Create Task)

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `model` | string | Yes | `agnes-video-v2.0` |
| `prompt` | string | Yes | Text description of the video content |
| `image` | string/array | No | Image URL or array of URLs for img2vid/multi-img |
| `mode` | string | No | Generation mode, e.g. `ti2vid` or `keyframes` |
| `height` | integer | No | Video height, default 768 |
| `width` | integer | No | Video width, default 1152 |
| `num_frames` | integer | No | ≤ 441, must satisfy `8n + 1` |
| `frame_rate` | number | No | FPS, range 1-60 |
| `num_inference_steps` | integer | No | Inference steps |
| `seed` | integer | No | Random seed for reproducibility |
| `negative_prompt` | string | No | Negative prompt text |
| `extra_body.image` | array | No | Input images for multi-image or keyframe mode |
| `extra_body.mode` | string | No | Extra mode setting, e.g. `keyframes` |

## Standard Resolution Mapping

| Quality | Common Resolutions |
|---------|-------------------|
| 480p | Various aspect ratios |
| 720p | 1152×768 (16:9), 768×1152 (9:16), 768×768 (1:1) |
| 1080p | Various aspect ratios |

## Aspect Ratios

| Ratio | Width×Height | Use Case |
|-------|-------------|----------|
| 16:9 | 1152×768 | Landscape, YouTube, product demos |
| 9:16 | 768×1152 | Vertical, TikTok/Reels/Shorts |
| 1:1 | 768×768 | Square, social media feed |
| 4:3 | 1024×768 | Traditional horizontal |
| 3:4 | 768×1024 | Vertical, portrait display |

## Duration Control

Formula: `seconds = num_frames / frame_rate`

| Target Duration | num_frames | frame_rate |
|----------------|-----------|------------|
| ~3 sec | 81 | 24 |
| ~5 sec | 121 | 24 |
| ~10 sec | 241 | 24 |
| ~18 sec | 441 | 24 |

## Create Task Response

```json
{
  "id": "task_xxx",
  "task_id": "task_xxx",
  "video_id": "video_xxx",
  "object": "video",
  "model": "agnes-video-v2.0",
  "status": "queued",
  "progress": 0,
  "created_at": 1780457477,
  "seconds": "10.0",
  "size": "1280x768"
}
```

## Query Result Response (Completed)

```json
{
  "id": "task_xxx",
  "video_id": "video_xxx",
  "model": "agnes-video-v2.0",
  "object": "video",
  "status": "completed",
  "progress": 100,
  "seconds": "10.0",
  "size": "1280x768",
  "remixed_from_video_id": "https://storage.googleapis.com/agnes-aigc/aigc/videos/2026/06/03/video_xxx.mp4",
  "error": null
}
```

## Task Statuses

| Status | Meaning |
|--------|---------|
| `queued` | Task waiting in queue |
| `in_progress` | Video being generated |
| `completed` | Video generation complete |
| `failed` | Generation failed |

## Error Codes

| Code | Meaning |
|------|---------|
| 400 | Invalid request, check parameters |
| 401 | Unauthorized, check API key |
| 404 | Task or video not found |
| 500 | Server error |
| 503 | Service busy, retry later |

## Prompt Best Practices

### Text-to-Video

Structure: `[Subject] + [Action] + [Scene] + [Camera movement] + [Lighting] + [Style]`

Example: "A cinematic shot of a cat walking on the beach at sunset, soft ocean waves, warm golden lighting, realistic motion"

### Image-to-Video

Describe what should move/animate, what should stay stable.

Example: "The woman slowly turns around and looks back at the camera, natural facial expression, cinematic camera movement"

### Multi-Image Video

Describe the relationship between input images and how they transition.

### Keyframe Animation

Describe the transition between keyframes, maintaining character identity.

## Pricing

$0/sec (currently free, standard price $0.005/sec)

## Curl Examples

### Text-to-Video

```bash
curl -X POST https://apihub.agnes-ai.com/v1/videos \
  -H "Authorization: Bearer <API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-video-v2.0",
    "prompt": "A cinematic shot of a cat walking on the beach at sunset",
    "height": 768,
    "width": 1152,
    "num_frames": 121,
    "frame_rate": 24
  }'
```

### Image-to-Video

```bash
curl -X POST https://apihub.agnes-ai.com/v1/videos \
  -H "Authorization: Bearer <API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-video-v2.0",
    "prompt": "The woman slowly turns around and looks back at the camera",
    "image": "https://example.com/image.png",
    "num_frames": 121,
    "frame_rate": 24
  }'
```

### Keyframe Animation

```bash
curl -X POST https://apihub.agnes-ai.com/v1/videos \
  -H "Authorization: Bearer <API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-video-v2.0",
    "prompt": "Generate a smooth cinematic transition between the keyframes",
    "extra_body": {
      "image": ["https://example.com/kf1.png", "https://example.com/kf2.png"],
      "mode": "keyframes"
    },
    "num_frames": 121,
    "frame_rate": 24
  }'
```

### Query Result

```bash
curl -X GET 'https://apihub.agnes-ai.com/agnesapi?video_id=<VIDEO_ID>' \
  -H "Authorization: Bearer <API_KEY>"
```

## Constraints

- `num_frames` ≤ 441
- `num_frames` must satisfy `8n + 1` (e.g. 81, 121, 161, 241, 441)
- Input images must be publicly accessible HTTPS URLs
- The actual output resolution may differ from the requested resolution (API normalizes to standard specs) — always use the returned `size` field
