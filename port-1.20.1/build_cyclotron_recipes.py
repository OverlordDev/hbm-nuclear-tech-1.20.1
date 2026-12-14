"""Builds the 30 ported PUREX recipes from the original PUREXRecipes table.

Every value is the original one: item input counts, fluid amounts, output counts and chances,
duration in ticks, power per tick, the auto-switch group and the name wrapper. The 22 skipped
recipes are listed in NOTES.md and in PurexRecipes.SKIPPED_NAMES. Run from port-1.20.1:

    python build_cyclotron_recipes.py
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
RECIPES = os.path.join(HERE, "src", "main", "resources", "data", "hbm", "recipes", "purex")

KEROSENE_NITRIC = [("KEROSENE", 500), ("NITRIC_ACID", 250)]


def stack(name, count=1, chance=None):
    value = {"item": "hbm:" + name, "count": count}
    if chance is not None:
        value["chance"] = chance
    return value


def recipe(name, duration, power, items=None, fluids=None, out_items=None, out_fluids=None,
           auto=None, wrapper=None):
    value = {"type": "hbm:purex", "name": "purex." + name}
    if items:
        value["item_inputs"] = [{"ingredient": {"item": "hbm:" + entry[0]}, "count": entry[1]} for entry in items]
    if fluids:
        value["fluid_inputs"] = [{"fluid": fluid, "amount": amount} for fluid, amount in fluids]
    if out_items:
        value["item_outputs"] = out_items
    if out_fluids:
        value["fluid_outputs"] = [{"fluid": fluid, "amount": amount} for fluid, amount in out_fluids]
    value["duration"] = duration
    value["power"] = power
    if auto:
        value["auto_switch"] = auto
    if wrapper:
        value["name_wrapper"] = wrapper
    return name, value


RECIPES_TABLE = [
    recipe("uzh", 600, 1000,
           items=[("billet_uranium_fuel", 1), ("billet_zirconium", 3)],
           fluids=[("NITRIC_ACID", 1000), ("HYDROGEN", 4000)],
           out_items=[stack("billet_uzh", 4)]),
    recipe("flashgold", 600, 1000,
           items=[("billet_au198", 1), ("pellet_charged", 1)],
           fluids=[("AMAT", 1000)],
           out_items=[stack("billet_balefire_gold", 2)]),
    recipe("flashlead", 600, 1000,
           items=[("billet_pb209", 1), ("billet_balefire_gold", 1)],
           fluids=[("AMAT", 1000)],
           out_items=[stack("billet_flashlead", 1)]),

    recipe("zirnoxnu", 100, 1000, items=[("waste_natural_uranium", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u238", 1), stack("nugget_pu_mix", 2), stack("nugget_pu239", 1),
                      stack("nuclear_waste_tiny", 2)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxmeu", 100, 1000, items=[("waste_uranium", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu_mix", 1), stack("nugget_plutonium", 2), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 2)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxthmeu", 100, 1000, items=[("waste_thorium", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u238", 1), stack("nugget_th232", 1), stack("nugget_u233", 2),
                      stack("nuclear_waste_tiny", 2)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxmox", 100, 1000, items=[("waste_mox", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu_mix", 1), stack("nugget_technetium", 1), stack("nugget_u238", 1),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxmep", 100, 1000, items=[("waste_plutonium", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu_mix", 2), stack("nugget_technetium", 1), stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxheu233", 100, 1000, items=[("waste_u233", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u235", 1), stack("nugget_neptunium", 1), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxheu235", 100, 1000, items=[("waste_u235", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu238", 1), stack("nugget_neptunium", 1), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxles", 100, 1000, items=[("waste_schrabidium", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_beryllium", 2), stack("nugget_pu239", 1), stack("nuclear_waste_tiny", 1),
                      stack("nuclear_waste_tiny", 2)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),
    recipe("zirnoxzfbmox", 100, 1000, items=[("waste_zfb_mox", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_zirconium", 3), stack("nugget_technetium", 1), stack("nugget_pu_mix", 1),
                      stack("nuclear_waste_tiny", 1)],
           auto="autoswitch.zirnox", wrapper="purex.recycle"),

    recipe("pwrmeu", 100, 2500, items=[("pwr_fuel_depleted_meu", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u238", 3), stack("nugget_plutonium", 4), stack("nugget_technetium", 2),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrheu233", 100, 2500, items=[("pwr_fuel_depleted_heu233", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u235", 3), stack("nugget_pu238", 3), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 5)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrheu235", 100, 2500, items=[("pwr_fuel_depleted_heu235", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_neptunium", 3), stack("nugget_pu238", 3), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 5)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrmen", 100, 2500, items=[("pwr_fuel_depleted_men", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u238", 3), stack("nugget_pu239", 4), stack("nugget_technetium", 2),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrhen237", 100, 2500, items=[("pwr_fuel_depleted_hen237", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu238", 2), stack("nugget_pu239", 4), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 5)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrmox", 100, 2500, items=[("pwr_fuel_depleted_mox", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_u238", 3), stack("nugget_pu240", 4), stack("nugget_technetium", 2),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrmep", 100, 2500, items=[("pwr_fuel_depleted_mep", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_lead", 2), stack("nugget_pu_mix", 4), stack("nugget_technetium", 2),
                      stack("nuclear_waste_tiny", 3)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrhep239", 100, 2500, items=[("pwr_fuel_depleted_hep239", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu_mix", 2), stack("nugget_pu240", 4), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 5)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrhep241", 100, 2500, items=[("pwr_fuel_depleted_hep241", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_lead", 3), stack("nugget_zirconium", 2), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 6)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrmea", 100, 2500, items=[("pwr_fuel_depleted_mea", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_lead", 3), stack("nugget_zirconium", 2), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 6)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrhea242", 100, 2500, items=[("pwr_fuel_depleted_hea242", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_lead", 3), stack("nugget_zirconium", 2), stack("nugget_technetium", 1),
                      stack("nuclear_waste_tiny", 6)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrbfbam", 100, 2500, items=[("pwr_fuel_depleted_bfb_am_mix", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_am_mix", 9), stack("nugget_pu_mix", 2), stack("nugget_bismuth", 6),
                      stack("nuclear_waste_tiny", 1)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),
    recipe("pwrbfpu241", 100, 2500, items=[("pwr_fuel_depleted_bfb_pu241", 1)], fluids=KEROSENE_NITRIC,
           out_items=[stack("nugget_pu241", 9), stack("nugget_pu_mix", 2), stack("nugget_bismuth", 6),
                      stack("nuclear_waste_tiny", 1)],
           auto="autoswitch.pwr", wrapper="purex.recycle"),

    recipe("thoriumsalt", 20, 10000,
           items=[("nugget_th232", 2)],
           fluids=[("THORIUM_SALT_DEPLETED", 16000)],
           out_items=[stack("nugget_u233", 1, 0.5), stack("nuclear_waste_tiny", 1, 0.25)],
           out_fluids=[("THORIUM_SALT", 16000)]),
    recipe("icf", 300, 10000,
           items=[("icf_pellet_depleted", 1)],
           out_items=[stack("icf_pellet_empty", 1), stack("pellet_charged", 1), stack("powder_iron", 1)],
           out_fluids=[("HELIUM4", 1250)],
           wrapper="purex.recycle"),

    recipe("schrabzirnox", 200, 50000, items=[("waste_plutonium", 1)],
           fluids=[("SOLVENT", 4000), ("SCHRABIDIC", 250)],
           out_items=[stack("powder_schrabidium", 1), stack("nugget_technetium", 3), stack("nuclear_waste_tiny", 4)],
           auto="autoswitch.schrab", wrapper="purex.schrab"),
    recipe("schrabpwr", 200, 50000, items=[("pwr_fuel_depleted_mep", 1)],
           fluids=[("SOLVENT", 4000), ("SCHRABIDIC", 250)],
           out_items=[stack("powder_schrabidium", 1), stack("nugget_technetium", 3), stack("nuclear_waste_tiny", 4)],
           auto="autoswitch.schrab", wrapper="purex.schrab"),
    recipe("schrabmen", 200, 50000, items=[("pwr_fuel_depleted_men", 1)],
           fluids=[("SOLVENT", 4000), ("SCHRABIDIC", 250)],
           out_items=[stack("powder_schrabidium", 1), stack("nugget_technetium", 3), stack("nuclear_waste_tiny", 4)],
           auto="autoswitch.schrab", wrapper="purex.schrab"),
]


def main():
    os.makedirs(RECIPES, exist_ok=True)
    for name, value in RECIPES_TABLE:
        path = os.path.join(RECIPES, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(value, handle, indent=2)
            handle.write("\n")
    print(len(RECIPES_TABLE), "recipes written")


if __name__ == "__main__":
    main()
