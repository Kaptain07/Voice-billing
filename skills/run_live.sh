#!/usr/bin/env bash
# ONE COMMAND to run VoiceGST live against YOUR Supabase.
#
# Step 1: in Supabase -> Settings -> Database -> Connection string -> "Session pooler",
#         copy the URI. It looks like:
#   postgresql://postgres.aetsjxworwlvfelrutym:PASSWORD@aws-0-REGION.pooler.supabase.com:5432/postgres
#
# Step 2: paste it below as DATABASE_URL (add ?sslmode=require at the end), then run:
#   bash skills/run_live.sh
#
# Your password/keys stay on YOUR machine. They are NOT committed to git.
set -euo pipefail

: "${DATABASE_URL:?Set DATABASE_URL first. Example:\n  export DATABASE_URL='postgresql://postgres.aetsjxworwlvfelrutym:PWD@aws-0-REGION.pooler.supabase.com:5432/postgres?sslmode=require'\nThen re-run this script.}"

cd "$(dirname "$0")/../backend"
python -m venv .venv 2>/dev/null || true
source .venv/bin/activate
pip install --quiet -r requirements.txt
echo "Starting VoiceGST backend against Supabase..."
uvicorn app.main:app --host 0.0.0.0 --port 8000
