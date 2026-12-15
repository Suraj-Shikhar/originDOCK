"""originDOCK PC helper: serves the dock UI to the phone and relays PC stats/controls, media keys, OBS and notifications.
Settings and the background live on the phone, not here.

Run:  python dock/server.py      (stdlib only; phone reaches it over USB via `adb reverse`)
"""
import ctypes, glob, json, mimetypes, os, queue, shutil, socketserver, subprocess, threading, time
from ctypes import wintypes
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from urllib.parse import unquote

PORT = 8765
AUDIO_PORT = 8766  # raw PCM of what the PC is playing, for the phone speaker
ROOT = os.path.dirname(os.path.abspath(__file__))
UI = os.path.join(ROOT, "ui")
OBS = os.path.join(ROOT, "..", "files", "obs.ps1")
PC = os.path.join(ROOT, "pc.ps1")  # brightness + Wi-Fi/Bluetooth radios
AUDIO = os.path.join(ROOT, "audio", "audio.exe")  # build: see audio/audio.cs
mimetypes.add_type("font/woff2", ".woff2")
apps: dict[str, str] = {}      # Start-menu AppID -> name; only these can be launched
clients: list[queue.Queue] = []  # one queue per connected phone (server-sent events)
history: list[dict] = []         # last notifications, so a reloaded UI still shows them
stats = {}
k32 = ctypes.windll.kernel32


def ps(*args):
    r = subprocess.run(["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", *args],
                       capture_output=True, text=True, timeout=20)
    return r.returncode, (r.stdout or r.stderr).strip()


def adb():
    found = glob.glob(os.path.expandvars(r"%LOCALAPPDATA%\Microsoft\WinGet\Packages\Google.PlatformTools*\platform-tools\adb.exe"))
    return found[0] if found else "adb"


def keep_reverse():  # re-applied every few seconds so unplug/replug just works
    while True:
        for p in (PORT, AUDIO_PORT):
            subprocess.run([adb(), "reverse", f"tcp:{p}", f"tcp:{p}"], capture_output=True)
        time.sleep(5)


class MEM(ctypes.Structure):
    _fields_ = [("len", wintypes.DWORD), ("load", wintypes.DWORD)] + [(n, ctypes.c_ulonglong) for n in
                ("total", "avail", "pt", "pa", "vt", "va", "ext")]


class POWER(ctypes.Structure):
    _fields_ = [("ac", ctypes.c_byte), ("flag", ctypes.c_byte), ("pct", ctypes.c_byte), ("saver", ctypes.c_byte),
                ("life", wintypes.DWORD), ("full", wintypes.DWORD)]


