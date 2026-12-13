import io, json, os, shutil

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turrets\port-1.20.1\src\main\resources"
ASSETS = os.path.join(ROOT, "assets", "hbm")
DATA = os.path.join(ROOT, "data", "hbm")

TURRETS = ["turret_chekhov", "turret_friendly", "turret_jeremy", "turret_richard",
           "turret_howard", "turret_howard_damaged", "turret_maxwell"]

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")

def cube_model(texture, particle):
    return {
        "credit": "HBM turret base, ported; the original 3D turret model is replaced by this static block model (see merge/turrets/NOTES.md)",
        "textures": {"particle": particle, "all": texture},
        "elements": [
            {"from": [0, 0, 0], "to": [16, 6, 16],
             "faces": {f: {"texture": "#all"} for f in ["down", "up", "north", "south", "west", "east"]}},
            {"from": [2, 6, 2], "to": [14, 15, 14],
             "faces": {f: {"texture": "#all"} for f in ["up", "north", "south", "west", "east"]}},
            {"from": [7, 9, 14], "to": [9, 12, 16],
             "faces": {f: {"texture": "#all"} for f in ["up", "down", "north", "south", "west", "east"]}},
        ],
    }

write_json(os.path.join(ASSETS, "models", "block", "turret_steel.json"),
           cube_model("hbm:block/block_steel", "hbm:block/block_steel"))
write_json(os.path.join(ASSETS, "models", "block", "turret_rust.json"),
           cube_model("hbm:block/block_rust", "hbm:block/block_rust"))

for name in TURRETS:
    model = "hbm:block/turret_rust" if name == "turret_howard_damaged" else "hbm:block/turret_steel"
    variants = {}
    for facing, y in [("north", 0), ("east", 90), ("south", 180), ("west", 270)]:
        entry = {"model": model}
        if y:
            entry["y"] = y
        variants["facing=" + facing] = entry
    write_json(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})
    write_json(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": model})

    if name == "turret_howard_damaged":
        continue  # original getItemDropped returns null: no loot table, no drop

    write_json(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })

# slice-local pickaxe tag, referenced from the vanilla tag like every other slice
write_json(os.path.join(DATA, "tags", "blocks", "turret_mineable.json"), {
    "replace": False,
    "values": ["hbm:" + name for name in TURRETS],
})

# GUI textures of the original turret screens
src_gui = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turrets\src\main\resources\assets\hbm\textures\gui\weapon"
dst_gui = os.path.join(ASSETS, "textures", "gui", "weapon")
os.makedirs(dst_gui, exist_ok=True)
for tex in ["gui_turret_base.png", "gui_turret_friendly.png", "gui_turret_cannon.png",
            "gui_turret_richard.png", "gui_turret_howard.png", "gui_turret_maxwell.png"]:
    shutil.copyfile(os.path.join(src_gui, tex), os.path.join(dst_gui, tex))

print("assets written")
