#!/bin/bash
# ─────────────────────────────────────────────
#  Chat Application — Compile
# ─────────────────────────────────────────────
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$SCRIPT_DIR/out"

echo "Compiling Chat Application (Java 21)..."
javac --release 21 -d "$SCRIPT_DIR/out" \
  $(find "$SCRIPT_DIR/src" -name "*.java")

if [ $? -eq 0 ]; then
  echo "✓ Build successful! Classes written to out/"
else
  echo "✗ Build failed."
  exit 1
fi
