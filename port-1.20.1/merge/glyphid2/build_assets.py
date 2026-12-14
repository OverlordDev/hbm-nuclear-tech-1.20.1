import json
import os

root = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-glyphid2\port-1.20.1\src\main\resources\assets\hbm"
data = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-glyphid2\port-1.20.1\src\main\resources\data\hbm"

blocks = {
    "glyphid_base": "glyphid_base",
    "glyphid_base_infested": "glyphid_base_infested",
    "glyphid_base_rad": "glyphid_base_rad",
    "glyphid_spawner": "glyphid_eggs_alt",
    "glyphid_spawner_infested": "glyphid_eggs_infested",
    "glyphid_spawner_rad": "glyphid_eggs_rad",
}

for name, texture in blocks.items():
    blockstate = {"variants": {"": {"model": f"hbm:block/{name}"}}}
    model = {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": f"hbm:block/{texture}"},
    }
    item_model = {"parent": f"hbm:block/{name}"}
    for sub, payload in (("blockstates", blockstate), ("models/block", model), ("models/item", item_model)):
        path = os.path.join(root, sub)
        os.makedirs(path, exist_ok=True)
        with open(os.path.join(path, name + ".json"), "w", encoding="utf-8", newline="\n") as handle:
            json.dump(payload, handle, indent=2)
            handle.write("\n")

print("wrote", len(blocks) * 3, "asset files")
