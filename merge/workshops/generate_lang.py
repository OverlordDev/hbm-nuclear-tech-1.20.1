"""Builds the workshop lang fragments from the 1.7.10 lang files.

The port's ten locale files are not edited; each merge/workshops/lang_<code>.json holds the
block/GUI keys of this slice. A locale that has no original value for a key falls back to en_US,
which is the only fallback the merge may use.
"""
import io
import json
import os

ORIGINAL = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..",
                                        "src", "main", "resources", "assets", "hbm", "lang"))
OUTPUT = os.path.dirname(os.path.abspath(__file__))

LOCALES = {
    "en_US": "en_us",
    "de_DE": "de_de",
    "fr_FR": "fr_fr",
    "it_IT": "it_it",
    "ja_JP": "ja_jp",
    "pl_PL": "pl_pl",
    "pt_BR": "pt_br",
    "ru_RU": "ru_ru",
    "uk_UA": "uk_ua",
    "zh_CN": "zh_cn",
}

ORIGINAL_KEYS = [
    "tile.machine_soldering_station.name",
    "tile.machine_rotary_furnace.name",
    "container.machineSolderingStation",
    "container.machineRotaryFurnace",
]


def read_lang(code):
    values = {}
    path = os.path.join(ORIGINAL, code + ".lang")
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            if key in ORIGINAL_KEYS:
                values[key] = value
    return values


def fragment(original, fallback):
    def pick(key):
        return original.get(key, fallback[key])

    soldering = pick("tile.machine_soldering_station.name")
    rotary = pick("tile.machine_rotary_furnace.name")
    return {
        "block.hbm.machine_soldering_station": soldering,
        "container.hbm.machineSolderingStation": pick("container.machineSolderingStation"),
        "container.machineSolderingStation": pick("container.machineSolderingStation"),
        "tile.machine_soldering_station.name": soldering,
        "block.hbm.machine_rotary_furnace": rotary,
        "container.hbm.machineRotaryFurnace": pick("container.machineRotaryFurnace"),
        "container.machineRotaryFurnace": pick("container.machineRotaryFurnace"),
        "tile.machine_rotary_furnace.name": rotary,
    }


fallback = read_lang("en_US")
for original_code, port_code in LOCALES.items():
    data = fragment(read_lang(original_code), fallback)
    path = os.path.join(OUTPUT, "lang_" + port_code + ".json")
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(data, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print("wrote", path)
