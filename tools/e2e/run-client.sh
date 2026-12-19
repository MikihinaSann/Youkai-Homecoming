#!/bin/bash
# Starts a real dev client (mcp-rogal on :38080), creates a creative flat world, runs tools/e2e/client_test.py, stops it.
# usage: tools/e2e/run-client.sh [--keep]
. "$(dirname "$0")/_game.sh"
stop_game; sleep 3
rm -rf "run/client/saves/New World"
LOG=run/e2e-client.log
mkdir -p run
MCP_ROGAL_PORT=38080 ./gradlew runClient -Pdev_compat --console=plain > "$LOG" 2>&1 &
if ! wait_started "$LOG" 600; then echo "CLIENT DID NOT START"; tail -40 "$LOG"; stop_game; exit 1; fi
sleep 12
python -I tools/e2e/client_test.py
rc=$?
[ "$1" = "--keep" ] || stop_game
echo "EXIT $rc"
exit $rc
