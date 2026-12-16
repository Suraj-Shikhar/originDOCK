"""originDOCK PC helper: serves the dock UI to the phone and relays PC stats/controls, media keys, OBS and notifications.
Settings and the background live on the phone, not here.

Run:  python dock/server.py   (stdlib only)  or the packaged "originDOCK Helper.exe"
The phone finds it on Wi-Fi (UDP broadcast) and pairs once with the 6-digit code shown in the window;
over USB (`adb reverse`, localhost) no pairing is needed.
"""
import ctypes, glob, hmac, itertools, json, mimetypes, os, queue, random, secrets, shutil, socket, socketserver, subprocess, sys
import tempfile, threading, time
import urllib.parse, urllib.request
from ctypes import wintypes
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from urllib.parse import parse_qs, unquote

PORT = 8765
AUDIO_PORT = 8766  # raw PCM of what the PC is playing, for the phone speaker
ROOT = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))  # bundled files when packaged as an .exe
DISCOVERY_PORT = 8767  # the phone broadcasts "ORIGINDOCK?" here and we answer with our name
CONF_DIR = os.path.join(os.environ.get("APPDATA", ROOT), "originDOCK")
CONF = os.path.join(CONF_DIR, "helper.json")
UI = os.path.join(ROOT, "ui")
OBS = next((p for p in (os.path.join(ROOT, "obs.ps1"), os.path.join(ROOT, "..", "files", "obs.ps1")) if os.path.exists(p)), "obs.ps1")
PC = os.path.join(ROOT, "pc.ps1")  # brightness + Wi-Fi/Bluetooth radios
AUDIO = os.path.join(ROOT, "audio", "audio.exe")  # build: see audio/audio.cs
mimetypes.add_type("font/woff2", ".woff2")
apps: dict[str, str] = {}      # Start-menu AppID -> name; only these can be launched
clients: list[queue.Queue] = []  # one queue per connected phone (server-sent events)
history: list[dict] = []         # last notifications, so a reloaded UI still shows them
note_ids = itertools.count(1)


def load_conf():  # the token a paired phone keeps; survives restarts so pairing happens once
    try:
        with open(CONF, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        os.makedirs(CONF_DIR, exist_ok=True)
        c = {"token": secrets.token_urlsafe(24)}
        with open(CONF, "w", encoding="utf-8") as f:
            json.dump(c, f)
        return c


conf = load_conf()
pair = {"code": f"{random.SystemRandom().randrange(10**6):06d}", "fails": 0}  # new code every start
phones_seen: dict[str, float] = {}  # ip -> last request time, for the window


def new_code():
    pair["code"] = f"{random.SystemRandom().randrange(10**6):06d}"
    pair["fails"] = 0


def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("10.255.255.255", 1))  # no packet is sent; just picks the Wi-Fi/LAN interface
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()


def discovery():  # answer phones looking for us on the local network
    u = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    u.bind(("0.0.0.0", DISCOVERY_PORT))
    while True:
        data, addr = u.recvfrom(64)
        if data.strip() == b"ORIGINDOCK?":
            u.sendto(f"ORIGINDOCK {socket.gethostname()[:40]} {PORT}".encode(), addr)
ART = os.path.join(tempfile.gettempdir(), "origindock-art")  # cover of what's playing, rewritten on request
web_cache: dict[str, tuple[float, object]] = {}  # url -> (time, json): weather is fetched at most every 10 min
stats = {}
k32 = ctypes.windll.kernel32
_run = subprocess.run  # no black console windows flashing when packaged as a windowed .exe
subprocess.run = lambda *a, **k: _run(*a, **{"creationflags": 0x08000000, **k})


def ps(*args):
    r = subprocess.run(["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", *args],
                       capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=20)  # scripts print UTF-8
    return r.returncode, (r.stdout or r.stderr).strip()


def ps_cmd(command, text_in=None):  # small inline PowerShell, UTF-8 both ways
    r = subprocess.run(["powershell", "-NoProfile", "-Command", "[Console]::OutputEncoding=[Text.Encoding]::UTF8;" + command],
                       input=text_in, capture_output=True, text=True, encoding="utf-8", timeout=10)
    return r.returncode, r.stdout


