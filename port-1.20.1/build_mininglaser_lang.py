"""Writes the ten mining laser lang fragments into merge/mininglaser.

Original values come from the 1.7.10 lang files; a locale missing a key falls back to en_US, as
required. Run from port-1.20.1:  python build_mininglaser_lang.py
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ORIGINAL_LANG = HERE.parent / "src" / "main" / "resources" / "assets" / "hbm" / "lang"
OUT = HERE / "merge" / "mininglaser"

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIGINAL_FILES = {loc: ORIGINAL_LANG / f"{loc[:2]}_{loc[3:].upper()}.lang" for loc in LOCALES}


def read_lang(path):
    values = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key] = value
    return values


def main():
    original = {loc: read_lang(ORIGINAL_FILES[loc]) if ORIGINAL_FILES[loc].exists() else {} for loc in LOCALES}
    fallback = original["en_us"]
    OUT.mkdir(parents=True, exist_ok=True)
    for loc in LOCALES:
        values = {}
        for original_key, new_key in (("tile.machine_mining_laser.name", "block.hbm.machine_mining_laser"),
                                      ("container.miningLaser", "container.hbm.miningLaser")):
            value = original[loc].get(original_key)
            if value is None:
                value = fallback[original_key]
                print(f"{loc}: {original_key} missing, en_US fallback used", file=sys.stderr)
            values[new_key] = value
        (OUT / f"lang_{loc}.json").write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("lang fragments written to", OUT)


if __name__ == "__main__":
    main()
