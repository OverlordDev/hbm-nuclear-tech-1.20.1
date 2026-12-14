"""Builds the battery language fragments from the 1.7.10 assets/hbm/lang files.

Each fragment carries the original value for every key the locale defines; a key the locale is
missing falls back to that locale's original en_US value. Original `$` line breaks in the multi-line
descriptions become real `\\n`, matching the port's tooltip split. Run from port-1.20.1:

    python build_batteries_lang.py
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SOURCE = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

SC_NAMES = ["empty", "waste", "ra226", "tc99", "co60", "pu238", "po210", "au198", "pb209", "am241"]

# port key -> original key
KEYS = [
    ("block.hbm.machine_battery", "tile.machine_battery.name"),
    ("block.hbm.machine_battery_potato", "tile.machine_battery_potato.name"),
    ("block.hbm.machine_lithium_battery", "tile.machine_lithium_battery.name"),
    ("block.hbm.machine_schrabidium_battery", "tile.machine_schrabidium_battery.name"),
    ("block.hbm.machine_dineutronium_battery", "tile.machine_dineutronium_battery.name"),
    ("block.hbm.machine_battery_socket", "tile.machine_battery_socket.name"),
    ("block.hbm.machine_battery_socket.desc", "tile.machine_battery_socket.desc"),
    ("block.hbm.machine_battery_redd", "tile.machine_battery_redd.name"),
    ("block.hbm.machine_bat9000", "tile.machine_bat9000.name"),
    ("container.hbm.battery", "container.battery"),
    ("container.hbm.batterySocket", "container.batterySocket"),
    ("container.hbm.batteryREDD", "container.batteryREDD"),
    ("container.hbm.bat9000", "container.bat9000"),
    ("item.hbm.battery_potato", "item.battery_potato.name"),
    ("item.hbm.battery_creative", "item.battery_creative.name"),
    ("item.hbm.cube_power", "item.cube_power.name"),
    ("item.hbm.battery_sc.desc", "item.battery_sc.desc"),
    ("battery.priority.low", "battery.priority.low"),
    ("battery.priority.low.desc", "battery.priority.low.desc"),
    ("battery.priority.normal", "battery.priority.normal"),
    ("battery.priority.normal.desc", "battery.priority.normal.desc"),
    ("battery.priority.high", "battery.priority.high"),
    ("battery.priority.high.desc", "battery.priority.high.desc"),
    ("battery.priority.recommended", "battery.priority.recommended"),
]
for name in SC_NAMES:
    KEYS.append(("item.hbm.battery_sc_" + name, "item.battery_sc." + name + ".name"))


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
    targets = [os.path.join(WORKTREE, "merge", "batteries"), os.path.join(HERE, "merge", "batteries")]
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
        for target in targets:
            os.makedirs(target, exist_ok=True)
            path = os.path.join(target, "lang_" + code + ".json")
            with open(path, "w", encoding="utf-8", newline="\n") as handle:
                json.dump(fragment, handle, indent=2, ensure_ascii=False)
                handle.write("\n")
        print(code, len(fragment), "keys,", "fallbacks:" if missing else "no fallbacks", missing or "")


if __name__ == "__main__":
    main()
