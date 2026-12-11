"""Builds the lang fragments for the sawmill feature from the original 1.7.10 .lang files.

The port names every key after the registry id; the original values are copied verbatim and
en_US is used only where a locale has no entry (fr_FR never got the sawmill keys).

Run from the worktree root: python merge/sawmill/gen_lang.py
"""

import json
import pathlib

LANGS = {
    "de_DE": "de_de", "en_US": "en_us", "fr_FR": "fr_fr", "it_IT": "it_it", "ja_JP": "ja_jp",
    "pl_PL": "pl_pl", "pt_BR": "pt_br", "ru_RU": "ru_ru", "uk_UA": "uk_ua", "zh_CN": "zh_cn",
}
KEYS = {
    "tile.machine_sawmill.name": "block.hbm.machine_sawmill",
    "item.powder_sawdust.name": "item.hbm.powder_sawdust",
    "item.sawblade.name": "item.hbm.sawblade",
}
SOURCE = pathlib.Path("src/main/resources/assets/hbm/lang")
TARGET = pathlib.Path("merge/sawmill")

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
        fragment[new] = value
    (TARGET / ("lang_%s.json" % target)).write_text(
        json.dumps(fragment, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
