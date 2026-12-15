#!/usr/bin/env python3
"""Build exotic1 assets: baked/copy textures, item models, forge tags, lang fragments, recipes.

Textures follow the 1.7.10 ItemAutogen pipeline (RGBMutatorInterpolatedComponentRemap
0xFFFFFF -> solidColorLight, 0x505050 -> solidColorDark, then moltenColor tint at runtime):
override sprites are copied byte-identically (untinted), generated sprites are baked per
material from wire_dense.png / wire_fine.png. Cast/welded plates reuse the shared
byte-identical plate_cast.png / plate_welded.png already in the port (molten tint only,
matching Parts2/WeldedPlate slices). Validates the bake against the existing port
wire_dense_copper.png pixel-for-pixel.
"""
import hashlib
import json
import pathlib
import shutil

from PIL import Image

WT = pathlib.Path(__file__).resolve().parents[3]
PORT = WT / "port-1.20.1"
ORIG_ITEMS = WT / "src/main/resources/assets/hbm/textures/items"
ORIG_LANG = WT / "src/main/resources/assets/hbm/lang"
RES = PORT / "src/main/resources"
TEX = RES / "assets/hbm/textures/item"
MODELS = RES / "assets/hbm/models/item"
TAGS = RES / "data/forge/tags/items"
RECIPES = RES / "data/hbm/recipes"
FRAGMENTS = WT / "port-1.20.1/merge/exotic1"

