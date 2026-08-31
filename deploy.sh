#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

usage() {
  cat <<EOF
Usage: deploy.sh {backend|frontend|all}

Deploy the Raids PKMN application.

  backend   Deploy only the backend (Spring Boot / Maven)
  frontend  Deploy only the frontend (Angular / pnpm)
  all       Deploy both backend and frontend

Exit code non-zero on invalid or missing arguments.
EOF
}

deploy_backend() {
  echo "==> Deploying backend..."
  cd "$ROOT_DIR/backend"
  if [ -x ./mvnw ]; then
    ./mvnw spring-boot:run
  else
    mvn spring-boot:run
  fi
}

deploy_frontend() {
  echo "==> Deploying frontend..."
  cd "$ROOT_DIR/frontend"
  pnpm install
  pnpm run build
}

if [ "$#" -lt 1 ]; then
  usage
  echo
  echo "ERROR: missing target argument"
  exit 1
fi

TARGET="$1"

case "$TARGET" in
  backend)
    deploy_backend
    ;;
  frontend)
    deploy_frontend
    ;;
  all)
    deploy_backend
    deploy_frontend
    ;;
  *)
    usage
    echo
    echo "ERROR: unsupported target '$TARGET'"
    exit 1
    ;;
esac
