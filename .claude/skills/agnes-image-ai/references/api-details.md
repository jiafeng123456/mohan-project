# Agnes Image 2.0 Flash API Details

Read this when you need the full parameter reference, response schema, curl examples, or error troubleshooting.

## API Endpoint

- **Base URL**: `https://apihub.agnes-ai.com`
- **Endpoint**: `POST https://apihub.agnes-ai.com/v1/images/generations`
- **Headers**:
  - `Authorization: Bearer $AGNES_API_KEY`
  - `Content-Type: application/json`

## Parameter Table

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `model` | string | Yes | Fixed value: `agnes-image-2.0-flash` |
| `prompt` | string | Yes | Text prompt describing the target image or editing instruction |
| `size` | string | Yes | Output image size: `1024x768`, `1024x1024`, or `768x1024` |
| `image` | string[] | Required for image-to-image | Array of input image URLs or Data URI Base64 strings. Not needed for text-to-image. |
| `return_base64` | boolean | No | Set `true` for text-to-image to return Base64 output directly (top-level field) |
| `extra_body.response_format` | string | No | Output format: `url` or `b64_json`. MUST be inside `extra_body`, not at the top level. |

## Response Schema

### URL Output

```json
{
  "created": 1780000000,
  "data": [
    {
      "url": "https://storage.googleapis.com/agnes-aigc/xxx.png",
      "b64_json": null,
      "revised_prompt": null
    }
  ]
}
```

### Base64 Output

```json
{
  "created": 1780000000,
  "data": [
    {
      "url": null,
      "b64_json": "iVBORw0KGgoAAAANSUhEUgAA...",
      "revised_prompt": null
    }
  ]
}
```

### Response Fields

| Field | Type | Description |
|-------|------|-------------|
| `created` | integer | Timestamp of the request creation |
| `data` | array | List of generated image results |
| `data[].url` | string/null | URL of the generated image. Null when using Base64 output. |
| `data[].b64_json` | string/null | Base64 image data. Null when using URL output. |
| `data[].revised_prompt` | string/null | Revised prompt if available, otherwise null. |

## Curl Examples

### Text-to-image: URL output

```bash
curl https://apihub.agnes-ai.com/v1/images/generations \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-image-2.0-flash",
    "prompt": "A clean product photo of a glass cube on a white studio background, soft shadows, high detail",
    "size": "1024x768",
    "extra_body": {
      "response_format": "url"
    }
  }'
```

Result location: `data[0].url`

### Text-to-image: Base64 output

```bash
curl https://apihub.agnes-ai.com/v1/images/generations \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-image-2.0-flash",
    "prompt": "A clean product photo of a glass cube on a white studio background, soft shadows, high detail",
    "size": "1024x768",
    "return_base64": true
  }'
```

Result location: `data[0].b64_json`

### Image-to-image: URL input, URL output

```bash
curl https://apihub.agnes-ai.com/v1/images/generations \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-image-2.0-flash",
    "prompt": "Transform this image into a cinematic cyberpunk style while preserving the main subject and composition",
    "size": "1024x768",
    "image": ["https://example.com/input-image.png"],
    "extra_body": {
      "response_format": "url"
    }
  }'
```

### Image-to-image: Base64 Data URI input

```bash
curl https://apihub.agnes-ai.com/v1/images/generations \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-image-2.0-flash",
    "prompt": "Make the object matte black while preserving the original composition",
    "size": "1024x768",
    "image": ["data:image/png;base64,BASE64_HERE"],
    "extra_body": {
      "response_format": "b64_json"
    }
  }'
```

### Multi-image composition

```bash
curl https://apihub.agnes-ai.com/v1/images/generations \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "agnes-image-2.0-flash",
    "prompt": "Combine the two characters into an intense fantasy battle scene, dynamic lighting, detailed background, cinematic composition",
    "size": "1024x768",
    "image": [
      "https://example.com/character-1.png",
      "https://example.com/character-2.png"
    ],
    "extra_body": {
      "response_format": "url"
    }
  }'
```

## Pricing

| Type | Current Price | Original Price |
|------|--------------|----------------|
| Generated Images | $0/image (free) | $0.003/image |

## Error Troubleshooting

- **400 error on `response_format` at top level**: Move `response_format` inside `extra_body`.
- **Input image URL inaccessible**: Use publicly accessible HTTPS URLs or Data URI Base64 instead.
- **Request timeout**: Increase client timeout to 60-360 seconds.
- **Missing API key**: Ensure `AGNES_API_KEY` environment variable is set.

## Integration Checklist

- Valid API key configured
- Request URL: `https://apihub.agnes-ai.com/v1/images/generations`
- `Authorization: Bearer YOUR_API_KEY` header included
- `Content-Type: application/json` header included
- Model name: `agnes-image-2.0-flash`
- Text-to-image requests omit the `image` field
- Image-to-image requests include `image` array at top level
- No `tags: ["img2img"]` needed for image-to-image
- `response_format` is inside `extra_body`
- Input image URLs are publicly accessible or use Data URI Base64
- Client timeout set between 60s and 360s
