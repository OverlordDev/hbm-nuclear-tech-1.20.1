"""Build the ten locale fragments for the turbine/reformer slice from the 1.7.10 .lang files.

The port's own asset lang JSONs are not edited; these fragments are merged by the merge step.
Keys are re-prefixed to the 1.20.1 conventions (block.hbm.*, item.hbm.*, container.hbm.*) and the
original values are kept verbatim. en_US is used only for keys a locale does not define.
"""
import json
import os

SRC = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turbinereformer\src\main\resources\assets\hbm\lang"
OUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turbinereformer\merge\turbinereformer"

LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]

# output key -> original key
KEYS = {
    "block.hbm.machine_large_turbine": "tile.machine_large_turbine.name",
    "block.hbm.machine_large_turbine.desc": "tile.machine_large_turbine.desc",
    "block.hbm.machine_catalytic_reformer": "tile.machine_catalytic_reformer.name",
    "container.hbm.machineLargeTurbine": "container.machineLargeTurbine",
    "container.hbm.catalyticReformer": "container.catalyticReformer",
    "item.hbm.catalytic_converter": "item.catalytic_converter.name",
}


def load(locale):
    values = {}
    path = os.path.join(SRC, locale + ".lang")
    with open(path, "r", encoding="utf-8-sig") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


fallback = load("en_US")
os.makedirs(OUT, exist_ok=True)
report = {}
for locale in LOCALES:
    values = load(locale)
    fragment = {}
    missing = []
    for out_key, src_key in KEYS.items():
        value = values.get(src_key)
        if value is None:
            value = fallback.get(src_key)
            missing.append(src_key)
        if value is None:
            raise SystemExit("missing in en_US too: " + src_key)
        fragment[out_key] = value.replace("%%", "%")
    report[locale] = missing
    path = os.path.join(OUT, "lang_" + locale.lower() + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(fragment, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(locale, "->", os.path.basename(path), "fallbacks:", missing or "none")
