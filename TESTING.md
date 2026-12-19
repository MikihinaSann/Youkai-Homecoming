# Testing in game with mcp-rogal

The dev game loads [mcp-rogal](../mcp-rogal) (`modLocalRuntime`, see `build.gradle`; override the jar with
`-Pmcp_rogal_jar=...`). It serves MCP over HTTP from the **client (port 38080)** and the **dedicated server (port 38081)**,
so an AI agent (or the scripts below) can run commands, read logs, inspect blocks/entities, drive real input and take
screenshots in a real game. `.mcp.json` registers both endpoints (plus the optional agent sidecar) for MCP clients.

```
tools/e2e/run-server.sh       # real dedicated server  -> tools/e2e/server_test.py   (registries, data, block entities, entities, commands, reload)
tools/e2e/run-client.sh       # real client, singleplayer -> tools/e2e/client_test.py (menus, rendering every block/entity, input, screens, reload, rejoin)
tools/e2e/run-multiplayer.sh  # server + client joined to it -> tools/e2e/multiplayer_test.py (what the client sees of server-side blocks/entities)
```
Add `--keep` to leave the game running afterwards, then talk to it by hand:
`python -c "from rogal import Game; print(Game(38081).call('get_logs', {'limit': 20}))"` from `tools/e2e`.

Notes
- Needs Java 21+ and Python 3. The first start downloads Minecraft/mappings and takes a few minutes.
- Trinkets is not in the dev game by default (its Cardinal Components dependency disconnects mcp-rogal fake players);
  add `-Pdev_trinkets=1` to the Gradle command to test the camellia head slot.
- `./gradlew runDatagen` regenerates `src/generated/resources` (a Gradle task normalises Porting-Lib's `gui_light`
  casing afterwards). Create recipes (`recipe/filling|emptying|mixing`) are only generated when Create is loaded
  during datagen; they are not part of the checked-in data yet.
- `tools/javac-check.sh` is a lock-free compile check (`./gradlew writeJavacArgs` first).

`run-client.sh` and `run-multiplayer.sh` pass `-Pdev_compat`, which loads the sibling `../neoforge-compat` build (plus Trinkets and Epic Fight, which it needs) so the tests run in the environment players use. `run-server.sh` leaves it off: Trinkets kicks the mcp-rogal fake players it relies on.
