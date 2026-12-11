# Anvil construction port, batch 2 (`merge/anvil2`)

Port of the remaining usable construction recipes from
`com.hbm.inventory.recipes.anvil.AnvilRecipes` (1.7.10) into
`com.hbm.port.machine.anvil.AnvilRecipes` (1.20.1 / Forge 47.4.29).

Only recipes whose output item/block **and every ingredient** exist in the port were
transferred. Counts, tiers, overlays and layouts are copied from the original; nothing was
invented or substituted. No smithing entry could be added: the port already contains the only
smithing output that exists (steel anvil) and all other original smithing outputs/inputs are
absent.

## Result

| Item | Count |
|---|---|
| Construction recipes before | 11 |
| Construction recipes added | 21 |
| Construction recipes after | 32 |
| Smithing recipes before / after | 2 / 2 |
| Game tests before | 255 |
| Game tests after | 259 (all passed) |

Files changed:

* `port-1.20.1/src/main/java/com/hbm/port/machine/anvil/AnvilRecipes.java` – registration lists only.
* `port-1.20.1/src/main/java/com/hbm/port/machine/anvil/AnvilRecipePortGameTests.java` – new test file.
* `merge/anvil2/NOTES.md`, `merge/anvil2/TEST_OUTPUT.txt` – this report and the test tail.

No lang fragments were needed: every new output (`hbm:plate_*`, `hbm:wire_fine_*`,
`hbm:coil_copper_torus`, `hbm:motor`, `hbm:machine_assembly_machine`, `hbm:machine_boiler`,
`hbm:gear_large`, `hbm:gear_large_steel`) already has a name in all 10 locales.

## Ported construction recipes (21)

| # | Original lines | Output (count) | Ingredients (count) | Tier | Overlay |
|---|---|---|---|---|---|
| 1 | 143-150 (material loop) | `hbm:plate_iron` (1) | `forge:ingots/iron` (1) | 3 | SMITHING |
| 2 | 143-150 (material loop) | `hbm:plate_copper` (1) | `forge:ingots/copper` (1) | 3 | SMITHING |
| 3 | 143-150 (material loop) | `hbm:plate_steel` (1) | `forge:ingots/steel` (1) | 3 | SMITHING |
| 4 | 143-150 (material loop) | `hbm:plate_lead` (1) | `forge:ingots/lead` (1) | 3 | SMITHING |
| 5 | 143-150 (material loop) | `hbm:plate_titanium` (1) | `forge:ingots/titanium` (1) | 3 | SMITHING |
| 6 | 143-150 (material loop) | `hbm:plate_aluminium` (1) | `forge:ingots/aluminum` (1) | 3 | SMITHING |
| 7 | 152-156 (wire loop) | `hbm:wire_fine_copper` (8) | `forge:ingots/copper` (1) | 4 | SMITHING |
| 8 | 152-156 (wire loop) | `hbm:wire_fine_red_copper` (8) | `forge:ingots/mingrade` (1) | 4 | SMITHING |
| 9 | 152-156 (wire loop) | `hbm:wire_fine_steel` (8) | `forge:ingots/steel` (1) | 4 | SMITHING |
| 10 | 152-156 (wire loop) | `hbm:wire_fine_lead` (8) | `forge:ingots/lead` (1) | 4 | SMITHING |
| 11 | 152-156 (wire loop) | `hbm:wire_fine_aluminium` (8) | `forge:ingots/aluminum` (1) | 4 | SMITHING |
| 12 | 152-156 (wire loop) | `hbm:wire_fine_tungsten` (8) | `forge:ingots/tungsten` (1) | 4 | SMITHING |
| 13 | 158 | `minecraft:coal` (1) | `forge:dusts/coal` (1) | 3 | SMITHING |
| 14 | 202-204 | `hbm:coil_copper_torus` (1) | `hbm:coil_copper` (2) | 1 | CONSTRUCTION (explicit in the original) |
| 15 | 209-211 | `hbm:motor` (2) | `forge:plates/iron` (2), `hbm:coil_copper` (1), `hbm:coil_copper_torus` (1) | 1 | CONSTRUCTION |
| 16 | 234-240 | `hbm:machine_assembly_machine` (1) | `forge:ingots/steel` (8), `forge:plates/copper` (4), `hbm:motor` (2), `hbm:circuit_vacuum_tube` (4) | 2 | CONSTRUCTION |
| 17 | 373-378 | `hbm:machine_boiler` (1) | `forge:ingots/steel` (4), `forge:plates/copper` (16), `hbm:plate_polymer` (8) | 2 | CONSTRUCTION |
| 18 | 661-667 | recycling `hbm:heater_firebox` (1) | -> `hbm:plate_steel` (8), `hbm:ingot_copper` (6) | 2 | RECYCLING |
| 19 | 669-675 | recycling `hbm:heater_oven` (1) | -> `hbm:ingot_firebrick` (16), `hbm:ingot_copper` (8) | 2 | RECYCLING |
| 20 | 707-714 | recycling `hbm:gear_large_steel` (1) | -> `hbm:plate_steel` (8), `hbm:ingot_titanium` (1) | 2 | RECYCLING |
| 21 | 715-722 | recycling `hbm:gear_large` (1) | -> `hbm:plate_iron` (8), `hbm:ingot_copper` (1) | 2 | RECYCLING |