def fetch_json(url, max_age=600):
    hit = web_cache.get(url)
    if hit and time.time() - hit[0] < max_age:
        return hit[1]
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "originDOCK"}), timeout=8) as r:
        data = json.load(r)
    web_cache[url] = (time.time(), data)
    return data


def wifi_profiles():  # Wi-Fi networks Windows already knows (has a password for)
    r = subprocess.run(["netsh", "wlan", "show", "profiles"], capture_output=True, text=True)
    return [l.split(":", 1)[1].strip() for l in r.stdout.splitlines() if "All User Profile" in l]


def adb():
    found = glob.glob(os.path.expandvars(r"%LOCALAPPDATA%\Microsoft\WinGet\Packages\Google.PlatformTools*\platform-tools\adb.exe"))
    return found[0] if found else "adb"


def keep_reverse():  # USB mode, only if adb is installed: re-applied every few seconds so unplug/replug just works
    if "--wifi-only" in sys.argv:  # for testing Wi-Fi with the cable plugged in
        return
    while True:
        try:
            for p in (PORT, AUDIO_PORT):
                subprocess.run([adb(), "reverse", f"tcp:{p}", f"tcp:{p}"], capture_output=True, creationflags=0x08000000)
        except OSError:
            return  # no adb on this PC: Wi-Fi only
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
        if n % 4 == 0 or not stats.get("bt_devices"):  # once a minute; every 15 s until the first devices show up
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
        if self.client_address[0] != "127.0.0.1":  # Wi-Fi: the phone sends "TOKEN <token>" first
            self.request.settimeout(5)
            line = self.request.makefile("rb").readline(200).decode(errors="ignore").split()
            if len(line) != 2 or not hmac.compare_digest(line[1], conf["token"]):
                return
            self.request.settimeout(None)
        cap = subprocess.Popen([AUDIO, "loopback"], stdout=subprocess.PIPE, bufsize=0, creationflags=0x08000000)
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

    def allowed(self):
        """USB (localhost) is trusted; Wi-Fi requests need the token the phone got when it paired."""
        ip = self.client_address[0]
        if ip == "127.0.0.1":
            return True
        cookie = dict(c.strip().split("=", 1) for c in self.headers.get("Cookie", "").split(";") if "=" in c)
        ok = hmac.compare_digest(cookie.get("od", ""), conf["token"])
        if ok:
            phones_seen[ip] = time.time()
        return ok

    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/api/hello":  # lets the phone check it found the right PC and whether it's paired
            return self.send(200, {"app": "originDOCK", "name": socket.gethostname(), "paired": self.allowed()})
        if path == "/api/pair":
            code = parse_qs(self.path.partition("?")[2]).get("code", [""])[0]
            if pair["fails"] >= 5:
                return self.send(429, {"error": "too many tries: restart the helper for a new code"})
            if not hmac.compare_digest(code, pair["code"]):
                pair["fails"] += 1
                return self.send(403, {"error": "wrong code"})
            new_code()  # one code = one phone
            phones_seen[self.client_address[0]] = time.time()
            return self.send(200, {"token": conf["token"], "name": socket.gethostname()})
        if not self.allowed():
            return self.send(401, {"error": "pair this phone first"})
        if path == "/":
            path = "/index.html"
        if path == "/api/events":
            return self.events()
        if path == "/api/stats":
            return self.send(200, stats)
        if path == "/api/notifications":
            return self.send(200, history)
        q = {k: v[0] for k, v in parse_qs(self.path.partition("?")[2]).items()}
        if path == "/api/art":
            code, _ = ps(os.path.join(ROOT, "nowplaying.ps1"), "-art", ART)
            if code != 0 or not os.path.getsize(ART):
                return self.send(404, {"error": "no cover"})
            with open(ART, "rb") as f:
                data = f.read()
            return self.send(200, data, "image/png" if data[:4] == b"\x89PNG" else "image/jpeg")
        if path == "/api/weather":
            try:
                lat, lon = float(q["lat"]), float(q["lon"])
                return self.send(200, fetch_json("https://api.open-meteo.com/v1/forecast?" + urllib.parse.urlencode({
                    "latitude": lat, "longitude": lon, "current": "temperature_2m,weather_code,is_day",
                    "daily": "temperature_2m_max,temperature_2m_min", "timezone": "auto", "forecast_days": 1})))
            except (KeyError, ValueError, OSError) as e:
                return self.send(502, {"error": str(e)})
        if path == "/api/geocode":
            try:
                r = fetch_json("https://geocoding-api.open-meteo.com/v1/search?" + urllib.parse.urlencode(
                    {"name": q.get("name", "")[:80], "count": 1}), max_age=86400)
                return self.send(200, (r.get("results") or [{}])[0])
            except OSError as e:
                return self.send(502, {"error": str(e)})
        if path == "/api/clipboard":
            code, out = ps_cmd("Get-Clipboard -Raw")
            return self.send(200, {"text": out.rstrip("\r\n") if code == 0 else ""})
        if path == "/api/wifi":
            return self.send(200, {"current": stats.get("ssid", ""), "known": wifi_profiles()})
        if path == "/api/mixer":
            return self.send(200, audio("apps"))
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
        if not self.allowed():
            return self.send(401, {"error": "pair this phone first"})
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
        if self.path == "/api/notifications":  # delete one, or clear all
            if body.get("clear"):
                history.clear()
            else:
                history[:] = [n for n in history if n.get("id") != body.get("delete")]
            return self.send(200, {"ok": True})
        if self.path == "/api/clipboard":
            text = body.get("text")
            if not isinstance(text, str) or len(text) > 100_000:
                return self.send(400, {"error": "bad text"})
            code, _ = ps_cmd("Set-Clipboard -Value ([Console]::In.ReadToEnd())", text)  # text via stdin, never in the command
            return self.send(200, {"ok": code == 0})
        if self.path == "/api/wifi":
            name = body.get("connect")
            if name not in wifi_profiles():  # only networks Windows already knows
                return self.send(400, {"error": "unknown network"})
            r = subprocess.run(["netsh", "wlan", "connect", f"name={name}"], capture_output=True, text=True)
            return self.send(200, {"ok": r.returncode == 0})
        if self.path == "/api/mixer":
            if not isinstance(body.get("id"), str) or not isinstance(body.get("vol"), int):
                return self.send(400, {"error": "bad mixer request"})
            return self.send(200, audio("appvol", body["id"], str(body["vol"])))
        if self.path == "/api/seek":
            pos = body.get("pos")
            if not isinstance(pos, (int, float)) or pos < 0:
                return self.send(400, {"error": "bad position"})
            code, out = ps(os.path.join(ROOT, "nowplaying.ps1"), str(float(pos)))
            return self.send(200 if code == 0 else 500, {"ok": code == 0 and '"ok":true' in out})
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
            if a == "btsettings":
                os.startfile("ms-settings:bluetooth")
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
            event = {"id": next(note_ids), "title": str(body.get("title", "Notification"))[:80],
                     "body": str(body.get("body", ""))[:300], "time": time.strftime("%H:%M"), "ts": int(time.time())}
            history.insert(0, event)
            del history[50:]
            for q in list(clients):
                q.put(event)
            return self.send(200, {"ok": True, "phones": len(clients)})
        self.send(404, {"error": "not found"})


