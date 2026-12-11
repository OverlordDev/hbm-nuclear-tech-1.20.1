"""Generates the textures, models, tags, recipes and lang fragments for the HBM parts chain port.

Run from the worktree root:  python merge/parts/generate_parts_assets.py
It is idempotent and only touches files owned by the parts feature.
"""
import io
import json
import os
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ORIG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
PORT = os.path.join(ROOT, "port-1.20.1")
PORT_ASSETS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm")
PORT_DATA = os.path.join(PORT, "src", "main", "resources", "data")
MERGE = os.path.join(ROOT, "merge", "parts")

# itemName, tagName, light, dark, molten, fineTexture, fineTinted, denseTexture, denseTinted
MATERIALS = [
    ("copper", "copper", 0xFDCA88, 0x601E0D, 0xC18336, "wire_copper", False, "wire_dense_copper", True),
    ("red_copper", "mingrade", 0xFFBA7D, 0xAF1700, 0xE44C0F, "wire_red_copper", False, "wire_dense_red_copper", True),
    ("steel", "steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A, "wire_fine_steel", True, None, False),
    ("lead", "lead", 0xA6A6B2, 0x03030F, 0x646470, "wire_fine_lead", True, None, False),
    ("aluminium", "aluminum", 0xFFFFFF, 0x344550, 0xD0B8EB, "wire_aluminium", False, None, False),
    ("tungsten", "tungsten", 0x868686, 0x000000, 0x977474, "wire_tungsten", False, "wire_dense_tungsten", True),
    ("titanium", "titanium", 0xF7F3F2, 0x4F4C4B, 0xA99E79, None, False, "wire_dense_titanium", True),
]
COMPONENTS = ["coil_copper", "coil_copper_torus", "coil_tungsten", "motor"]
LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
LANG_FILES = {"de_de": "de_DE.lang", "en_us": "en_US.lang", "fr_fr": "fr_FR.lang", "it_it": "it_IT.lang",
              "ja_jp": "ja_JP.lang", "pl_pl": "pl_PL.lang", "pt_br": "pt_BR.lang", "ru_ru": "ru_RU.lang",
              "uk_ua": "uk_UA.lang", "zh_cn": "zh_CN.lang"}


def ensure(path):
    os.makedirs(path, exist_ok=True)


def write_json(path, data):
    ensure(os.path.dirname(path))
    text = json.dumps(data, indent=2, ensure_ascii=False)
    with io.open(path, "w", encoding="utf-8", newline="\r\n") as f:
        f.write(text + "\n")


def read_lang(code):
    path = os.path.join(ORIG, "lang", LANG_FILES[code])
    values = {}
    with io.open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def item_model(name, texture):
    write_json(os.path.join(PORT_ASSETS, "models", "item", name + ".json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + texture}})


def copy_texture(name):
    src = os.path.join(ORIG, "textures", "items", name + ".png")
    dst = os.path.join(PORT_ASSETS, "textures", "item", name + ".png")
    ensure(os.path.dirname(dst))
    shutil.copyfile(src, dst)


def comp(color, shift):
    return (color >> shift) & 0xFF


def shift_component(lighter, darker, bound_light, bound_dark, component):
    interp = (float(component) - float(bound_light)) / (float(bound_dark) - float(bound_light))
    return float(lighter) + interp * (float(darker) - float(lighter))


def remap_pixel(pix, light, dark):
    a = (pix >> 24) & 0xFF
    r = (pix >> 16) & 0xFF
    g = (pix >> 8) & 0xFF
    b = pix & 0xFF
    nr = int(shift_component(comp(light, 16), comp(dark, 16), 0xFF, 0x50, r)) & 0xFF
    ng = int(shift_component(comp(light, 8), comp(dark, 8), 0xFF, 0x50, g)) & 0xFF
    nb = int(shift_component(comp(light, 0), comp(dark, 0), 0xFF, 0x50, b)) & 0xFF
    return (a << 24) | (nr << 16) | (ng << 8) | nb


def bake(source, target, light, dark):
    from PIL import Image
    src = os.path.join(ORIG, "textures", "items", source + ".png")
    image = Image.open(src).convert("RGBA")
    out = Image.new("RGBA", image.size)
    for x in range(image.size[0]):
        for y in range(image.size[1]):
            pix = image.getpixel((x, y))
            packed = (pix[3] << 24) | (pix[0] << 16) | (pix[1] << 8) | pix[2]
            result = remap_pixel(packed, light, dark)
            out.putpixel((x, y), ((result >> 16) & 0xFF, (result >> 8) & 0xFF, result & 0xFF, (result >> 24) & 0xFF))
    dst = os.path.join(PORT_ASSETS, "textures", "item", target + ".png")
    ensure(os.path.dirname(dst))
    out.save(dst)


def tag(name, values):
    write_json(os.path.join(PORT_DATA, "forge", "tags", "items", *name.split("/")) + ".json",
               {"replace": False, "values": values})


def recipe(name, pattern, keys, result, count=1):
    data = {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": keys,
        "result": {"item": "hbm:" + result, "count": count},
    }
    write_json(os.path.join(PORT_DATA, "hbm", "recipes", name + ".json"), data)


def tag_key(name):
    return {"tag": "forge:" + name}


def item_key(name):
    return {"item": "hbm:" + name}


def main():
    # wire textures: per-material overrides verbatim, everything else baked with the original remap
    for item_name, tag_name, light, dark, molten, fine, fine_tinted, dense, dense_tinted in MATERIALS:
        if fine:
            fine_source = os.path.join(ORIG, "textures", "items", fine + ".png")
            if os.path.exists(fine_source):
                # shipped override from 1.7.10 (unmodified)
                copy_texture(fine)
            else:
                bake("wire_fine", fine, light, dark)
            item_model("wire_fine_" + item_name, fine)
        if dense:
            bake("wire_dense", dense, light, dark)
            item_model("wire_dense_" + item_name, dense)
    for name in COMPONENTS:
        copy_texture(name)
        item_model(name, name)

    # Forge tags: generic shape tags plus the per-material ore dictionary equivalents
    fine_values = ["hbm:wire_fine_" + m[0] for m in MATERIALS if m[5]]
    dense_values = ["hbm:wire_dense_" + m[0] for m in MATERIALS if m[7]]
    tag("wires/fine", fine_values)
    tag("wires/dense", dense_values)
    for item_name, tag_name, light, dark, molten, fine, fine_tinted, dense, dense_tinted in MATERIALS:
        if fine:
            tag("wires/fine/" + tag_name, ["hbm:wire_fine_" + item_name])
        if dense:
            tag("wires/dense/" + tag_name, ["hbm:wire_dense_" + item_name])

    # coil_copper: 8 red copper fine wires around an iron or steel ingot (original loop over both ingots)
    for ingot in ["iron", "steel"]:
        recipe("coil_copper_from_" + ingot + "_ingot", ["WWW", "WIW", "WWW"],
               {"W": tag_key("wires/fine/mingrade"), "I": tag_key("ingots/" + ingot)}, "coil_copper")
        recipe("coil_tungsten_from_" + ingot + "_ingot", ["WWW", "WIW", "WWW"],
               {"W": tag_key("wires/fine/tungsten"), "I": tag_key("ingots/" + ingot)}, "coil_tungsten")
    # coil_copper_torus: 4 copper coils around a steel plate, two per craft
    recipe("coil_copper_torus_from_steel_plate", [" C ", "CPC", " C "],
           {"C": item_key("coil_copper"), "P": tag_key("plates/steel")}, "coil_copper_torus", 2)
    # motor: original steel variant, two per craft
    recipe("motor_from_steel_plate", [" R ", "ICI", " T "],
           {"R": tag_key("wires/fine/mingrade"), "I": tag_key("plates/steel"),
            "C": item_key("coil_copper"), "T": item_key("coil_copper_torus")}, "motor", 2)
    # 3x3 fine wire compression back into ingots, straight from CraftingManager
    for item_name, tag_name in [("copper", "copper"), ("red_copper", "mingrade"),
                                ("aluminium", "aluminum"), ("tungsten", "tungsten")]:
        recipe("ingot_" + item_name + "_from_wire_fine", ["###", "###", "###"],
               {"#": tag_key("wires/fine/" + tag_name)}, "ingot_" + item_name)

    # lang fragments
    en = read_lang("en_us")
    format_keys = {"fine": "item.wire_fine.name", "dense": "item.wire_dense.name",
                   "coil_copper": "item.coil_copper.name", "coil_copper_torus": "item.coil_copper_torus.name",
                   "coil_tungsten": "item.coil_tungsten.name", "motor": "item.motor.name"}
    mat_keys = {m[0]: "hbmmat." + m[1] for m in MATERIALS}
    for code in LOCALES:
        values = read_lang(code)
        out = {}
        for item_name, tag_name, light, dark, molten, fine, fine_tinted, dense, dense_tinted in MATERIALS:
            mat_name = values.get("hbmmat." + tag_name, en.get("hbmmat." + tag_name))
            en_mat_name = en.get("hbmmat." + tag_name)
            if fine:
                if format_keys["fine"] in values:
                    out["item.hbm.wire_fine_" + item_name] = values[format_keys["fine"]].replace("%s", mat_name)
                else:
                    out["item.hbm.wire_fine_" + item_name] = en[format_keys["fine"]].replace("%s", en_mat_name)
            if dense:
                if format_keys["dense"] in values:
                    out["item.hbm.wire_dense_" + item_name] = values[format_keys["dense"]].replace("%s", mat_name)
                else:
                    out["item.hbm.wire_dense_" + item_name] = en[format_keys["dense"]].replace("%s", en_mat_name)
        for name in COMPONENTS:
            out["item.hbm." + name] = values.get(format_keys[name], en[format_keys[name]])
        write_json(os.path.join(MERGE, "lang_" + code + ".json"), out)
    print("generated parts assets, tags, recipes and lang fragments")


if __name__ == "__main__":
    main()
