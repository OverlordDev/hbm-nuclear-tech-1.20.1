"""Builds the lang fragments for the wood burner feature from the original 1.7.10 .lang files.

The port names every key after the registry id; the original values are copied verbatim and
en_US is used only where a locale has no entry. The original description separates its three
lines with '$', the 1.20 JSON value uses real newlines. '%%' is the 1.7.10 format escape and
becomes a plain '%' because 1.20 tooltips are not String.format-ed.

Run from the worktree root: python merge/woodburner/gen_lang.py
"""

import json
import pathlib

LANGS = {
    "de_DE": "de_de", "en_US": "en_us", "fr_FR": "fr_fr", "it_IT": "it_it", "ja_JP": "ja_jp",
    "pl_PL": "pl_pl", "pt_BR": "pt_br", "ru_RU": "ru_ru", "uk_UA": "uk_ua", "zh_CN": "zh_cn",
}
KEYS = {
    "tile.machine_wood_burner.name": "block.hbm.machine_wood_burner",
    "container.machineWoodBurner": "container.hbm.machine_wood_burner",
    "tile.machine_wood_burner.desc": "block.hbm.machine_wood_burner.desc",
}
SOURCE = pathlib.Path("src/main/resources/assets/hbm/lang")
TARGET = pathlib.Path("merge/woodburner")

parsed = {}
for source, target in LANGS.items():
    values = {}
    for line in (SOURCE / (source + ".lang")).read_text(encoding="utf-8").splitlines():
        if "=" not in line:
            continue
        key, value = line.split("=", 1)
        if key in KEYS:
            values[key] = value
    parsed[target] = values

for target in LANGS.values():
    fragment = {}
    for old, new in KEYS.items():
        value = parsed[target].get(old)
        if value is None:
            value = parsed["en_us"][old]
            print("%s: missing %s, using en_US" % (target, old))
        if new.endswith(".desc"):
            value = value.replace("$", "\n").replace("%%", "%")
        fragment[new] = value
    (TARGET / ("lang_%s.json" % target)).write_text(
        json.dumps(fragment, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
