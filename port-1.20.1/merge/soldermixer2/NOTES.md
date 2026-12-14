# Soldering + mixer recipes batch 2 (wt-soldermixer2)

Project: `port-1.20.1`. Originals: `src/main/java/com/hbm/inventory/recipes/SolderingRecipes.java`,
`MixerRecipes.java`. Generator: `merge/soldermixer2/build_soldermixer2_recipes.py`
(asserts every `hbm:` item is in `en_us.json` item keys and every fluid is in `HbmFluids`).

Config branch (original defaults): `enable528=false` so `no528=true` (controllers and tier-2/3
upgrades are registered); `enableLBSM=false` so `lbsm=false` (the larger, non-LBSM ingredient
counts). Durations, consumption (HE/t) and fluid amounts are the original values throughout.

Totals: soldering 5 existing + 17 added = 22 of 27 default entries. Mixer 3 existing + 42 added
= 45 of 50 entries. Skipped: soldering 5 (+1 OpenComputers-conditional), mixer 5.

## Added soldering (17 files in data/hbm/recipes/soldering/)

| file | out | dur / HE/t | fluid mB |
|---|---|---|---|
| circuit_advanced.json | circuit_advanced | 300 / 1000 | SULFURIC_ACID 1000 |
| circuit_bismoid.json | circuit_bismoid | 400 / 10000 | SOLVENT 1000 |
| circuit_quantum.json | circuit_quantum | 400 / 100000 | HELIUM4 1000 |
| circuit_controller.json | circuit_controller | 400 / 15000 | PERFLUOROMETHYL 1000 |
| circuit_controller_advanced.json | circuit_controller_advanced | 600 / 25000 | PERFLUOROMETHYL 4000 |
| circuit_controller_quantum.json | circuit_controller_quantum | 600 / 250000 | PERFLUOROMETHYL_COLD 6000 |
| sat_chip.json | sat_chip | 100 / 100 | - |
| upgrade_effect_1.json | upgrade_effect_1 | 200 / 1000 | - |
| upgrade_afterburn_1.json | upgrade_afterburn_1 | 200 / 1000 | - |
| upgrade_speed_2.json | upgrade_speed_2 | 300 / 10000 | - |
| upgrade_effect_2.json | upgrade_effect_2 | 300 / 10000 | - |
| upgrade_power_2.json | upgrade_power_2 | 300 / 10000 | - |
| upgrade_afterburn_2.json | upgrade_afterburn_2 | 300 / 10000 | - |
| upgrade_speed_3.json | upgrade_speed_3 | 400 / 25000 | SOLVENT 500 |
| upgrade_effect_3.json | upgrade_effect_3 | 400 / 25000 | SOLVENT 500 |
| upgrade_power_3.json | upgrade_power_3 | 400 / 25000 | SOLVENT 500 |
| upgrade_afterburn_3.json | upgrade_afterburn_3 | 400 / 25000 | SOLVENT 500 |

Ingredient counts are the original `lbsm=false` values (e.g. advanced: chip x16 + capacitor x4,
PCB x8 + rubber x2, fine lead wire x8). OreDict mapping, following the already-ported soldering
recipes: `PB.wireFine()` -> item `hbm:wire_fine_lead`; `RUBBER.ingot()` -> item
`hbm:ingot_rubber`; `MINGRADE/GOLD` dust precedent -> items `hbm:powder_emerald`,
`hbm:powder_tungsten`; `ANY_PLASTIC.ingot()` -> new tag `hbm:any_plastic_ingot`
(polymer+bakelite), `ANY_HARDPLASTIC.ingot()` -> new tag `hbm:any_hardplastic_ingot` (pc+pvc) —
`WorkshopIngredient.readIngredient` accepts only a single item or a tag, so the two group tags
were created (see Deviations).

## Added mixer (42 files in data/hbm/recipes/mixer/)