No entry duplicates a pre-existing port recipe.

## Pre-existing recipes kept unchanged (11)

* Construction: blast furnace (line 216-222), firebox (259-264), heater oven (266-271),
  ash pit (273-278), steel furnace (305-312), sawmill (357-364).
* Construction stamps: stone/iron flat -> plate (tier 1), steel/titanium/obsidian flat -> plate
  (tier 2).
* Smithing: steel anvil from iron anvil or lead anvil + 10 `forge:ingots/steel` (tier 1).

## Skipped original construction recipes

Reason codes used below are the **port ids** that do not exist.

### Material-driven loops (lines 143-162)

| Original entry | Ported? | Missing id(s) |
|---|---|---|
| ingot -> plate, every material with both ore dict entries | 6 ported (above) | All other `Mats.orderedList` materials have no ported plate: `hbm:plate_beryllium`, `hbm:plate_tungsten`, `hbm:plate_red_copper`, `hbm:plate_uranium`, `hbm:plate_thorium`, `hbm:plate_plutonium`, `hbm:plate_neptunium`, `hbm:plate_polonium`, `hbm:plate_ra226`, `hbm:plate_u233`, `hbm:plate_u235`, `hbm:plate_u238`, `hbm:plate_pu238`, `hbm:plate_pu239`, `hbm:plate_pu240`, `hbm:plate_pu241`, `hbm:plate_am241`, `hbm:plate_am242`, `hbm:plate_technetium`, `hbm:plate_cobalt`, `hbm:plate_zirconium`, `hbm:plate_niobium`, `hbm:plate_desh`, `hbm:plate_dura`, `hbm:plate_tcalloy`, `hbm:plate_weaponsteel`, `hbm:plate_starmetal`, `hbm:plate_magtung`, `hbm:plate_bismuth` (and their `forge:plates/*` tags) |
| ingot -> 8 fine wires, every wired material | 6 ported (above) | `hbm:wire_fine_titanium` (titanium had no `WIRE` autogen/fine sprite); other materials have no ported ingot (`forge:ingots/desh`, `forge:ingots/dura`, ...) |
| `NETHERQUARTZ.dust()` -> quartz (159) | no | `forge:dusts/netherquartz` |
| `LAPIS.dust()` -> lapis (160) | no | `forge:dusts/lapis` |
| `DIAMOND.dust()` -> diamond (161) | no | `forge:dusts/diamond` |
| `EMERALD.dust()` -> emerald (162) | no | `forge:dusts/emerald` |

### `registerConstructionRecipes` (lines 172-577)

