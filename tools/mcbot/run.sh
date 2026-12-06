#!/usr/bin/env bash
# Lance le bot de test. Exemple :
#   ./tools/mcbot/run.sh --host 127.0.0.1 --port 25566 --name TestBot \
#       --script tools/mcbot/scenarios/smoke.txt
set -euo pipefail
cd "$(dirname "$0")"
if [ ! -f target/mcbot.jar ]; then
  mvn -B package
fi
exec java -jar target/mcbot.jar "$@"
