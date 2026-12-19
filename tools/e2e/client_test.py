"""Client end-to-end test of Youkai's Feasts (singleplayer = client + integrated server), driven by mcp-rogal on :38080.

Covers: entering a world through the real menus, rendering every kind of block/entity (screenshots must succeed and the
game must not log render errors), item use on the mod's blocks through real input, container/inventory screens,
resource reload, rejoin, and that the log stays free of mod errors.
"""
import os, sys, time
sys.path.insert(0, os.path.dirname(__file__))
from rogal import Game, Checker

MOD = "youkaisfeasts"
g = Game(int(os.environ.get("MCP_ROGAL_PORT", "38080")))
c = Checker(g)


def screen():
    return g.call("get_open_screen", {})[1] or {}


def in_world():
    return not g.call("get_player_info")[0]


# ---- get into a world through the real menus (mcp-rogal never creates worlds itself)
g.call("background_input", {"enabled": True})
for _ in range(4):
    cls = screen().get("screenClass")
    if cls == "AccessibilityOnboardingScreen":
        g.call("click_widget", {"label": "Continue", "settle_ticks": 5})
    if screen().get("screenClass") == "TitleScreen":
        g.call("click_widget", {"label": "Singleplayer", "settle_ticks": 10})
    cls = screen().get("screenClass")
    if cls == "SelectWorldScreen":
        rows = [w for w in screen()["widgets"] if w["type"].startswith("WorldListEntry")]
        if rows:
            g.call("click_widget", {"index": rows[0]["index"]})
            g.call("click_widget", {"label": "Play Selected World", "settle_ticks": 10})
        else:
            g.call("click_widget", {"label": "Create New World", "settle_ticks": 10})
    if screen().get("screenClass") == "CreateWorldScreen":
        g.call("click_widget", {"label": "Create New World", "settle_ticks": 10})
    if g.wait_for(in_world, 45):
        break
if not g.wait_for(in_world, 90):
    print("FAIL could not enter a world"); sys.exit(2)
time.sleep(3)
if os.environ.get("E2E_ENTER_ONLY"):
    sys.exit(0)

c.tool("player is in the world", "get_player_info", {}, lambda d: "position" in d)


def errors():
    _, d, _ = g.call("get_logs", {"limit": 5000, "min_level": "ERROR"})
    return [e["message"][:200] for e in d.get("entries", [])
            if e.get("logger") != "epicfight" and ("youkai" in e["message"].lower() or MOD in e["message"] or "Exception" in e["message"] or "Rendering" in e["message"])]


c.that("no mod errors after joining", lambda: not errors(), errors)
c.tool("no crash reports", "get_crash_reports", {}, lambda d: not d.get("crashReports"))

# ---- build a showcase in front of the player (flat or normal world: build high in the air on glass)
_, p, _ = g.call("get_player_info")
px, py, pz = (int(round(p["position"][k])) for k in ("x", "y", "z"))
BX, BY, BZ = px + 3, py + 40, pz
g.cmd("gamemode creative @p", validate_safety=False)
g.cmd(f"forceload add {BX-8} {BZ-8} {BX+8} {BZ+8}", validate_safety=False)
g.cmd(f"fill {BX-8} {BY-1} {BZ-8} {BX+8} {BY-1} {BZ+8} minecraft:stone", f"fill {BX-8} {BY} {BZ-8} {BX+8} {BY+6} {BZ+8} minecraft:air",
      validate_safety=False)
SHOW = ["kettle", "small_iron_pot", "short_iron_pot", "stockpot", "steamer_pot", "fermentation_tank", "drying_rack",
        "wood_basin", "copper_tank", "cuisine_board", "oak_ingredient_rack", "oak_sauce_rack", "spruce_wine_shelf",
        "moon_lantern", "oak_dining_table", "oak_dining_chair", "saucer", "stinky_tofu", "kaguya_hime", "tea",
        "redbean", "cucumber", "black_grape", "udumbara", "apple_basket", "cabbage_basket", "red_wine_bottle",
        "pot_of_borscht", "pot_of_miso_soup", "tarte_lune", "seven_colored_yokan", "heart_throbbing_surprise"]
for i, n in enumerate(SHOW):
    g.cmd(f"setblock {BX-7 + (i % 15)} {BY} {BZ-4 + (i // 15) * 3} {MOD}:{n}", validate_safety=False)
g.ticks(20)
for e in ["deer", "boar", "crab", "tuna", "lamprey"]:
    g.cmd(f"summon {MOD}:{e} {BX} {BY+1} {BZ+5}", validate_safety=False)
g.cmd(f"tp @p {BX} {BY+1} {BZ+8} 180 20", validate_safety=False)
g.ticks(60)
c.tool("screenshot of the showcase", "take_screenshot", {}, lambda d: d["image_bytes"] > 1000)
for i, n in enumerate(SHOW):
    bx, bz = BX-7 + (i % 15), BZ-4 + (i // 15) * 3
    c.tool(f"render {n} close up", "look", {"x": bx + 0.5, "y": BY + 0.7, "z": bz + 0.5}, lambda d: True)
    g.ticks(2)
    c.tool(f"  screenshot {n}", "take_screenshot", {}, lambda d: d["image_bytes"] > 1000)
c.that("no render/mod errors after drawing everything", lambda: not errors(), errors)

# ---- real interaction: right-click the mod's blocks with real input, then read the server's block entity
g.cmd(f"clear @p", f"give @p minecraft:water_bucket", validate_safety=False)
c.tool("select slot 0", "select_slot", {"slot": 0}, lambda d: True)
g.cmd(f"tp @p {BX-6} {BY+1} {BZ-2} 0 45", validate_safety=False)
g.ticks(10)
c.tool("right click the kettle with a water bucket", "place_block", {"x": BX-7, "y": BY, "z": BZ-4, "face": "up"}, lambda d: d["result"] in ("SUCCESS", "CONSUME"))
g.ticks(10)
tank = g.cmd(f"data get block {BX-7} {BY} {BZ-4}", validate_safety=False)[0]["messages"]
c.that("the kettle holds the bucket of water", "minecraft:water" in str(tank) and "81000" in str(tank), tank)
c.tool("the kettle is still there", "get_block", {"x": BX-7, "y": BY, "z": BZ-4}, lambda d: d["block"] == f"{MOD}:kettle")

# ---- screens
c.tool("open inventory", "send_keybind", {"keybind_id": "key.inventory"}, lambda d: True)
g.ticks(5)
c.tool("  inventory screen is open", "get_open_screen", {}, lambda d: "Inventory" in d["screenClass"])
c.tool("  screenshot of creative inventory", "take_screenshot", {}, lambda d: d["image_bytes"] > 1000)
c.tool("close inventory", "press_key", {"key": "escape"}, lambda d: True)
g.ticks(5)

# ---- resource reload + rejoin must keep rendering alive
c.tool("reload_resources", "reload_resources", {}, lambda d: d["reloaded"])
c.tool("screenshot after reload", "take_screenshot", {}, lambda d: d["image_bytes"] > 1000)
c.tool("reload_datapacks", "reload_datapacks", {}, lambda d: d["success"])
c.tool("rejoin_world", "rejoin_world", {"timeout_ms": 120000}, lambda d: d["rejoined"], timeout=180)
g.ticks(40)
c.tool("player after rejoin", "get_player_info", {}, lambda d: "position" in d)
c.that("no mod errors at the end", lambda: not errors(), errors)
c.tool("no crash reports at the end", "get_crash_reports", {}, lambda d: not d.get("crashReports"))
c.finish()