| file | out mB | dur | inputs (mB / solid) |
|---|---|---|---|
| cryogel.json | CRYOGEL 2000 | 50 | COOLANT 1800 + powder_ice |
| nitan.json | NITAN 1000 | 50 | KEROSENE 600 + MERCURY 200 + powder_nitan_mix |
| fracksol_sulfuric_acid.json | FRACKSOL 1000 | 20 | SULFURIC_ACID 900 + PETROLEUM 100 |
| enderjuice.json | ENDERJUICE 100 | 100 | XPJUICE 500 + powder_diamond |
| salient.json | SALIENT 1000 | 20 | SEEDSLURRY 500 + BLOOD 500 |
| colloid.json | COLLOID 500 | 20 | WATER 500 + hbm:dust |
| phosgene.json | PHOSGENE 1000 | 20 | UNSATURATEDS 500 + CHLORINE 500 |
| mustardgas.json | MUSTARDGAS 1000 | 20 | REFORMGAS 750 + CHLORINE 250 + sulfur dust tag |
| iongel.json | IONGEL 1000 | 50 | WATER 1000 + HYDROGEN 200 + pellet_charged |
| egg.json | EGG 1000 | 50 | RADIOSOLVENT 500 + minecraft:egg |
| fishoil.json | FISHOIL 100 | 50 | solid: cod/salmon/tropical_fish/pufferfish (original fish wildcard) |
| sunfloweroil.json | SUNFLOWEROIL 100 | 50 | solid: minecraft:sunflower (original double_plant meta 0) |
| fullerene.json | FULLERENE 250 | 50 | RADIOSOLVENT 500 + ash_soot (original powder_ash SOOT) |
| solvent_from_naphtha.json | SOLVENT 1000 | 50 | NAPHTHA 500 + AROMATICS 500 |
| solvent_from_naphtha_crack.json | SOLVENT 1000 | 50 | NAPHTHA_CRACK 500 + AROMATICS 500 |
| solvent_from_naphtha_ds.json | SOLVENT 1000 | 50 | NAPHTHA_DS 500 + AROMATICS 500 |
| solvent_from_naphtha_coker.json | SOLVENT 1000 | 50 | NAPHTHA_COKER 500 + AROMATICS 500 |
| sulfuric_acid.json | SULFURIC_ACID 500 | 50 | PEROXIDE 800 + sulfur dust tag |
| nitric_acid.json | NITRIC_ACID 1000 | 50 | SULFURIC_ACID 500 + saltpeter tag (KNO dust = niter) |
| radiosolvent.json | RADIOSOLVENT 1000 | 50 | REFORMGAS 750 + CHLORINE 250 |
| schrabidic.json | SCHRABIDIC 16000 | 100 | SAS3 8000 + PEROXIDE 6000 + pellet_charged |
| petroil.json | PETROIL 1000 | 30 | RECLAIMED 800 + LUBRICANT 200 |
| lubricant_from_heatingoil.json | LUBRICANT 1000 | 20 | HEATINGOIL 500 + UNSATURATEDS 500 |
| lubricant_from_fishoil.json | LUBRICANT 1000 | 20 | FISHOIL 800 + ETHANOL 200 |
| lubricant_from_sunfloweroil.json | LUBRICANT 1000 | 20 | SUNFLOWEROIL 800 + ETHANOL 200 |
| biofuel_from_fishoil.json | BIOFUEL 250 | 20 | FISHOIL 500 + WOODOIL 500 |
| biofuel_from_sunfloweroil.json | BIOFUEL 200 | 20 | SUNFLOWEROIL 500 + WOODOIL 500 |
| nitroglycerin_from_petroleum.json | NITROGLYCERIN 1000 | 20 | PETROLEUM 1000 + NITRIC_ACID 1000 |
| nitroglycerin_from_fishoil.json | NITROGLYCERIN 1000 | 20 | FISHOIL 500 + NITRIC_ACID 500 |
| thorium_salt.json | THORIUM_SALT 1000 | 30 | CHLORINE 1000 + thorium dust tag (TH232 dust) |
| syngas.json | SYNGAS 1000 | 50 | COALOIL 500 + STEAM 500 |
| oxyhydrogen_from_air.json | OXYHYDROGEN 1000 | 50 | HYDROGEN 500 + AIR 2000 |
| oxyhydrogen_from_oxygen.json | OXYHYDROGEN 1000 | 50 | HYDROGEN 500 + OXYGEN 500 |
| diesel_reform.json | DIESEL_REFORM 1000 | 50 | DIESEL 900 + REFORMATE 100 |
| diesel_crack_reform.json | DIESEL_CRACK_REFORM 1000 | 50 | DIESEL_CRACK 900 + REFORMATE 100 |
| kerosene_reform.json | KEROSENE_REFORM 1000 | 50 | KEROSENE 900 + REFORMATE 100 |
| chlorocalcite_solution.json | CHLOROCALCITE_SOLUTION 500 | 50 | WATER 250 + NITRIC_ACID 250 + powder_chlorocalcite |
| chlorocalcite_mix.json | CHLOROCALCITE_MIX 1000 | 50 | CHLOROCALCITE_SOLUTION 500 + SULFURIC_ACID 500 + powder_flux |
| lye.json | LYE 100 | 100 | WATER 100 + ash_wood (original powder_ash WOOD) |
| alumina_from_fluorite.json | ALUMINA 200 | 40 | SODIUM_ALUMINATE 150 + fluorite dust tag x3 |
| alumina_from_cryolite.json | ALUMINA 300 | 40 | SODIUM_ALUMINATE 150 + chunk_cryolite |
| bitumen.json | BITUMEN 50 | 20 | solid: hbm:oil_tar (original ANY_TAR.any(); port has the single oil_tar item) |

