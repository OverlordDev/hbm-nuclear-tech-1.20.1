"""Generates the Centrifuge port resources that are derived from the original 1.7.10 assets.

Run from the worktree root: python merge/centrifuge/gen_assets.py

* centrifuge.obj: the original geometry, copied unchanged except that +0.5 is baked into the
  X/Z coordinates. The original TileEntitySpecialRenderer translates to the block centre before
  rendering, which a 1.20 block model does not do (models are block-corner relative).
* centrifuge.mtl: the original OBJ has no mtllib/usemtl at all and Forge's OBJ loader skips
  every mesh without a material, so the minimal material binding is added.
* textures and the loop sound are copied byte-for-byte.
* lang_<code>.json fragments for all ten port locales.
"""

import json
import pathlib
import shutil

ROOT = pathlib.Path(".")
PORT = ROOT / "port-1.20.1" / "src" / "main" / "resources"
ASSETS = PORT / "assets" / "hbm"
ORIGINAL = ROOT / "src" / "main" / "resources" / "assets" / "hbm"
MERGE = ROOT / "merge" / "centrifuge"

CODES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIGINAL_CODES = {
    "de_de": "de_DE", "en_us": "en_US", "fr_fr": "fr_FR", "it_it": "it_IT", "ja_jp": "ja_JP",
    "pl_pl": "pl_PL", "pt_br": "pt_BR", "ru_ru": "ru_RU", "uk_ua": "uk_UA", "zh_cn": "zh_CN",
}
KEYS = {
    "block.hbm.machine_centrifuge": "tile.machine_centrifuge.name",
    "container.hbm.centrifuge": "container.centrifuge",
}


def read_lang(code):
    path = ORIGINAL / "lang" / (code + ".lang")
    values = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if "=" in line:
            key, value = line.split("=", 1)
            values[key] = value
    return values


def generate_obj():
    source = ORIGINAL / "models" / "machines" / "centrifuge.obj"
    lines = source.read_text(encoding="ascii").splitlines()
    header = []
    for line in lines:
        if not line.startswith("#"):
            break
        header.append(line)

    out = header + ["mtllib centrifuge.mtl", "usemtl centrifuge"]
    for line in lines[len(header):]:
        if line.startswith("v "):
            parts = line.split()
            x = float(parts[1]) + 0.5
            y = float(parts[2])
            z = float(parts[3]) + 0.5
            out.append(f"v {x:.6f} {y:.6f} {z:.6f}")
        else:
            out.append(line)

    target = ASSETS / "models" / "machines" / "centrifuge.obj"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text("\n".join(out) + "\n", encoding="ascii", newline="\n")
    (target.parent / "centrifuge.mtl").write_text(
        "newmtl centrifuge\nKd 1.0 1.0 1.0\nmap_Kd hbm:models/machines/centrifuge\n",
        encoding="ascii", newline="\n")
    print("wrote", target, len(out), "lines")


def copy_textures():
    copies = [
        ("textures/models/machines/centrifuge.png", "textures/models/machines/centrifuge.png"),
        ("textures/gui/processing/gui_centrifuge.png", "textures/gui/processing/gui_centrifuge.png"),
        ("sounds/block/centrifugeOperate.ogg", "sounds/block/centrifuge_operate.ogg"),
    ]
    for source, target in copies:
        destination = ASSETS / target
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(ORIGINAL / source, destination)
        print("copied", destination)


def generate_lang():
    MERGE.mkdir(parents=True, exist_ok=True)
    english = read_lang("en_US")
    for code in CODES:
        values = read_lang(ORIGINAL_CODES[code])
        fragment = {}
        for port_key, original_key in KEYS.items():
            fragment[port_key] = values.get(original_key, english[original_key])
        path = MERGE / ("lang_" + code + ".json")
        path.write_text(json.dumps(fragment, ensure_ascii=False, indent=2) + "\n",
                        encoding="utf-8", newline="\n")
        print("wrote", path)


if __name__ == "__main__":
    generate_obj()
    copy_textures()
    generate_lang()
