#!/usr/bin/env bash
# Runs a Maven command and retries it on transient network failures only.
#
# Maven Central sometimes answers 429 (Too Many Requests) to shared CI runners.
# A real compilation or test failure exits immediately: only the markers below
# trigger a new attempt. Retries alternate between public Maven Central mirrors
# and pass -U to ignore failed downloads cached by the previous attempt.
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
settings="$(mktemp)"
trap 'rm -f "$log" "$settings"' EXIT

transient='429|Too Many Requests|Connection reset|Read timed out|Temporary failure in name resolution|Remote host terminated the handshake'

# Public mirrors of Maven Central, used in rotation on retries. The first
# attempt always uses the default Maven configuration.
fallback_mirrors=(
    "https://maven-central.storage-download.googleapis.com/maven2/"
    "https://maven.aliyun.com/repository/central"
)
fallback_ids=("google-cloud" "alibaba-cloud")

cmd=("$@")

for ((attempt = 1; attempt <= attempts; attempt++)); do
    attempt_cmd=("${cmd[@]}")
    if ((attempt > 1)); then
        mirror_index=$(((attempt - 2) % ${#fallback_mirrors[@]}))
        mirror_url="${fallback_mirrors[$mirror_index]}"
        mirror_id="${fallback_ids[$mirror_index]}"
        cat >"$settings" <<EOF
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.2.0 https://maven.apache.org/xsd/settings-1.2.0.xsd">
    <mirrors>
        <mirror>
            <id>fallback-$mirror_id</id>
            <name>Maven Central mirror ($mirror_id)</name>
            <url>$mirror_url</url>
            <mirrorOf>central</mirrorOf>
        </mirror>
    </mirrors>
</settings>
EOF
        attempt_cmd=("${cmd[0]}" -s "$settings" -U "${cmd[@]:1}")
        echo "Attempt ${attempt}/${attempts}: using Maven Central mirror $mirror_url" >&2
    fi

    "${attempt_cmd[@]}" 2>&1 | tee "$log"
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
