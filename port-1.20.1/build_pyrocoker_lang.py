"""Builds the pyro/coker language fragments from the 1.7.10 assets/hbm/lang files.

Each fragment carries the original value for every key the locale defines; keys the locale is
missing fall back to that locale's original en_US value. Run from port-1.20.1:

    python build_pyrocoker_lang.py
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SOURCE = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

# port key -> original key
KEYS = [
    ("block.hbm.machine_pyrooven", "tile.machine_pyrooven.name"),
    ("block.hbm.machine_coker", "tile.machine_coker.name"),
    ("block.hbm.machine_coker.desc", "tile.machine_coker.desc"),
    ("container.hbm.machinePyroOven", "container.machinePyroOven"),
    ("container.hbm.machineCoker", "container.machineCoker"),
    ("hbmfluid.oil_coker", "hbmfluid.oil_coker"),
    ("hbmfluid.naphtha_coker", "hbmfluid.naphtha_coker"),
    ("hbmfluid.gas_coker", "hbmfluid.gas_coker"),
    ("item.hbm.coke_coal", "item.coke.coal.name"),
    ("item.hbm.coke_lignite", "item.coke.lignite.name"),
    ("item.hbm.coke_petroleum", "item.coke.petroleum.name"),
]


def read_lang(code):
    path = os.path.join(SOURCE, code.upper()[:2] + "_" + code.upper()[3:], code + ".lang")
    if not os.path.exists(path):
        # the files are named de_DE.lang etc.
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
    targets = [os.path.join(WORKTREE, "merge", "pyrocoker"), os.path.join(HERE, "merge", "pyrocoker")]
    for code in LOCALES:
        lang = read_lang(code)
        fragment = {}
        missing = []
        for port_key, source_key in KEYS:
            value = lang.get(source_key)
            if value is None:
                value = english[source_key]
                missing.append(source_key)
            # the original multi-line desc uses '$'; the port tooltip splits on newlines
            fragment[port_key] = value.replace("$", "\n")
        for target in targets:
            os.makedirs(target, exist_ok=True)
            path = os.path.join(target, "lang_" + code + ".json")
            with open(path, "w", encoding="utf-8", newline="\n") as handle:
                json.dump(fragment, handle, indent=2, ensure_ascii=False)
                handle.write("\n")
        print(code, len(fragment), "keys,", "fallbacks:" if missing else "no fallbacks", missing or "")


if __name__ == "__main__":
    main()
