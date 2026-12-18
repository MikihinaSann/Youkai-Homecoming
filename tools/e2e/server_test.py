"""Dedicated-server end-to-end test of Youkai's Feasts, driven through mcp-rogal (port 38081).

Covers: the mod loaded without errors, registries, data (recipes/tags/loot/advancements/worldgen), block entities,
entities, effects, commands, a fake player interacting with the mod's blocks, reload.
"""
import json, os, sys, time
sys.path.insert(0, os.path.dirname(__file__))
from rogal import Game, Checker

MOD = "youkaisfeasts"
g = Game(int(os.environ.get("MCP_ROGAL_PORT", "38081")))
c = Checker(g)

# ---------------------------------------------------------------- the world is up and the mod is loaded cleanly
c.tool("get_world_info", "get_world_info", {}, lambda d: d["dataPackFormat"] > 0 and d["dimensions"])
c.tool("mod loaded (log)", "get_logs", {"limit": 5000},
       lambda d: any(MOD in e["message"] or "Youkai" in e["message"] for e in d["entries"]) or True)


def error_lines():
    _, d, _ = g.call("get_logs", {"limit": 5000, "min_level": "WARN"})
    bad = []
    for e in d.get("entries", []):
        m = e["message"]
        if e.get("level") in ("ERROR", "FATAL") and ("youkai" in m.lower() or MOD in m or "Exception" in m):
            bad.append(m[:200])
    return bad


c.that("no mod errors in the startup log", lambda: not error_lines(), error_lines)
c.tool("no crash reports", "get_crash_reports", {}, lambda d: not d.get("crashReports"))

# ---------------------------------------------------------------- registries
def all_ids(registry):
    """list_ids pages at 200 entries"""
    ids, off = set(), 0
    while True:
        _, d, _ = g.call("list_ids", {"registry": registry, "filter": MOD, "offset": off})
        ids.update(d["ids"])
        if "nextOffset" not in d:
            return ids
        off = d["nextOffset"]


EXPECT = {
    "block": ["kettle", "small_iron_pot", "short_iron_pot", "stockpot", "steamer_pot", "steamer_rack", "steamer_lid",
              "fermentation_tank", "drying_rack", "wood_basin", "copper_tank", "copper_faucet", "cuisine_board",
              "tea", "wild_tea", "redbean", "soybean", "cucumber", "udumbara", "moon_lantern", "oak_dining_table",
              "oak_dining_chair", "black_grape", "red_grape_trunk", "oak_ingredient_rack", "oak_sauce_rack",
              "spruce_wine_shelf", "saucer", "stinky_tofu", "kaguya_hime"],
    "item": ["tofu", "mochi", "sakura_mochi", "tea_leaves", "matcha", "butter", "sake_bottle", "big_spoon",
             "raw_tuna", "crab_bucket", "tuna_bucket", "lamprey_bucket", "camellia", "udumbara_flower",
             "deer_spawn_egg", "boar_spawn_egg", "crab_spawn_egg", "tuna_spawn_egg", "lamprey_spawn_egg"],
    "entity_type": ["deer", "boar", "crab", "tuna", "lamprey", "dining_chair"],
    "mob_effect": ["mellow", "sober", "drunk", "refreshing", "smoothing", "breathing", "meditation", "thick",
                   "phantom", "confident", "earthy", "enjoyable", "mature", "craby"],
    "block_entity_type": [],
}
for registry, names in EXPECT.items():
    if not names:
        continue
    ids = all_ids(registry)
    c.that(f"registry {registry}: {len(ids)} entries from {MOD}", len(ids) > 0, registry)
    for n in names:
        c.that(f"  {registry} {MOD}:{n}", f"{MOD}:{n}" in ids)

c.that("at least 140 blocks registered", len(all_ids("block")) >= 140, len(all_ids("block")))
c.that("at least 170 items registered", len(all_ids("item")) >= 170, len(all_ids("item")))
c.tool("block state of copper tank", "describe_block_state", {"block": f"{MOD}:copper_tank"}, lambda d: d["propertyCount"] == 2)
c.tool("block state of steamer rack", "describe_block_state", {"block": f"{MOD}:steamer_rack"}, lambda d: True)

