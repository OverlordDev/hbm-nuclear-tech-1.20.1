"""Generate the deco block assets, tags, recipes and lang fragments for the 1.20.1 port.

Run from the worktree root:
    python merge/deco/build_assets.py
The script is idempotent: it copies the original 1.7.10 textures into the port and rewrites
only the JSON files owned by this slice.
"""
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ORIGINAL = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
PORT = os.path.join(ROOT, "port-1.20.1", "src", "main", "resources")
ASSETS = os.path.join(PORT, "assets", "hbm")
DATA = os.path.join(PORT, "data")

BLOCKS = [
    # id, model, textures, loot, tag, family
    ("stone_gneiss", "cube_all", {"all": "stone_gneiss_var"}, "self", "pickaxe", "gneiss"),
    ("gneiss_brick", "cube_all", {"all": "gneiss_brick"}, "self", "pickaxe", "gneiss"),
    ("gneiss_tile", "cube_all", {"all": "gneiss_tile"}, "self", "pickaxe", "gneiss"),
    ("gneiss_chiseled", "column", {"end": "gneiss_tile", "side": "gneiss_chiseled"}, "self", "pickaxe", "gneiss"),
    ("cmb_brick", "cube_all", {"all": "cmb_brick"}, "self", "pickaxe", "cmb"),
    ("cmb_brick_reinforced", "cube_all", {"all": "cmb_brick_reinforced"}, "self", "pickaxe", "cmb"),
    ("block_meteor", "cube_all", {"all": "meteor"}, "self", "pickaxe", "meteor"),
    ("block_meteor_cobble", "cube_all", {"all": "meteor_cobble"}, "fragment_meteorite", "pickaxe", "meteor"),
    ("block_meteor_broken", "cube_all", {"all": "meteor_crushed"}, "fragment_meteorite_1_3", "pickaxe", "meteor"),
    ("meteor_polished", "cube_all", {"all": "meteor_polished"}, "self", "pickaxe", "meteor"),
    ("meteor_brick", "cube_all", {"all": "meteor_brick"}, "self", "pickaxe", "meteor"),
    ("meteor_brick_mossy", "cube_all", {"all": "meteor_brick_mossy"}, "self", "pickaxe", "meteor"),
    ("meteor_brick_cracked", "cube_all", {"all": "meteor_brick_cracked"}, "self", "pickaxe", "meteor"),
    ("meteor_brick_chiseled", "cube_all", {"all": "meteor_brick_chiseled"}, "self", "pickaxe", "meteor"),
    ("meteor_pillar", "axis_column", {"end": "meteor_pillar_top", "side": "meteor_pillar"}, "self", "pickaxe", "meteor"),
    ("brick_jungle", "cube_all", {"all": "brick_jungle"}, "self", "pickaxe", "jungle"),
    ("brick_jungle_cracked", "cube_all", {"all": "brick_jungle_cracked"}, "self", "pickaxe", "jungle"),
    ("brick_jungle_lava", "cube_all", {"all": "brick_jungle_lava"}, "self", "pickaxe", "jungle"),
    ("moon_turf", "cube_all", {"all": "moon_turf"}, "self", "shovel", "ground"),
    ("tektite", "cube_all", {"all": "tektite"}, "self", "shovel", "ground"),
    ("ore_tektite_osmiridium", "cube_all", {"all": "ore_tektite_osmiridium"}, "self", "shovel", "ground"),
    ("gravel_obsidian", "cube_all", {"all": "gravel_obsidian"}, "self", "pickaxe", "ground"),
    ("gravel_diamond", "cube_all", {"all": "gravel_diamond"}, "self", "shovel", "ground"),
    ("stone_cracked", "cube_all", {"all": "stone_cracked"}, "self", "pickaxe", "ground"),
    ("deco_titanium", "cube_all", {"all": "deco_titanium"}, "self", "pickaxe", "deco_metal"),
    ("deco_red_copper", "cube_all", {"all": "deco_red_copper"}, "self", "pickaxe", "deco_metal"),
    ("deco_tungsten", "cube_all", {"all": "deco_tungsten"}, "self", "pickaxe", "deco_metal"),
    ("deco_aluminium", "cube_all", {"all": "deco_aluminium"}, "self", "pickaxe", "deco_metal"),
    ("deco_steel", "cube_all", {"all": "deco_steel"}, "self", "pickaxe", "deco_metal"),
    ("deco_rusty_steel", "cube_all", {"all": "deco_rusty_steel"}, "self", "pickaxe", "deco_metal"),
    ("deco_lead", "cube_all", {"all": "deco_lead"}, "self", "pickaxe", "deco_metal"),
    ("deco_beryllium", "cube_all", {"all": "deco_beryllium"}, "self", "pickaxe", "deco_metal"),
    ("deco_rbmk", "cube_all", {"all": "rbmk_top"}, "self", "pickaxe", "deco_metal"),
    ("deco_rbmk_smooth", "cube_all", {"all": "rbmk_blank_top"}, "self", "pickaxe", "deco_metal"),
    ("waste_earth", "soil", {"top": "waste_grass_top", "side": "waste_grass_side", "bottom": "waste_earth_bottom"}, "dirt", "shovel", "waste"),
    ("waste_mycelium", "soil", {"top": "waste_mycelium_top", "side": "waste_mycelium_side", "bottom": "waste_earth_bottom"}, "dirt", "shovel", "waste"),
    ("burning_earth", "soil", {"top": "burning_grass_top", "side": "burning_grass_side", "bottom": "waste_earth_bottom"}, "dirt", "shovel", "waste"),
    ("impact_dirt", "cube_all", {"all": "waste_earth_bottom"}, "dirt", "shovel", "waste"),
    ("dirt_dead", "cube_all", {"all": "dirt_dead"}, "self", "shovel", "waste"),
    ("dirt_oily", "cube_all", {"all": "dirt_oily"}, "self", "shovel", "waste"),
    ("sand_dirty", "cube_all", {"all": "sand_dirty"}, "self", "shovel", "waste"),
    ("sand_dirty_red", "cube_all", {"all": "sand_dirty_red"}, "self", "shovel", "waste"),
    ("frozen_dirt", "cube_all", {"all": "frozen_dirt"}, "snowball", "shovel", "waste"),
    ("frozen_grass", "soil", {"top": "frozen_grass_top", "side": "frozen_grass_side", "bottom": "frozen_dirt"}, "snowball", "shovel", "waste"),
    ("frozen_planks", "cube_all", {"all": "frozen_planks"}, "snowball", "axe", "waste"),
    ("waste_planks", "cube_all", {"all": "waste_planks"}, "charcoal", "axe", "waste"),
    ("dirt", "cube_all", {"all": "dirt_swamp"}, "self", "shovel", "waste"),
    ("frozen_log", "column", {"end": "frozen_log_top", "side": "frozen_log"}, "snowball_2_4", "axe", "waste"),
    ("waste_log", "column", {"end": "waste_log_top", "side": "waste_log_side"}, "charcoal_2_4", "axe", "waste"),
    ("sellafield_bedrock", "cube_all", {"all": "sellafield_slaked"}, "none", "pickaxe", "waste"),
    ("ash_digamma", "cube_all", {"all": "ash_digamma"}, "self", "shovel", "waste"),
    ("block_smore", "column", {"end": "block_smore_top", "side": "block_smore_side"}, "self", "pickaxe", "deco_metal"),
]

