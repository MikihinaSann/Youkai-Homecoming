#!/bin/bash
# Server (:38081) + client (:38080): the client joins the dedicated server, then tools/e2e/multiplayer_test.py checks
# the mod over the wire (client-side rendering/GUI of server-side blocks, entities, effects).
. "$(dirname "$0")/_game.sh"
stop_game; sleep 3
D=run/server; mkdir -p "$D"
echo "eula=true" > "$D/eula.txt"
printf 'online-mode=false\npause-when-empty-seconds=0\nlevel-name=e2e-world\nserver-port=25575\nlevel-type=minecraft\\:flat\ngenerator-settings={"layers":[{"block":"minecraft\\:bedrock","height":1},{"block":"minecraft\\:dirt","height":2},{"block":"minecraft\\:grass_block","height":1}],"biome":"minecraft\\:plains"}\n' > "$D/server.properties"
rm -rf "$D/e2e-world"
mkdir -p run
MCP_ROGAL_PORT=38081 ./gradlew runServer -Pdev_compat --console=plain > run/e2e-server.log 2>&1 &
wait_started run/e2e-server.log 600 || { echo "SERVER DID NOT START"; tail -40 run/e2e-server.log; stop_game; exit 1; }
MCP_ROGAL_PORT=38080 ./gradlew runClient -Pdev_compat --console=plain > run/e2e-client.log 2>&1 &
wait_started run/e2e-client.log 600 || { echo "CLIENT DID NOT START"; tail -40 run/e2e-client.log; stop_game; exit 1; }
sleep 12
python -I tools/e2e/multiplayer_test.py
rc=$?
[ "$1" = "--keep" ] || stop_game
echo "EXIT $rc"
exit $rc
