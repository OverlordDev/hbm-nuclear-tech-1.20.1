"""Generates the deco2 block resources (textures, models, blockstates, item models, loot tables,
recipes, pickaxe tag entries) and the lang fragments for the second decorative-block wave.

Run from the worktree root:  python merge/deco2/generate_deco2.py
Idempotent: every file is rewritten from the tables below.
"""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "src/main/resources/assets/hbm"
PORT = ROOT / "port-1.20.1/src/main/resources"
ASSETS = PORT / "assets/hbm"
DATA = PORT / "data/hbm"
MERGE = ROOT / "merge/deco2"

# name -> (texture, kind, hardness, resistance, light, no_spawn)
# kind: cube | glass | translucent | pane_glass | pane_translucent | super | falling | marked | lamp
BLOCKS = {
    "asphalt": ("asphalt", "cube", 15.0, 120.0, 0, False),
    "asphalt_light": ("asphalt_light", "cube", 15.0, 120.0, 15, False),
    "reinforced_brick": ("reinforced_brick", "cube", 15.0, 300.0, 0, False),
    "reinforced_glass": ("reinforced_glass", "glass", 2.0, 25.0, 0, False),
    "reinforced_glass_pane": ("reinforced_glass_pane", "pane_glass", 2.0, 25.0, 0, False),
    "reinforced_light": ("reinforced_light", "cube", 15.0, 80.0, 15, False),
    "reinforced_sand": ("reinforced_sand", "cube", 15.0, 40.0, 0, False),
    "reinforced_lamp_off": ("reinforced_lamp_off", "lamp", 15.0, 80.0, 0, False),
    "reinforced_lamp_on": ("reinforced_lamp_on", "lamp", 15.0, 80.0, 15, False),
    "reinforced_laminate": ("reinforced_laminate", "translucent", 15.0, 300.0, 0, False),
    "reinforced_laminate_pane": ("reinforced_laminate_pane", "pane_translucent", 15.0, 300.0, 0, False),
    "concrete_asbestos": ("concrete_asbestos", "cube", 15.0, 150.0, 0, True),
    "concrete_rebar": ("concrete_rebar", "cube", 50.0, 240.0, 0, True),
    "concrete_super": ("concrete_super", "super", 150.0, 1000.0, 0, False),
    "concrete_super_broken": ("concrete_super_broken", "falling", 10.0, 20.0, 0, False),
    "brick_concrete_marked": ("brick_concrete_marked", "marked", 15.0, 160.0, 0, False),
    "brick_obsidian": ("brick_obsidian", "cube", 15.0, 120.0, 0, False),
    "brick_light": ("brick_light", "cube", 5.0, 20.0, 0, False),
    "brick_compound": ("brick_compound", "cube", 15.0, 400.0, 0, False),
    "ducrete_smooth": ("ducrete", "cube", 20.0, 500.0, 0, True),
    "ducrete": ("ducrete_tile", "cube", 20.0, 500.0, 0, True),
    "brick_ducrete": ("brick_ducrete", "cube", 15.0, 750.0, 0, True),
    "reinforced_ducrete": ("reinforced_ducrete", "cube", 20.0, 1000.0, 0, True),
}

# Original tile.<name>.name source names (ducrete_smooth shares its texture name with ducrete).
LANG_NAMES = list(BLOCKS.keys())
LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