TEXTURES = [
    "stone_gneiss_var", "gneiss_brick", "gneiss_tile", "gneiss_chiseled",
    "cmb_brick", "cmb_brick_reinforced",
    "meteor", "meteor_cobble", "meteor_crushed", "meteor_polished", "meteor_brick",
    "meteor_brick_mossy", "meteor_brick_cracked", "meteor_brick_chiseled",
    "meteor_pillar", "meteor_pillar_top",
    "brick_jungle", "brick_jungle_cracked", "brick_jungle_lava",
    "moon_turf", "tektite", "ore_tektite_osmiridium",
    "gravel_obsidian", "gravel_diamond", "stone_cracked",
    "deco_titanium", "deco_red_copper", "deco_tungsten", "deco_aluminium",
    "deco_steel", "deco_rusty_steel", "deco_lead", "deco_beryllium",
    "rbmk_top",
    "waste_grass_top", "waste_grass_side", "waste_earth_bottom",
    "waste_mycelium_top", "waste_mycelium_side",
    "burning_grass_top", "burning_grass_side",
    "dirt_dead", "dirt_oily", "sand_dirty", "sand_dirty_red",
    "frozen_dirt", "frozen_grass_top", "frozen_grass_side", "frozen_log", "frozen_log_top",
    "frozen_planks", "waste_planks", "dirt_swamp", "waste_log_side", "waste_log_top",
    "sellafield_slaked", "ash_digamma",
    "block_smore_top", "block_smore_side",
]