def collect_stats():
    def times():
        i, k, u = (wintypes.FILETIME() for _ in range(3))
        k32.GetSystemTimes(ctypes.byref(i), ctypes.byref(k), ctypes.byref(u))
        return [(t.dwHighDateTime << 32) | t.dwLowDateTime for t in (i, k, u)]
    prev, gpu_at = times(), 0
    while True:
        time.sleep(1)
        cur = times()
        idle, kern, user = (c - p for c, p in zip(cur, prev))
        prev = cur
        m = MEM(); m.len = ctypes.sizeof(MEM); k32.GlobalMemoryStatusEx(ctypes.byref(m))
        p = POWER(); k32.GetSystemPowerStatus(ctypes.byref(p))
        d = shutil.disk_usage("C:\\")
        stats.update(cpu=round(100 * (1 - idle / (kern + user))) if kern + user else 0, ram=m.load,
                     ram_gb=f"{(m.total - m.avail) / 2**30:.1f}/{m.total / 2**30:.0f} GB",
                     disk=round(100 * d.used / d.total), battery=p.pct if p.pct <= 100 else None,
                     charging=p.ac == 1, uptime_h=k32.GetTickCount64() // 3_600_000)
        if time.time() - gpu_at > 3 and shutil.which("nvidia-smi"):  # nvidia-smi is slow; poll less often
            gpu_at = time.time()
            r = subprocess.run(["nvidia-smi", "--query-gpu=utilization.gpu,temperature.gpu", "--format=csv,noheader,nounits"],
                               capture_output=True, text=True)
            if r.returncode == 0:
                g, t = (int(float(x)) for x in r.stdout.split(",")[:2])
                stats.update(gpu=g, gpu_temp=t)


def slow_stats():  # things that take seconds to read: refreshed in the background, never on a request
    n = 0
    while True:
        r = subprocess.run(["netsh", "wlan", "show", "interfaces"], capture_output=True, text=True)
        ssid = [l.split(":", 1)[1].strip() for l in r.stdout.splitlines() if l.strip().startswith("SSID") and "BSSID" not in l]
        stats["ssid"] = ssid[0] if ssid else ""
        if n % 4 == 0:  # Bluetooth batteries change slowly: once a minute
            code, out = ps(os.path.join(ROOT, "btbattery.ps1"))
            try:
                stats["bt_devices"] = json.loads(out) if code == 0 else []
            except ValueError:
                pass
        n += 1
        time.sleep(15)


def load_apps():
    r = subprocess.run(["powershell", "-NoProfile", "-Command",
                        "Get-StartApps | Select-Object Name, AppID | ConvertTo-Json -Compress"],
                       capture_output=True, text=True, encoding="utf-8")
    try:
        apps.clear()
        apps.update({a["AppID"]: a["Name"] for a in json.loads(r.stdout)})
    except (ValueError, TypeError, KeyError):
        pass


def audio(*args):
    r = subprocess.run([AUDIO, *args], capture_output=True, text=True, encoding="utf-8", timeout=10)
    try:
        return json.loads(r.stdout)
    except ValueError:
        return {"error": (r.stderr or "audio.exe failed").strip()}


class AudioStream(socketserver.BaseRequestHandler):
    """Phone connects -> stream WASAPI loopback (audio.exe) until it disconnects."""
    def handle(self):
        cap = subprocess.Popen([AUDIO, "loopback"], stdout=subprocess.PIPE, bufsize=0)
        try:
            while chunk := cap.stdout.read(4096):
                self.request.sendall(chunk)
        except OSError:
            pass  # phone stopped listening
        finally:
            cap.kill()


MEDIA_KEYS = {"playpause": 0xB3, "next": 0xB0, "prev": 0xB1, "volup": 0xAF, "voldown": 0xAE, "mute": 0xAD}


def media_key(name):
    vk = MEDIA_KEYS[name]
    ctypes.windll.user32.keybd_event(vk, 0, 0, 0)
    ctypes.windll.user32.keybd_event(vk, 0, 2, 0)


def safe_file(base, rel):  # refuse paths that escape the folder
    path = os.path.realpath(os.path.join(base, unquote(rel)))
    return path if path.startswith(os.path.realpath(base) + os.sep) and os.path.isfile(path) else None


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def send(self, code, body, ctype="application/json"):
        data = body if isinstance(body, bytes) else json.dumps(body).encode()
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(data)

    def send_file(self, path):
        with open(path, "rb") as f:
            self.send(200, f.read(), mimetypes.guess_type(path)[0] or "application/octet-stream")

    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/":
            path = "/index.html"
        if path == "/api/events":
            return self.events()
        if path == "/api/stats":
            return self.send(200, stats)
        if path == "/api/notifications":
            return self.send(200, history)
        if path == "/api/pc":
            code, out = ps(PC, "state")
            return self.send(200, json.loads(out) if code == 0 else {})
        if path == "/api/audio":
            return self.send(200, audio("list"))
        if path == "/api/apps":
            if not apps:
                load_apps()
            return self.send(200, sorted(({"id": k, "name": v} for k, v in apps.items()), key=lambda a: a["name"].lower()))
        if path == "/api/nowplaying":
            code, out = ps(os.path.join(ROOT, "nowplaying.ps1"))
            try:
                return self.send(200, json.loads(out) if code == 0 else {})
            except ValueError:
                return self.send(200, {})
        f = safe_file(UI, path[1:])
        return self.send_file(f) if f else self.send(404, {"error": "not found"})

    def events(self):
        q = queue.Queue()
        clients.append(q)
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.send_header("Cache-Control", "no-cache")
        self.end_headers()
        try:
            while True:
                try:
                    msg = f"data: {json.dumps(q.get(timeout=15))}\n\n"
                except queue.Empty:
                    msg = ": ping\n\n"  # keeps the connection alive, detects a gone phone
                self.wfile.write(msg.encode())
                self.wfile.flush()
        except OSError:
            pass
        finally:
            clients.remove(q)

    def do_POST(self):
        try:
            body = json.loads(self.rfile.read(int(self.headers.get("Content-Length", 0))) or b"{}")
        except ValueError:
            return self.send(400, {"error": "bad json"})
        if self.path == "/api/obs":
            args = [str(a) for a in body.get("args", []) if isinstance(a, (str, int))]
            if not args or args[0] not in {"status", "scenes", "scene", "mute", "start", "stop", "replay-on", "replay-save"}:
                return self.send(400, {"error": "unknown obs command"})
            code, out = ps(OBS, *args)
            return self.send(200, {"ok": code == 0, "out": out})
        if self.path == "/api/audio":
            if isinstance(body.get("vol"), int):
                return self.send(200, audio("vol", str(body["vol"])))
            if body.get("mute"):
                return self.send(200, audio("mute"))
            if body.get("micmute"):
                return self.send(200, audio("micmute"))
            if isinstance(body.get("default"), str) and body["default"].startswith("{"):  # Windows endpoint ids start with {
                return self.send(200, audio("default", body["default"]))
            return self.send(400, {"error": "unknown audio action"})
        if self.path == "/api/launch":
            app_id = body.get("id")
            if app_id not in apps:  # only Start-menu apps, never arbitrary commands
                return self.send(400, {"error": "unknown app"})
            subprocess.Popen(["explorer.exe", "shell:AppsFolder\\" + app_id])
            return self.send(200, {"ok": True, "name": apps[app_id]})
        if self.path == "/api/media":
            if body.get("key") not in MEDIA_KEYS:
                return self.send(400, {"error": "unknown key"})
            media_key(body["key"])
            return self.send(200, {"ok": True})
        if self.path == "/api/pc":
            a = body.get("action")
            if a == "lock":
                ctypes.windll.user32.LockWorkStation()
                return self.send(200, {"ok": True})
            if a in ("up", "down"):
                code, out = ps(PC, "bright", a)
            elif a == "bright" and isinstance(body.get("level"), int):
                code, out = ps(PC, "bright", str(max(0, min(100, body["level"]))))
            elif a in ("WiFi", "Bluetooth", "All") and body.get("on") in (True, False):  # All = airplane mode
                code, out = ps(PC, "radio", a, "On" if body["on"] else "Off")
            else:
                return self.send(400, {"error": "unknown pc action"})
            return self.send(200, json.loads(out) if code == 0 else {"error": out})
        if self.path == "/api/notify":
            event = {"title": str(body.get("title", "Notification"))[:80], "body": str(body.get("body", ""))[:300],
                     "time": time.strftime("%H:%M")}
            history.insert(0, event)
            del history[50:]
            for q in list(clients):
                q.put(event)
            return self.send(200, {"ok": True, "phones": len(clients)})
        self.send(404, {"error": "not found"})


if __name__ == "__main__":
    if not os.path.exists(AUDIO):  # compile with the C# compiler built into Windows; no install needed
        subprocess.run([r"C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe", "/nologo", f"/out:{AUDIO}",
                        os.path.join(ROOT, "audio", "audio.cs")], check=True)
    socketserver.ThreadingTCPServer.allow_reuse_address = False
    speaker = socketserver.ThreadingTCPServer(("127.0.0.1", AUDIO_PORT), AudioStream)
    speaker.daemon_threads = True
    for target in (keep_reverse, collect_stats, slow_stats, speaker.serve_forever):
        threading.Thread(target=target, daemon=True).start()
    print(f"originDOCK helper on http://127.0.0.1:{PORT}  Ctrl+C to stop")
    # shortcut: localhost only (USB via adb reverse); binding to the LAN would expose OBS control - add auth before Wi-Fi mode
    ThreadingHTTPServer.allow_reuse_address = False  # on Windows reuse lets a second copy share the port silently
    ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
