# recipes2b — remaining skipped recipes (plasma ANY/fluid-output model, assembly, anvil, mixer, arc, purex/cyclotron, Bobmazon)

Worktree `wt-recipes2`, branch `port/recipes2b`, base `d570d144b`. Project `port-1.20.1`.
Originals read completely: `inventory/recipes/PlasmaForgeRecipes.java` + `PlasmaForgeRecipe.java` +
`loader/GenericRecipe.java` + `module/machine/ModuleMachinePlasma.java`/`ModuleMachineBase.java` +
`tileentity/machine/fusion/TileEntityFusionPlasmaForge.java`; `AssemblyMachineRecipes.java` (cap,
rtg, centrifugetower, minenaval rows); `MixerRecipes.java`; `CrystallizerRecipes.java` (quartz-sand
row); `CombinationRecipes.java` (sodalite row); `anvil/AnvilRecipes.java` (dust loop, desh motor,
electric heater, industrial boiler, HEV/desh plates, bat9000); `SolderingRecipes.java` (radius/
health rows) + `items/machine/ItemMachineUpgrade.java`; `ArcWelderRecipes.java` (missile parts);
`CyclotronRecipes.java` (lithium series); `PurexRecipes.java` (pile/HES/watz/vit rows);
`handler/BobmazonOfferFactory.java`; `OreDictManager.java` ANY-group definitions.
Context: `merge/audit_gaps/REPORT.md`, `merge/exotic1/NOTES.md`, `merge/asmfluid1/NOTES.md`,
`merge/exp1/NOTES.md`, `merge/deton1/NOTES.md`, `merge/pyrofluids1/NOTES.md`, and every port
skip list / absence probe (`rg SKIPPED|skip` over `port-1.20.1/src/main/java`).

New package `com.hbm.port.item.recipes2` (2 upgrade items, see below). `HbmPort.java`, existing
lang JSONs, `MaterialGameTests.java`, originals and unrelated tests were not edited. No commit.

## 1. Plasma forge: model extension + 19 recipes (table 29 -> 48)

### Model (`FusionForgeRecipes.java`, `FusionPlasmaForgeEntity.java`)

- `FusionForgeRecipes.Input` gains an `alternatives` component: an ANY-group ore-dictionary
  input (`OreDictStack(ANY_...)`) is an item array. `Input.anyOf(stacks, count)` keeps the first
  member in `stack` for display; `matches`/`matchesIngredient` accept any member (variant rules
  unchanged for fusion-component variants). The old 3-argument constructor is kept.
- `FusionForgeRecipes.Recipe` gains `outputFluid` + `outputFluidAmount` (the original
  `GenericRecipe.outputFluid[]`, of which the plasma table has exactly one user) plus
  `hasFluidOutput()`. The old 9-argument constructor delegates with no fluid output. The port
  plasma forge has no JSON/network serializer (Java table, as exotic1 documented), so the
  "round-trip" for the new fields is the model accessors plus the entity tank NBT below.
- `FusionPlasmaForgeEntity` gains one 16,000 mB output tank: conformed per recipe in
  `setupTanks` (`ModuleMachineBase` rule; the plasma module resizes only its input, so the
  output tank keeps 16,000 mB), fit-checked in `canFitOutput`, filled on completion in
  `produceItem`, exposed via `IFluidStandardTransceiver.getSendingTanks()`, persisted under
  the original `o` NBT prefix. Deviation, documented in the class javadoc: the original
  `ModuleMachinePlasma` declares `outputTanks = new FluidTank[0]` and `PlasmaForgeRecipes`
  declares `outputFluidLimit() = 0`, so `plsm.bronzetubes` silently drops its perfluoromethyl
  in 1.7.10; the port implements the `GenericRecipe.outputFluid` semantics instead. No GUI
  gauge was added (the original plasma GUI has none either); the fluid is drained by ducts.

### Recipes added (`addRecipes2Recipes`, original declaration order preserved within the table)