| Original lines | Output | Missing id(s) beyond the output |
|---|---|---|
| 174-176 | `hbm:machine_annihilator` | output only (stone bricks, firebricks, iron/copper ingots exist) |
| 178 | `hbm:platemetal` | output only |
| 179 | `hbm:deco_aluminium` | output only |
| 180 | `hbm:deco_beryllium` | output only |
| 181 | `hbm:deco_lead` | output only |
| 182 | `hbm:deco_red_copper` | output only |
| 183 | `hbm:deco_steel` | output only |
| 184 | `hbm:deco_titanium` | output only |
| 185 | `hbm:deco_tungsten` | output only |
| 187-189 | `hbm:depth_dnt` | `hbm:depth_brick`, `forge:ingots/dnt` |
| 191-193 | `hbm:shell` (per material) | `hbm:shell` |
| 194-200 | `hbm:pipe` (per material) | `hbm:pipe` |
| 205-207 | `hbm:coil_gold_torus` | `hbm:coil_gold`, `hbm:coil_gold_torus` |
| 212-214 | `hbm:motor_desh` | `hbm:motor_desh`, `forge:ingots/desh`, `forge:ingots/any_plastic`, `forge:wires/dense/gold` |
| 226-232 | `hbm:machine_rockmill` | output, `forge:pipes/copper` |
| 242-248 | `hbm:pump_steam` | output, `forge:pipes/lead` |
| 250-257 | `hbm:pump_electric` | output, `forge:pipes/lead` |
| 280-286 | `hbm:heater_oilburner` | output, `forge:pipes/steel` |
| 288-295 | `hbm:heater_electric` | output, `forge:ingots/any_plastic` |
| 297-303 | `hbm:heater_heatex` | output, `forge:ingots/rubber`, `forge:pipes/steel` |
| 314-320 | `hbm:furnace_combination` | output, `forge:plates/cast_copper` |
| 322-328 | `hbm:machine_rotary_furnace` | output only |
| 330-337 | `hbm:machine_stirling` | output only |
| 339-346 | `hbm:machine_stirling_steel` | output, `hbm:coil_gold` |
| 348-355 | `hbm:machine_steam_engine` | output, `hbm:shell` (`forge:shells/steel`) |
| 366-371 | `hbm:machine_crucible` | output only |
| 380-386 | `hbm:machine_soldering_station` | output, `forge:plates/cast_steel`, `forge:bolts/tungsten` |
| 388-394 | `hbm:machine_arc_welder` | output, `hbm:machine_transformer`, `hbm:arc_electrode` |
| 396-401 | `hbm:machine_industrial_boiler` | output, `forge:plates/cast_steel` |
| 403-410 | `hbm:machine_autosaw` | output only |
| 412-418 | `hbm:machine_thresher` | output only |
| 431-436 | `hbm:machine_tower_small` | output only (brick concrete, iron bars and condenser exist) |
| 437-443 | `hbm:machine_tower_large` | output, `hbm:steel_scaffold`, `forge:pipes/steel` |
| 445-450 | `hbm:wings_limp` | output only |
| 452-459 | `hbm:machine_deuterium_extractor` | output, `hbm:shell` |
| 461-470 | `hbm:machine_deuterium_tower` | output, `hbm:deuterium_filter`, `hbm:concrete_asbestos`, `hbm:steel_scaffold`, sourgas fluid ingredient |
| 472-479 | `hbm:red_pylon_large` | output, concrete any-tag, `hbm:steel_scaffold` |
| 481-488 | `hbm:substation` | output, concrete any-tag |
| 490-496 | `hbm:chimney_brick` | output only |
| 498-505 | `hbm:chimney_industrial` | output, `hbm:filter_coal` |
| 507-512 | `hbm:yellow_barrel` | output, `hbm:nuclear_waste` |
| 513-518 | `hbm:vitrified_barrel` | output, `hbm:nuclear_waste_vitrified` |
| 520-525 | `hbm:demon_core_open` | output, `hbm:man_core`, `hbm:screwdriver` |
| 527-529 | `hbm:plate_desh` | output, `forge:ingots/desh`, `forge:dusts/any_plastic`, `forge:ingots/dura` |
| 530-532 | `hbm:plate_bismuth` | output, `hbm:nugget_bismuth`, `forge:billets/u238`, `forge:dusts/niobium` |
| 534-536 | `hbm:plate_armor_titanium` | output, `forge:bolts/steel` |
| 537-539 | `hbm:plate_armor_ajr` | output, `forge:ingots/niobium`, `hbm:plate_armor_titanium` |
| 540-542 | `hbm:plate_armor_hev` | output, `forge:plates/dura`, `hbm:plate_armor_titanium` |
| 543-545 | `hbm:plate_armor_lunar` | output, `forge:plates/weaponsteel`, `forge:ingots/starmetal`, `forge:wires/fine/magtung` |
| 546-548 | `hbm:plate_armor_fau` | output, `hbm:ingot_meteorite_forged`, `forge:ingots/desh`, `hbm:billet_yharonite` |
| 549-551 | `hbm:plate_armor_dnt` | output, `hbm:plate_dineutronium`, `hbm:particle_sparkticle` |
| 553-559 | `hbm:missile_doomsday` | output, `hbm:missile_doomsday_rusted`, `forge:ingots/any_hardplastic`, `forge:plates/welded_aluminium`, `forge:billets/pu239` |
| 561-571 | `hbm:fluid_duct_box` (15) and recycling (15) | `hbm:fluid_duct_box` (the port has the single `hbm:fluid_duct` item for `fluid_duct_neo`) |
| 569-570 | `hbm:fluid_duct_exhaust` (5) and recycling (5) | `hbm:fluid_duct_exhaust` |
| 573-576 | `hbm:red_cable_box` (5) and recycling (5) | `hbm:red_cable_box` (the port has `hbm:red_cable`) |

