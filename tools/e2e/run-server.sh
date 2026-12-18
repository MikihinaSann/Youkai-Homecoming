#!/bin/bash
# Starts a real dedicated server (mcp-rogal on :38081), runs tools/e2e/server_test.py against it, stops it.
# usage: tools/e2e/run-server.sh [--keep]     --keep leaves the server running for manual MCP use
. "$(dirname "$0")/_game.sh"
stop_game; sleep 3
D=run/server; mkdir -p "$D"
echo "eula=true" > "$D/eula.txt"
printf 'online-mode=false\npause-when-empty-seconds=0\nlevel-name=e2e-world\nserver-port=25575\nlevel-type=minecraft\\:flat\ngenerator-settings={"layers":[{"block":"minecraft\\:bedrock","height":1},{"block":"minecraft\\:dirt","height":2},{"block":"minecraft\\:grass_block","height":1}],"biome":"minecraft\\:plains"}\n' > "$D/server.properties"
rm -rf "$D/e2e-world"
LOG=run/e2e-server.log
MCP_ROGAL_PORT=38081 ./gradlew runServer --console=plain > "$LOG" 2>&1 &
if ! wait_started "$LOG" 600; then echo "SERVER DID NOT START"; tail -40 "$LOG"; stop_game; exit 1; fi
sleep 5
python -I tools/e2e/server_test.py
rc=$?
[ "$1" = "--keep" ] || stop_game
echo "EXIT $rc"
exit $rc