Mixer solid mapping follows the already-ported mixer recipes: OreDict dusts with an existing
forge tag use the tag (`forge:dusts/sulfur`, `.../saltpeter`, `.../fluorite`, `.../thorium`);
`DIAMOND.dust()` has no tag, so item `hbm:powder_diamond`. The existing FRACKSOL water route
keeps id `hbm:mixer/fracksol` (sorts before `fracksol_sulfuric_acid`, so recipeIndex 0 is
unchanged for the existing machine tests).

## Skipped

Soldering (5 of 27 default entries; output item not registered in the port — no lang key, no
model, no registration; MiningLaser/ForceField only do registry lookups that come up empty):

| entry | missing |
|---|---|
| upgrade_fortune_1 | hbm:upgrade_fortune_1 |
| upgrade_fortune_2 | hbm:upgrade_fortune_2 (tier-2 from fortune_1) |
| upgrade_fortune_3 | hbm:upgrade_fortune_3 (tier-3 from fortune_2) |
| upgrade_radius | hbm:upgrade_radius |
| upgrade_health | hbm:upgrade_health |
| rtty_card (conditional) | original only registers it when OpenComputers is loaded; hbm:rtty_card is not registered either |

Mixer (5 of 50 entries):

| entry | missing |
|---|---|
| PETROIL_LEADED | hbm:fuel_additive (meta 0) not registered |
| GASOLINE_LEADED | hbm:fuel_additive (meta 0) not registered |
| COALGAS_LEADED | hbm:fuel_additive (meta 0) not registered |
| PHEROMONE_M | hbm:pill_herbal not registered (MedicalGameTests pins it as a skipped medical item) |
| BAUXITE_SOLUTION | stone_resource BAUXITE block not ported (no bauxite block/item in lang or registrations; the fluid exists) |

All other mixer fluids/inputs from the original table exist in `HbmFluids`.

## Deviations / edited files (exact lines)

New data files: 17 soldering + 42 mixer recipes above, plus 2 tag files
`data/hbm/tags/items/any_plastic_ingot.json`, `any_hardplastic_ingot.json` (needed because
`WorkshopIngredient` reads single item/tag only; see above). Generator script in this folder.

Edited Java (not in the do-not-edit list; counts and the skip lists they pin):

- `machine/mixer/MixerRecipes.java` — SKIPPED_OUTPUTS/SKIPPED_ENTRIES cut from 37/47 to the
  remaining 5 (doc comment + lists, lines 30-43 in the new file). Without this,
  `skippedRecipesAreAbsent` fails by construction.
- `machine/mixer/MixerGameTests.java` — line 48 doc count 3/47 -> 45/5; lines 192-195 loaded
  count 3 -> 45 and `loaded.get(0)` -> stream lookup by the FRACKSOL id (new ids sort before
  `fracksol`, so index 0 is no longer the FRACKSOL recipe; all value assertions unchanged);
  lines 464-471 counts 3 -> 45, 47 -> 5, 37 -> 5; lines 479-484 skipped-id absence check
  `colloid`/`solvent` -> still-skipped `petroil_leaded`/`pheromone_m` (+comment); line 521
  menu `recipeCount() != 1` -> `!= 2` (FRACKSOL now has two routes).
- `machine/workshop/WorkshopGameTests.java` — line 48 doc count five -> 22; line 307
  `all.size() != 5` -> `!= 22`; lines 363-365 skipped-name loop reduced to the still-skipped
  `upgrade_fortune_1/2/3`, `upgrade_radius`, `upgrade_health`, `rtty_card` (the old loop also
  named `controller*` ids that never matched the `circuit_controller*` file names).

Not edited: `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals in
`wt-soldermixer2/src`. No commit.

## Verification

Deleted `run/world`, then in `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `BUILD SUCCESSFUL`, `All 1460 required tests passed :)` (1460 tests, same total as
before; only the count assertions above changed). Full log: `merge/soldermixer2/TEST_OUTPUT.txt`.