STARTUP = os.path.join(os.environ.get("APPDATA", ""), r"Microsoft\Windows\Start Menu\Programs\Startup", "originDOCK Helper.cmd")


def set_autostart(on):  # a tiny launcher in the Startup folder: no admin, easy to undo
    if on:
        exe = sys.executable if getattr(sys, "frozen", False) else f'{sys.executable}" "{os.path.abspath(__file__)}'
        with open(STARTUP, "w", encoding="utf-8") as f:
            f.write(f'@start "" "{exe}" --minimized\n')
    elif os.path.exists(STARTUP):
        os.remove(STARTUP)


FW_RULE = "originDOCK Helper"


def firewall_ok():
    r = subprocess.run(["netsh", "advfirewall", "firewall", "show", "rule", f"name={FW_RULE}"], capture_output=True, text=True)
    return r.returncode == 0


def allow_firewall():  # one UAC click: lets phones on the network reach this program (pairing still protects it)
    args = (f'advfirewall firewall add rule name="{FW_RULE}" dir=in action=allow enable=yes '
            f'program="{sys.executable}" profile=private,public')
    ctypes.windll.shell32.ShellExecuteW(None, "runas", "netsh", args, None, 0)


def window():
    """Small status window: what to do on the phone, the pairing code, start-with-Windows. Closing it stops the helper."""
    import tkinter as tk
    root = tk.Tk()
    root.title("originDOCK Helper")
    root.configure(bg="#0d0d0d")
    root.resizable(False, False)
    ico = os.path.join(ROOT, "origindock.ico")
    if os.path.exists(ico):
        root.iconbitmap(ico)
    lab = lambda text, size, color="#f2f2f2", bold=False: tk.Label(root, text=text, bg="#0d0d0d", fg=color, justify="left",
                                                                  font=("Segoe UI", size, "bold" if bold else "normal"))
    lab("originDOCK is running", 18, bold=True).pack(anchor="w", padx=24, pady=(20, 4))
    lab("On your phone: open originDOCK → PC Dock.\nSame Wi-Fi as this PC. It finds this PC by itself.", 11, "#9a9a9a").pack(anchor="w", padx=24)
    lab("Pairing code (first time only)", 10, "#9a9a9a").pack(anchor="w", padx=24, pady=(16, 0))
    code = lab("", 34, "#c6f432", bold=True)
    code.pack(anchor="w", padx=24)
    info = lab("", 10, "#9a9a9a")
    info.pack(anchor="w", padx=24, pady=(10, 0))
    auto = tk.BooleanVar(value=os.path.exists(STARTUP))
    tk.Checkbutton(root, text="Start with Windows", variable=auto, command=lambda: set_autostart(auto.get()), bg="#0d0d0d", fg="#f2f2f2",
                   selectcolor="#262626", activebackground="#0d0d0d", activeforeground="#f2f2f2", font=("Segoe UI", 11)).pack(anchor="w", padx=20, pady=(12, 4))
    fw = tk.Button(root, text="Allow through Windows Firewall (needed for Wi-Fi)", command=allow_firewall, bg="#c6f432", fg="#0d0d0d",
                   relief="flat", font=("Segoe UI", 10, "bold"), padx=12, pady=6)
    lab("Close this window to stop originDOCK.", 9, "#6a6a6a").pack(anchor="w", padx=24, pady=(0, 18))

    def refresh():
        c = pair["code"]
        code.config(text=f"{c[:3]} {c[3:]}")
        live = [ip for ip, t in phones_seen.items() if time.time() - t < 15]
        info.config(text=f"This PC: {socket.gethostname()}  ·  {lan_ip()}\n" + (f"Connected phone: {', '.join(live)}" if live else "No phone connected yet"))
        if firewall_ok():
            fw.pack_forget()
        elif not fw.winfo_ismapped():
            fw.pack(anchor="w", padx=24, pady=(4, 8))
        root.after(3000, refresh)
    refresh()
    if "--minimized" in sys.argv:
        root.iconify()
    root.mainloop()


