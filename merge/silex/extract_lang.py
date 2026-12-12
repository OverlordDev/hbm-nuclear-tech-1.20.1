import io, os, json, glob

src = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-silex\src\main\resources\assets\hbm\lang"
out = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-silex\merge\silex\raw_lang.json"
os.makedirs(os.path.dirname(out), exist_ok=True)

keys = ["tile.machine_fel.name", "tile.machine_silex.name",
        "container.machineFEL", "container.machineSILEX"]
for n in ["co2", "bismuth", "cmb", "dnt", "digamma"]:
    keys.append("item.laser_crystal_%s.name" % n)
    keys.append("item.laser_crystal_%s.desc" % n)
for w in ["ir", "visible", "uv", "gamma", "drx"]:
    keys.append("wavelengths.name.%s" % w)
    keys.append("wavelengths.waveRange.%s" % w)

data = {}
for path in sorted(glob.glob(os.path.join(src, "*.lang"))):
    code = os.path.splitext(os.path.basename(path))[0]
    values = {}
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if "=" not in line or line.lstrip().startswith("#"):
                continue
            k, v = line.split("=", 1)
            if k in keys:
                values[k] = v
    data[code] = values

with io.open(out, "w", encoding="utf-8") as handle:
    json.dump(data, handle, ensure_ascii=False, indent=1)
print(sorted(data.keys()))
for code in sorted(data):
    print(code, len(data[code]))
