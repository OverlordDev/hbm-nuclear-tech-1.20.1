"""Builds the powered armor language fragments from the 1.7.10 assets/hbm/lang files.

Each fragment carries the original value for every powered armor item plus the two jetpack key
labels; a key the locale is missing falls back to that locale's original en_US value. Original
`$` line breaks become real `\\n`. Run from port-1.20.1:

    python build_powered_lang.py

Output: merge/poweredarmor/lang_<code>.json for all ten locales. Existing lang JSONs are not
touched (this slice only writes the merge fragments).
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SOURCE = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")
TARGET = os.path.join(WORKTREE, "merge", "poweredarmor")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

ITEMS = []
for set_id in ["t51", "ajr", "ajro", "rpa", "ncrpa", "bj", "envsuit", "hev", "fau", "dns", "steamsuit"]:
    for piece in ["helmet", "plate", "legs", "boots"]:
        ITEMS.append(set_id + "_" + piece)
ITEMS += ["bj_plate_jetpack", "hev_battery"]

# port key -> original key
KEYS = [("item.hbm." + item, "item." + item + ".name") for item in ITEMS]
KEYS += [("hbm.key", "hbm.key"), ("hbm.key.toggleBack", "hbm.key.toggleBack")]


def read_lang(code):
    path = os.path.join(SOURCE, "_".join([code[:2].upper(), code[3:].upper()]) + ".lang")
    values = {}
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def main():
    english = read_lang("en_us")
    for code in LOCALES:
        lang = read_lang(code)
        fragment = {}
        missing = []
        for port_key, source_key in KEYS:
            value = lang.get(source_key)
            if value is None:
                value = english.get(source_key)
                missing.append(source_key)
            if value is None:
                raise SystemExit("no en_US value for " + source_key)
            fragment[port_key] = value.replace("$", "\n")
        os.makedirs(TARGET, exist_ok=True)
        path = os.path.join(TARGET, "lang_" + code + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, indent=2, ensure_ascii=False)
            handle.write("\n")
        print(code, len(fragment), "keys,", "fallbacks:" if missing else "no fallbacks", missing or "")


if __name__ == "__main__":
    main()