RECIPES = [
    # id, shaped pattern, key map, result, count
    ("brick_light", ["FBF", "BFB", "FBF"], {"F": {"item": "minecraft:oak_fence"}, "B": {"item": "minecraft:bricks"}}, "brick_light", 4),
    ("reinforced_brick", ["FBF", "BFB", "FBF"], {"F": {"item": "minecraft:iron_bars"}, "B": {"item": "hbm:brick_concrete"}}, "reinforced_brick", 4),
    ("reinforced_glass", ["FBF", "BFB", "FBF"], {"F": {"item": "minecraft:iron_bars"}, "B": {"item": "minecraft:glass"}}, "reinforced_glass", 4),
    ("reinforced_glass_pane", ["   ", "GGG", "GGG"], {"G": {"item": "hbm:reinforced_glass"}}, "reinforced_glass_pane", 16),
    ("reinforced_laminate_pane", ["   ", "LLL", "LLL"], {"L": {"item": "hbm:reinforced_laminate"}}, "reinforced_laminate_pane", 16),
    ("reinforced_light", ["FFF", "FBF", "FFF"], {"F": {"item": "minecraft:iron_bars"}, "B": {"item": "minecraft:glowstone"}}, "reinforced_light", 1),
    ("reinforced_lamp_off", ["FFF", "FBF", "FFF"], {"F": {"item": "minecraft:iron_bars"}, "B": {"item": "minecraft:redstone_lamp"}}, "reinforced_lamp_off", 1),
    ("reinforced_sand", ["FBF", "BFB", "FBF"], {"F": {"item": "minecraft:iron_bars"}, "B": {"item": "minecraft:sandstone"}}, "reinforced_sand", 4),
    ("brick_obsidian", ["FBF", "BFB", "FBF"], {"F": {"item": "minecraft:iron_bars"}, "B": {"item": "minecraft:obsidian"}}, "brick_obsidian", 4),
    ("ducrete", ["DD", "DD"], {"D": {"item": "hbm:ducrete_smooth"}}, "ducrete", 4),
    ("brick_ducrete_from_smooth", ["CDC", "DLD", "CDC"], {"D": {"item": "hbm:ducrete_smooth"}, "C": {"item": "minecraft:clay_ball"}, "L": {"item": "hbm:plate_lead"}}, "brick_ducrete", 4),
    ("brick_ducrete_from_ducrete", ["CDC", "DLD", "CDC"], {"D": {"item": "hbm:ducrete"}, "C": {"item": "minecraft:clay_ball"}, "L": {"item": "hbm:plate_lead"}}, "brick_ducrete", 4),
    ("reinforced_ducrete", ["DSD", "SUS", "DSD"], {"D": {"item": "hbm:brick_ducrete"}, "S": {"item": "hbm:plate_steel"}, "U": {"item": "hbm:billet_u238"}}, "reinforced_ducrete", 4),
]

SHAPELESS = [
    ("asphalt_light", [{"item": "hbm:asphalt"}, {"item": "minecraft:glowstone_dust"}], "asphalt_light", 1),
    ("asphalt", [{"item": "hbm:asphalt_light"}], "asphalt", 1),
]

SILK_ONLY = {"reinforced_glass"}
NO_DROP = {"reinforced_glass_pane"}
DROP_OVERRIDE = {"reinforced_lamp_on": "hbm:reinforced_lamp_off"}


def write_json(path: Path, payload):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def cube_model(texture, render_type=None):
    model = {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + texture}}
    if render_type:
        model["render_type"] = render_type
    return model


def self_loot(name):
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    }


