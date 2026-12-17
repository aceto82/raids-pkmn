#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEV_DIR="$ROOT_DIR/.dev"
BACKEND_LOG="$DEV_DIR/backend.log"
BACKEND_PID=""
BACKEND_GROUP_KILL=false

usage() {
  cat <<EOF
Usage: dev.sh {backend|frontend|all}

Run the Raids PKMN application in local development. This script starts the
development services; it does not build or deploy production artifacts.

  backend   Start the backend (Spring Boot / Maven), blocking. Ctrl+C to stop.
  frontend  Install dependencies and start the Angular dev server
            (hot reload at http://localhost:4200), blocking. Ctrl+C to stop.
  all       Start the backend in the background (log: .dev/backend.log) and
            the frontend dev server in the foreground. Ctrl+C stops both.

Exit code non-zero on invalid or missing arguments.
EOF
}

if [ -x "$ROOT_DIR/backend/mvnw" ]; then
  BACKEND_CMD=("$ROOT_DIR/backend/mvnw" spring-boot:run)
else
  BACKEND_CMD=(mvn spring-boot:run)
fi

cleanup() {
  if [ -n "$BACKEND_PID" ]; then
    echo
    echo "==> Stopping backend (pid $BACKEND_PID)..."
    if [ "$BACKEND_GROUP_KILL" = true ]; then
      # The backend was started with setsid, so it leads its own process
      # group: kill the whole group to also terminate any forked JVM.
      kill -- "-$BACKEND_PID" 2>/dev/null || true
    else
      kill "$BACKEND_PID" 2>/dev/null || true
    fi
    BACKEND_PID=""
  fi
}

run_frontend() {
  cd "$ROOT_DIR/frontend"
  pnpm install
  pnpm start
}

trap 'cleanup; exit 130' INT TERM
trap cleanup EXIT

if [ "$#" -lt 1 ]; then
  usage
  echo
  echo "ERROR: missing target argument"
  exit 1
fi

TARGET="$1"

case "$TARGET" in
  backend)
    echo "==> Starting backend..."
    cd "$ROOT_DIR/backend"
    "${BACKEND_CMD[@]}"
    ;;
  frontend)
    echo "==> Starting frontend..."
    run_frontend
    ;;
  all)
    echo "==> Starting backend in background..."
    mkdir -p "$DEV_DIR"
    cd "$ROOT_DIR/backend"
    if command -v setsid >/dev/null 2>&1; then
      setsid "${BACKEND_CMD[@]}" >"$BACKEND_LOG" 2>&1 &
      BACKEND_GROUP_KILL=true
    else
      "${BACKEND_CMD[@]}" >"$BACKEND_LOG" 2>&1 &
    fi
    BACKEND_PID=$!
    echo "==> Backend running with pid $BACKEND_PID (log: .dev/backend.log)"
    echo "==> Starting frontend..."
    run_frontend
    ;;
  *)
    usage
    echo
    echo "ERROR: unsupported target '$TARGET'"
    exit 1
    ;;
esac