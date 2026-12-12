# -*- coding: utf-8 -*-
"""Extract the zirconium item and block names from the 1.7.10 lang files.

Keys covered: item.ingot_zirconium, item.nugget_zirconium, item.billet_zirconium,
item.powder_zirconium and tile.block_zirconium. Locales without a key fall back to en_US.
"""
import json
import os

BASE = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirc\src\main\resources\assets\hbm\lang"
OUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirc\merge\zirc"
LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
KEYS = [
    ("item.ingot_zirconium.name", "item.hbm.ingot_zirconium"),
    ("item.nugget_zirconium.name", "item.hbm.nugget_zirconium"),
    ("item.billet_zirconium.name", "item.hbm.billet_zirconium"),
    ("item.powder_zirconium.name", "item.hbm.powder_zirconium"),
    ("tile.block_zirconium.name", "block.hbm.block_zirconium"),
]


def read_lang(path):
    values = {}
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


fallback = read_lang(os.path.join(BASE, "en_US.lang"))
os.makedirs(OUT, exist_ok=True)

for locale in LOCALES:
    path = os.path.join(BASE, locale + ".lang")
    values = read_lang(path) if os.path.exists(path) else {}
    fragment = {}
    missing = 0
    for source, target in KEYS:
        if source not in values:
            missing += 1
        fragment[target] = values.get(source, fallback[source])
    with open(os.path.join(OUT, "lang_" + locale.lower() + ".json"), "w", encoding="utf-8", newline="\n") as handle:
        json.dump(fragment, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print(locale, "entries", len(fragment), "missing->en_US", missing)
