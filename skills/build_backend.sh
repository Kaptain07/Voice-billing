#!/usr/bin/env bash
# Run backend tests locally (no Docker needed).
set -euo pipefail
cd "$(dirname "$0")/../backend"
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt pytest
pytest -q
