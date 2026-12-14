"""Builds the cyclotron/PUREX language fragments from the 1.7.10 assets/hbm/lang files.

Each fragment carries the original value for every key the locale defines; keys the locale is
missing fall back to the original en_US value. The original multi-line PUREX description uses '$'
as its separator and the fragment keeps it, because PurexBlockItem splits on it. Run from
port-1.20.1:

    python build_cyclotron_lang.py
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SOURCE = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

# port key -> original key
KEYS = [
    ("block.hbm.machine_cyclotron", "tile.machine_cyclotron.name"),
    ("block.hbm.machine_purex", "tile.machine_purex.name"),
    ("block.hbm.machine_purex.desc", "tile.machine_purex.desc"),
    ("container.hbm.cyclotron", "container.cyclotron"),
    ("container.hbm.machinePUREX", "container.machinePUREX"),
]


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
    targets = [os.path.join(WORKTREE, "merge", "cyclotron"), os.path.join(HERE, "merge", "cyclotron")]
    for code in LOCALES:
        lang = read_lang(code)
        fragment = {}
        missing = []
        for port_key, source_key in KEYS:
            value = lang.get(source_key)
            if value is None:
                value = english[source_key]
                missing.append(source_key)
            fragment[port_key] = value
        for target in targets:
            os.makedirs(target, exist_ok=True)
            path = os.path.join(target, "lang_" + code + ".json")
            with open(path, "w", encoding="utf-8", newline="\n") as handle:
                json.dump(fragment, handle, indent=2, ensure_ascii=False)
                handle.write("\n")
        print(code, len(fragment), "keys,", "fallbacks:" if missing else "no fallbacks", missing or "")


if __name__ == "__main__":
    main()
