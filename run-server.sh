#!/bin/bash
# ─────────────────────────────────────────────
#  Chat Application — Start Server
# ─────────────────────────────────────────────
PORT=${1:-5000}
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "Starting Chat Server on port $PORT..."
java -cp "$SCRIPT_DIR/out" com.chatapp.server.ChatServer "$PORT"
