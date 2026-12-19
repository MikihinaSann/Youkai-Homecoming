"""Real dedicated server (:38081) + real client (:38080) joined to it: checks the mod over the wire."""
import os, sys, time
sys.path.insert(0, os.path.dirname(__file__))
from rogal import Game, Checker

MOD = "youkaisfeasts"
srv, cli = Game(38081), Game(38080)
c = Checker(srv)


def screen():
    return cli.call("get_open_screen", {})[1] or {}


for _ in range(3):
    if "Accessibility" in str(screen().get("screenClass")):
        cli.call("click_widget", {"label": "Continue", "settle_ticks": 5})

_err, _joined, _ = cli.call("worlds", {"action": "join_server", "address": "localhost:25575"})
c.that("client joins the dedicated server", not _err and _joined.get("joinedServer") == "localhost:25575", _joined)
c.that("the player shows up on the server", lambda: srv.wait_for(lambda: srv.call("get_players", {})[1]["count"] >= 1, 40))
name = srv.call("get_players", {})[1]["players"][0]["name"]
srv.cmd("gamemode creative " + name, validate_safety=False)
pos = srv.call("get_players", {})[1]["players"][0]["position"]
bx, by, bz = int(pos["x"]) + 3, int(pos["y"]), int(pos["z"])
names = ["kettle", "small_iron_pot", "steamer_pot", "fermentation_tank", "cuisine_board", "copper_tank", "wood_basin", "drying_rack"]
for i, n in enumerate(names):
    srv.cmd(f"setblock {bx + i} {by} {bz} {MOD}:{n}", validate_safety=False)
for n, e in enumerate(["deer", "boar", "crab"]):
    srv.cmd(f"summon {MOD}:{e} {bx + n * 4} {by} {bz + 5} {{PersistenceRequired:1b,NoAI:1b}}", validate_safety=False)
srv.ticks(40)
time.sleep(2)
# a client connected to a remote server has no integrated server: server tools (get_block, query_entities...) answer
# "No server is running", so the client side is observed through its own world: get_blocks_in_area + screenshots
area = cli.call("get_blocks_in_area", {"from": {"x": bx, "y": by, "z": bz}, "to": {"x": bx + len(names) - 1, "y": by, "z": bz}})[1]
text = str(area)
for n in names:
    c.that(f"client world holds the server's block {n}", f"{MOD}:{n}" in text, text[:300])
c.that("client screenshot renders the synced blocks", lambda: cli.call("take_screenshot", {})[1]["image_bytes"] > 1000)
for e in ["deer", "boar", "crab"]:
    c.that(f"server has the {e}", lambda e=e: srv.call("query_entities", {"x": bx + 4, "y": by, "z": bz + 5, "radius": 16, "type": f"{MOD}:{e}"})[1]["totalMatches"] >= 1)
# real right clicks from the client, handled by the server: empty hand toggles the kettle's handle, a water bucket fills it
srv.cmd(f"clear {name}", validate_safety=False)
cli.call("place_block", {"x": bx, "y": by, "z": bz, "face": "up"})
srv.ticks(5)
c.tool("client right click toggles the kettle handle on the server", "get_block", {"x": bx, "y": by, "z": bz},
       lambda d: d["block"] == f"{MOD}:kettle" and d["properties"].get("support") == "handle")
srv.cmd(f"give {name} minecraft:water_bucket", validate_safety=False)
srv.ticks(3)
cli.call("place_block", {"x": bx, "y": by, "z": bz, "face": "up"})
srv.ticks(5)
tank = srv.cmd(f"data get block {bx} {by} {bz}", validate_safety=False)[0]["messages"]
c.that("the kettle holds the bucket of water", "minecraft:water" in str(tank) and "81000" in str(tank), tank)


def errors(g):
    _, d, _ = g.call("get_logs", {"limit": 5000, "min_level": "ERROR"})
    return [e["message"][:200] for e in d.get("entries", []) if e.get("logger") != "epicfight" and ("youkai" in e["message"].lower() or MOD in e["message"] or "Exception" in e["message"])]


c.that("no mod errors on the server", lambda: not errors(srv), lambda: errors(srv))
c.that("no mod errors on the client", lambda: not errors(cli), lambda: errors(cli))
cli.call("worlds", {"action": "leave"})
c.finish()