### Stamps, ammo, sirens (lines 579-630)

| Original lines | Output | Missing id(s) |
|---|---|---|
| 582-583, 586-587, 590-591, 594-595, 598-599 | `hbm:stamp_*_wire` / `hbm:stamp_*_circuit` (10) | those 10 stamp items |
| 601-603 | `hbm:stamp_desh_plate` / `_wire` / `_circuit` (3) | desh stamps |
| 609-612 | `hbm:stamp_9`, `hbm:stamp_50`, `hbm:stamp_desh_9`, `hbm:stamp_desh_50` (4) | those outputs, `forge:ingots/gunmetal`, `forge:ingots/weaponsteel` |
| 614-623 | `hbm:mold` metadata 16/17/22..28 (9) | `hbm:mold`, `hbm:mold_base` |
| 627-629 | `hbm:siren_track` metadata 1..20 (20) | `hbm:siren_track` |

`registerConstructionUpgrades` is empty in the original.

### Recycling (lines 634-996)

| Original lines | Input (count) | Missing id(s) |
|---|---|---|
| 636-648 | `hbm:chunk_ore` (rare) | input, `hbm:fragment_*` outputs |
| 650-659 | `hbm:deco_*` (9 entries) and `hbm:platemetal` (1) | those input blocks |
| 677-686 | `hbm:machine_stirling` / metadata 1 | input blocks |
| 687-695 | `hbm:machine_stirling` metadata 1 | input block |
| 696-706 | `hbm:machine_stirling_steel` | input block, `hbm:coil_gold` output |
| 723-732 | `hbm:machine_stirling_steel` metadata 1 | input block, `hbm:coil_gold` output |
| 733-739 | `hbm:machine_bat9000` | input, `hbm:plate_welded` output |
| 741-754 | `hbm:deco_computer` | input, `hbm:crt_display`, `hbm:scrap` outputs |
| 755-765 | `hbm:deco_crt` | input, CRT outputs |
| 766-776 | `hbm:deco_toaster` metadata 0 | input, `hbm:fusion_core` output |
| 777-788 | `hbm:deco_toaster` metadata 1 | input, `hbm:battery_sc` output |
| 789-802 | `hbm:deco_toaster` metadata 2 | input, `hbm:fusion_core`, `hbm:gem_alexandrite` outputs |
| 803-811 | `hbm:radiorec` | input, outputs |
| 812-818 | `hbm:tape_recorder` | input |
| 819-827 | `hbm:pole_top` | input |
| 828-836 | `hbm:pole_satellite_receiver` | input |
| 837-846 | `hbm:filing_cabinet` | input |
| 848-863 | `hbm:billet_ra226be`, `hbm:billet_po210be`, `forge:billets/zirconium`, `forge:billets/uranium` (4) | `hbm:pile_rod`, the billets/tags |
| 866-922 | 10 RBMK blocks | `hbm:rbmk_*`, `hbm:block_graphite`, `hbm:neutron_reflector`, ... |
| 926-961 | 5 more RBMK/research entries (`!enable528`) | `hbm:rbmk_*`, `hbm:reactor_research`, ... |
| 963-974 | `hbm:yellow_barrel`, `hbm:vitrified_barrel` | inputs, `hbm:nuclear_waste*` outputs |
| 976-982 | `hbm:egg_glyphid` | input, `hbm:glyphid_meat` |
| 984-995 | `hbm:fusion_heater`, `hbm:fusion_hatch` | inputs, `hbm:pipe`, analog circuit (exists) |

