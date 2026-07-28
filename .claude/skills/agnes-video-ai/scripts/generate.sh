#!/usr/bin/env bash
# Agnes Video V2.0 API generation helper
# Usage: generate.sh --mode text|image|multi|keyframes --prompt "..." --output ./out.mp4
#   [--image "url"] [--images "url1,url2"] [--width 1152] [--height 768]
#   [--num-frames 121] [--frame-rate 24] [--seed 0] [--negative-prompt "..."]

set -euo pipefail

API_KEY="sk-fbCszlKF0iBGTB4Tlo0iWxQModZy8kpnr3BixsQHxoobRYUh"
BASE_URL="https://apihub.agnes-ai.com"
MODE=""
PROMPT=""
OUTPUT=""
IMAGE=""
IMAGES=""
WIDTH=1152
HEIGHT=768
NUM_FRAMES=121
FRAME_RATE=24
SEED=""
NEGATIVE_PROMPT=""

usage() {
  echo "Usage: $0 --mode text|image|multi|keyframes --prompt '...' --output ./out.mp4 [--image url] [--images url1,url2] [--width 1152] [--height 768] [--num-frames 121] [--frame-rate 24] [--seed 0] [--negative-prompt '...']" >&2
  exit 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode)            MODE="$2"; shift 2 ;;
    --prompt)          PROMPT="$2"; shift 2 ;;
    --output)          OUTPUT="$2"; shift 2 ;;
    --image)           IMAGE="$2"; shift 2 ;;
    --images)          IMAGES="$2"; shift 2 ;;
    --width)           WIDTH="$2"; shift 2 ;;
    --height)          HEIGHT="$2"; shift 2 ;;
    --num-frames)      NUM_FRAMES="$2"; shift 2 ;;
    --frame-rate)      FRAME_RATE="$2"; shift 2 ;;
    --seed)            SEED="$2"; shift 2 ;;
    --negative-prompt) NEGATIVE_PROMPT="$2"; shift 2 ;;
    *) usage ;;
  esac
done

if [[ -z "$MODE" || -z "$PROMPT" || -z "$OUTPUT" ]]; then
  usage
fi

OUTDIR=$(dirname "$OUTPUT")
mkdir -p "$OUTDIR"

# --- Build request body ---
# Base body
BODY=$(python3 -c "
import json
body = {
    'model': 'agnes-video-v2.0',
    'prompt': '''$PROMPT''',
    'width': $WIDTH,
    'height': $HEIGHT,
    'num_frames': $NUM_FRAMES,
    'frame_rate': $FRAME_RATE
}
if '$NEGATIVE_PROMPT': body['negative_prompt'] = '''$NEGATIVE_PROMPT'''
if '$SEED': body['seed'] = int('$SEED')

if '$MODE' == 'image':
    body['image'] = '$IMAGE'
elif '$MODE' == 'multi':
    urls = '$IMAGES'.split(',')
    body['extra_body'] = {'image': urls}
elif '$MODE' == 'keyframes':
    urls = '$IMAGES'.split(',')
    body['extra_body'] = {'image': urls, 'mode': 'keyframes'}

print(json.dumps(body, ensure_ascii=False))
")

echo "Creating video task..."
TMPFILE=$(mktemp /tmp/agnes_video_XXXXXX.json)
HTTP_CODE=$(curl -s -w "%{http_code}" -o "$TMPFILE" \
  --max-time 30 \
  -H "Authorization: Bearer $API_KEY" \
  -H "Content-Type: application/json" \
  -d "$BODY" \
  "$BASE_URL/v1/videos")

if [[ "$HTTP_CODE" != "200" ]]; then
  echo "Error: Create task returned HTTP $HTTP_CODE" >&2
  cat "$TMPFILE" >&2
  rm -f "$TMPFILE"
  exit 1
fi

VIDEO_ID=$(python3 -c "import json; d=json.load(open('$TMPFILE')); print(d.get('video_id', ''))")
TASK_ID=$(python3 -c "import json; d=json.load(open('$TMPFILE')); print(d.get('task_id', d.get('id', '')))")
STATUS=$(python3 -c "import json; d=json.load(open('$TMPFILE')); print(d.get('status', ''))")
rm -f "$TMPFILE"

if [[ -z "$VIDEO_ID" ]]; then
  echo "Error: No video_id in response" >&2
  exit 1
fi

echo "Task created: $TASK_ID"
echo "Video ID: $VIDEO_ID"
echo "Status: $STATUS"

# --- Poll for result ---
echo "Polling for result (every 5s)..."
POLL_COUNT=0
MAX_POLLS=120  # 10 minutes max

while [[ $POLL_COUNT -lt $MAX_POLLS ]]; do
  sleep 5
  POLL_COUNT=$((POLL_COUNT + 1))

  QUERY_TMP=$(mktemp /tmp/agnes_video_query_XXXXXX.json)
  HTTP_CODE=$(curl -s -w "%{http_code}" -o "$QUERY_TMP" \
    --max-time 15 \
    -H "Authorization: Bearer $API_KEY" \
    "$BASE_URL/agnesapi?video_id=$VIDEO_ID")

  if [[ "$HTTP_CODE" != "200" ]]; then
    echo "Query failed (HTTP $HTTP_CODE), retrying..."
    rm -f "$QUERY_TMP"
    continue
  fi

  STATUS=$(python3 -c "import json; d=json.load(open('$QUERY_TMP')); print(d.get('status', ''))")
  PROGRESS=$(python3 -c "import json; d=json.load(open('$QUERY_TMP')); print(d.get('progress', 0))")

  echo "[$POLL_COUNT] Status: $STATUS (${PROGRESS}%)"

  if [[ "$STATUS" == "completed" ]]; then
    VIDEO_URL=$(python3 -c "import json; d=json.load(open('$QUERY_TMP')); print(d.get('remixed_from_video_id', ''))")
    rm -f "$QUERY_TMP"

    if [[ -z "$VIDEO_URL" || "$VIDEO_URL" == "None" ]]; then
      echo "Error: No video URL in completed response" >&2
      exit 1
    fi

    echo "Downloading video from: $VIDEO_URL"
    curl -s --max-time 120 -o "$OUTPUT" "$VIDEO_URL"

    if [[ -f "$OUTPUT" && -s "$OUTPUT" ]]; then
      echo "Video saved to: $OUTPUT ($(du -h "$OUTPUT" | cut -f1))"
    else
      echo "Error: Download failed" >&2
      exit 1
    fi
    exit 0
  fi

  if [[ "$STATUS" == "failed" ]]; then
    ERROR=$(python3 -c "import json; d=json.load(open('$QUERY_TMP')); e=d.get('error',{}); print(e.get('message','Unknown error'))")
    echo "Error: Video generation failed - $ERROR" >&2
    rm -f "$QUERY_TMP"
    exit 1
  fi

  rm -f "$QUERY_TMP"
done

echo "Error: Timed out waiting for video generation" >&2
exit 1
