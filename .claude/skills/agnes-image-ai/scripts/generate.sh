#!/usr/bin/env bash
# Agnes Image 2.0 Flash API generation helper
# Usage: generate.sh --mode text|image --prompt "..." --size "1024x1024" --output ./out.png [--input-images "url1,url2"] [--format url|b64_json]

set -euo pipefail

MODE=""
PROMPT=""
SIZE="1024x1024"
OUTPUT=""
INPUT_IMAGES=""
FORMAT="url"
TIMEOUT=120

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode)       MODE="$2"; shift 2 ;;
    --prompt)     PROMPT="$2"; shift 2 ;;
    --size)       SIZE="$2"; shift 2 ;;
    --output)     OUTPUT="$2"; shift 2 ;;
    --input-images) INPUT_IMAGES="$2"; shift 2 ;;
    --format)     FORMAT="$2"; shift 2 ;;
    --timeout)    TIMEOUT="$2"; shift 2 ;;
    *)            echo "Unknown option: $1"; exit 1 ;;
  esac
done

if [[ -z "$MODE" || -z "$PROMPT" || -z "$OUTPUT" ]]; then
  echo "Usage: generate.sh --mode text|image --prompt '...' --size '1024x1024' --output ./out.png [--input-images 'url1,url2'] [--format url|b64_json] [--timeout 120]" >&2
  exit 1
fi

if [[ -z "${AGNES_API_KEY:-}" ]]; then
  echo "Error: AGNES_API_KEY environment variable is not set." >&2
  exit 1
fi

# Build the request JSON
EXTRA_BODY="{\"response_format\":\"$FORMAT\"}"
if [[ "$FORMAT" == "b64_json" ]]; then
  RETURN_BASE64="true"
else
  RETURN_BASE64="false"
fi

# Build image array for image-to-image
IMAGE_JSON=""
if [[ "$MODE" == "image" ]]; then
  if [[ -z "$INPUT_IMAGES" ]]; then
    echo "Error: --input-images is required for image-to-image mode." >&2
    exit 1
  fi
  # Split comma-separated URLs into JSON array
  IMAGE_ARRAY="["
  FIRST=true
  IFS=',' read -ra URLS <<< "$INPUT_IMAGES"
  for url in "${URLS[@]}"; do
    if [[ "$FIRST" == "true" ]]; then
      IMAGE_ARRAY+="\"$url\""
      FIRST=false
    else
      IMAGE_ARRAY+=",\"$url\""
    fi
  done
  IMAGE_ARRAY+="]"
  IMAGE_JSON=",\"image\":$IMAGE_ARRAY"
fi

# Build request body
# For text-to-image with b64_json, use return_base64 at top level
# response_format always goes inside extra_body
if [[ "$MODE" == "text" && "$FORMAT" == "b64_json" ]]; then
  REQUEST_BODY="{\"model\":\"agnes-image-2.0-flash\",\"prompt\":\"$PROMPT\",\"size\":\"$SIZE\",\"return_base64\":true}"
else
  REQUEST_BODY="{\"model\":\"agnes-image-2.0-flash\",\"prompt\":\"$PROMPT\",\"size\":\"$SIZE\"$IMAGE_JSON,\"extra_body\":{\"response_format\":\"$FORMAT\"}}"
fi

# Make the API call
TMPFILE=$(mktemp /tmp/agnes_response_XXXXXX.json)
HTTP_CODE=$(curl -s -w "%{http_code}" -o "$TMPFILE" \
  --max-time "$TIMEOUT" \
  -H "Authorization: Bearer $AGNES_API_KEY" \
  -H "Content-Type: application/json" \
  -d "$REQUEST_BODY" \
  "https://apihub.agnes-ai.com/v1/images/generations")

if [[ "$HTTP_CODE" != "200" ]]; then
  echo "Error: API returned HTTP $HTTP_CODE" >&2
  cat "$TMPFILE" >&2
  rm -f "$TMPFILE"
  exit 1
fi

# Ensure output directory exists
OUTDIR=$(dirname "$OUTPUT")
if [[ -n "$OUTDIR" && "$OUTDIR" != "." ]]; then
  mkdir -p "$OUTDIR"
fi

# Process response
if command -v jq &>/dev/null; then
  # URL output: download the image
  if [[ "$FORMAT" == "url" ]]; then
    IMAGE_URL=$(jq -r '.data[0].url' "$TMPFILE")
    if [[ -z "$IMAGE_URL" || "$IMAGE_URL" == "null" ]]; then
      echo "Error: No image URL in response." >&2
      cat "$TMPFILE" >&2
      rm -f "$TMPFILE"
      exit 1
    fi
    curl -s --max-time 60 -o "$OUTPUT" "$IMAGE_URL"
    echo "Image saved to: $OUTPUT"
  # Base64 output: decode and save
  elif [[ "$FORMAT" == "b64_json" ]]; then
    B64_DATA=$(jq -r '.data[0].b64_json' "$TMPFILE")
    if [[ -z "$B64_DATA" || "$B64_DATA" == "null" ]]; then
      echo "Error: No base64 data in response." >&2
      cat "$TMPFILE" >&2
      rm -f "$TMPFILE"
      exit 1
    fi
    echo "$B64_DATA" | base64 -d > "$OUTPUT"
    echo "Image saved to: $OUTPUT"
  fi
else
  # Without jq, output the raw response for manual parsing
  echo "Warning: jq not found. Raw response saved. Parse manually." >&2
  cp "$TMPFILE" "${OUTPUT%.png}_response.json"
  echo "Response saved to: ${OUTPUT%.png}_response.json"
fi

rm -f "$TMPFILE"
