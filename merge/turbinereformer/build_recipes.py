"""Write the nine original ReformingRecipes entries as hbm:reforming data-pack recipes."""
import json
import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turbinereformer\port-1.20.1\src\main\resources"
TARGET = os.path.join(ROOT, "data", "hbm", "recipes", "reforming")

# input -> ((fluid, amount) x3), exactly ReformingRecipes.registerDefaults().
RECIPES = {
    "heatingoil": ("HEATINGOIL", ("NAPHTHA", 50), ("PETROLEUM", 15), ("HYDROGEN", 10)),
    "naphtha": ("NAPHTHA", ("REFORMATE", 50), ("PETROLEUM", 15), ("HYDROGEN", 10)),
    "naphtha_crack": ("NAPHTHA_CRACK", ("REFORMATE", 50), ("AROMATICS", 10), ("HYDROGEN", 5)),
    "naphtha_coker": ("NAPHTHA_COKER", ("REFORMATE", 50), ("REFORMGAS", 10), ("HYDROGEN", 5)),
    "lightoil": ("LIGHTOIL", ("AROMATICS", 50), ("REFORMGAS", 10), ("HYDROGEN", 15)),
    "lightoil_crack": ("LIGHTOIL_CRACK", ("AROMATICS", 50), ("REFORMGAS", 5), ("HYDROGEN", 20)),
    "petroleum": ("PETROLEUM", ("UNSATURATEDS", 85), ("REFORMGAS", 10), ("HYDROGEN", 5)),
    "sourgas": ("SOURGAS", ("SULFURIC_ACID", 75), ("PETROLEUM", 10), ("HYDROGEN", 15)),
    "cholesterol": ("CHOLESTEROL", ("ESTRADIOL", 50), ("REFORMGAS", 35), ("HYDROGEN", 15)),
}

os.makedirs(TARGET, exist_ok=True)
for name, (inp, o1, o2, o3) in RECIPES.items():
    recipe = {
        "type": "hbm:reforming",
        "input": {"fluid": inp},
        "output1": {"fluid": o1[0], "amount": o1[1]},
        "output2": {"fluid": o2[0], "amount": o2[1]},
        "output3": {"fluid": o3[0], "amount": o3[1]},
    }
    with open(os.path.join(TARGET, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(recipe, f, indent=2)
        f.write("\n")
    print("wrote", name)
print(len(RECIPES), "recipes")
