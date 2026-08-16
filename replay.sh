#!/usr/bin/env bash
set -e

FIXTURE_FILE="${1:-fixtures/8_replay-scenario.json}"
URL="${2:-http://localhost:8080/replay}"

if [ ! -f "$FIXTURE_FILE" ]; then
  echo "Error: Fixture file '$FIXTURE_FILE' not found."
  exit 1
fi

echo "=================================================="
echo "  REPLAYING FIXTURE: $FIXTURE_FILE"
echo "  TARGET ENDPOINT: $URL"
echo "=================================================="

# Wrap fixture array into ReplayRequestDto format if needed
CONTENT=$(cat "$FIXTURE_FILE")
if [[ "$CONTENT" =~ ^\[ ]]; then
  PAYLOAD="{\"events\": $CONTENT}"
else
  PAYLOAD="$CONTENT"
fi

RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X POST "$URL" \
  -H "Content-Type: application/json" \
  -d "$PAYLOAD")

HTTP_STATUS=$(echo "$RESPONSE" | grep "HTTP_STATUS:" | cut -d':' -f2)
BODY=$(echo "$RESPONSE" | sed '/HTTP_STATUS:/d')

echo "Response Status: $HTTP_STATUS"
echo "Response Body:"
echo "$BODY"
echo "=================================================="