# A few original textures live in a subdirectory; the port keeps flat block texture names.
TEXTURE_SOURCES = {"rbmk_top": "rbmk/rbmk_top", "dirt_swamp": "dirt.swamp"}


RECIPES = {
    "gneiss_tile": ("shaped", ["CC", "CC"], {"C": {"item": "hbm:stone_gneiss"}}, "hbm:gneiss_tile", 4),
    "gneiss_brick": ("shaped", ["CC", "CC"], {"C": {"item": "hbm:gneiss_tile"}}, "hbm:gneiss_brick", 4),
    "gneiss_chiseled": ("shapeless", [{"item": "hbm:gneiss_tile"}], None, "hbm:gneiss_chiseled", 1),
    "meteor_polished": ("shaped", ["CC", "CC"], {"C": {"item": "hbm:block_meteor_broken"}}, "hbm:meteor_polished", 4),
    "meteor_pillar": ("shaped", ["C", "C"], {"C": {"item": "hbm:meteor_polished"}}, "hbm:meteor_pillar", 2),
    "meteor_brick": ("shaped", ["CC", "CC"], {"C": {"item": "hbm:meteor_polished"}}, "hbm:meteor_brick", 4),
    "meteor_brick_mossy": ("shaped", ["CCC", "CVC", "CCC"],
                           {"C": {"item": "hbm:meteor_brick"}, "V": {"item": "minecraft:vine"}},
                           "hbm:meteor_brick_mossy", 8),
    "meteor_brick_cracked": ("shaped", [" C ", "C C", " C "], {"C": {"item": "hbm:meteor_brick"}},
                             "hbm:meteor_brick_cracked", 6),
    "deco_rbmk": ("shaped", ["R"], {"R": {"item": "hbm:rbmk_blank"}}, "hbm:deco_rbmk", 8),
    "deco_rbmk_smooth": ("shaped", ["R"], {"R": {"item": "hbm:deco_rbmk"}}, "hbm:deco_rbmk_smooth", 1),
}


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(value, handle, ensure_ascii=False, indent=2)
        handle.write("\n")


def copy_textures():
    source = os.path.join(ORIGINAL, "textures", "blocks")
    target = os.path.join(ASSETS, "textures", "block")
    os.makedirs(target, exist_ok=True)
    for texture in TEXTURES:
        source_name = TEXTURE_SOURCES.get(texture, texture)
        for suffix in ("", ".mcmeta"):
            name = source_name + ".png" + suffix
            origin = os.path.join(source, name)
            target_name = texture + ".png" + suffix
            if os.path.exists(origin):
                shutil.copyfile(origin, os.path.join(target, target_name))
            elif not os.path.exists(os.path.join(source, source_name + ".png")):
                raise FileNotFoundError(origin)
    # block_meteor_broken uses meteor_crushed; block_meteor uses meteor, already copied by name.


def block_model(entry):
    block_id, kind, textures, _loot, _tag, _family = entry
    if kind == "cube_all":
        return {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": "hbm:block/" + textures["all"]},
        }
    if kind in ("column", "axis_column"):
        return {
            "parent": "minecraft:block/cube_column",
            "textures": {"end": "hbm:block/" + textures["end"], "side": "hbm:block/" + textures["side"]},
        }
    if kind == "soil":
        return {
            "parent": "minecraft:block/cube_bottom_top",
            "textures": {
                "top": "hbm:block/" + textures["top"],
                "side": "hbm:block/" + textures["side"],
                "bottom": "hbm:block/" + textures["bottom"],
            },
        }
    raise ValueError(kind)


def blockstate(entry):
    block_id, kind, _textures, _loot, _tag, _family = entry
    model = "hbm:block/" + block_id
    if kind == "axis_column":
        return {"variants": {
            "axis=x": {"model": model, "x": 90, "y": 90},
            "axis=y": {"model": model},
            "axis=z": {"model": model, "x": 90},
        }}
    return {"variants": {"": {"model": model}}}


