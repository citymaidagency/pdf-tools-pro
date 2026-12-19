"""Validate the public AdMob configuration without making network requests."""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
properties = dict(
    line.split("=", 1)
    for line in (root / "gradle.properties").read_text(encoding="utf-8").splitlines()
    if line and not line.startswith("#") and "=" in line
)
keys = ("adAppId", "adBannerId", "adInterstitialId", "adRewardId", "adNativeId")
ids = [properties.get(key, "") for key in keys]
for index, value in enumerate(ids):
    separator = "~" if index == 0 else "/"
    if not re.fullmatch(rf"ca-app-pub-[0-9]{{16}}{separator}[0-9]{{10}}", value):
        raise SystemExit(f"Invalid identifier for {keys[index]}")
    if "3940256099942544" in value:
        raise SystemExit("Google demo IDs must not be used as publisher IDs")
if len({value.split("~")[0].split("/")[0] for value in ids}) != 1:
    raise SystemExit("AdMob IDs must belong to the same publisher")
if len(set(ids[1:])) != 4:
    raise SystemExit("Each placement must have its own ad unit")
print("AdMob publisher configuration validated")
