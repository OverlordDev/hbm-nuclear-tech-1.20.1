"""Language fragments of the door slice, written to merge/doors/lang_<code>.json.

Values are the original 1.7.10 `tile.<id>.name` entries of this worktree, read as UTF-8. The
original `item.<id>.name` entries are identical to the tile entries in every one of the ten
locales, so a single `block.hbm.<id>` key per block covers the block item as well (a BlockItem
uses the block translation key). A locale that lacks a key falls back to en_US; the fallback is
recorded per key in NOTES.md.
"""
import io
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
LANG = os.path.join(HERE, "..", "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(HERE, "..", "merge", "doors")

LOCALES = [
    ("de_de", "de_DE.lang"),
    ("en_us", "en_US.lang"),
    ("fr_fr", "fr_FR.lang"),
    ("it_it", "it_IT.lang"),
    ("ja_jp", "ja_JP.lang"),
    ("pl_pl", "pl_PL.lang"),
    ("pt_br", "pt_BR.lang"),
    ("ru_ru", "ru_RU.lang"),
    ("uk_ua", "uk_UA.lang"),
    ("zh_cn", "zh_CN.lang"),
]

BLOCKS = ["door_metal", "door_office", "door_bunker", "door_red", "trapdoor_steel", "blast_door"]


def read_lang(path):
    entries = {}
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            entries[key.strip()] = value.strip()
    return entries


def main():
    os.makedirs(OUT, exist_ok=True)
    parsed = {code: read_lang(os.path.join(LANG, name)) for code, name in LOCALES}
    fallback = parsed["en_us"]
    report = []
    for code, _name in LOCALES:
        fragment = {}
        for block in BLOCKS:
            key = "tile.%s.name" % block
            value = parsed[code].get(key)
            if value is None:
                value = fallback[key]
                report.append("%s: %s -> en_US" % (code, key))
            fragment["block.hbm." + block] = value
        path = os.path.join(OUT, "lang_%s.json" % code)
        with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
            handle.write(json.dumps(fragment, indent=2, ensure_ascii=False) + "\n")
    print("lang fragments written to", OUT)
    for line in report:
        print("  fallback", line)


if __name__ == "__main__":
    main()
