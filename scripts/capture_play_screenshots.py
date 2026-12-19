"""Capture real English Play listing screenshots on the CI Android emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.citymaidagency.pdftoolspro"
OUT = Path("app/build/reports/store-screenshots")


def adb(*args):
    return subprocess.check_output(["adb", *args])


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/window.xml")
    return list(ET.fromstring(adb("shell", "cat", "/sdcard/window.xml")).iter("node"))


def locate(label, timeout=35, required=True):
    end = time.monotonic() + timeout
    while time.monotonic() < end:
        for node in nodes():
            if label in (node.get("text"), node.get("content-desc")):
                bounds = re.findall(r"\d+", node.get("bounds", ""))
                if len(bounds) == 4:
                    x1, y1, x2, y2 = map(int, bounds)
                    if x2 > x1 and y2 > y1:
                        return ((x1 + x2) // 2, (y1 + y2) // 2)
    if required:
        raise RuntimeError(f"Visible UI label not found: {label}")
    return None


def tap(label):
    x, y = locate(label)
    adb("shell", "input", "tap", str(x), str(y))


def capture(name, label):
    locate(label)
    time.sleep(2)
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    adb("shell", "wm", "size", "1080x1920")
    adb("shell", "wm", "density", "420")
    adb("shell", "cmd", "uimode", "night", "no")
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-W", "-n", PACKAGE + "/.MainActivity")
    if locate("Continue without ads or purchases", timeout=8, required=False):
        tap("Continue without ads or purchases")
    capture("01-home", "Popular tools")
    tap("All tools")
    capture("02-all-tools", "All tools")
    tap("Merge PDF")
    capture("03-merge", "Merge PDF")
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    tap("Settings")
    capture("04-settings", "Settings")


if __name__ == "__main__":
    main()