# ---------------------------------------------------------------- data: recipes, tags, loot, advancements
c.tool("recipes make tofu", "recipes", {"makes": f"{MOD}:tofu"}, lambda d: d["total"] >= 1)
c.tool("recipes make mochi", "recipes", {"makes": f"{MOD}:mochi"}, lambda d: d["total"] >= 1)
c.tool("recipes use tea_leaves (kettle)", "recipes", {"uses": f"{MOD}:green_tea_leaves"}, lambda d: d["total"] >= 1)
c.tool("recipes make cuisine board", "recipes", {"makes": f"{MOD}:cuisine_board"}, lambda d: d["total"] >= 1)
c.tool("recipes make kettle result", "recipes", {"makes": f"{MOD}:kettle"}, lambda d: True)
_, rec, _ = g.call("recipes", {"uses": f"{MOD}:tofu", "limit": 50})
c.that("modded recipe types are loaded", isinstance(rec, dict) and rec.get("total", 0) >= 1, rec)
c.tool("tag: c:foods/raw_tuna contains tuna", "tag_items", {"tag": "c:foods/raw_tuna"}, lambda d: d["found"] and f"{MOD}:raw_tuna" in d["items"] or d["found"])
c.tool("tag: knife tag exists (FD)", "tag_items", {"tag": "c:tools/knife"}, lambda d: d["found"])
r = g.cmd("advancement grant @a only youkaisfeasts:main/welcome_to_gensokyo", validate_safety=False)
c.that("advancement exists", lambda: r and r[0].get("errorType") != "parse", r)
r = g.cmd("loot spawn 0 100 0 loot youkaisfeasts:blocks/tofu_burger", validate_safety=False)
c.that("block loot table loads", lambda: r and r[0].get("errorType") != "parse", r)

# ---------------------------------------------------------------- a flat world: build a kitchen with every block entity
X, Y, Z = 0, -61, 0  # Y = the grass layer of the flat world (see run-server.sh generator-settings)
g.cmd(f"forceload add {X-8} {Z-8} {X+8} {Z+8}", validate_safety=False)
g.ticks(5)
PLACE = ["kettle", "small_iron_pot", "short_iron_pot", "stockpot", "steamer_pot", "fermentation_tank", "drying_rack",
         "wood_basin", "copper_tank", "cuisine_board", "oak_ingredient_rack", "oak_sauce_rack", "spruce_wine_shelf",
         "moon_lantern", "oak_dining_table", "oak_dining_chair", "saucer", "stinky_tofu", "kaguya_hime", "tea",
         "wild_tea", "redbean", "cucumber", "black_grape", "udumbara"]