| Original | Ignition / dur / power | Fluid in | Fluid out | Inputs (count) | Output |
|---|---|---|---|---|---|
| `plsm.platednt` (55) | 1,000,000 / 600 / 10,000,000 | — | — | dineutronium ingot 4, spark mix 2, desh ingot 1 | `plate_dineutronium` x4 |
| `plsm.exheavyframe` (76) | 1,000,000 / 120 / 100,000 | — | — | exp. steel plating 3, ANY_PLASTIC ingot 8, welded copper 4, desh ingot 1, dura bolt 32 | `item_expensive_heavy_frame` |
| `plsm.exferroplating` (87) | 1,000,000 / 240 / 100,000 | UNSATURATEDS 1,000 | — | exp. lead plating 3, cast ferrouranium 4, ANY_RESISTANTALLOY ingot 4 | `item_expensive_ferro_plating` |
| `plsm.explastic` (100) | 1,000,000 / 120 / 100,000 | SOLVENT 1,000 | — | ANY_HARDPLASTIC ingot 4, ANY_PLASTIC ingot 16, rubber ingot 8 | `item_expensive_plastic` |
| `plsm.bronzetubes` (95) | 10,000,000 / 600 / 1,000,000 | PERFLUOROMETHYL_COLD 4,000 | PERFLUOROMETHYL 4,000 | exp. heavy frame 3, exp. ferro plating 1, ANY_BISMOIDBRONZE cast 4, welded zirconium 1 | `item_expensive_bronze_tubes` |
| `plsm.hde` (59) | 10,000,000 / 600 / 25,000,000 | STELLAR_FLUX 4,000 | — | ANY_BISMOIDBRONZE cast 2, welded combine steel 1, CFT ingot 1 | `part_generic_hde` |
| `plsm.icfcell` (170) | 1,000,000 / 800 / 10,000,000 | — | — | CFT ingot 2, ANY_BISMOIDBRONZE cast 4, quartz glass 16 | `icf_laser_component` CELL (variant 2) |
| `plsm.icfemitter` (174) | 1,000,000 / 800 / 10,000,000 | XENON 16,000 | — | welded tungsten 4, dense magnetized-tungsten wire 16 | EMITTER (3) |
| `plsm.icfcapacitor` (179) | 1,000,000 / 800 / 10,000,000 | — | — | ANY_RESISTANTALLOY welded 1, dense neodymium 16, dense schrabidate 2 | CAPACITOR (4) |
| `plsm.icfturbo` (183) | 1,000,000 / 800 / 10,000,000 | — | — | ANY_RESISTANTALLOY welded 2, dense dineutronium 4, dense schrabidate 4 | TURBO (5) |
| `plsm.icfcasing` (187) | 1,000,000 / 800 / 10,000,000 | — | — | ANY_BISMOIDBRONZE cast 4, cast saturnite 4, ANY_HARDPLASTIC ingot 16 | CASING (0) |
| `plsm.icfport` (191) | 1,000,000 / 800 / 10,000,000 | — | — | ANY_BISMOIDBRONZE cast 4, ANY_HARDPLASTIC ingot 16, dense neodymium 16 | PORT (1) |
| `plsm.icfcontroller` (195) | 1,000,000 / 800 / 10,000,000 | — | — | CFT ingot 16, ANY_BISMOIDBRONZE cast 4, ANY_HARDPLASTIC ingot 16, bismoid circuit 16 | `icf_controller` |
| `plsm.icfscaffold` (199) | 1,000,000 / 800 / 10,000,000 | — | — | welded steel 4, welded titanium 2 | `icf_component` variant 0 |
| `plsm.icfvessel` (203) | 1,000,000 / 800 / 10,000,000 | — | — | CFT ingot 1, cast combine steel 1, welded tungsten 2 | `icf_component` variant 1 |
| `plsm.icfstructural` (207) | 1,000,000 / 800 / 10,000,000 | — | — | welded steel 2, welded copper 2, ANY_BISMOIDBRONZE cast 1 | `icf_component` variant 3 |
| `plsm.icfcore` (211) | 1,000,000 / 3,000 / 10,000,000 | — | — | welded combine steel 16, ANY_RESISTANTALLOY welded 16, ANY_BISMOIDBRONZE cast 16, dense schrabidate 32, bismoid circuit 32, quantum circuit 16 | `struct_icf_core` |
| `plsm.icfpress` (215) | 1,000,000 / 800 / 10,000,000 | — | — | cast gold 8, motor 4, bismoid circuit 1 | `machine_icf_press` |
| `plsm.gerald` (261) | 25,000,000 / 12,000 / 50,000,000 | — | — | cast schrabidate 64+64, dense BSCCO wire 64+64, det_nuke 64, HDE part 64x4, quantum controller 64, crystal circuit 12, processed orbitdata drive 16 | `sat_gerald` |

