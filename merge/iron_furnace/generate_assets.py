"""Generate the 1.20.1 iron furnace resources from the original 1.7.10 assets.

The original RenderFurnaceIron renders three OBJ groups of
assets/hbm/models/machines/furnace_iron.obj:
    Main  - the furnace body
    Off   - the unlit firebox front
    On    - the lit firebox front (drawn fullbright on top of Main)

For 1.20.1 two Forge OBJ block models are produced instead:
    furnace_iron_off.obj = Main + Off
    furnace_iron_on.obj  = Main + On
Both keep the complete vertex/uv/normal pool of the source file so the face
indices stay valid; only the unused faces are dropped.  The original render
transform (glTranslated(x+.5,y,z+.5); glRotatef(angle); glTranslated(-.5,0,-.5))
is reproduced with the blockstate "y" rotation, which Forge applies around the
block centre for forge:obj models (Verified: ObjModel.addQuads consumes the
ModelState; BlockModelRotation X0_Yn uses Quaternionf.rotateYXZ(-n*deg, ...)).
JSON y = -glRotatef angle, so:
    SOUTH 0 deg -> y 0, WEST 90 -> y 90, NORTH 180 -> y 180, EAST 270 -> y 270.
"""

import json
import os
import shutil

WORKTREE = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-furnace"
SRC = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm")
DST = os.path.join(WORKTREE, "port-1.20.1", "src", "main", "resources", "assets", "hbm")

OBJ_SRC = os.path.join(SRC, "models", "machines", "furnace_iron.obj")
TEX_SRC = os.path.join(SRC, "textures", "models", "machines", "furnace_iron.png")
GUI_SRC = os.path.join(SRC, "textures", "gui", "processing", "gui_furnace_iron.png")


def parse_obj(path):
    verts, uvs, normals, groups = [], [], [], {}
    current = None
    with open(path, encoding="utf-8") as handle:
        for raw in handle:
            line = raw.strip()
            if line.startswith("v "):
                verts.append(line)
            elif line.startswith("vt "):
                uvs.append(line)
            elif line.startswith("vn "):
                normals.append(line)
            elif line.startswith("o "):
                current = line[2:].strip()
                groups[current] = []
            elif line.startswith("f "):
                groups[current].append(line)
    return verts, uvs, normals, groups


def write_obj(path, verts, uvs, normals, groups, wanted):
    out = ["mtllib furnace_iron.mtl"]
    out.extend(verts)
    out.extend(uvs)
    out.extend(normals)
    for name in wanted:
        out.append("o " + name)
        out.append("usemtl furnace")
        out.extend(groups[name])
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write("\n".join(out) + "\n")


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(data, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def block_model(name):
    return {
        "loader": "forge:obj",
        "model": "hbm:models/machines/" + name + ".obj",
        "flip_v": True,
        "automatic_culling": False,
        "emissive_ambient": False,
        "textures": {"particle": "hbm:block/furnace_iron"},
    }


def main():
    verts, uvs, normals, groups = parse_obj(OBJ_SRC)
    if sorted(groups) != ["Main", "Off", "On"]:
        raise SystemExit("unexpected OBJ groups: " + repr(sorted(groups)))

    machines = os.path.join(DST, "models", "machines")
    block_models = os.path.join(DST, "models", "block")
    blockstates = os.path.join(DST, "blockstates")
    item_models = os.path.join(DST, "models", "item")
    tex_block = os.path.join(DST, "textures", "block")
    tex_gui = os.path.join(DST, "textures", "gui", "processing")
    for path in (machines, block_models, blockstates, item_models, tex_block, tex_gui):
        os.makedirs(path, exist_ok=True)

    write_obj(os.path.join(machines, "furnace_iron_off.obj"), verts, uvs, normals, groups, ["Main", "Off"])
    write_obj(os.path.join(machines, "furnace_iron_on.obj"), verts, uvs, normals, groups, ["Main", "On"])

    with open(os.path.join(machines, "furnace_iron.mtl"), "w", encoding="utf-8", newline="\n") as handle:
        handle.write("newmtl furnace\nKd 1.0 1.0 1.0\nmap_Kd hbm:block/furnace_iron\n")

    # Straight copies of the original art; the block atlas can only address
    # textures/block, exactly like the ported blast furnace texture.
    shutil.copyfile(TEX_SRC, os.path.join(tex_block, "furnace_iron.png"))
    shutil.copyfile(GUI_SRC, os.path.join(tex_gui, "gui_furnace_iron.png"))

    write_json(os.path.join(block_models, "furnace_iron_off.json"), block_model("furnace_iron_off"))
    write_json(os.path.join(block_models, "furnace_iron_on.json"), block_model("furnace_iron_on"))

    variants = {}
    for facing, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for lit, model in ((False, "furnace_iron_off"), (True, "furnace_iron_on")):
            entry = {"model": "hbm:block/" + model}
            if y:
                entry["y"] = y
            variants["facing=%s,lit=%s" % (facing, "true" if lit else "false")] = entry
    write_json(os.path.join(blockstates, "furnace_iron.json"), {"variants": variants})
    write_json(os.path.join(blockstates, "furnace_iron_part.json"),
               {"variants": {"": {"model": "minecraft:block/air"}}})

    write_json(os.path.join(item_models, "furnace_iron.json"), {
        "parent": "hbm:block/furnace_iron_off",
        "display": {
            "gui": {"rotation": [20, 45, 0], "translation": [0, -6, 0], "scale": [0.4, 0.4, 0.4]},
            "ground": {"scale": [0.25, 0.25, 0.25]},
            "fixed": {"scale": [0.25, 0.25, 0.25]},
        },
    })

    print("wrote OBJ/models/blockstates/item model/texture copies under " + DST)


if __name__ == "__main__":
    main()