if __name__ == "__main__":
    if not os.path.exists(AUDIO):  # compile with the C# compiler built into Windows; no install needed
        subprocess.run([r"C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe", "/nologo", f"/out:{AUDIO}",
                        os.path.join(ROOT, "audio", "audio.cs")], check=True)
    socketserver.ThreadingTCPServer.allow_reuse_address = False
    speaker = socketserver.ThreadingTCPServer(("0.0.0.0", AUDIO_PORT), AudioStream)  # Wi-Fi clients must send the token
    speaker.daemon_threads = True
    ThreadingHTTPServer.allow_reuse_address = False  # on Windows reuse lets a second copy share the port silently
    try:
        http = ThreadingHTTPServer(("0.0.0.0", PORT), Handler)  # every non-localhost request is checked against the pairing token
    except OSError:
        ctypes.windll.user32.MessageBoxW(0, "originDOCK is already running.", "originDOCK Helper", 0x40)
        sys.exit(0)
    for target in (keep_reverse, collect_stats, slow_stats, discovery, speaker.serve_forever, http.serve_forever):
        threading.Thread(target=target, daemon=True).start()
    print(f"originDOCK helper on http://{lan_ip()}:{PORT}  pairing code {pair['code']}")
    if "--console" in sys.argv:
        threading.Event().wait()
    else:
        window()
