"""Claude Code hook -> originDOCK notification.  Usage in a hook: python E:/DOCK/dock/notify.py "Task done"
Reads the hook's JSON from stdin (if any) to name the project, then POSTs to the dock helper. Never fails the hook."""
import json, os, sys, urllib.request

try:
    data = json.load(sys.stdin) if not sys.stdin.isatty() else {}
except ValueError:
    data = {}
project = os.path.basename(data.get("cwd", "") or os.getcwd())
body = json.dumps({"title": f"Claude · {project}", "body": sys.argv[1] if len(sys.argv) > 1 else "Done"}).encode()
try:
    urllib.request.urlopen(urllib.request.Request("http://127.0.0.1:8765/api/notify", body), timeout=2)
except OSError:
    pass  # dock not running: stay silent