Totals: 21 construction entries added; 100 fixed construction entries, 13 stamp, 13 ammo/mold,
20 siren and 50 recycling entries skipped, plus the shell/pipe material loops. Every skip is
caused by an output or ingredient id that the port does not contain.

## Skipped smithing recipes

The port keeps its 2 steel-anvil recipes. The remaining 56 original smithing entries are all
absent because their outputs or inputs are missing:

* 16 further anvil upgrades (`hbm:anvil_desh`, `anvil_saturnite`, `anvil_ferrouranium`,
  `anvil_bismuth_bronze`, `anvil_arsenic_bronze`, `anvil_schrabidate`, `anvil_dnt`,
  `anvil_osmiridium` and their ingots).
* 18 `AnvilSmithingHotRecipe` entries (`hbm:ingot_steel_dusted`, `hbm:ingot_chainsteel`,
  meteorite/cobalt tool chains) – the hot-recipe class is not ported either.
* `hbm:wings_murk`, `hbm:flask_infusion`, `hbm:ingot_gunmetal`.
* 17 `AnvilSmithingMold` entries (`hbm:mold` outputs and mold-only inputs).
* `AnvilSmithingCyanideRecipe` and `AnvilSmithingRenameRecipe` (neither class nor GUI path is ported).

## Deviations / port conventions

1. **Assembly machine variant.** The original selects
   `circuit ANALOG x2` only when `GeneralConfig.enableExpensiveMode` is true; the default is
   `false`, so the ported recipe uses the default `hbm:circuit_vacuum_tube x4` variant.
2. **Plate outputs.** The original writes the preferred ore-dictionary plate. Each port plate
   tag contains exactly one item, so the output is that item (`hbm:plate_iron`, ...), count 1.
3. **Wires.** 1.7.10 stored fine wires in one metadata item; the port uses one item per
   material (`hbm:wire_fine_copper`, `hbm:wire_fine_red_copper`, ...), matching the existing
   parts chain. Output counts (8) are unchanged.
4. **Iron ingots.** The port has no separate HBM iron ingot, so the same `forge:ingots/iron`
   tag already used by the ash pit and sawmill recipes is used (it resolves to
   `minecraft:iron_ingot`).
5. **Gear variants.** 1.7.10 `gear_large` metadata 0/1 map to `hbm:gear_large` and
   `hbm:gear_large_steel`, as in the port's parts registration; both recycling entries keep
   their original outputs.
6. **Condenser.** `machine_condenser` is ported, but the original `AnvilRecipes` never defines
   a construction recipe for it – it only appears as an ingredient of the two cooling-tower
   recipes whose outputs (`machine_tower_small`, `machine_tower_large`) do not exist. It is
   therefore intentionally left with no anvil recipe (covered by
   `skippedRecipesStayAbsent`).
7. **No smithing additions.** The existing `AnvilGameTests` asserts exactly 2 smithing recipes;
   that remains true.

## Tests

New file `AnvilRecipePortGameTests` (4 tests):

* `portedConstructionRecipesMatchTheOriginal` – all 17 single-output additions (6 plates, 6 wires,
  coal dust, ring coil, motor, assembly machine, boiler) with exact tier, output count, overlay
  and every ingredient count; tag ingredients are verified by matching a real tag member.
* `portedRecyclingRecipesMatchTheOriginal` – the 4 recycling entries with exact input, tier,
  overlay and both outputs/counts/chances.
* `skippedRecipesStayAbsent` – quartz/lapis/diamond/emerald dust recipes stay absent (missing
  dust tags), no condenser construction recipe exists, and the list is exactly 32 entries.
* `representativeRecipesCraftThroughAnvilLogic` – motor (tier 1), boiler (tier 2) and steel gear
  recycling (tier 2) craft and consume the exact amounts through `AnvilCrafting`; a missing
  ingredient consumes nothing.

Run (from `port-1.20.1`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result:

```
========= 259 GAME TESTS COMPLETE ======================
All 259 required tests passed :)
====================================================
BUILD SUCCESSFUL in 53s
```

The full tail is in `merge/anvil2/TEST_OUTPUT.txt`.