def silk_loot(name):
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [
                {"condition": "minecraft:survives_explosion"},
                {"condition": "minecraft:match_tool", "predicate": {"enchantments": [
                    {"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}},
            ],
        }],
    }


def pane_state(name):
    models = {
        "post": {"parent": "minecraft:block/iron_bars_post", "render_type": None},
        "post_ends": {"parent": "minecraft:block/iron_bars_post_ends", "render_type": None},
        "cap": {"parent": "minecraft:block/iron_bars_cap", "render_type": None},
        "cap_alt": {"parent": "minecraft:block/iron_bars_cap_alt", "render_type": None},
        "side": {"parent": "minecraft:block/iron_bars_side", "render_type": None},
        "side_alt": {"parent": "minecraft:block/iron_bars_side_alt", "render_type": None},
    }
    return models


def main():
    copied = []
    for name, (texture, kind, _, _, _, _) in BLOCKS.items():
        # textures
        for tex in [texture]:
            src = SRC / "textures/blocks" / (tex + ".png")
            dst = ASSETS / "textures/block" / (tex + ".png")
            if not src.is_file():
                raise SystemExit("missing original texture " + str(src))
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(src, dst)
            copied.append(tex)
        if kind.startswith("pane"):
            edge = texture + "_edge"
            src = SRC / "textures/blocks" / (edge + ".png")
            dst = ASSETS / "textures/block" / (edge + ".png")
            if not src.is_file():
                raise SystemExit("missing original texture " + str(src))
            shutil.copyfile(src, dst)
            copied.append(edge)
        if kind == "super":
            for stage in range(4):
                tex = "concrete_super_m" + str(stage)
                src = SRC / "textures/blocks" / (tex + ".png")
                dst = ASSETS / "textures/block" / (tex + ".png")
                if not src.is_file():
                    raise SystemExit("missing original texture " + str(src))
                shutil.copyfile(src, dst)
                copied.append(tex)

        model_dir = ASSETS / "models/block"
        item_dir = ASSETS / "models/item"
        state_dir = ASSETS / "blockstates"
        loot_dir = DATA / "loot_tables/blocks"

        if kind in ("cube", "glass", "translucent", "falling", "lamp"):
            render = {"glass": "minecraft:cutout", "translucent": "minecraft:translucent"}.get(kind)
            write_json(model_dir / (name + ".json"), cube_model(texture, render))
            write_json(state_dir / (name + ".json"), {"variants": {"": {"model": "hbm:block/" + name}}})
            write_json(item_dir / (name + ".json"), {"parent": "hbm:block/" + name})
        elif kind == "marked":
            write_json(model_dir / (name + ".json"), {
                "parent": "minecraft:block/cube_column",
                "textures": {"end": "hbm:block/brick_concrete", "side": "hbm:block/brick_concrete_marked"},
            })
            write_json(state_dir / (name + ".json"), {"variants": {"": {"model": "hbm:block/" + name}}})
            write_json(item_dir / (name + ".json"), {"parent": "hbm:block/" + name})
        elif kind == "super":
            write_json(model_dir / "concrete_super.json", cube_model("concrete_super"))
            for stage in range(4):
                write_json(model_dir / ("concrete_super_m" + str(stage) + ".json"),
                           cube_model("concrete_super_m" + str(stage)))
            variants = {}
            for damage in range(16):
                if damage <= 9:
                    model = "concrete_super"
                elif damage <= 11:
                    model = "concrete_super_m0"
                elif damage <= 13:
                    model = "concrete_super_m1"
                elif damage == 14:
                    model = "concrete_super_m2"
                else:
                    model = "concrete_super_m3"
                variants["damage=%d" % damage] = {"model": "hbm:block/" + model}
            write_json(state_dir / (name + ".json"), {"variants": variants})
            write_json(item_dir / (name + ".json"), {"parent": "hbm:block/concrete_super"})
        elif kind.startswith("pane"):
            render = "minecraft:cutout" if kind == "pane_glass" else "minecraft:translucent"
            edge = texture + "_edge"
            parents = {
                "post": ({"particle": "hbm:block/" + texture, "bars": "hbm:block/" + texture}, "minecraft:block/iron_bars_post"),
                "post_ends": ({"particle": "hbm:block/" + texture, "edge": "hbm:block/" + edge}, "minecraft:block/iron_bars_post_ends"),
                "cap": ({"particle": "hbm:block/" + texture, "bars": "hbm:block/" + texture, "edge": "hbm:block/" + edge}, "minecraft:block/iron_bars_cap"),
                "cap_alt": ({"particle": "hbm:block/" + texture, "bars": "hbm:block/" + texture, "edge": "hbm:block/" + edge}, "minecraft:block/iron_bars_cap_alt"),
                "side": ({"particle": "hbm:block/" + texture, "bars": "hbm:block/" + texture, "edge": "hbm:block/" + edge}, "minecraft:block/iron_bars_side"),
                "side_alt": ({"particle": "hbm:block/" + texture, "bars": "hbm:block/" + texture, "edge": "hbm:block/" + edge}, "minecraft:block/iron_bars_side_alt"),
            }
            for suffix, (textures, parent) in parents.items():
                write_json(model_dir / (name + "_" + suffix + ".json"), {
                    "parent": parent, "textures": textures, "render_type": render})
            multipart = [
                {"apply": {"model": "hbm:block/" + name + "_post_ends"}},
                {"apply": {"model": "hbm:block/" + name + "_post"},
                 "when": {"east": "false", "north": "false", "south": "false", "west": "false"}},
                {"apply": {"model": "hbm:block/" + name + "_cap"},
                 "when": {"east": "false", "north": "true", "south": "false", "west": "false"}},
                {"apply": {"model": "hbm:block/" + name + "_cap", "y": 90},
                 "when": {"east": "true", "north": "false", "south": "false", "west": "false"}},
                {"apply": {"model": "hbm:block/" + name + "_cap_alt"},
                 "when": {"east": "false", "north": "false", "south": "true", "west": "false"}},
                {"apply": {"model": "hbm:block/" + name + "_cap_alt", "y": 90},
                 "when": {"east": "false", "north": "false", "south": "false", "west": "true"}},
                {"apply": {"model": "hbm:block/" + name + "_side"}, "when": {"north": "true"}},
                {"apply": {"model": "hbm:block/" + name + "_side", "y": 90}, "when": {"east": "true"}},
                {"apply": {"model": "hbm:block/" + name + "_side_alt"}, "when": {"south": "true"}},
                {"apply": {"model": "hbm:block/" + name + "_side_alt", "y": 90}, "when": {"west": "true"}},
            ]
            write_json(state_dir / (name + ".json"), {"multipart": multipart})
            write_json(item_dir / (name + ".json"), {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": "hbm:block/" + texture},
            })
        else:
            raise SystemExit("unknown kind " + kind)

        # loot tables
        if name in SILK_ONLY:
            write_json(loot_dir / (name + ".json"), silk_loot(name))
        elif name in NO_DROP:
            write_json(loot_dir / (name + ".json"), {"type": "minecraft:block", "pools": []})
        elif name in DROP_OVERRIDE:
            write_json(loot_dir / (name + ".json"), {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{"type": "minecraft:item", "name": DROP_OVERRIDE[name]}],
                    "conditions": [{"condition": "minecraft:survives_explosion"}],
                }],
            })
        else:
            write_json(loot_dir / (name + ".json"), self_loot(name))

    # recipes
    recipe_dir = DATA / "recipes"
    for rid, pattern, keys, result, count in RECIPES:
        write_json(recipe_dir / (rid + ".json"), {
            "type": "minecraft:crafting_shaped",
            "pattern": pattern,
            "key": keys,
            "result": {"item": "hbm:" + result, "count": count},
        })
    for rid, ingredients, result, count in SHAPELESS:
        write_json(recipe_dir / (rid + ".json"), {
            "type": "minecraft:crafting_shapeless",
            "ingredients": ingredients,
            "result": {"item": "hbm:" + result, "count": count},
        })

    # pickaxe tag
    tag_path = PORT / "data/minecraft/tags/blocks/mineable/pickaxe.json"
    tag = json.loads(tag_path.read_text(encoding="utf-8"))
    values = tag["values"]
    for name in BLOCKS:
        entry = "hbm:" + name
        if entry not in values:
            values.append(entry)
    write_json(tag_path, tag)

    # lang fragments
    names = {}
    for locale in LOCALES:
        path = SRC / "lang" / (locale + ".lang")
        mapping = {}
        for line in path.read_text(encoding="utf-8").splitlines():
            if "=" not in line:
                continue
            key, value = line.split("=", 1)
            mapping[key.strip()] = value.strip()
        names[locale] = mapping
    fallback = names["en_us"]
    MERGE.mkdir(parents=True, exist_ok=True)
    for locale in LOCALES:
        fragment = {}
        for name in LANG_NAMES:
            legacy = "tile." + name + ".name"
            value = names[locale].get(legacy) or fallback.get(legacy)
            if value is None:
                raise SystemExit("no name for " + name + " in " + locale)
            fragment["block.hbm." + name] = value
        write_json(MERGE / ("lang_" + locale + ".json"), fragment)

    print("textures: " + str(len(set(copied))))
    print("blocks: " + str(len(BLOCKS)))
    print("recipes: " + str(len(RECIPES) + len(SHAPELESS)))
    print("tag entries: " + str(len(values)))


if __name__ == "__main__":
    main()