ICF variant outputs use `IcfVariantItem.stack(item, variant)` with the original metadata
numbers (laser: casing 0, port 1, cell 2, emitter 3, capacitor 4, turbo 5 — the port block's
own constants). Expensive-mode alternates (`inputItemsEx`) and 528 pools stay dropped, exactly
as in every previous plasma/assembly slice (original defaults are off).

Still skipped in the plasma table (3 of 51 original entries): `plsm.plateeuphemium`
(`ingot_euphemium` not registered), `plsm.schrabhammer` (`schrabidium_hammer` not registered),
`ass.fensusan` (`ingot_u238m2` not registered). Weld group stays 11.

## 2. Assembly (538 -> 547 total, 535 -> 544 available, copper index 468 -> 477)

All nine new recipes are pool-less, and all nine ids sort before `plate_copper`; the index and
counts were computed from the sorted JSON list with a script (555 files in the directory minus
8 `hbm:pile_assembly` files = 547; available excludes the 3 `alt..circuit` recipes; predecessor
of `plate_copper` remains `plate_combine_steel`).

| Original | File | Dur/power | Inputs |
|---|---|---|---|
| `ass.minenaval` (652) | `assembly/mine_naval.json` | 300/100 | `sphere_steel` 1, `forge:pipes/steel` 3, advanced circuit 1, `forge:ingots/plastic_explosive` 24 -> `mine_naval` |
| `ass.rtg` (295) | `assembly/machine_rtg.json` | 200/100 | `rtg_unit` 3, `forge:plates/steel` 4, `forge:wires/fine/mingrade` 16, ANY_PLASTIC ingot 4 -> `machine_rtg` |
| `ass.capnuka` (245) | `assembly/cap_nuka.json` | 10/100 | `cap_nuka` 64+64 -> `block_cap` |
| `ass.capquantum` (247) | `assembly/cap_quantum.json` | 10/100 | `cap_quantum` 64+64 -> `block_cap_quantum` |
| `ass.capsparkle` (249) | `assembly/cap_sparkle.json` | 10/100 | `cap_sparkle` 64+64 -> `block_cap_sparkle` |
| `ass.caprad` (251) | `assembly/cap_rad.json` | 10/100 | `cap_rad` 64+64 -> `block_cap_rad` |
| `ass.capfritz` (253) | `assembly/cap_fritz.json` | 10/100 | `cap_fritz` 64+64 -> `block_cap_fritz` |
| `ass.capkorl` (255) | `assembly/cap_korl.json` | 10/100 | `cap_korl` 64+64 -> `block_cap_korl` |
| `ass.centrifugetower` (151) | `assembly/centrifuge_element.json` | 100/100 | `plate_dura_steel` 4 (direct item, pipe-loop precedent: no `forge:plates/durasteel` tag), `forge:plates/titanium` 4, `motor` 1 -> `centrifuge_element` |

`ass.centrifugetower` was kept absent only by `Parts2GameTests`' creative-only pin for
`centrifuge_element`; that pin entry is removed (the other three pinned items stay).

## 3. Mixer (48 -> 50, skip lists empty), crystallizer (4 -> 5), combination (16 -> 17)

- `mixer/pheromone_m.json`: PHEROMONE 1,500 + BLOOD 500, solid `pill_herbal` 1 -> PHEROMONE_M
  2,000, 10 ticks (blocker item registered by the med slice).
- `mixer/bauxite_solution.json`: LYE 50, solid `stone_resource_bauxite` 1 -> BAUXITE_SOLUTION
  300, 80 ticks (values identical to the stones1 integration file; blocker block registered by
  the stones slice). `MixerRecipes.SKIPPED_OUTPUTS/SKIPPED_ENTRIES` are now empty.
- `crystallizer/quartz_sand.json`: `sand_mix_quartz` 1 + NITROGLYCERIN 1,000 -> `ball_dynamite`
  x16, 20 ticks, productivity 0 (original line 202; values identical to the stones1 file).
- CombinationRecipes: the sodalite entry (`gem_sodalite` -> `powder_sodium` + CHLORINE 100,
  original line 53, inserted at its original position among the exact entries). The remaining
  combination skips are the three `briquette` entries (item not registered), the three
  non-crude `oil_tar` subtypes (no metadata items) and the 30 bedrock roasts (other slice).

## 4. Anvil (112 -> 122, appended last so packet indices stay stable)

