"""Generates the port copy of the original wood_burner.obj.

The 1.7.10 renderer applies T(center) * R * T(-0.5), which is exactly the transform of a
1.20 block model rotated around the block centre, so the vertices are copied unchanged and
the blockstate performs the per-facing rotation. Only the missing material is added: the
original OBJ has no mtllib/usemtl at all and Forge's OBJ loader skips every mesh without a
material.

Run from the worktree root: python merge/woodburner/gen_obj.py
"""

import pathlib

SRC = pathlib.Path("src/main/resources/assets/hbm/models/machines/wood_burner.obj")
DST = pathlib.Path("port-1.20.1/src/main/resources/assets/hbm/models/machines/wood_burner.obj")
MTL = pathlib.Path("port-1.20.1/src/main/resources/assets/hbm/models/machines/wood_burner.mtl")

lines = SRC.read_text(encoding="ascii").splitlines()
header = []
for line in lines:
    if not line.startswith("#"):
        break
    header.append(line)

out = header + ["mtllib wood_burner.mtl", "usemtl wood_burner"]
out.extend(lines[len(header):])

DST.write_text("\n".join(out) + "\n", encoding="ascii", newline="\n")
MTL.write_text(
    "newmtl wood_burner\nKd 1.0 1.0 1.0\nmap_Kd hbm:models/machines/wood_burner\n",
    encoding="ascii", newline="\n")
print("wrote", DST, len(out), "lines")
print("wrote", MTL)
