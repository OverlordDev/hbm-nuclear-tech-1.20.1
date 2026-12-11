"""Generates the port copy of the original sawmill.obj.

The 1.7.10 renderer draws the model at (x + 0.5, y, z + 0.5) around the core block, while a
1.20 block model is drawn at the block corner. The vertices are therefore shifted by half a
block in X and Z; geometry, UVs and normals are untouched. The original OBJ has no material,
so the Forge OBJ loader would skip every mesh - a material library with the original texture
is added, exactly like the existing furnace_steel/firebox models of the port.

Run from the worktree root: python merge/sawmill/gen_obj.py
"""

import pathlib

SRC = pathlib.Path("src/main/resources/assets/hbm/models/machines/sawmill.obj")
DST = pathlib.Path("port-1.20.1/src/main/resources/assets/hbm/models/machines/sawmill.obj")

lines = SRC.read_text(encoding="ascii").splitlines()
header = []
for line in lines:
    if not line.startswith("#"):
        break
    header.append(line)

out = header + ["mtllib sawmill.mtl", "usemtl sawmill"]
for line in lines[len(header):]:
    if line.startswith("v "):
        parts = line.split()
        if len(parts) == 4:
            out.append("v %.6f %.6f %.6f" % (float(parts[1]) + 0.5, float(parts[2]), float(parts[3]) + 0.5))
            continue
    out.append(line)

DST.write_text("\n".join(out) + "\n", encoding="ascii", newline="\n")
print("wrote", DST, len(out), "lines")