New `registerRecipes2Construction()`: quartz/lapis/diamond/emerald dust -> item x1, tier 3
(direct powder items; the port has no dust tags for them); bat9000 recycling (tier 3:
`machine_bat9000` -> welded TC-alloy plate x4 + steel plate x16); electric heater (tier 3:
ANY_PLASTIC ingot 4, copper ingot 8, steel plate 8, tungsten coil 8, basic circuit 1);
desh motor (tier 3: motor 1, ANY_PLASTIC 2, desh ingot 2, dense gold wire 1); industrial
boiler (tier 3: cast steel 8, copper ingot 8, ANY_PLASTIC 4); HEV armor plate (tier 4:
dura plate item 4, titanium armor plate 1, fine tungsten wire 8); desh plate x4 (tier 3:
desh ingot 4, ANY_PLASTIC dust 2, durasteel ingot 1).
New tags `forge:ingots/plastic` = `ingot_polymer`+`ingot_bakelite` and
`forge:dusts/plastic` = `powder_polymer`+`powder_bakelite` (the original ANY_PLASTIC frame).
The deuterium tower stays absent (sour-gas fluid-dict ingredient, see §8).

## 5. Soldering (25 -> 27) + 2 new items

New package `com.hbm.port.item.recipes2`:
- `Recipes2Registration` registers `upgrade_radius` and `upgrade_health` as
  `MachineUpgradeItem(SPECIAL, 0)` stacking to 16 (the plain-constructor values in
  `ModItems:3699-3700`), ingredients tab, byte-identical textures
  (`84f4d294…` radius, `0db0c996…` health), generated item models. Guarded
  `register(IEventBus)` plus `@Mod.EventBusSubscriber` `FMLConstructModEvent` self-registration
  (EPressChamber pattern); **merge step: optionally call
  `com.hbm.port.item.recipes2.Recipes2Registration.register(modBus)` from `HbmPort`** — the
  guard makes it a no-op next to the subscriber. `MachineUpgradeItem.UpgradeType` gains
  `SPECIAL`; `ExcavatorEntity.upgradeLevel` maps it to 0 like the other unsupported types.
  With the items registered, `ForceFieldEntity`'s registry lookups for both upgrades now work.
  The original GUI tooltip lines are not ported (`MachineUpgradeItem` has no tooltip text).
- `soldering/upgrade_radius.json` (200/1,000: chip 4 + capacitor 4; template + glowstone dust 4)
  and `soldering/upgrade_health.json` (200/1,000: chip 4 + capacitor 4; template + lithium
  powder 4), mirroring `SolderingRecipes` 193-202. `rtty_card` stays absent: its recipe is
  OpenComputers-conditional with OC item inputs.
- Lang fragments `merge/recipes2b/lang_<code>.json` (10 locales, 2 keys each:
  `item.hbm.upgrade_radius.name`, `item.hbm.upgrade_health.name`; en_US fallback only fr_fr x2).

## 6. Arc welder (15 -> 30)

Fifteen JSONs from `ArcWelderRecipes` 84-110: thruster small/medium/large (60/1,000, 100/2,000,
200/5,000), fuel tank small/medium/large (same tiers; steel scaffold is registered now),
and the nine missile recipes whose output items exist in `MissileType` (generic, incendiary,
cluster, buster, decoy at tier 1; strong, incendiary_strong, cluster_strong, buster_strong at
tier 2), with the original warhead/fuel-tank/thruster inputs. Still absent: anti-ballistic,
EMP-strong, burst, inferno, rain, drill, nuclear, nuclear-cluster and volcano missiles (their
missile items are not registered), plus the never-existent `plate_welded_gold/lead/cmb` ids
the old test probed.

## 7. Cyclotron lithium series (28 -> 40 ported, 14 -> 2 skipped) and PUREX (30 -> 42 loaded, 22 -> 10 skipped)

