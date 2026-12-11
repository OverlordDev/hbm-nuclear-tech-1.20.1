import os

SRC = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-oven\src\main\resources\assets\hbm\models\machines\heating_oven.obj"
OUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-oven\port-1.20.1\src\main\resources\assets\hbm\models\machines"

vertices, texcoords, normals = [], [], []
groups = {}
order = []
current = None
with open(SRC, encoding="utf-8") as f:
    for line in f:
        line = line.strip()
        if line.startswith("v "):
            x, y, z = (float(v) for v in line.split()[1:4])
            # Bake the original renderer: rotate -90 around Y, then translate +0.5 in X/Z.
            vertices.append((-z + 0.5, y, x + 0.5))
        elif line.startswith("vt "):
            texcoords.append(line[3:])
        elif line.startswith("vn "):
            x, y, z = (float(v) for v in line.split()[1:4])
            normals.append((-z, y, x))
        elif line.startswith("o "):
            current = line[2:].strip()
            groups[current] = []
            order.append(current)
        elif line.startswith("f ") and current is not None:
            groups[current].append(line[2:])

print("groups:", [(g, len(groups[g])) for g in order])
print("v/vt/vn:", len(vertices), len(texcoords), len(normals))


def write(name, selected, mtl):
    with open(os.path.join(OUT, name), "w", encoding="utf-8", newline="\n") as f:
        f.write("# Generated from heating_oven.obj; geometry is the original, baked with the\n")
        f.write("# transform of the original TileEntitySpecialRenderer (rotate -90 around Y, translate +0.5 in X/Z).\n")
        f.write("mtllib %s\n" % mtl)
        for x, y, z in vertices:
            f.write("v %.6f %.6f %.6f\n" % (x, y, z))
        for t in texcoords:
            f.write("vt %s\n" % t)
        for x, y, z in normals:
            f.write("vn %.6f %.6f %.6f\n" % (x, y, z))
        for g in selected:
            f.write("o %s\n" % g)
            f.write("usemtl %s\n" % mtl[:-4])
            for face in groups[g]:
                f.write("f %s\n" % face)


write("heating_oven_off.obj", ["Main", "Door", "Inner"], "heating_oven.mtl")
write("heating_oven_on.obj", ["Main", "Door", "InnerBurning"], "heating_oven.mtl")
write("ashpit.obj", ["Main", "Door", "Inner"], "ashpit.mtl")

with open(os.path.join(OUT, "heating_oven.mtl"), "w", encoding="utf-8", newline="\n") as f:
    f.write("newmtl heating_oven\nKd 1.0 1.0 1.0\nmap_Kd hbm:models/machines/heating_oven\n")
with open(os.path.join(OUT, "ashpit.mtl"), "w", encoding="utf-8", newline="\n") as f:
    f.write("newmtl ashpit\nKd 1.0 1.0 1.0\nmap_Kd hbm:models/machines/ashpit\n")
print("written")
