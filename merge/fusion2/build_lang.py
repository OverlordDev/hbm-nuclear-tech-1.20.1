"""Generate the fusion stage 2 lang fragments from the 1.7.10 en_US/xx_XX.lang tables.

Values are the original ones: tile.<id>.name for the six blocks and container.<name> for the two
GUIs. A locale that does not translate a key falls back to en_US, exactly like the game does.
"""

import json
import os

ORIGINAL = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-fusion2\src\main\resources\assets\hbm\lang"
OUTPUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-fusion2\merge\fusion2"

LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]

# port key -> original key
KEYS = {
    "block.hbm.fusion_breeder": "tile.fusion_breeder.name",
    "block.hbm.fusion_collector": "tile.fusion_collector.name",
    "block.hbm.fusion_boiler": "tile.fusion_boiler.name",
    "block.hbm.fusion_mhdt": "tile.fusion_mhdt.name",
    "block.hbm.fusion_coupler": "tile.fusion_coupler.name",
    "block.hbm.fusion_plasma_forge": "tile.fusion_plasma_forge.name",
    "container.hbm.fusion_breeder": "container.fusionBreeder",
    "container.hbm.fusion_plasma_forge": "container.machinePlasmaForge",
}


def read_lang(code):
    table = {}
    path = os.path.join(ORIGINAL, code + ".lang")
    if not os.path.exists(path):
        return table
    with open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            table[key.strip()] = value
    return table


def main():
    english = read_lang("en_US")
    os.makedirs(OUTPUT, exist_ok=True)
    for code in LOCALES:
        table = read_lang(code)
        fragment = {}
        for port_key, original_key in KEYS.items():
            value = table.get(original_key)
            if value is None:
                value = english.get(original_key, "")
                print(f"{code}: {original_key} missing, using en_US")
            fragment[port_key] = value
        out = os.path.join(OUTPUT, "lang_" + code.lower() + ".json")
        with open(out, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print(f"wrote {out} ({len(fragment)} keys)")


if __name__ == "__main__":
    main()
