#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Copies the original grenade sprites and writes the 1.20.1 item models, recipes and lang fragments."""
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PORT = os.path.join(ROOT, "port-1.20.1")
SRC_TEXTURES = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "textures", "items")
SRC_LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
DST_TEXTURES = os.path.join(PORT, "src", "main", "resources", "assets", "hbm", "textures", "item")
DST_MODELS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm", "models", "item")
DST_RECIPES = os.path.join(PORT, "src", "main", "resources", "data", "hbm", "recipes")
MERGE = os.path.join(ROOT, "merge", "grenades")

SHELLS = ["frag", "stick", "tech", "nuke"]
FILLINGS = ["powder", "he", "demo", "inc", "wp", "cluster", "emp", "plasma", "laser",
            "cluster_heavy", "nuclear", "nuclear_demo", "schrab"]
FUZES = ["s3", "s7", "s15", "impact", "airburst"]
EXTRAS = ["glue", "proxy_fuze", "frag_sleeve", "triplex"]

ITEMS = ([("grenade_shell_" + s, "grenade_shell." + s) for s in SHELLS]
         + [("grenade_filling_" + s, "grenade_filling." + s) for s in FILLINGS]
         + [("grenade_fuze_" + s, "grenade_fuze." + s) for s in FUZES]
         + [("grenade_extra_" + s, "grenade_extra." + s) for s in EXTRAS]
         + [("grenade_universal", "grenade_universal")])

os.makedirs(DST_TEXTURES, exist_ok=True)
os.makedirs(DST_MODELS, exist_ok=True)
os.makedirs(DST_RECIPES, exist_ok=True)
os.makedirs(MERGE, exist_ok=True)

for item_id, sprite in ITEMS:
    src = os.path.join(SRC_TEXTURES, sprite + ".png")
    dst = os.path.join(DST_TEXTURES, item_id + ".png")
    shutil.copyfile(src, dst)
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + item_id}}
    with open(os.path.join(DST_MODELS, item_id + ".json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump(model, fh, indent=2)
        fh.write("\n")

def shaped(name, pattern, key, result, count):
    body = {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": pattern,
        "key": key,
        "result": {"item": "hbm:" + result, "count": count},
    }
    with open(os.path.join(DST_RECIPES, name + ".json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump(body, fh, indent=2)
        fh.write("\n")

def item(registry_id):
    return {"item": "hbm:" + registry_id}

# WeaponRecipes grenade block: every recipe whose original ingredients exist in the port.
shaped("grenade_shell_frag", ["B", "P", "S"],
       {"B": item("bolt_steel"), "P": item("plate_aluminium"), "S": item("shell_steel")},
       "grenade_shell_frag", 4)
shaped("grenade_shell_stick", ["S", "B", "W"],
       {"S": item("shell_steel"), "B": item("bolt_steel"), "W": {"tag": "minecraft:planks"}},
       "grenade_shell_stick", 4)
shaped("grenade_filling_powder", ["F", "I", "F"],
       {"F": {"item": "minecraft:gunpowder"}, "I": item("plate_polymer")},
       "grenade_filling_powder", 4)
shaped("grenade_extra_glue", [" P ", "PSP", " P "],
       {"P": {"item": "minecraft:paper"}, "S": {"item": "minecraft:slime_ball"}},
       "grenade_extra_glue", 1)

with open(os.path.join(DST_RECIPES, "grenade_assembly.json"), "w", encoding="utf-8", newline="\n") as fh:
    json.dump({"type": "hbm:grenade_assembly", "category": "misc"}, fh, indent=2)
    fh.write("\n")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIGINAL_LOCALES = {"de_de": "de_DE.lang", "en_us": "en_US.lang", "fr_fr": "fr_FR.lang",
                    "it_it": "it_IT.lang", "ja_jp": "ja_JP.lang", "pl_pl": "pl_PL.lang",
                    "pt_br": "pt_BR.lang", "ru_ru": "ru_RU.lang", "uk_ua": "uk_UA.lang",
                    "zh_cn": "zh_CN.lang"}

def read_lang(path):
    values = {}
    if not os.path.exists(path):
        return values
    with open(path, "r", encoding="utf-8-sig") as fh:
        for line in fh:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values

def lang_key(item_id):
    return "item.hbm." + item_id

en = read_lang(os.path.join(SRC_LANG, ORIGINAL_LOCALES["en_us"]))
# English source key for each port id, e.g. item.grenade_shell.frag.name from grenade_shell.frag.
def original_key(item_id, sprite):
    return "item." + sprite + ".name"

for code in LOCALES:
    original = read_lang(os.path.join(SRC_LANG, ORIGINAL_LOCALES[code]))
    fragment = {}
    for item_id, sprite in ITEMS:
        key = original_key(item_id, sprite)
        value = original.get(key)
        if value is None:
            value = en.get(key)
        fragment[lang_key(item_id)] = value
    with open(os.path.join(MERGE, "lang_" + code + ".json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump(fragment, fh, ensure_ascii=False, indent=2)
        fh.write("\n")

print("textures:", len(ITEMS), "models:", len(ITEMS), "recipes: 5", "locales:", len(LOCALES))
