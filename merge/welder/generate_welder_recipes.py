import json
import os

out_dir = os.path.join(
    "port-1.20.1", "src", "main", "resources", "data", "hbm", "recipes", "arc_welder")
os.makedirs(out_dir, exist_ok=True)

# Values transcribed from ArcWelderRecipes.registerDefaults. Only entries whose every item and
# fluid is ported are emitted; see merge/welder/NOTES.md for the skipped ones.
recipes = [
    ("motor", [("hbm:plate_steel", 2), ("hbm:wire_dense_red_copper", 2)], None,
     ("hbm:motor", 2), 100, 400),
    ("wire_dense_copper", [("hbm:wire_fine_copper", 8)], None,
     ("hbm:wire_dense_copper", 1), 100, 10_000),
    ("wire_dense_red_copper", [("hbm:wire_fine_red_copper", 8)], None,
     ("hbm:wire_dense_red_copper", 1), 100, 10_000),
    ("wire_dense_gold", [("hbm:wire_fine_gold", 8)], None,
     ("hbm:wire_dense_gold", 1), 100, 10_000),
    ("plate_welded_iron", [("hbm:plate_cast_iron", 2)], None,
     ("hbm:plate_welded_iron", 1), 100, 100),
    ("plate_welded_steel", [("hbm:plate_cast_steel", 2)], None,
     ("hbm:plate_welded_steel", 1), 100, 500),
    ("plate_welded_copper", [("hbm:plate_cast_copper", 2)], None,
     ("hbm:plate_welded_copper", 1), 200, 1_000),
    ("plate_welded_titanium", [("hbm:plate_cast_titanium", 2)], None,
     ("hbm:plate_welded_titanium", 1), 600, 50_000),
    ("plate_welded_aluminium", [("hbm:plate_cast_aluminium", 2)], None,
     ("hbm:plate_welded_aluminium", 1), 300, 10_000),
    ("plate_welded_tungsten", [("hbm:plate_cast_tungsten", 2)], ("OXYGEN", 1_000),
     ("hbm:plate_welded_tungsten", 1), 1_200, 250_000),
]

for name, inputs, fluid, output, duration, consumption in recipes:
    recipe = {
        "type": "hbm:arc_welder",
        "inputs": [
            {"ingredient": {"item": item_id}, "count": count}
            for item_id, count in inputs
        ],
    }
    if fluid is not None:
        recipe["fluid"] = {"fluid": fluid[0], "amount": fluid[1]}
    recipe["output"] = {"item": output[0], "count": output[1]}
    recipe["duration"] = duration
    recipe["consumption"] = consumption
    with open(os.path.join(out_dir, name + ".json"), "w", encoding="utf-8", newline="\n") as handle:
        json.dump(recipe, handle, indent=2)
        handle.write("\n")

print(f"{len(recipes)} arc welder recipes written")
