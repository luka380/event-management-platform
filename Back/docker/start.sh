#!/bin/bash
# WildFly keeps running when the application in it fails to start. This stops the container instead when a
# required setting is missing, and ends it when the deployment fails.
set -euo pipefail

missing=()
for name in DB_HOST DB_NAME DB_USER DB_PASSWORD REDIS_HOST REDIS_PASSWORD JWT_SECRET ADMIN_EMAIL ADMIN_PASSWORD; do
    [[ -n "${!name:-}" ]] || missing+=("$name")
done
if (( ${#missing[@]} > 0 )); then
    echo "These required settings are not set, see README.md: ${missing[*]}" >&2
    exit 1
fi

deployment="$JBOSS_HOME/standalone/deployments/event-platform.war"
rm -f "$deployment".{deployed,failed,isdeploying}

"$JBOSS_HOME/bin/standalone.sh" -b 0.0.0.0 &
server=$!
trap 'kill -TERM "$server"' TERM INT

while kill -0 "$server" 2>/dev/null && [[ ! -e "$deployment.deployed" ]]; do
    if [[ -e "$deployment.failed" ]]; then
        echo "The application did not start, the reason is in the log above." >&2
        kill -TERM "$server"
        wait "$server" || true
        exit 1
    fi
    sleep 1
done

# The first wait ends when a signal arrives, the second one when WildFly has shut down.
wait "$server" || true
wait "$server"
