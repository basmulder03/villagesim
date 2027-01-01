"""Screenshot of the village debug layer in a real client. Usage: python3 tools/view_check.py VERSION OUT.png

Needs X, wmctrl, Pillow and an unlocked screen. Opens a game window; sends no keyboard or mouse input."""
import os, pathlib, signal, subprocess, sys, time
from PIL import ImageGrab
import devserver

version, out = sys.argv[1], sys.argv[2]


def locked():
    sessions = subprocess.run(["loginctl", "show-user", os.environ["USER"], "-p", "Sessions", "--value"],
                              capture_output=True, text=True).stdout.split()
    return any("yes" in subprocess.run(["loginctl", "show-session", s, "-p", "LockedHint"],
                                       capture_output=True, text=True).stdout for s in sessions)


def windows():
    """Minecraft windows as {id: (pid, x, y, width, height)}."""
    lines = subprocess.run(["wmctrl", "-lpG"], capture_output=True, text=True).stdout.splitlines()
    parts = [line.split(None, 8) for line in lines if "Minecraft" in line and "NeoForge" in line]
    return {p[0]: (int(p[2]), *map(int, p[3:7])) for p in parts}


if locked():
    sys.exit("the screen is locked: not starting the client")
options = pathlib.Path("run") / version / "client" / "options.txt"
if not options.exists():
    options.parent.mkdir(parents=True, exist_ok=True)
    options.write_text("pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\n")

signal.signal(signal.SIGTERM, lambda *_: sys.exit("terminated"))  # so the cleanup below still runs
before = set(windows())
with devserver.running(version) as run:
    client = subprocess.Popen(["./gradlew", f":{version}:runClient", "-PjoinServer=127.0.0.1:25598", "-q"],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
    mine = None
    try:
        for _ in range(150):
            mine = next(iter(set(windows()) - before), None)
            if mine and "Dev" in run("list"):
                break
            time.sleep(1)
        else:
            sys.exit("the client did not join")
        # A flat platform high up, so terrain never hides the shapes.
        for command in ["time set day", "weather clear", "gamemode spectator Dev", "tp Dev 8 150 8",
                        "villagesim village remove Oakford"]:
            run(command)
        time.sleep(3)
        print(run("fill -6 139 -6 22 139 22 minecraft:smooth_stone"))
        print(run("execute positioned 8 140 8 run villagesim village create Oakford"))
        run("tp Dev -6 149 -10 facing 8 141 8")
        print(run("execute as Dev run villagesim debug village"))
        subprocess.run(["wmctrl", "-i", "-r", mine, "-b", "add,maximized_vert,maximized_horz"])
        subprocess.run(["wmctrl", "-i", "-a", mine])
        time.sleep(15)
        if locked():
            sys.exit("the screen got locked: no screenshot")
        _, x, y, w, h = windows()[mine]
        ImageGrab.grab(bbox=(x, y, x + w, y + h), xdisplay=":0").save(out)
        print("saved", out)
    finally:
        if mine and mine in windows():
            os.kill(windows()[mine][0], signal.SIGTERM)  # only the window this script opened
        os.killpg(client.pid, signal.SIGTERM)
