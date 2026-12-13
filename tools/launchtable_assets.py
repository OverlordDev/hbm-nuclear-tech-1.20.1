import json
import os
import shutil

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-launchtable"
PORT = os.path.join(ROOT, "port-1.20.1")
ORIG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
ASSETS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(PORT, "src", "main", "resources", "data", "hbm")

# 1. textures (original files, unchanged)
shutil.copyfile(os.path.join(ORIG, "textures", "blocks", "launch_table.png"),
                os.path.join(ASSETS, "textures", "block", "launch_table.png"))
shutil.copyfile(os.path.join(ORIG, "textures", "gui", "weapon", "gui_launch_table.png"),
                os.path.join(ASSETS, "textures", "gui", "gui_launch_table.png"))

# 2. blockstates / models
def dump(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(obj, handle, indent=2)
        handle.write("\n")

facings = ["north", "east", "south", "west"]
dump(os.path.join(ASSETS, "blockstates", "launch_table.json"), {
    "variants": {f"facing={facing}": {"model": "hbm:block/launch_table"} for facing in facings}
})
dump(os.path.join(ASSETS, "models", "block", "launch_table.json"), {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "hbm:block/launch_table"}
})
dump(os.path.join(ASSETS, "models", "item", "launch_table.json"), {"parent": "hbm:block/launch_table"})

dump(os.path.join(ASSETS, "models", "block", "launch_table_part.json"), {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "hbm:block/block_steel"}
})
dump(os.path.join(ASSETS, "blockstates", "launch_table_part.json"), {
    "variants": {f"part={index}": {"model": "hbm:block/launch_table_part"} for index in range(81)}
})

# 3. loot table
dump(os.path.join(DATA, "loot_tables", "blocks", "launch_table.json"), {
    "type": "minecraft:block",
    "pools": [{
        "rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "hbm:launch_table"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]
    }]
})

# 4. slice-local pickaxe tag
dump(os.path.join(DATA, "tags", "blocks", "launchtable_pickaxe.json"), {
    "replace": False,
    "values": ["hbm:launch_table", "hbm:launch_table_part"]
})

print("assets written")
