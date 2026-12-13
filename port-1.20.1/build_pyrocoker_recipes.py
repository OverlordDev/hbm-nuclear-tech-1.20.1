"""Generates the pyro oven / coker recipe JSONs from the 1.7.10 tables.

The solid-fuel and auto-coker amounts are recomputed here with the original formulas so the JSON
values cannot drift from the source constants:

  pyro registerSFAuto: mB = 1_440_000 * 1000 * 0.5 / tuPerBucket, rounded down to 1000/100/10
  coker registerSFAuto: mB = 820_000 * 1000 * 1 / max(flammable, combustible), same rounding

Run from port-1.20.1:  python build_pyrocoker_recipes.py
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(HERE, "src", "main", "resources", "data", "hbm", "recipes")

# fluid -> FT_Flammable / FT_Combustible heat energy, from the original Fluids constructor table
FLAMMABLE = {
    "HEAVYOIL": 50_000, "SMEAR": 50_000, "NAPHTHA": 125_000, "DIESEL": 200_000, "LIGHTOIL": 200_000,
    "KEROSENE": 300_000, "PETROLEUM": 25_000, "AROMATICS": 25_000,
    "UNSATURATEDS": 1_000_000, "BALEFIRE": 1_000_000,
}
COMBUSTIBLE = {"HEAVYOIL": 25_000, "NAPHTHA": 200_000, "DIESEL": 500_000, "LIGHTOIL": 500_000}


def round_down(mb):
    if mb > 10_000:
        mb -= mb % 1_000
    elif mb > 1_000:
        mb -= mb % 100
    elif mb > 100:
        mb -= mb % 10
    return max(mb, 1)


def pyro_solid_fuel(fluid, tu_per_sf=1_440_000):
    return round_down(int(tu_per_sf * 1_000 * 0.5 / FLAMMABLE[fluid]))


def coker_auto(fluid):
    per_bucket = max(FLAMMABLE.get(fluid, 0), COMBUSTIBLE.get(fluid, 0))
    amount = round_down(int(820_000 * 1_000 * 1 / per_bucket))
    return amount, max(10, amount // 10)


def write(kind, name, payload):
    path = os.path.join(DATA, kind, name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(payload, handle, indent=2)
        handle.write("\n")


def fluid(name, amount):
    return {"fluid": name, "amount": amount}


def pyro():
    # registerSFAuto: 60 ticks per solid fuel, output stacks of one.
    solid = [
        ("solid_fuel_smear", "SMEAR", "hbm:solid_fuel"),
        ("solid_fuel_naphtha", "NAPHTHA", "hbm:solid_fuel"),
        ("solid_fuel_diesel", "DIESEL", "hbm:solid_fuel"),
        ("solid_fuel_lightoil", "LIGHTOIL", "hbm:solid_fuel"),
        ("solid_fuel_kerosene", "KEROSENE", "hbm:solid_fuel"),
        ("solid_fuel_petroleum", "PETROLEUM", "hbm:solid_fuel"),
        ("solid_fuel_aromatics", "AROMATICS", "hbm:solid_fuel"),
        ("solid_fuel_unsaturateds", "UNSATURATEDS", "hbm:solid_fuel"),
        ("solid_fuel_balefire", "BALEFIRE", "hbm:solid_fuel_bf"),
    ]
    for name, source, item in solid:
        # registerSFAuto(BALEFIRE, 24_000_000L, solid_fuel_bf) is the one non-default TU value.
        tu = 24_000_000 if source == "BALEFIRE" else 1_440_000
        write("pyro_oven", name, {
            "type": "hbm:pyro_oven",
            "duration": 60,
            "inputFluid": fluid(source, pyro_solid_fuel(source, tu)),
            "outputItem": {"item": item}
        })

    # "heavyoil from coal": 100 ticks, 500 mB hydrogen + one coal -> 1,000 mB heavy oil.
    for suffix, item in (("gem", {"tag": "forge:gems/coal"}), ("dust", {"tag": "forge:dusts/coal"})):
        write("pyro_oven", "heavyoil_from_coal_" + suffix, {
            "type": "hbm:pyro_oven",
            "duration": 100,
            "inputFluid": fluid("HYDROGEN", 500),
            "inputItem": item,
            "inputItemCount": 1,
            "outputFluid": fluid("HEAVYOIL", 1_000)
        })

    # "hydrogen and carbon from natgas": 60 ticks, 12,000 mB gas -> 8,000 mB hydrogen + graphite.
    write("pyro_oven", "hydrogen_from_natural_gas", {
        "type": "hbm:pyro_oven",
        "duration": 60,
        "inputFluid": fluid("GAS", 12_000),
        "outputFluid": fluid("HYDROGEN", 8_000),
        "outputItem": {"item": "hbm:ingot_graphite", "count": 1}
    })

    # "soot from tar": 40 ticks, four tar -> 1,000 mB carbon dioxide + soot ash. The original calls
    # out(HYDROGEN 250) first; the single outputFluid field is then overwritten by CARBONDIOXIDE, so
    # only the carbon dioxide output exists in the source.
    write("pyro_oven", "soot_from_tar", {
        "type": "hbm:pyro_oven",
        "duration": 40,
        "inputItem": {"item": "hbm:oil_tar"},
        "inputItemCount": 4,
        "outputFluid": fluid("CARBONDIOXIDE", 1_000),
        "outputItem": {"item": "hbm:ash_soot"}
    })


def coker():
    auto = [
        ("heavyoil", "HEAVYOIL", "OIL_COKER"),
        ("smear", "SMEAR", "OIL_COKER"),
        ("naphtha", "NAPHTHA", "NAPHTHA_COKER"),
        ("diesel", "DIESEL", "NAPHTHA_COKER"),
        ("lightoil", "LIGHTOIL", "GAS_COKER"),
        ("aromatics", "AROMATICS", "GAS_COKER"),
    ]
    for name, source, byproduct in auto:
        amount, produced = coker_auto(source)
        write("coker", name, {
            "type": "hbm:coker",
            "input": fluid(source, amount),
            "output": {"item": "hbm:coke_petroleum", "count": 1},
            "byproduct": fluid(byproduct, produced)
        })

    # registerRecipe(BITUMEN, 16_000, coke, OIL_COKER 1_600), the one explicit coker entry.
    write("coker", "bitumen", {
        "type": "hbm:coker",
        "input": fluid("BITUMEN", 16_000),
        "output": {"item": "hbm:coke_petroleum", "count": 1},
        "byproduct": fluid("OIL_COKER", 1_600)
    })


if __name__ == "__main__":
    pyro()
    coker()
    for fluid_name in ("SMEAR", "NAPHTHA", "DIESEL", "LIGHTOIL", "KEROSENE", "PETROLEUM",
                       "AROMATICS", "UNSATURATEDS"):
        print("pyro", fluid_name, pyro_solid_fuel(fluid_name))
    print("pyro BALEFIRE", pyro_solid_fuel("BALEFIRE", 24_000_000))
    for fluid_name in ("HEAVYOIL", "SMEAR", "NAPHTHA", "DIESEL", "LIGHTOIL", "AROMATICS"):
        print("coker", fluid_name, coker_auto(fluid_name))
    print("recipe JSONs written")
