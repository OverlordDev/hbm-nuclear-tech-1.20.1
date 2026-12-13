#!/usr/bin/env python3
"""Builds the merge/nuke lang fragments for the ten port locales.

Values come from the original 1.7.10 lang files; en_US is only used when the
locale is missing a key. Output is UTF-8 JSON, one flat key/value map per locale.
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ORIGINAL_LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
OUT_DIR = os.path.dirname(os.path.abspath(__file__))

# (source key in the 1.7.10 lang file, target keys in the port fragment)
MAPPING = [
    ("item.missile_nuclear.name", ["item.hbm.missile_nuclear", "item.missile_nuclear.name"]),
    ("item.missile_nuclear_cluster.name", ["item.hbm.missile_nuclear_cluster",
                                           "item.missile_nuclear_cluster.name",
                                           "item.hbm.missile_mirv",
                                           "item.missile_mirv.name"]),
    ("item.missile_volcano.name", ["item.hbm.missile_volcano", "item.missile_volcano.name"]),
    ("item.missile_volcano.desc", ["item.hbm.missile_volcano.desc", "item.missile_volcano.desc"]),
    ("item.missile_doomsday.name", ["item.hbm.missile_doomsday", "item.missile_doomsday.name"]),
    ("item.warhead_nuclear.name", ["item.hbm.warhead_nuclear", "item.warhead_nuclear.name"]),
    ("item.warhead_mirv.name", ["item.hbm.warhead_mirv", "item.warhead_mirv.name"]),
    ("item.warhead_volcano.name", ["item.hbm.warhead_volcano", "item.warhead_volcano.name"]),
    ("item.fallout.name", ["item.hbm.fallout", "item.fallout.name"]),
    ("tile.fallout.name", ["block.hbm.fallout", "tile.fallout.name"]),
    ("tile.volcano_core.name", ["block.hbm.volcano_core", "tile.volcano_core.name"]),
    ("tile.volcano_rad_core.name", ["block.hbm.volcano_rad_core", "tile.volcano_rad_core.name"]),
    ("item.missile.fuel.jetfuel_loxy", ["item.missile.fuel.jetfuel_loxy"]),
]

LOCALES = [
    ("en_us", "en_US"),
    ("de_de", "de_DE"),
    ("fr_fr", "fr_FR"),
    ("it_it", "it_IT"),
    ("ja_jp", "ja_JP"),
    ("pl_pl", "pl_PL"),
    ("pt_br", "pt_BR"),
    ("ru_ru", "ru_RU"),
    ("uk_ua", "uk_UA"),
    ("zh_cn", "zh_CN"),
]


def read_lang(path):
    values = {}
    with open(path, "r", encoding="utf-8-sig") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def main():
    en_us = read_lang(os.path.join(ORIGINAL_LANG, "en_US.lang"))
    os.makedirs(OUT_DIR, exist_ok=True)
    missing = []
    for locale, original in LOCALES:
        source = read_lang(os.path.join(ORIGINAL_LANG, original + ".lang"))
        fragment = {}
        for source_key, targets in MAPPING:
            value = source.get(source_key)
            if value is None:
                value = en_us.get(source_key)
                if value is None:
                    print("no en_US value for " + source_key, file=sys.stderr)
                    continue
                missing.append((locale, source_key))
            for target in targets:
                fragment[target] = value
        path = os.path.join(OUT_DIR, "lang_" + locale + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print("%s: %d keys -> %s" % (locale, len(fragment), path))
    if missing:
        print("en_US fallbacks used:")
        for locale, key in missing:
            print("  %s: %s" % (locale, key))


if __name__ == "__main__":
    main()