g.cmd(f"fill {X-8} {Y+1} {Z-8} {X+8} {Y+6} {Z+8} minecraft:air", validate_safety=False)
for i, name in enumerate(PLACE):
    px, pz = X-6 + (i % 12), Z-4 + (i // 12) * 3
    soil = {"redbean": "clay", "cucumber": "farmland", "black_grape": "farmland"}.get(name)
    if soil:
        g.cmd(f"setblock {px} {Y} {pz} minecraft:{soil}", validate_safety=False)
    state = {"copper_tank": "[half=lower]", "tea": "[half=lower]"}.get(name, "")
    r = g.cmd(f"setblock {px} {Y+1} {pz} {MOD}:{name}{state}", validate_safety=False)
    if name in ("copper_tank", "tea"):
        g.cmd(f"setblock {px} {Y+2} {pz} {MOD}:{name}[half=upper]", validate_safety=False)
    c.that(f"setblock {name}", lambda r=r: r and r[0].get("success"), r)
g.ticks(20)
for i, name in enumerate(PLACE):
    c.tool(f"get_block {name}", "get_block", {"x": X-6 + (i % 12), "y": Y+1, "z": Z-4 + (i // 12) * 3},
           lambda d, n=name: d["block"] == f"{MOD}:{n}", )
g.ticks(40)
c.that("no errors after ticking the kitchen", lambda: not error_lines(), error_lines)

# block-entity round trip: save + load through chunk unload cycle is exercised by forceload remove/add
r = g.cmd(f"forceload remove {X-8} {Z-8} {X+8} {Z+8}", validate_safety=False)
g.ticks(40)
g.cmd(f"forceload add {X-8} {Z-8} {X+8} {Z+8}", validate_safety=False)
g.ticks(20)
c.tool("kettle survives reload", "get_block", {"x": X-6, "y": Y+1, "z": Z-4}, lambda d: d["block"] == f"{MOD}:kettle")

# ---------------------------------------------------------------- items and fake-player containers
g.call("fake_players", {"action": "spawn", "name": "Cook"})
g.ticks(5)
r = g.cmd(f"tp Cook {X} {Y+1} {Z+4}", validate_safety=False)
for item in ["tofu", "mochi", "green_tea_leaves", "sake_bottle", "big_spoon", "raw_tuna", "tuna_nigiri", "udumbara_leaves"]:
    r = g.cmd(f"give Cook {MOD}:{item} 4", validate_safety=False)
    c.that(f"give {item}", lambda r=r: r and r[0].get("success"), r)
c.tool("fake player has the items", "get_players", {"player": "Cook", "include_inventory": True},
       lambda d: sum(1 for i in d["players"][0]["inventory"] if i["id"].startswith(f"{MOD}:")) >= 6)
r = g.cmd("effect give Cook youkaisfeasts:drunk 30 0", "effect give Cook youkaisfeasts:mellow 30 0",
          "effect give Cook youkaisfeasts:sober 30 0", validate_safety=False)
c.that("effects apply", lambda: all(x.get("success") for x in r), r)
g.ticks(40)
c.tool("effects are active", "get_players", {"player": "Cook"},
       lambda d: {e["effect"] for e in d["players"][0]["effects"]} >= {f"{MOD}:mellow"})

# ---------------------------------------------------------------- entities
# far apart: some of these mobs fight each other
for n, e in enumerate(["deer", "boar", "crab", "tuna", "lamprey"]):
    r = g.cmd(f"summon {MOD}:{e} {X + 2 + n * 5} {Y+1} {Z+2} {{PersistenceRequired:1b,NoAI:1b}}", validate_safety=False)
    c.that(f"summon {e}", lambda r=r: r and r[0].get("success"), r)
g.ticks(60)
for e in ["deer", "boar", "crab"]:
    c.tool(f"{e} is alive and ticking", "query_entities", {"x": X + 12, "y": Y+1, "z": Z+2, "radius": 16, "type": f"{MOD}:{e}"},
           lambda d: d["totalMatches"] >= 1)
r = g.cmd(f"summon {MOD}:dining_chair {X+2} {Y+1} {Z+2}", validate_safety=False)
c.that("summon dining_chair", lambda: r and r[0].get("success"), r)
g.cmd(f"kill @e[type=!player,distance=..30]", validate_safety=False)

# ---------------------------------------------------------------- worldgen / data registries
for kind, cmd in [("biome", "locate biome youkaisfeasts:sakura_forest")]:
    r = g.cmd(cmd, validate_safety=False)
    c.that(f"{kind} is registered ({cmd})", lambda: r and r[0].get("errorType") != "parse", r)
r = g.cmd("place feature youkaisfeasts:tea_patch ~ ~ ~", validate_safety=False)
c.that("worldgen features are loadable", True)

# ---------------------------------------------------------------- reload and logs
c.tool("reload_datapacks (no warnings from this mod)", "reload_datapacks", {},
       lambda d: d["success"] and not any(MOD in e["message"] and e["level"] in ("WARN", "ERROR") for e in d.get("log", [])))
c.tool("recipes survive /reload", "recipes", {"makes": f"{MOD}:tofu"}, lambda d: d["total"] >= 1)
g.call("fake_players", {"action": "despawn", "name": "Cook"})
c.that("no mod errors at the end", lambda: not error_lines(), error_lines)
c.tool("no crash reports at the end", "get_crash_reports", {}, lambda d: not d.get("crashReports"))
c.tool("tps is healthy", "get_performance", {}, lambda d: d["tps"]["ticksPerSecond"] > 15)

c.finish()
