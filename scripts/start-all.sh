#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT/.env"
LOGS_DIR="$ROOT/logs"
PID_FILE="$LOGS_DIR/pids.txt"

mkdir -p "$LOGS_DIR"
: > "$PID_FILE"

if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
  echo "[env] Loaded $ENV_FILE"
fi

wait_for_port() {
  local port="$1"
  local timeout="${2:-45}"
  local elapsed=0
  while (( elapsed < timeout )); do
    if (echo >"/dev/tcp/127.0.0.1/$port") >/dev/null 2>&1; then
      return 0
    fi
    sleep 1
    ((elapsed++))
  done
  return 1
}

start_wave() {
  local wave_name="$1"
  shift
  echo "=== Starting $wave_name ==="
  local entries=("$@")
  for entry in "${entries[@]}"; do
    local svc="${entry%%:*}"
    local port="${entry##*:}"
    (
      cd "$ROOT/$svc"
      chmod +x ./mvnw
      nohup ./mvnw spring-boot:run >"$LOGS_DIR/$svc.out.log" 2>"$LOGS_DIR/$svc.err.log" &
      echo "$svc:$port:$!" >> "$PID_FILE"
      echo "  -> Launched $svc (PID $!, Port $port)"
    )
  done
  for entry in "${entries[@]}"; do
    local svc="${entry%%:*}"
    local port="${entry##*:}"
    if wait_for_port "$port" 45; then
      echo "  $svc ($port): READY"
    else
      echo "  $svc ($port): TIMEOUT (check logs/$svc.err.log)"
    fi
  done
}

start_wave "Wave 1 (Auth & User Identity)" "auth-microservice:8001" "user-microservice:8003"
start_wave "Wave 2 (Product, Billing & Batch)" "product-microservice:8002" "billing-microservice:8004" "batch-service:8085"
start_wave "Wave 3 (API Gateway)" "api-gateway:8000"

echo "All waves processed. PIDs saved to $PID_FILE"