def loot_table(entry):
    block_id, _kind, _textures, loot, _tag, _family = entry
    if loot == "none":
        return {"type": "minecraft:block", "pools": []}
    if loot == "self":
        item, count = "hbm:" + block_id, 1
        functions = []
    elif loot == "dirt":
        item, count = "minecraft:dirt", 1
        functions = []
    elif loot == "snowball":
        item, count = "minecraft:snowball", 1
        functions = []
    elif loot == "charcoal":
        item, count = "minecraft:charcoal", 1
        functions = []
    elif loot == "snowball_2_4":
        item, count = "minecraft:snowball", 1
        functions = [{
            "function": "minecraft:set_count",
            "count": {"type": "minecraft:uniform", "min": 2.0, "max": 4.0},
        }]
    elif loot == "charcoal_2_4":
        item, count = "minecraft:charcoal", 1
        functions = [{
            "function": "minecraft:set_count",
            "count": {"type": "minecraft:uniform", "min": 2.0, "max": 4.0},
        }]
    elif loot == "fragment_meteorite":
        item, count = "hbm:fragment_meteorite", 1
        functions = []
    elif loot == "fragment_meteorite_1_3":
        item, count = "hbm:fragment_meteorite", 1
        functions = [{
            "function": "minecraft:set_count",
            "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0},
        }]
    else:
        raise ValueError(loot)
    entry_json = {"type": "minecraft:item", "name": item}
    if functions:
        entry_json["functions"] = functions
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": count,
            "entries": [entry_json],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    }


def write_assets():
    for entry in BLOCKS:
        block_id = entry[0]
        write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), blockstate(entry))
        write_json(os.path.join(ASSETS, "models", "block", block_id + ".json"), block_model(entry))
        write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"), {"parent": "hbm:block/" + block_id})
        write_json(os.path.join(DATA, "hbm", "loot_tables", "blocks", block_id + ".json"), loot_table(entry))


def write_tags():
    tags = {"pickaxe": [], "shovel": [], "axe": []}
    for entry in BLOCKS:
        tags[entry[4]].append("hbm:" + entry[0])
    for name, values in tags.items():
        write_json(os.path.join(DATA, "hbm", "tags", "blocks", "deco_" + name + ".json"),
                   {"replace": False, "values": values})

    # One merge-safe line per vanilla tag points at the slice-local tag.
    pickaxe_path = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    with open(pickaxe_path, encoding="utf-8") as handle:
        pickaxe = json.load(handle)
    if "#hbm:deco_pickaxe" not in pickaxe["values"]:
        pickaxe["values"].append("#hbm:deco_pickaxe")
        write_json(pickaxe_path, pickaxe)
    for name in ("shovel", "axe"):
        path = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", name + ".json")
        write_json(path, {"replace": False, "values": ["#hbm:deco_" + name]})


def write_recipes():
    for recipe_id, recipe in RECIPES.items():
        if recipe[0] == "shaped":
            _kind, pattern, keys, result, count = recipe
            value = {
                "type": "minecraft:crafting_shaped",
                "pattern": pattern,
                "key": keys,
                "result": {"item": result, "count": count},
            }
        else:
            _kind, ingredients, _keys, result, count = recipe
            value = {
                "type": "minecraft:crafting_shapeless",
                "ingredients": ingredients,
                "result": {"item": result, "count": count},
            }
        write_json(os.path.join(DATA, "hbm", "recipes", recipe_id + ".json"), value)


def read_lang(name):
    values = {}
    with open(os.path.join(ORIGINAL, "lang", name), encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


def write_lang():
    locales = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
    english = read_lang("en_US.lang")
    fallbacks = {}
    for locale in locales:
        values = read_lang(locale + ".lang")
        fragment = {}
        missing = []
        for entry in BLOCKS:
            block_id = entry[0]
            key = "tile.dirt.swamp.name" if block_id == "dirt" else "tile." + block_id + ".name"
            value = values.get(key)
            if not value:
                value = english[key]
                missing.append(block_id)
            fragment["block.hbm." + block_id] = value
        fallbacks[locale] = missing
        write_json(os.path.join(ROOT, "merge", "deco", "lang_" + locale.lower() + ".json"), fragment)
    with open(os.path.join(ROOT, "merge", "deco", "lang_fallbacks.txt"), "w", encoding="utf-8", newline="\n") as handle:
        for locale, missing in fallbacks.items():
            handle.write("%s: %s\n" % (locale, ", ".join(missing) if missing else "-"))


def write_manifest():
    with open(os.path.join(ROOT, "merge", "deco", "block_manifest.tsv"), "w", encoding="utf-8", newline="\n") as handle:
        handle.write("id\tmodel\tloot\ttag\tfamily\n")
        for entry in BLOCKS:
            handle.write("%s\t%s\t%s\t%s\t%s\n" % (entry[0], entry[1], entry[3], entry[4], entry[5]))


if __name__ == "__main__":
    copy_textures()
    write_assets()
    write_tags()
    write_recipes()
    write_lang()
    write_manifest()
    print("deco assets: %d blocks" % len(BLOCKS))
