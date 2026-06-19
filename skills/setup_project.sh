#!/usr/bin/env bash
# Bring up the full local stack.
set -euo pipefail
cd "$(dirname "$0")/../infra"
docker compose up --build -d
echo "VoiceGST AI is live at http://localhost:8000/docs"
