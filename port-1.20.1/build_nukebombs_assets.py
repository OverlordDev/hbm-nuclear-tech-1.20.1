import io, json, os

ROOT = os.path.dirname(os.path.abspath(__file__))

bombs = {
    "nuke_gadget": "the_gadget",
    "nuke_boy": "lil_boy",
    "nuke_man": "fat_man",
    "nuke_mike": "ivy_mike",
}


def write(path, obj):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with io.open(full, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(obj, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


for bomb, texture in bombs.items():
    write("src/main/resources/assets/hbm/models/block/%s.json" % bomb, {
        "parent": "minecraft:block/cube_all",
        "render_type": "minecraft:cutout",
        "textures": {"all": "hbm:block/%s" % texture}
    })
    write("src/main/resources/assets/hbm/models/item/%s.json" % bomb, {
        "parent": "hbm:block/%s" % bomb
    })
    state = {}
    for facing, y in (("north", None), ("east", 90), ("south", 180), ("west", 270)):
        variant = {"model": "hbm:block/%s" % bomb}
        if y is not None:
            variant["y"] = y
        state[facing] = variant
    write("src/main/resources/assets/hbm/blockstates/%s.json" % bomb, {"variants": state})

components = ["early_explosive_lenses", "explosive_lenses", "gadget_wireing", "gadget_core",
              "boy_igniter", "boy_propellant", "boy_bullet", "boy_target", "boy_shielding",
              "man_igniter", "man_core", "mike_core", "mike_deut", "mike_cooling_unit"]
for item in components:
    write("src/main/resources/assets/hbm/models/item/%s.json" % item, {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "hbm:item/%s" % item}
    })

for bomb in bombs:
    write("src/main/resources/data/hbm/loot_tables/blocks/%s.json" % bomb, {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": "hbm:%s" % bomb}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]
        }]
    })

write("src/main/resources/data/hbm/tags/blocks/nukebombs_mineable.json", {
    "replace": False,
    "values": ["hbm:%s" % bomb for bomb in bombs]
})
print("written")
