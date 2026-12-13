#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Builds the satellite/radar slice resources.

Copies the original 1.7.10 textures, writes the blockstates/models/loot tables, the slice-local
pickaxe tag and the ten lang fragments.  Run from the worktree root:
    python merge/satellite/build_assets.py
"""
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
PORT = os.path.join(ROOT, "port-1.20.1", "src", "main", "resources")
ASSETS = os.path.join(PORT, "assets", "hbm")
DATA = os.path.join(PORT, "data", "hbm")
OUT = os.path.join(ROOT, "merge", "satellite")

# registry id -> original item sprite
SATELLITE_SPRITES = {
    "satellite_spy": "satellite.spy",
    "satellite_scanner": "satellite.scanner",
    "satellite_radar": "satellite.radar",
    "satellite_miner_astro": "satellite.miner_astro",
    "satellite_miner_lunar": "satellite.miner_lunar",
    "satellite_precision_laser": "satellite.precision_laser",
    "satellite_death_ray": "satellite.death_ray",
    "satellite_xenium_resonator": "satellite.xenium_resonator",
    "satellite_relay": "satellite.relay",
    "satellite_detector": "satellite.detector",
    "satellite_ray_scan": "satellite.ray_scan",
    "satellite_science": "satellite.science",
    "satellite_science_assembler": "satellite.science_assembler",
    "satellite_science_sensor": "satellite.science_sensor",
    "satellite_asat": "satellite.asat",
    "satellite_asat_ammo": "satellite.asat_ammo",
}
CHIP_SPRITES = {
    "sat_chip": "sat_chip",
    "sat_relay": "sat_relay",
    "sat_coord": "sat_coord",
    "sat_designator": "sat_designator",
    "radar_linker": "radar_linker",
    "sat_mapper": "sat_mapper",
    "sat_scanner": "sat_scanner",
    "sat_radar": "sat_radar",
    "sat_laser": "sat_laser",
    "sat_foeq": "sat_foeq",
    "sat_resonator": "sat_resonator",
    "sat_miner": "sat_miner",
    "sat_lunar_miner": "sat_lunar_miner",
    "sat_gerald": "sat_gerald",
}
# registry id -> (original block texture, model parent, textures)
BLOCKS = {
    "machine_radar": ("blocks/machine_radar.png", "minecraft:block/cube_all", {"all": "hbm:block/machine_radar"}),
    "machine_radar_large": (None, "minecraft:block/cube_all", {"all": "hbm:block/block_steel"}),
    "radar_screen": (None, "minecraft:block/cube_all", {"all": "hbm:block/block_steel"}),
    "sat_dock": ("blocks/sat_dock.png", "minecraft:block/cube_all", {"all": "hbm:block/sat_dock"}),
    "machine_satlinker": ("blocks/machine_satlinker_side.png", "minecraft:block/cube_bottom_top",
                          {"top": "hbm:block/machine_satlinker_top", "bottom": "hbm:block/machine_satlinker_top",
                           "side": "hbm:block/machine_satlinker_side"}),
}
PART_BLOCK = "satellite_part"

# lang keys of the slice, in file order: new key -> (original key, fallback key in en_US)
LANG_KEYS = []
for _id in SATELLITE_SPRITES:
    _enum = _id[len("satellite_"):]
    LANG_KEYS.append(("item.hbm." + _id, "item.satellite." + _enum + ".name"))
for _id in CHIP_SPRITES:
    LANG_KEYS.append(("item.hbm." + _id, "item." + _id + ".name"))
LANG_KEYS += [
    ("block.hbm.machine_radar", "tile.machine_radar.name"),
    ("block.hbm.machine_radar_large", "tile.machine_radar_large.name"),
    ("block.hbm.radar_screen", "tile.radar_screen.name"),
    ("block.hbm.sat_dock", "tile.sat_dock.name"),
    ("block.hbm.machine_satlinker", "tile.machine_satlinker.name"),
    ("container.hbm.radar", "container.radar"),
    ("container.hbm.sat_dock", "container.satDock"),
    ("container.hbm.sat_linker", "container.satLinker"),
]
for _key in ["radar.clearMap", "radar.detectMissiles", "radar.detectPlayers", "radar.detectShells",
             "radar.redMode", "radar.showMap", "radar.smartMode", "radar.toggleGui",
             "radar.target.tier0", "radar.target.tier1", "radar.target.tier2", "radar.target.tier3",
             "radar.target.tier4", "radar.target.dropship", "radar.target.abm",
             "satchip.frequency", "satchip.foeq", "satchip.gerald.desc", "satchip.laser",
             "satchip.mapper", "satchip.miner", "satchip.lunar_miner", "satchip.radar",
             "satchip.resonator", "satchip.scanner",
             "desc.gui.satdock.desc", "desc.gui.satlinker.chip", "desc.gui.satlinker.random"]:
    LANG_KEYS.append((_key, _key))

LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


def read_lang(name):
    path = os.path.join(SRC, "lang", name + ".lang")
    values = {}
    with open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


def to_json_text(value):
    # 1.7.10 uses '$' for a line break and '§' for formatting; keep § as a unicode escape.
    return value.replace("$", "\n")


def write_json(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(payload, handle, ensure_ascii=False, indent=2)
        handle.write("\n")


def copy(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)


def main():
    # textures
    for sprite in SATELLITE_SPRITES.values():
        copy(os.path.join(SRC, "textures", "items", sprite + ".png"),
             os.path.join(ASSETS, "textures", "item", sprite + ".png"))
    for sprite in CHIP_SPRITES.values():
        copy(os.path.join(SRC, "textures", "items", sprite + ".png"),
             os.path.join(ASSETS, "textures", "item", sprite + ".png"))
    copy(os.path.join(SRC, "textures", "items", "sat_gerald.png.mcmeta"),
         os.path.join(ASSETS, "textures", "item", "sat_gerald.png.mcmeta"))
    for name, (texture, _parent, _textures) in BLOCKS.items():
        if texture is None:
            continue
        copy(os.path.join(SRC, "textures", texture), os.path.join(ASSETS, "textures", "block", os.path.basename(texture)))
    copy(os.path.join(SRC, "textures", "blocks", "machine_satlinker_top.png"),
         os.path.join(ASSETS, "textures", "block", "machine_satlinker_top.png"))
    for gui in ["machine/gui_radar_nt.png", "machine/gui_radar_link.png", "machine/gui_sat_linker.png",
                "storage/gui_sat_dock.png", "satellites/gui_sat_coord.png"]:
        copy(os.path.join(SRC, "textures", "gui", gui), os.path.join(ASSETS, "textures", "gui", gui))

    # item models
    for item_id, sprite in list(SATELLITE_SPRITES.items()) + list(CHIP_SPRITES.items()):
        write_json(os.path.join(ASSETS, "models", "item", item_id + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + sprite}})

    # block models, blockstates, item models
    for block_id, (_texture, parent, textures) in BLOCKS.items():
        write_json(os.path.join(ASSETS, "models", "block", block_id + ".json"),
                   {"parent": parent, "textures": textures})
        write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"),
                   {"variants": {"": {"model": "hbm:block/" + block_id}}})
        write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                   {"parent": "hbm:block/" + block_id})
    write_json(os.path.join(ASSETS, "blockstates", PART_BLOCK + ".json"),
               {"variants": {"": {"model": "minecraft:block/air"}}})

    # loot tables
    for block_id in BLOCKS:
        write_json(os.path.join(DATA, "loot_tables", "blocks", block_id + ".json"), {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + block_id}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]
            }]
        })

    # slice-local pickaxe tag: the merge step appends "#hbm:satellite_mineable" to
    # data/minecraft/tags/blocks/mineable/pickaxe.json
    write_json(os.path.join(DATA, "tags", "blocks", "satellite_mineable.json"), {
        "replace": False,
        "values": ["hbm:" + block_id for block_id in BLOCKS] + ["hbm:" + PART_BLOCK]
    })

    # lang fragments, original values per locale, en_US fallback for keys a locale lacks
    english = read_lang("en_US")
    for locale in LOCALES:
        values = read_lang(locale)
        fragment = {}
        for new_key, old_key in LANG_KEYS:
            text = values.get(old_key)
            if text is None:
                text = english.get(old_key)
            if text is None:
                continue
            fragment[new_key] = to_json_text(text)
        write_json(os.path.join(OUT, "lang_" + locale.lower() + ".json"), fragment)
    print("wrote", len(LANG_KEYS), "lang keys x", len(LOCALES), "locales")


if __name__ == "__main__":
    main()
