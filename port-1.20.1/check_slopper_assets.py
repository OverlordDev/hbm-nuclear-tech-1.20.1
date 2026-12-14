import os
import re

root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "hbm")
pkg = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "java", "com", "hbm", "port", "machine", "slopperradiolysis")

registration = open(os.path.join(pkg, "SlopperRadiolysisRegistration.java"), encoding="utf-8").read()
ids = set(re.findall(r'ITEMS\.register\("([a-z0-9_]+)"', registration))
pellets = open(os.path.join(pkg, "RtgPellets.java"), encoding="utf-8").read()
ids |= set(re.findall(r'"([a-z0-9_]+)"', pellets))
models = {f[:-5] for f in os.listdir(os.path.join(root, "models", "item")) if f.endswith(".json")}
print("registered item ids:", len(ids))
print("missing item models:", sorted(i for i in ids if i not in models))
textures = {f[:-4] for f in os.listdir(os.path.join(root, "textures", "item"))}
missing = []
for name in os.listdir(os.path.join(root, "models", "item")):
    if not any(name.startswith(prefix) for prefix in ("bedrock_ore", "pellet_rtg", "machine_")):
        continue
    model = open(os.path.join(root, "models", "item", name), encoding="utf-8").read()
    for tex in re.findall(r'"hbm:item/([a-z0-9_.]+)"', model):
        if tex not in textures:
            missing.append((name, tex))
print("missing textures:", missing)
