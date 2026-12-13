#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PID_FILE="$ROOT/logs/pids.txt"

if [[ -f "$PID_FILE" ]]; then
  tac "$PID_FILE" | while IFS=: read -r svc port pid; do
    if [[ -n "${pid:-}" ]] && kill -0 "$pid" 2>/dev/null; then
      echo "Stopping $svc (PID $pid, Port $port)..."
      kill "$pid" 2>/dev/null || true
    fi
  done
  rm -f "$PID_FILE"
  echo "All tracked services stopped."
else
  echo "No pids.txt found."
fi
