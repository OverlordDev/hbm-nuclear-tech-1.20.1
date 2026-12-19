"""Ports the 1.7.10 OBJ-rendered decorative blocks that were still plain cubes: the steel beam, the steel barrel body
and the two small power pylons. Usage: python port_static_obj_blocks.py <repo root> [output root]

The original renderers translated the centred OBJ to (x + 0.5, y, z + 0.5); the vertices are shifted the same way so
that forge:obj draws them in block space. Only the wanted group's faces are kept."""
import json, os, shutil, sys

repo = sys.argv[1]
out = sys.argv[2] if len(sys.argv) > 2 else repo
SRC = os.path.join(repo, "src/main/resources/assets/hbm")
DST = os.path.join(out, "port-1.20.1/src/main/resources/assets/hbm")


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def shifted_obj(src, group, mtl_name, material):
    """All v/vt/vn lines, shifted +0.5 in x and z; faces only for the wanted group."""
    lines = []
    current = None
    for raw in open(src, encoding="utf-8"):
        line = raw.rstrip("\n")
        if line.startswith(("o ", "g ")):
            current = line.split()[1]
            if current == group:
                lines.append("o " + group)
                lines.append("usemtl " + material)
            continue
        if line.startswith("v "):
            x, y, z = map(float, line.split()[1:4])
            lines.append("v %.6f %.6f %.6f" % (x + 0.5, y, z + 0.5))
        elif line.startswith(("vt ", "vn ")):
            lines.append(line)
        elif line.startswith("f ") and current == group:
            lines.append(line)
        elif line.startswith("s ") and current == group:
            lines.append(line)
    return "\n".join(lines) + "\n"


def model(name, obj, texture):
    mtl = "hbm_" + name
    write(os.path.join(DST, "models/blocks/%s.mtl" % name), "newmtl %s\nKd 1 1 1\nmap_Kd hbm:block/%s\n" % (mtl, texture))
    write(os.path.join(DST, "models/block/%s.json" % name), json.dumps({
        "parent": "minecraft:block/block",
        "loader": "forge:obj",
        "model": "hbm:models/blocks/%s.obj" % name,
        "mtl_override": "hbm:models/blocks/%s.mtl" % name,
        "flip_v": True,
        "automatic_culling": False,
        "render_type": "minecraft:cutout",
        "textures": {"particle": "hbm:block/" + texture},
    }, indent=2) + "\n")
    return mtl


def make(name, src, group, texture):
    mtl = model(name, src, texture)
    write(os.path.join(DST, "models/blocks/%s.obj" % name), shifted_obj(os.path.join(SRC, src), group, mtl, mtl))


make("steel_beam", "models/blocks/beam.obj", "Cube_Cube.001", "steel_beam")
make("barrel_steel", "models/blocks/barrel.obj", "Barrel", "barrel_steel")
make("red_pylon", "models/network/pylon.obj", "Pylon", "pylon")
make("red_pylon_steel", "models/network/pylon.obj", "Pylon_steel", "pylon_steel")

for tex in ("pylon", "pylon_steel"):
    shutil.copyfile(os.path.join(SRC, "textures/models/network/%s.png" % tex), os.path.join(DST, "textures/block/%s.png" % tex))

# The small pylon is a five-cell column of one block; only the core cell draws the model.
for name in ("red_pylon", "red_pylon_steel"):
    write(os.path.join(DST, "blockstates/%s.json" % name), json.dumps(
        {"multipart": [{"when": {"part": "0"}, "apply": {"model": "hbm:block/" + name}}]}, indent=2) + "\n")
    s, t = 0.17, -6.2
    hand = {"rotation": [0, 45, 0], "translation": [0, -1.5, 0], "scale": [0.1, 0.1, 0.1]}
    write(os.path.join(DST, "models/item/%s.json" % name), json.dumps({
        "parent": "hbm:block/" + name,
        "display": {
            "gui": {"rotation": [20, 45, 0], "translation": [0, t, 0], "scale": [s, s, s]},
            "ground": {"translation": [0, 3, 0], "scale": [0.08, 0.08, 0.08]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, -4, 0], "scale": [0.12, 0.12, 0.12]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.09, 0.09, 0.09]},
            "firstperson_righthand": hand,
            "firstperson_lefthand": dict(hand, rotation=[0, 225, 0]),
        }}, indent=2) + "\n")

# Machines whose item models had no hand transforms and showed at full block-model size in the hand.
for name, ratio_fp, ratio_tp in (("furnace_steel", 0.115, 0.108), ("machine_blast_furnace", 0.077, 0.072)):
    path = os.path.join(DST, "models/item/%s.json" % name)
    data = json.load(open(path, encoding="utf-8"))
    disp = data["display"]
    gui_y = disp["gui"]["translation"][1]
    disp["thirdperson_righthand"] = {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [ratio_tp] * 3}
    disp["thirdperson_lefthand"] = {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [ratio_tp] * 3}
    disp["firstperson_righthand"] = {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [ratio_fp] * 3}
    disp["firstperson_lefthand"] = {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [ratio_fp] * 3}
    write(path, json.dumps(data, indent=2) + "\n")
