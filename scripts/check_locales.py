"""Check that all supported Android locales contain the same UI string keys."""
from pathlib import Path
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1] / "app/src/main/res"

def strings(folder):
    tree = ET.parse(root / folder / "strings.xml")
    entries = tree.getroot().findall("string")
    result = {entry.attrib["name"]: "".join(entry.itertext()) for entry in entries}
    if len(result) != len(entries):
        raise SystemExit(f"Duplicate string keys in {folder}")
    return result

base = strings("values")
for folder, low, high in [("values-bn", 0x0980, 0x09FF), ("values-hi", 0x0900, 0x097F)]:
    localized = strings(folder)
    if base.keys() != localized.keys():
        raise SystemExit(f"String keys differ in {folder}")
    if not any(low <= ord(ch) <= high for text in localized.values() for ch in text):
        raise SystemExit(f"Missing local script in {folder}")
    if any(not text.strip() for text in localized.values()):
        raise SystemExit(f"Empty string in {folder}")
print(f"English, Bengali and Hindi: {len(base)} matching string keys")

