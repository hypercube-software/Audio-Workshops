#!/usr/bin/env bash
# Runs a Maven command and retries it on transient network failures only.
#
# Maven Central sometimes answers 429 (Too Many Requests) to shared CI runners.
# A real compilation or test failure exits immediately: only the markers below
# trigger a new attempt.
#
# Usage:
#   bash .github/scripts/mvn-retry.sh mvn -B package --file pom.xml
#
# Environment:
#   MVN_RETRY_ATTEMPTS  maximum number of attempts (default: 4)
#   MVN_RETRY_DELAY     base delay in seconds, multiplied by the attempt number
#                       (default: 30)
set -u

attempts="${MVN_RETRY_ATTEMPTS:-4}"
delay="${MVN_RETRY_DELAY:-30}"
log="$(mktemp)"
trap 'rm -f "$log"' EXIT

transient='429|Too Many Requests|Connection reset|Read timed out|Temporary failure in name resolution|Remote host terminated the handshake'

for ((attempt = 1; attempt <= attempts; attempt++)); do
    "$@" 2>&1 | tee "$log"
    status=${PIPESTATUS[0]}

    if ((status == 0)); then
        exit 0
    fi
    if ! grep -Eqi "$transient" "$log"; then
        exit "$status"
    fi
    if ((attempt == attempts)); then
        echo "Maven failed after ${attempts} attempts (last status ${status})." >&2
        exit "$status"
    fi

    wait=$((delay * attempt))
    echo "Transient Maven failure (attempt ${attempt}/${attempts}), retrying in ${wait}s..." >&2
    sleep "$wait"
done