- Cyclotron: the 12 lithium entries whose targets/outputs resolve (antimatter 50), following
  the ported series' translations (`dustIron -> powder_iron`, `dustGold -> forge:dusts/gold`,
  etc.). The two `dustPhosphorus` targets (lithium #5 and the plutonium phosphorus row) stay
  skipped: the port has no `powder_phosphorus` item or dust tag.
- PUREX JSONs added: pile x4 (`pilepu239/pilergp/pilethorium/pilewaste`, 40/100, SULFURIC_ACID
  100, group `autoswitch.pile`), depleted-Watz x8 (60/10,000, KEROSENE 500 + NITRIC_ACID 250,
  WATZ 1,000 out, group `autoswitch.watz`). NOT ported after all: `pwrhes326/327` and
  `watzschrab/watzhes` output `nugget_euphemium`, which is not registered in the port (the
  four JSONs failed to parse in run 1 and were removed; the rows are back on `SKIPPED_NAMES`).
  Still skipped (10): those 4, the 2 conditional naquadria rows (no naquadria nugget in the
  port, matching the original's conditional registration), 3 vitrification rows
  (`nuclear_waste_vitrified` not registered), `purex.schraranium` (`ingot_schraranium` absent).
  Groups now: zirnox 9, PWR 13, schrab 3, pile 4, watz 8.

## 8. Fluid-dict crafting ingredients: still not expressible (documented, nothing invented)

`flame_conspiracy` (KEROSENE dict), shapeless `ingot_c4` (UNSATURATEDS dict), the deuterium
tower anvil recipe (SOURGAS dict x8), HIMARS-TB pods and WATZ-dict consumables all take
`Fluids.X.getDict(n)` container items. Vanilla 1.20.1 `Ingredient` cannot test the fluid in
`FluidContainerItem` NBT, and the port has no custom crafting recipe type for it — the only
precedent is the assembly machine's internal matching rule (asmfluid1), which is
machine-specific and cannot be reused by the crafting serializer without a new recipe type.
These stay absent with that reason.

## 9. Bobmazon (standard 7+27 -> 31+3, caps 370 -> 1414, pages 2 -> 10; special 20+35 -> 25+30, caps 124 -> 149, pages 6 -> 8)

Inserted in original source order with exact factory values. Standard additions:
`vending_machine` (source 8 only, CHEMICS 64 — source 9 has no flattened variant, the port has
the single `vending_machine` block), the five `plant_flower_*` offers (16/16/16/4/64 caps,
ratings 5/9/3/10/8), the eight `concrete_colored_ext*` offers (x16, CHEMICS 4), the six
`snowglobe*` offers (CHEMICS 128) and the four `plushie_*` offers (OIL 16, ratings 10/10/0/0).
Special additions: `ingot_starmetal` x16 STEEL 8, `struct_launcher` x40 STEEL 7,
`struct_scaffold` x11 STEEL 7, `crate_can` x1 STEEL 1, `crate_ammo` x1 STEEL 2. Every added
offer's item was verified registered (the new test also asserts `offer.item() != AIR` for the
whole catalog). Still skipped: standard `gun_kit_1`, `matchstick`, `vending_machine:1`;
special `ingot_euphemium`, `ammo_container` (only referenced by crate loot pools, never
registered), kits, launcher cores, loot crates, spawn eggs, chainsteel, books/tools and the
NBT kits. Crate-loot pools were audited the same way: pool entries resolve by registry id at
runtime, so entries whose items registered since (e.g. `centrifuge_element`) already activate;
entries for unregistered items (e.g. `ammo_container`) remain inert pool entries, unchanged.

## 10. Count updates in pre-existing tests (every numeric change)

| File | Change |
|---|---|
| `AssemblyGameTests` | 538 -> 547, menu index 468 -> 477, available 535 -> 544 |
| `AssemblyDataGameTests` | 538 -> 547 (x2), 535 -> 544; `documentedSkippedRecipesAreAbsent` rewritten as `machineRtgRecipeIsPortedWithOriginalValues` |
| `AssemblyFluidGameTests` | 538/535 -> 547/544; machine_rtg absence probe inverted to a presence probe |
| `PipesGameTests` | assembly 538/535 -> 547/544, anvil 112 -> 122, still-blocked loop down to `machine_deuterium_tower` |
| `PartsAutoGameTests` | assembly 538/535 -> 547/544, anvil 112 -> 122 |
| `ExpGameTests` | assembly 538/535/468 -> 547/544/477, mine_naval probe inverted, plasma 29 -> 48 with the four ANY recipes now expected present |
| `DetonGameTests` | assembly 538/535 -> 547/544, mine_naval probe inverted |
| `FusionStage2GameTests` | plasma table 29 -> 48 |
| `ExoticGameTests` | plasma table 29 -> 48 |
| `AnvilRecipePortGameTests` | `TOTAL_CONSTRUCTION` 112 -> 122; dust-conversion absence loop inverted to exactly-one assertions |
| `MixerGameTests` | 48 -> 50 (x2), skip-list assertions inverted to empty lists + both new recipes loaded once |
| `ChemBlkGameTests` | mixer 48 -> 50 |
| `OreProcGameTests` | crystallizer 4 -> 5 |
| `UtilMachinesGameTests` | combination 16 -> 17 + sodalite entry check |
| `WorkshopGameTests` | soldering 25 -> 27; skipped loop down to `rtty_card` |
| `ArcWelderGameTests` | 15 -> 30 (x2); skipped list: thruster/tank/missile names replaced by the nine unported missile types |
| `CyclotronGameTests` | cyclotron 28/14 -> 40/2 (reasons: 0 lithium + 2 phosphorus), lithium/quartz spot check inverted to powder_fire/50; PUREX 30/22 -> 42/10, groups pwr 15/watz 10 -> 13/8 |
| `BobmazonGameTests` | both Expect tables extended (31/25 rows), pages 2/6 -> 10/8, standard index asserts 6 -> 7 (jungle/rating), special 14/19 -> 15/24, page clamps 2/6 -> 10/8, purchase index 16 -> 21 (sat_laser), counts 7+27/20+35 -> 31+3/25+30, caps 370/124 -> 1414/149, steel 1/16 -> 5/21, single-item special offers 5 -> 7 |
| `Parts2GameTests` | `centrifuge_element` removed from the creative-only pin list |

## 11. New tests (13, batch `recipes2b`)

`Recipes2bGameTests` (`com.hbm.port.item.recipes2`, 618 lines):
`plasmaAnyGroupInputModelRoundTrips` (anyOf matching/counts, fluid-output record round-trip,
fluid-less constructor defaults), `plasmaRecipes2bMatchOriginal` (platednt x4 output, the three
ANY expensive recipes, bronzetubes fluids/groups, hde),
`plasmaIcfGeraldAndCountsMatchOriginal` (12 ICF recipes incl. variant numbers, gerald's 12
inputs, 48/11 counts, 3 absence probes), `plasmaForgeRunsBronzeTubesWithFluidOutput` (real
forge run in 150 boosted ticks: ANY second member consumed, fluids in/out, output-tank NBT
`o` round-trip), `assemblyMineNavalAndRtgMatchOriginal` (exact JSON values, tag/array inputs,
547/544/477), `assemblyMachineRunsMineNaval` (real machine, 300-tick recipe, exact inputs and
power), `capAndCentrifugeAssemblyRecipesMatchOriginal` (6 cap recipes + centrifuge element),
`mixerCrystallizerCombinationMatchOriginal` (pheromone/bauxite fluids and solids, quartz-sand
crystallizer, sodalite combination entry, counts 50/5/17),
`anvilRecipes2bMatchOriginal` (dust conversions, bat9000 by input, heater/motor/boiler/HEV/
desh-plate with tag membership, total 122), `solderingUpgradeItemsAndRecipesMatchOriginal`
(item type/tier/stack/creative, both recipes exact, 27 total, rtty absent),
`arcWelderMissilePartsMatchOriginal` (thrusters/tanks/missiles exact, 30 total, 4 absence probes),
`purexAndCyclotronRecipes2bMatchOriginal` (pile/HES-absent/watzmes spot values, groups,
lithium spots, 40/2 and 42/10 counts), `bobmazonRecipes2bOffersMatchOriginal` (counts/pages/
caps, every offer item resolves, spot values, skip lists 3/30).

## 12. Still skipped (complete list with reasons)

- Plasma: `plsm.plateeuphemium` (no `ingot_euphemium`), `plsm.schrabhammer` (no
  `schrabidium_hammer`), `ass.fensusan` (no `ingot_u238m2`).
- PUREX (10): `pwrhes326/327`, `watzschrab`, `watzhes` (no `nugget_euphemium`);
  `watznaqadah/naqadria` (no naquadria nugget — conditional in the original too);
  `vitliquid/vitgaseous/vitsolid` (no `nuclear_waste_vitrified`); `purex.schraranium`
  (no `ingot_schraranium`).
- Cyclotron (2): both `dustPhosphorus` targets (no `powder_phosphorus` item/tag).
- Anvil: deuterium tower (fluid-dict ingredient + scaffold now exists but the dict item cannot
  be expressed); the remaining anvil2 remainder (chunk_ore RARE, deco_asbestos/platemetal
  recycling inputs, stirling blocks, deco-computer set, pile_rod Ra/Po/Zr/Nu recycling outputs,
  RBMK `block_graphite`/`crate_steel` recycling, yellow/vitrified barrels, open demon core,
  ammo stamps, molds, fluid-duct/red-cable/siren loops) — items/blocks still unregistered.
  Two recycling entries from that remainder (`deco_asbestos`, `platemetal`) have had registered
  input blocks since the deco6 slice and were not verdicted here; they are part of the deferred
  anvil remainder above.
- Soldering: `rtty_card` (OpenComputers-conditional). Press: briquette/casing/page items and
  stamps unregistered. ArcWelder: 9 missile types unregistered (§6).
- Combination oven: briquette x3, non-crude tar x3, bedrock x30 (other slice).
- Centrifuge/Crystallizer tables: the ore->crystal crystallizer rows and most centrifuge
  ore/crystal rows were audited but **not** ported in this slice — their inputs now exist
  (`crystal_*` items and `powder_cement` are registered; `chunk_ore` is not, which blocks the
  titanium/aluminium ore and aluminium-crystal rows specifically). This is a deliberate
  deviation from "port all that can be expressed": those tables are a dedicated transcription
  pass (centrifuge ~30 rows, crystallizer ~50 rows, with LBSM-conditional branches) and were
  left for a follow-up slice rather than rushed into this one. Bedrock-ore rows in both tables
  belong to the parallel bedrock slice.
- Fluid-dict crafting (§8): `flame_conspiracy`, shapeless `ingot_c4`, deuterium tower, TB pods.
- Bobmazon: §9 list. Assembly: no known remaining skip with a ported item id (the
  `machine_rtg` probe was the last documented one); HIMARS-TB rows remain fluid-dict-blocked.

## 13. Deviations

- Plasma fluid output implemented despite the original's zero output tanks (§1) — the one
  deliberate semantic deviation, documented in code and above.
- ICF/plasma expensive alternates and 528 pools dropped everywhere (port precedent).
- `ass.centrifugetower` Dura plate uses the direct `plate_dura_steel` item (no
  `forge:plates/durasteel` tag exists; anvil pipe-loop precedent).
- Anvil dust conversions and HEV plate use direct items where the port has no tag
  (established port precedent for single-item ore-dict entries).
- Soldering upgrade tooltip lines not ported (no tooltip support in `MachineUpgradeItem`).
- Bobmazon vending source 9 has no distinct port item (single flattened block); only source 8
  is retained.
- Centrifuge/crystallizer tables deferred (§12) — the one scope deviation, stated plainly.
- Client rendering/sound of the plasma forge output tank and the new items was not exercised
  (dedicated-server GameTests only), as in previous slices.

## 14. Verification

Deleted `run/world`, then `.\gradlew.bat build runGameTestServer --console=plain`:
run 1 (5 diagnosed failures, §TEST_OUTPUT), run 2 (1 unrelated flake
`parasitemaggotisarthropodandhunts`, passed in run 1), run 3: **All 2256 required tests
passed**, BUILD SUCCESSFUL (2243 pre-existing + 13 new). See `TEST_OUTPUT.txt`.
Temporary generator/audit scripts and run logs were deleted. No commits made.
`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java` and the originals are untouched.

## Files

New Java: `item/recipes2/Recipes2Registration.java` (61 lines),
`item/recipes2/Recipes2bGameTests.java` (618 lines).
New resources: 2 item models + 2 textures (byte-identical), 2 tags
(`forge:ingots/plastic`, `forge:dusts/plastic`), 9 assembly + 2 mixer + 1 crystallizer +
15 arc-welder + 2 soldering + 12 PUREX recipe JSONs.
Edited existing Java (29 files, +549/−169): `FusionForgeRecipes`, `FusionPlasmaForgeEntity`,
`AnvilRecipes`, `CyclotronRecipes`, `PurexRecipes`, `CombinationRecipes`, `MixerRecipes`,
`MachineUpgradeItem`, `ExcavatorEntity`, `BobmazonOffers`, and the 19 test files in §10.
Lang: 10 fragments à 2 keys in `merge/recipes2b/` (merge step: fold into
`assets/hbm/lang/<code>.json`, and optionally call `Recipes2Registration.register(modBus)`
from `HbmPort` — the guard makes it harmless next to the self-registration subscriber).