# stem, tagName, langMat, light, dark, molten, fine, dense, cast, welded, fineOverride
MATERIALS = [
    ("carbon", "carbon", "carbon", 0x363636, 0x030303, 0x404040, True, False, False, False, "wire_carbon"),
    ("schrabidium", "schrabidium", "schrabidium", 0x32FFFF, 0x005C5C, 0x32FFFF, True, True, True, False, "wire_schrabidium"),
    ("schrabidate", "schrabidate", "schrabidate", 0x77C0D7, 0x39005E, 0x6589B4, False, True, True, False, None),
    ("neodymium", "neodymium", "neodymium", 0xE6E6B6, 0x1C1C00, 0x8F8F5F, False, True, False, False, None),
    ("niobium", "niobium", "niobium", 0xB76EC9, 0x2F2D42, 0xD576B1, False, True, False, False, None),
    ("zirconium", "zirconium", "zirconium", 0xE3DCBE, 0x3E3719, 0xADA688, True, False, True, True, None),
    ("osmiridium", "osmiridium", "osmiridium", 0xDBE3EF, 0x7891BE, 0xACBDD9, False, False, True, True, None),
    ("dura_steel", "durasteel", "durasteel", 0x82A59C, 0x06281E, 0x42665C, False, False, True, False, None),
    ("desh", "desh", "workersalloy", 0xFF6D6D, 0x720000, 0xF22929, False, False, True, False, None),
    ("starmetal", "starmetal", "starmetal", 0xCCCCEA, 0x11111A, 0xA5A5D3, False, True, True, False, None),
    ("ferrouranium", "ferrouranium", "ferrouranium", 0xB7B7C9, 0x101022, 0x6B6B8B, False, False, True, False, None),
    ("tcalloy", "tcalloy", "tcalloy", 0xD4D6D6, 0x323D3D, 0x9CA6A6, False, False, True, True, None),
    ("cdalloy", "cdalloy", "cdalloy", 0xF7DF8F, 0x604308, 0xFBD368, False, False, True, True, None),
    ("bismuth_bronze", "bismuthbronze", "bismuthbronze", 0xE19A69, 0x485353, 0x987D65, False, False, True, False, None),
    ("arsenic_bronze", "arsenicbronze", "arsenicbronze", 0xDB9462, 0x203331, 0x77644D, False, False, True, False, None),
    ("bscco", "bscco", "bscco", 0x767BF1, 0x000000, 0x5E62C0, False, True, False, False, None),
    ("magnetized_tungsten", "magnetizedtungsten", "magnetizedtungsten", 0x22A2A2, 0x0F0F0F, 0x22A2A2, True, True, False, False, "wire_magnetized_tungsten"),
    ("combine_steel", "cmbsteel", "cmbsteel", 0x6F6FB4, 0x000011, 0x6F6FB4, False, False, True, True, None),
    ("dineutronium", "dineutronium", "dineutronium", 0x7582B9, 0x16000E, 0x455289, False, True, False, False, None),
    ("weaponsteel", "weaponsteel", "weaponsteel", 0xA0A0A0, 0x000000, 0x808080, False, False, True, False, None),
    ("saturnite", "saturnite", "saturnite", 0x3AC4DA, 0x09282C, 0x30A4B7, False, False, True, False, None),
]
LOCALES = ["de_DE", "en_US", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


def sha(path):
    return hashlib.sha256(pathlib.Path(path).read_bytes()).hexdigest()


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def bake(src_name, light, dark, dest):
    src = Image.open(ORIG_ITEMS / src_name).convert("RGBA")
    lt = ((light >> 16) & 0xFF, (light >> 8) & 0xFF, light & 0xFF)
    dk = ((dark >> 16) & 0xFF, (dark >> 8) & 0xFF, dark & 0xFF)
    out = Image.new("RGBA", src.size)
    for x in range(src.width):
        for y in range(src.height):
            r, g, b, a = src.getpixel((x, y))
            px = []
            for c, lo, hi in ((r, lt[0], dk[0]), (g, lt[1], dk[1]), (b, lt[2], dk[2])):
                t = (c - 255) / (80 - 255)
                px.append(int(lo + t * (hi - lo)) & 0xFF)
            out.putpixel((x, y), (px[0], px[1], px[2], a))
    out.save(dest)
    return dest


def items_of(mat):
    stem, tag, _lang, _l, _d, _m, fine, dense, cast, welded, override = mat
    result = []
    if fine:
        result.append((f"wire_fine_{stem}", override or f"wire_fine_{stem}", "wire_fine"))
    if dense:
        result.append((f"wire_dense_{stem}", f"wire_dense_{stem}", "wire_dense"))
    if cast:
        result.append((f"plate_cast_{stem}", "plate_cast", "plate_cast"))
    if welded:
        result.append((f"plate_welded_{stem}", "plate_welded", "plate_welded"))
    return result


def tag_file(rel, values):
    write_json(TAGS / rel, {"replace": False, "values": values})


def append_tag(rel, new_values):
    path = TAGS / rel
    data = json.loads(path.read_text(encoding="utf-8-sig"))
    for value in new_values:
        if value not in data["values"]:
            data["values"].append(value)
    write_json(path, data)


def parse_lang(name):
    values = {}
    for line in (ORIG_LANG / name).read_text(encoding="utf-8-sig", errors="replace").splitlines():
        if "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def main():
    # Validate bake against the existing port sprite (copper dense from Parts slice).
    check = pathlib.Path("bake_check.png")
    bake("wire_dense.png", 0xFDCA88, 0x601E0D, check)
    assert list(Image.open(check).convert("RGBA").getdata()) == list(Image.open(TEX / "wire_dense_copper.png").convert("RGBA").getdata()), "bake mismatch"
    check.unlink()
    for shared in ("plate_cast.png", "plate_welded.png", "wire_fine.png", "wire_dense.png"):
        assert sha(ORIG_ITEMS / shared) == sha(TEX / shared), shared

    fine_ids, dense_ids, cast_ids, welded_ids = [], [], [], []
    for mat in MATERIALS:
        stem, tag, _lang, light, dark, _molten, fine, dense, cast, welded, override = mat
        if fine and override:
            shutil.copyfile(ORIG_ITEMS / f"{override}.png", TEX / f"{override}.png")
            print(f"copy  {override}.png sha256={sha(TEX / f'{override}.png')}")
        if fine and not override:
            bake("wire_fine.png", light, dark, TEX / f"wire_fine_{stem}.png")
        if dense:
            bake("wire_dense.png", light, dark, TEX / f"wire_dense_{stem}.png")
        for item_id, texture, shape in items_of(mat):
            write_json(MODELS / f"{item_id}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"hbm:item/{texture}"}})
            if shape == "wire_fine":
                fine_ids.append(item_id)
                tag_file(f"wires/fine/{tag}.json", [f"hbm:{item_id}"])
            elif shape == "wire_dense":
                dense_ids.append(item_id)
                tag_file(f"wires/dense/{tag}.json", [f"hbm:{item_id}"])
            elif shape == "plate_cast":
                cast_ids.append(item_id)
                tag_file(f"plates/cast_{tag}.json", [f"hbm:{item_id}"])
            else:
                welded_ids.append(item_id)
                tag_file(f"plates/welded/{tag}.json", [f"hbm:{item_id}"])
    append_tag("wires/fine.json", [f"hbm:{i}" for i in fine_ids])
    append_tag("wires/dense.json", [f"hbm:{i}" for i in dense_ids])
    append_tag("plates/cast.json", [f"hbm:{i}" for i in cast_ids])
    append_tag("plates/welded.json", [f"hbm:{i}" for i in welded_ids])
    print(f"items: fine={len(fine_ids)} dense={len(dense_ids)} cast={len(cast_ids)} welded={len(welded_ids)}")

    recipes()
    lang()

    print("done")


def item_ing(item, count=None):
    entry = {"ingredient": {"item": item}}
    if count is not None:
        entry["count"] = count
    return entry


def tag_ing(tag, count=None):
    entry = {"ingredient": {"tag": tag}}
    if count is not None:
        entry["count"] = count
    return entry


def array_ing(items, count):
    return {"ingredient": [{"item": f"hbm:{i}"} for i in items], "count": count}


RESISTANT_CAST = ["plate_cast_tcalloy", "plate_cast_cdalloy"]
RESISTANT_WELDED = ["plate_welded_tcalloy", "plate_welded_cdalloy"]
RESISTANT_INGOT = ["ingot_tcalloy", "ingot_cdalloy"]
BISMOID_CAST = ["plate_cast_bismuth_bronze", "plate_cast_arsenic_bronze"]
ANY_PLASTIC = ["ingot_polymer", "ingot_bakelite"]
ANY_HARDPLASTIC = ["ingot_pc", "ingot_pvc"]


def assembly(inputs, output, count, duration, power, extra=None):
    recipe = {"type": "hbm:assembly", "inputs": inputs, "output": {"item": output, "count": count}, "duration": duration, "power": power}
    if extra:
        recipe["output"].update(extra)
    return recipe


def recipes():
    # Coils uncrafts (CraftingManager 732-736, 738; gold/chlorophyte already ported).
    for coil, wire, count in [
        ("hadron_coil_magtung", "wire_dense_magnetized_tungsten", 4),
        ("hadron_coil_mese", "wire_dense_dineutronium", 1),
        ("hadron_coil_neodymium", "wire_dense_neodymium", 4),
        ("hadron_coil_schrabidate", "wire_dense_schrabidate", 2),
        ("hadron_coil_schrabidium", "wire_dense_schrabidium", 2),
        ("hadron_coil_starmetal", "wire_dense_starmetal", 2),
    ]:
        write_json(RECIPES / f"coils1/{coil}_uncraft.json", {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": f"hbm:{coil}"}],
            "result": {"item": f"hbm:{wire}", "count": count},
        })

    # CM shaped recipes (CraftingManager 1041-1043, 1059).
    write_json(RECIPES / "cm1/cm_block_alloy.json", {
        "type": "minecraft:crafting_shaped", "pattern": [" I ", "IPI", " I "],
        "key": {"I": [{"item": "hbm:ingot_bismuth_bronze"}, {"item": "hbm:ingot_arsenic_bronze"}],
                "P": [{"item": f"hbm:{i}"} for i in BISMOID_CAST]},
        "result": {"item": "hbm:cm_block_alloy", "count": 4}})
    write_json(RECIPES / "cm1/cm_block_desh.json", {
        "type": "minecraft:crafting_shaped", "pattern": [" I ", "IPI", " I "],
        "key": {"I": {"tag": "forge:ingots/desh"}, "P": {"tag": "forge:plates/cast_desh"}},
        "result": {"item": "hbm:cm_block_desh", "count": 4}})
    write_json(RECIPES / "cm1/cm_block_tcalloy.json", {
        "type": "minecraft:crafting_shaped", "pattern": [" I ", "IPI", " I "],
        "key": {"I": [{"item": f"hbm:{i}"} for i in RESISTANT_INGOT],
                "P": [{"item": f"hbm:{i}"} for i in RESISTANT_CAST]},
        "result": {"item": "hbm:cm_block_tcalloy", "count": 4}})
    write_json(RECIPES / "cm1/cm_flux.json", {
        "type": "minecraft:crafting_shaped", "pattern": ["NNN", "ZCZ", "NNN"],
        "key": {"Z": {"tag": "forge:plates/cast_zirconium"}, "N": {"item": "hbm:neutron_reflector"}, "C": {"item": "hbm:reactor_core"}},
        "result": {"item": "hbm:cm_flux", "count": 1}})

    # Chemical plant batteries (ChemicalPlantRecipes batteries block).
    write_json(RECIPES / "chemical_plant/chem_batteryschrabidium.json", {
        "type": "hbm:chemical_plant", "name": "chem.batteryschrabidium", "duration": 100, "power": 25000,
        "item_inputs": [item_ing("hbm:powder_schrabidium", 24), array_ing(BISMOID_CAST, 8)],
        "fluid_inputs": [{"fluid": "HELIUM4", "amount": 8000}],
        "item_outputs": [{"item": "hbm:battery_pack_battery_schrabidium", "count": 1}]})
    write_json(RECIPES / "chemical_plant/chem_batteryquantum.json", {
        "type": "hbm:chemical_plant", "name": "chem.batteryquantum", "duration": 100, "power": 100000,
        "item_inputs": [tag_ing("forge:wires/dense/bscco", 24), item_ing("hbm:pellet_charged", 32), item_ing("hbm:ingot_cft", 16)],
        "fluid_inputs": [{"fluid": "PERFLUOROMETHYL_COLD", "amount": 8000}],
        "item_outputs": [{"item": "hbm:battery_pack_battery_quantum", "count": 1}],
        "fluid_outputs": [{"fluid": "PERFLUOROMETHYL", "amount": 8000}]})

    # Assembly: niobium capacitor (AssemblyMachineRecipes 453-455).
    write_json(RECIPES / "assembly/battery_pack_capacitor_niobium.json", assembly(
        [array_ing(ANY_PLASTIC, 12), tag_ing("forge:wires/dense/niobium", 24)],
        "hbm:battery_pack_capacitor_niobium", 1, 100, 1000))

    # Assembly: fusion block (AssemblyMachineRecipes 574-613, standard branch only).
    write_json(RECIPES / "assembly/fusion_bscco.json", assembly(
        [tag_ing("forge:wires/dense/bscco", 1), tag_ing("forge:pipes/copper", 1),
         array_ing(RESISTANT_INGOT, 1), array_ing(ANY_PLASTIC, 4)],
        "hbm:fusion_component", 2, 100, 100))
    write_json(RECIPES / "assembly/fusion_core.json", assembly(
        [array_ing(RESISTANT_WELDED, 8), array_ing(ANY_HARDPLASTIC, 32),
         item_ing("hbm:circuit_bismoid", 8), item_ing("hbm:drive_flash_particlesim", 4)],
        "hbm:struct_torus_core", 1, 600, 100))
    write_json(RECIPES / "assembly/fusion_klystron.json", assembly(
        [tag_ing("forge:plates/welded/tungsten", 4), array_ing(RESISTANT_CAST, 16),
         tag_ing("forge:plates/copper", 32), array_ing(ANY_HARDPLASTIC, 16),
         tag_ing("forge:wires/dense/bscco", 8), item_ing("hbm:circuit_bismoid", 2)],
        "hbm:fusion_klystron", 1, 300, 100))
    write_json(RECIPES / "assembly/fusion_collector.json", assembly(
        [array_ing(RESISTANT_CAST, 4), tag_ing("forge:plates/steel", 16),
         item_ing("hbm:ingot_graphite", 16), array_ing(ANY_HARDPLASTIC, 4)],
        "hbm:fusion_collector", 1, 300, 100))
    write_json(RECIPES / "assembly/fusion_breeder.json", assembly(
        [array_ing(RESISTANT_CAST, 4), tag_ing("forge:pipes/steel", 4),
         item_ing("hbm:ingot_boron", 16), array_ing(ANY_HARDPLASTIC, 16)],
        "hbm:fusion_breeder", 1, 300, 100))
    write_json(RECIPES / "assembly/fusion_boiler.json", assembly(
        [array_ing(RESISTANT_CAST, 16), tag_ing("forge:shells/copper", 16),
         tag_ing("forge:pipes/steel", 8), array_ing(ANY_HARDPLASTIC, 16)],
        "hbm:fusion_boiler", 1, 300, 100))
    write_json(RECIPES / "assembly/fusion_mhdt.json", assembly(
        [array_ing(RESISTANT_WELDED, 16), tag_ing("forge:plates/welded/copper", 64),
         array_ing(BISMOID_CAST, 16), tag_ing("forge:wires/dense/schrabidate", 64),
         item_ing("hbm:circuit_quantum", 4)],
        "hbm:fusion_mhdt", 1, 1200, 100))
    write_json(RECIPES / "assembly/fusion_coupler.json", assembly(
        [array_ing(RESISTANT_WELDED, 4), tag_ing("forge:plates/copper", 32),
         tag_ing("forge:wires/dense/bscco", 16), item_ing("hbm:circuit_bismoid", 4)],
        "hbm:fusion_coupler", 1, 300, 100))
    write_json(RECIPES / "assembly/fusion_plasma_forge.json", assembly(
        [array_ing(RESISTANT_WELDED, 8), tag_ing("forge:wires/dense/bscco", 32),
         array_ing(BISMOID_CAST, 16), item_ing("hbm:circuit_bismoid", 4)],
        "hbm:fusion_plasma_forge", 1, 1200, 100))

    # Assembly: watz stability element (AssemblyMachineRecipes 624-625).
    write_json(RECIPES / "assembly/watz_end.json", assembly(
        [array_ing(RESISTANT_WELDED, 1), item_ing("hbm:ingot_boron", 3),
         tag_ing("forge:plates/welded/steel", 2)],
        "hbm:watz_end", 3, 100, 100))

    # Crafting: watz pump + struct core (CraftingManager 355, 710).
    write_json(RECIPES / "watz_pump.json", {
        "type": "minecraft:crafting_shaped", "pattern": ["MPM", "PCP", "PSP"],
        "key": {"M": {"item": "hbm:motor_desh"},
                "P": [{"item": f"hbm:{i}"} for i in RESISTANT_CAST],
                "C": {"item": "hbm:circuit_bismoid"},
                "S": {"tag": "forge:pipes/durasteel"}},
        "result": {"item": "hbm:watz_pump", "count": 1}})
    write_json(RECIPES / "struct_watz_core.json", {
        "type": "minecraft:crafting_shaped", "pattern": ["CBC", "BHB", "CBC"],
        "key": {"C": {"item": "hbm:circuit_advanced"},
                "B": [{"item": f"hbm:{i}"} for i in RESISTANT_CAST],
                "H": {"item": "hbm:watz_cooler"}},
        "result": {"item": "hbm:struct_watz_core", "count": 1}})

    # Arc welder welded plates (ArcWelderRecipes 66-81).
    for stem, duration, consumption, fluid in [
        ("zirconium", 600, 10000, None),
        ("tcalloy", 1200, 1000000, ("OXYGEN", 1000)),
        ("cdalloy", 1200, 1000000, ("OXYGEN", 1000)),
        ("combine_steel", 1200, 10000000, ("REFORMGAS", 1000)),
        ("osmiridium", 6000, 50000000, ("REFORMGAS", 16000)),
    ]:
        recipe = {"type": "hbm:arc_welder",
                  "inputs": [{"ingredient": {"item": f"hbm:plate_cast_{stem}"}, "count": 2}],
                  "output": {"item": f"hbm:plate_welded_{stem}", "count": 1},
                  "duration": duration, "consumption": consumption}
        if fluid:
            recipe["fluid"] = {"fluid": fluid[0], "amount": fluid[1]}
            # Keep the port's field order (fluid before output) by rebuilding.
            recipe = {"type": "hbm:arc_welder", "inputs": recipe["inputs"],
                      "fluid": recipe["fluid"], "output": recipe["output"],
                      "duration": duration, "consumption": consumption}
        write_json(RECIPES / f"arc_welder/plate_welded_{stem}.json", recipe)
    print("recipes written")


def lang():
    en = parse_lang("en_US.lang")
    patterns = {"wire_fine": "item.wire_fine.name", "wire_dense": "item.wire_dense.name",
                "plate_cast": "item.plate_cast.name", "plate_welded": "item.plate_welded.name"}
    for locale in LOCALES:
        src = parse_lang(f"{locale}.lang")
        out = {}
        fallback = 0
        for mat in MATERIALS:
            stem, _tag, lang_mat, _l, _d, _m, fine, dense, cast, welded, _ov = mat
            shapes = []
            if fine:
                shapes.append((f"wire_fine_{stem}", "wire_fine"))
            if dense:
                shapes.append((f"wire_dense_{stem}", "wire_dense"))
            if cast:
                shapes.append((f"plate_cast_{stem}", "plate_cast"))
            if welded:
                shapes.append((f"plate_welded_{stem}", "plate_welded"))
            for item_id, shape in shapes:
                pat_key = patterns[shape]
                mat_key = f"hbmmat.{lang_mat}"
                if pat_key in src and mat_key in src:
                    value = src[pat_key].replace("%s", src[mat_key])
                else:
                    fallback += 1
                    value = en[pat_key].replace("%s", en[mat_key])
                out[f"item.hbm.{item_id}"] = value
        FRAGMENTS.mkdir(parents=True, exist_ok=True)
        write_json(FRAGMENTS / f"lang_{locale.lower()}.json", out)
        print(f"lang {locale.lower()}: {len(out)} keys, {fallback} en_US fallbacks")


if __name__ == "__main__":
    main()
