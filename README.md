# Youkai's Feasts (Fabric 1.21.1)

Touhou style food and cooking utensils. This branch is the Fabric 1.21.1 port of the NeoForge mod
(Fabric Loader 0.19.5+, Fabric API 0.116.17+1.21.1, Farmer's Delight Refabricated 3.3.3+).

## Building
```
./gradlew build          # jar in build/libs
./gradlew runClient
./gradlew runServer
./gradlew runDatagen     # regenerates src/generated/resources
```

## Stack
Same as the Create Fabric port: Registrate Refabricated + Porting-Lib. The NeoForge-only helper libraries the
original mod used (L2Core, L2Serial, L2ModularBlocks, L2Harvester, L2DamageTracker) have no Fabric release, so the used
parts are vendored under `dev.xkmc.l2*` and ported to Fabric.

## Testing in game
See [TESTING.md](TESTING.md): the dev game loads mcp-rogal so a real client and a real dedicated server can be driven and
inspected over MCP.
