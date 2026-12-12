# -*- coding: utf-8 -*-
"""Extract the ZIRNOX rod item names from the 1.7.10 lang files."""
import json
import os

BASE = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirnoxrods\src\main\resources\assets\hbm\lang"
OUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirnoxrods\merge\zirnoxrods"
LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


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
keys = [key for key in fallback if key.startswith("item.rod_zirnox") and key.endswith(".name")]
keys.sort()
print("keys:", len(keys))

for locale in LOCALES:
    path = os.path.join(BASE, locale + ".lang")
    values = read_lang(path) if os.path.exists(path) else {}
    fragment = {}
    missing = 0
    for key in keys:
        name = key[len("item.rod_zirnox"):-len(".name")]
        target = "item.hbm.rod_zirnox" + name
        value = values.get(key, fallback[key])
        if key not in values:
            missing += 1
        fragment[target] = value
    with open(os.path.join(OUT, "lang_" + locale.lower() + ".json"), "w", encoding="utf-8", newline="\n") as handle:
        json.dump(fragment, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print(locale, "entries", len(fragment), "missing->en_US", missing)
