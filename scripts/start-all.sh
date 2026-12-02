#!/usr/bin/env bash
# Builds (unless --skip-build) and starts every FoodExpress backend service on Linux/macOS.
#
# Usage:
#   ./scripts/start-all.sh
#   ./scripts/start-all.sh --skip-build

set -euo pipefail

SKIP_BUILD=false
STARTUP_TIMEOUT_SECONDS=180

for arg in "$@"; do
  case "$arg" in
    --skip-build)
      SKIP_BUILD=true
      ;;
    --help|-h)
      echo "Usage: $0 [--skip-build]"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      echo "Usage: $0 [--skip-build]" >&2
      exit 1
      ;;
  esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
BACKEND_DIR="$PROJECT_ROOT/backend"
LOG_DIR="$PROJECT_ROOT/logs"
PID_FILE="$SCRIPT_DIR/.running-pids"

mkdir -p "$LOG_DIR"

# Locate a full JDK (with javac), because a JRE-only installation causes Maven builds to fail.
find_jdk() {
  if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/javac" ]]; then
    echo "$JAVA_HOME"
    return 0
  fi

  if command -v javac >/dev/null 2>&1; then
    local javac_path
    javac_path="$(readlink -f "$(command -v javac)")"
    echo "$(dirname "$(dirname "$javac_path")")"
    return 0
  fi

  local candidate
  for candidate in "$HOME"/.jdks/* /usr/lib/jvm/*; do
    if [[ -d "$candidate" && -x "$candidate/bin/javac" ]]; then
      echo "$candidate"
      return 0
    fi
  done

  return 1
}

if ! DETECTED_JDK="$(find_jdk)"; then
  echo "ERROR: No full JDK (with javac) was found." >&2
  echo "System java may only be a JRE (headless). Install a JDK 21+ (e.g. java-21-openjdk-devel) or set JAVA_HOME." >&2
  exit 1
fi

export JAVA_HOME="$DETECTED_JDK"
export PATH="$JAVA_HOME/bin:$PATH"
echo "Using JDK: $JAVA_HOME"

SERVICES=(
  "discovery-server:8761"
  "user-service:8081"
  "restaurant-service:8082"
  "order-service:8083"
  "payment-service:8084"
  "delivery-service:8085"
  "notification-service:8086"
  "review-service:8087"
  "api-gateway:8080"
)

wait_for_service() {
  local name="$1"
  local port="$2"
  local timeout="$3"
  local url="http://localhost:${port}/actuator/health"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    if curl -fsS --max-time 3 "$url" 2>/dev/null | grep -q '"status":"UP"'; then
      printf "  %-22s UP on port %s\n" "$name" "$port"
      return 0
    fi
    sleep 0.8
  done

  printf "  %-22s did NOT start within %ss - see logs/%s.log\n" "$name" "$timeout" "$name" >&2
  return 1
}

if [[ "$SKIP_BUILD" == false ]]; then
  echo "Building all backend modules (this may take a minute the first time)..."
  (
    cd "$BACKEND_DIR"
    ./mvnw -B install -DskipTests
  )
  echo "Build finished."
fi

rm -f "$PID_FILE"
echo ""
echo "Starting services..."

FAILED=()

for entry in "${SERVICES[@]}"; do
  name="${entry%%:*}"
  port="${entry##*:}"
  jar="$BACKEND_DIR/$name/target/$name-1.0.0.jar"

  if [[ ! -f "$jar" ]]; then
    echo "ERROR: Cannot find $jar. Run without --skip-build first." >&2
    exit 1
  fi

  stdout_log="$LOG_DIR/$name.log"
  stderr_log="$LOG_DIR/$name.err.log"

  # Run from backend/ so every service writes its H2 database file under backend/data/.
  (
    cd "$BACKEND_DIR"
    # Cap per-JVM heap slightly so running 9 Spring Boot services on one machine stays responsive.
    nohup "$JAVA_HOME/bin/java" -Xms64m -Xmx384m -jar "$jar" >"$stdout_log" 2>"$stderr_log" </dev/null &
    echo "$! $name" >>"$PID_FILE"
  )

  pid="$(tail -n 1 "$PID_FILE" | awk '{print $1}')"
  printf "  %-22s starting (pid %s)\n" "$name" "$pid"

  # The registry must be up before anything tries to register with it.
  if [[ "$name" == "discovery-server" ]]; then
    if ! wait_for_service "$name" "$port" "$STARTUP_TIMEOUT_SECONDS"; then
      FAILED+=("$name")
      break
    fi
  else
    # Small stagger avoids 8 JVMs hammering disk/CPU at the exact same instant.
    sleep 1
  fi
done

if (( ${#FAILED[@]} == 0 )); then
  echo ""
  echo "Waiting for every service to report healthy..."

  pending=()
  for entry in "${SERVICES[@]}"; do
    name="${entry%%:*}"
    [[ "$name" == "discovery-server" ]] && continue
    pending+=("$entry")
  done

  deadline=$((SECONDS + STARTUP_TIMEOUT_SECONDS))
  while (( ${#pending[@]} > 0 && SECONDS < deadline )); do
    next_pending=()
    for entry in "${pending[@]}"; do
      name="${entry%%:*}"
      port="${entry##*:}"
      url="http://localhost:${port}/actuator/health"
      if curl -fsS --max-time 2 "$url" 2>/dev/null | grep -q '"status":"UP"'; then
        printf "  %-22s UP on port %s\n" "$name" "$port"
      else
        next_pending+=("$entry")
      fi
    done
    pending=("${next_pending[@]}")
    (( ${#pending[@]} > 0 )) && sleep 1
  done

  for entry in "${pending[@]}"; do
    name="${entry%%:*}"
    printf "  %-22s did NOT start within %ss - see logs/%s.log\n" "$name" "$STARTUP_TIMEOUT_SECONDS" "$name" >&2
    FAILED+=("$name")
  done
fi

if (( ${#FAILED[@]} == 0 )); then
  echo ""
  echo "Waiting for the gateway to discover every service..."
  expected=$(( ${#SERVICES[@]} - 1 ))
  deadline=$((SECONDS + 90))
  discovered=0

  while (( SECONDS < deadline )); do
    if body="$(curl -fsS --max-time 5 "http://localhost:8080/api/registry/services" 2>/dev/null)"; then
      # Count JSON objects/service entries returned by the registry endpoint
      discovered="$(printf '%s' "$body" | grep -o '"serviceId"' | wc -l || true)"
      if (( discovered == 0 )); then
        discovered="$(printf '%s' "$body" | grep -o '"name"' | wc -l || true)"
      fi
      if (( discovered >= expected )); then
        break
      fi
    fi
    sleep 2
  done

  if (( discovered >= expected )); then
    echo "  ${discovered} of ${expected} services registered in Eureka"
  else
    echo "  only ${discovered} of ${expected} registered after 90s - the first request may return 503"
  fi
fi

echo ""
if (( ${#FAILED[@]} > 0 )); then
  echo "Some services did not start:" >&2
  for f in "${FAILED[@]}"; do
    echo "  - $f" >&2
  done
  echo "Check the matching file in logs/." >&2
  exit 1
fi

echo "FoodExpress backend is running."
echo ""
echo "  API gateway        http://localhost:8080"
echo "  Eureka dashboard   http://localhost:8761"
echo "  Payment WSDL       http://localhost:8084/ws/payments.wsdl"
echo "  H2 console         http://localhost:8081/h2-console  (and 8082..8087)"
echo ""
echo "  Start the web client with:  cd frontend && npm install && npm run dev"
echo "  Stop everything with:       ./scripts/stop-all.sh"
echo ""
