import json
import os

base = os.path.join("port-1.20.1", "src", "main", "resources")
# item suffix, Forge tag suffix (the original ore dictionary spelling)
materials = [
    ("iron", "iron"),
    ("steel", "steel"),
    ("copper", "copper"),
    ("titanium", "titanium"),
    ("aluminium", "aluminum"),
    ("tungsten", "tungsten"),
]


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(obj, handle, indent=2)
        handle.write("\n")


for item_suffix, _tag_suffix in materials:
    write(f"{base}/assets/hbm/models/item/plate_welded_{item_suffix}.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "hbm:item/plate_welded"},
    })
stale = f"{base}/assets/hbm/models/item/plate_welded_aluminum.json"
if os.path.exists(stale):
    os.remove(stale)

write(f"{base}/assets/hbm/blockstates/machine_arc_welder.json", {
    "variants": {
        f"facing={facing}": {"model": "hbm:block/machine_arc_welder"}
        for facing in ["north", "east", "south", "west"]
    },
})
write(f"{base}/assets/hbm/blockstates/machine_arc_welder_part.json", {
    "variants": {"": {"model": "minecraft:block/air"}},
})
write(f"{base}/assets/hbm/models/block/machine_arc_welder.json", {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "hbm:block/block_steel"},
})
write(f"{base}/assets/hbm/models/item/machine_arc_welder.json", {
    "parent": "hbm:block/machine_arc_welder",
})
write(f"{base}/data/hbm/loot_tables/blocks/machine_arc_welder.json", {
    "type": "minecraft:block",
    "pools": [{
        "rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "hbm:machine_arc_welder"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}],
    }],
})

write(f"{base}/data/forge/tags/items/plates/welded.json", {
    "replace": False,
    "values": [f"hbm:plate_welded_{item_suffix}" for item_suffix, _tag_suffix in materials],
})
for item_suffix, tag_suffix in materials:
    write(f"{base}/data/forge/tags/items/plates/welded/{tag_suffix}.json", {
        "replace": False,
        "values": [f"hbm:plate_welded_{item_suffix}"],
    })

print("welder assets written")
