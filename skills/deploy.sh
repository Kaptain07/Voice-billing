#!/usr/bin/env bash
# Build the backend image, ready to push to any container host (Railway/Render/Fly/k8s).
# Live hosting requires YOUR provider credentials — set REGISTRY + run `docker push`.
set -euo pipefail
IMAGE="${REGISTRY:-voicegst}/backend:${TAG:-latest}"
cd "$(dirname "$0")/../backend"
docker build -t "$IMAGE" .
echo "Built $IMAGE. Push with: docker push $IMAGE"
