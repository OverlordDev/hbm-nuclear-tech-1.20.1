"""Generates the compact launcher assets of the port slice from the original 1.7.10 files."""
import io
import json
import os
import shutil

root = r"C:/Users/negrozoido/AppData/Local/Temp/opencode/wt-compact"
project = os.path.join(root, "port-1.20.1")
orig_assets = os.path.join(root, "src", "main", "resources", "assets", "hbm", "textures")
assets = os.path.join(project, "src", "main", "resources", "assets", "hbm")
data = os.path.join(project, "src", "main", "resources", "data", "hbm")


def write_json(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(json.dumps(payload, indent=2) + "\n")


def copy_texture(source, target):
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(source, target)


copy_texture(os.path.join(orig_assets, "blocks", "compact_launcher.png"),
             os.path.join(assets, "textures", "block", "compact_launcher.png"))
copy_texture(os.path.join(orig_assets, "gui", "weapon", "gui_launch_table_small.png"),
             os.path.join(assets, "textures", "gui", "gui_launch_table_small.png"))

write_json(os.path.join(assets, "blockstates", "compact_launcher.json"), {
    "variants": {"": {"model": "hbm:block/compact_launcher"}}
})
write_json(os.path.join(assets, "models", "block", "compact_launcher.json"), {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "hbm:block/compact_launcher"}
})
write_json(os.path.join(assets, "models", "item", "compact_launcher.json"), {
    "parent": "hbm:block/compact_launcher"
})
write_json(os.path.join(assets, "blockstates", "compact_launcher_part.json"), {
    "variants": {"part=%d" % index: {"model": "hbm:block/compact_launcher_part"} for index in range(8)}
})
write_json(os.path.join(assets, "models", "block", "compact_launcher_part.json"), {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "hbm:block/block_steel"}
})
write_json(os.path.join(data, "loot_tables", "blocks", "compact_launcher.json"), {
    "type": "minecraft:block",
    "pools": [{
        "rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "hbm:compact_launcher"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]
    }]
})
write_json(os.path.join(data, "tags", "blocks", "compactlauncher_pickaxe.json"), {
    "replace": False,
    "values": ["hbm:compact_launcher", "hbm:compact_launcher_part"]
})
print("compact launcher assets written")
