"""Tiny MCP-rogal client + check harness shared by the e2e scripts.

mcp-rogal (https://github.com/.../mcp-rogal) is loaded into the dev game (build.gradle: modLocalRuntime) and serves
MCP over HTTP: the dedicated server on port 38081, the client on port 38080 (MCP_ROGAL_PORT overrides).
"""
import json, sys, time, urllib.request

class Game:
    def __init__(self, port):
        self.port = port
        self._id = 0

    def call(self, tool, args=None, timeout=120):
        """returns (is_error, data, raw_text)"""
        self._id += 1
        body = json.dumps({"jsonrpc": "2.0", "id": self._id, "method": "tools/call",
                           "params": {"name": tool, "arguments": args or {}}}).encode()
        req = urllib.request.Request(f"http://localhost:{self.port}/mcp", body,
                                     {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"})
        r = json.load(urllib.request.urlopen(req, timeout=timeout))
        res = r.get("result")
        if res is None:
            return True, r, str(r.get("error"))
        content = res.get("content") or []
        text = next((c.get("text", "") for c in content if c.get("type") == "text"), "")
        try:
            data = json.loads(text)
        except Exception:
            data = text
        image = next((c for c in content if c.get("type") == "image"), None)
        if image is not None:
            # screenshots come back as an image content item (base64) next to an optional text item
            if not isinstance(data, dict):
                data = {}
            data["image_bytes"] = data.get("image_bytes", len(image.get("data", "")) * 3 // 4)
        return bool(res.get("isError", False)), data, text

    def cmd(self, *commands, wait_ticks=0, **kw):
        """execute_commands -> list of per-command results"""
        args = {"commands": list(commands), "wait_ticks": wait_ticks}
        args.update(kw)
        _, d, t = self.call("execute_commands", args)
        return d["results"] if isinstance(d, dict) and "results" in d else d

    def ticks(self, n):
        return self.call("advance_ticks", {"ticks": n})

    def wait_for(self, fn, secs=60, every=1.0):
        end = time.time() + secs
        while time.time() < end:
            try:
                if fn():
                    return True
            except Exception:
                pass
            time.sleep(every)
        return False


class Checker:
    def __init__(self, game):
        self.game = game
        self.results = []

    def _record(self, good, name, detail):
        self.results.append(bool(good))
        print(("PASS " if good else "FAIL ") + name + ("" if good else "  " + str(detail)[:300]), flush=True)
        return bool(good)

    def tool(self, name, tool, args=None, ok=lambda d: True, expect_error=False, **kw):
        try:
            is_err, data, text = self.game.call(tool, args, **kw)
            good = (is_err == expect_error) and bool(ok(data))
            detail = text
        except Exception as e:
            good, detail = False, repr(e)
        return self._record(good, name, detail)

    def that(self, name, cond, detail=""):
        try:
            good = bool(cond() if callable(cond) else cond)
        except Exception as e:
            good, detail = False, repr(e)
        return self._record(good, name, detail)

    def finish(self):
        n = sum(self.results)
        print(f"\n{n}/{len(self.results)} passed", flush=True)
        sys.exit(0 if n == len(self.results) else 1)
