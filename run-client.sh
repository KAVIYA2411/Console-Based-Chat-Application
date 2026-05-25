#!/bin/bash
# ─────────────────────────────────────────────
#  Chat Application — Start Client
# ─────────────────────────────────────────────
HOST=${1:-localhost}
PORT=${2:-5000}
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "Connecting to Chat Server at $HOST:$PORT..."
java -cp "$SCRIPT_DIR/out" com.chatapp.client.ChatClient "$HOST" "$PORT"
