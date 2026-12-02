#!/usr/bin/env bash
# Stops the FoodExpress backend services started by start-all.sh.
#
# Usage:
#   ./scripts/stop-all.sh
#   ./scripts/stop-all.sh --force

set -euo pipefail

FORCE=false
for arg in "$@"; do
  case "$arg" in
    --force)
      FORCE=true
      ;;
    --help|-h)
      echo "Usage: $0 [--force]"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      exit 1
      ;;
  esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PID_FILE="$SCRIPT_DIR/.running-pids"
PORTS=(8080 8081 8082 8083 8084 8085 8086 8087 8761)
STOPPED=0

if [[ -f "$PID_FILE" ]]; then
  while IFS= read -r line; do
    [[ -z "${line// }" ]] && continue
    pid="${line%% *}"
    name="${line#* }"
    [[ "$name" == "$pid" ]] && name="service"

    if kill -0 "$pid" 2>/dev/null; then
      kill "$pid" 2>/dev/null || true
      sleep 0.3
      if kill -0 "$pid" 2>/dev/null; then
        kill -9 "$pid" 2>/dev/null || true
      fi
      printf "  stopped %-22s (pid %s)\n" "$name" "$pid"
      STOPPED=$((STOPPED + 1))
    else
      printf "  %-22s (pid %s) was not running\n" "$name" "$pid"
    fi
  done <"$PID_FILE"
  rm -f "$PID_FILE"
else
  echo "No pid file found."
fi

if [[ "$FORCE" == true ]]; then
  echo "Checking FoodExpress ports for anything still listening..."
  for port in "${PORTS[@]}"; do
    if command -v lsof >/dev/null 2>&1; then
      pids="$(lsof -tiTCP:"$port" -sTCP:LISTEN 2>/dev/null || true)"
      for pid in $pids; do
        kill -9 "$pid" 2>/dev/null || true
        echo "  stopped process on port $port (pid $pid)"
        STOPPED=$((STOPPED + 1))
      done
    elif command -v fuser >/dev/null 2>&1; then
      if fuser -k "${port}/tcp" >/dev/null 2>&1; then
        echo "  stopped process on port $port"
        STOPPED=$((STOPPED + 1))
      fi
    fi
  done
fi

echo ""
if (( STOPPED == 0 )); then
  echo "Nothing was running."
else
  echo "Stopped $STOPPED process(es)."
fi
