# Combination oven, fracking tower and smokestacks (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.utilmachines`.

Original sources: `com.hbm.blocks.machine.FurnaceCombination`, `MachineFrackingTower`,
`MachineChimneyBrick`, `MachineChimneyIndustrial`; `com.hbm.tileentity.machine.TileEntityFurnaceCombination`,
`TileEntityChimneyBase`, `TileEntityChimneyBrick`, `TileEntityChimneyIndustrial`;
`com.hbm.tileentity.machine.oil.TileEntityOilDrillBase`, `TileEntityMachineFrackingTower`;
`com.hbm.inventory.recipes.CombinationRecipes`; `com.hbm.inventory.container.ContainerFurnaceCombo`,
`ContainerMachineOilWell`; `com.hbm.inventory.gui.GUIFurnaceCombo`, `GUIMachineOilWell`;
`com.hbm.world.feature.OilSpot`; plus the `ModBlocks` registrations, `TilePortShapes` tables and the six
fluids the combination table needs.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/utilmachines`):

- `UtilMachineShape.java` - the original `{up, down, north, south, west, east}` box set as core-relative
  cells, the `MultiblockHandlerXR.rotate` port and the placement check.
- `CombinationOvenLayout.java` / `FrackingTowerLayout.java` / `ChimneyLayout.java` - the three footprints.
- `UtilMachineBlock.java` / `UtilMachinePartBlock.java` / `UtilMachinePart.java` /
  `UtilMachinesMultiblock.java` - shared dummyable core block, shell block, `standardOpenBehavior` and
  the re-entrancy-guarded dismantle.
- `CombinationOvenBlock.java` / `CombinationOvenPartBlock.java` / `CombinationOvenPartEntity.java` /
  `CombinationOvenEntity.java` / `CombinationOvenMenu.java` / `CombinationOvenScreen.java`.
- `FrackingTowerBlock.java` / `FrackingTowerPartBlock.java` / `FrackingTowerEntity.java` /
  `FrackingTowerMenu.java` / `FrackingTowerScreen.java`.
- `ChimneyBlock.java` / `ChimneyPartBlock.java` / `ChimneyPartEntity.java` / `ChimneyEntity.java` /
  `ChimneyBrickBlock.java` / `ChimneyBrickEntity.java` / `ChimneyIndustrialBlock.java` /
  `ChimneyIndustrialEntity.java`.
- `CombinationRecipe.java` / `CombinationRecipes.java` - the original 53-entry default table reduced to the
  16 entries whose items exist.
- `OilSpot.java` - `OilSpot.generateOilSpot` (the fracking tower's surface contamination).
- `UtilMachineItem.java` - the `ITooltipProvider.addStandardInfo` LSHIFT description.
- `UtilMachinesRegistration.java` - blocks, items, six block entity types, two menus, creative entries and
  the `register(IEventBus)` entry point.
- `UtilMachinesAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `UtilMachinesClientSetup.java` - `MenuScreens` wiring.
- `UtilMachinesGameTests.java` - 21 game tests.

New assets:

- `assets/hbm/blockstates/{furnace_combination,machine_fracking_tower,chimney_brick,chimney_industrial}.json`
  (four facing variants each) and the four `*_part.json` air blockstates.
- `assets/hbm/models/block/*.json` cube_all models, `models/item/*.json`, and the two textures copied from
  the original pack: `brick_light_alt.png` and `concrete_colored_ext.machine.png` (stored as
  `concrete_colored_ext_machine.png`), plus `gui_furnace_combination.png`. `brick_fire.png` and
  `gui_well.png` already existed in the port.
- `data/hbm/loot_tables/blocks/{furnace_combination,machine_fracking_tower,chimney_brick,chimney_industrial}.json`.
- `data/hbm/tags/blocks/utilmachines_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:utilmachines_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`, exactly the
  way the earlier slices reference their own lists.
- `data/hbm/structures/utilmachines_layout.nbt` - 17 x 40 x 17 all-air template.

Helper scripts (kept next to the build, like the earlier slices): `build_utilmachines_assets.py`,
`build_utilmachines_lang.py`. The full game-test log is `port-1.20.1/utilmachines_test_run.log`.

Edited port files (minimal, documented):

- `api/fluid/HbmFluids.java` - appended `COALCREOSOTE` (54, 0x51694F), `WOODOIL` (55, 0x847D54),
  `MERCURY` (56, 0x808080), `LYE` (57, 0xFFECCC, acid), `SODIUM` (58, 0xCCD4D5, 400 K) and `ETHANOL`
  (59, 0xE0FFFF) with their original constructor traits, after `GAS_COKER`, so every earlier fluid id stays
  stable.
- `pollution/PollutionSources.java` - the constants `COMBINATION_OVEN_SOOT` (0.12) and the two chimney
  modifiers (0.25 / 0.1). `SOURCES` keeps its seven rows.
- `machine/pyrocoker/PyroCokerGameTests.java` - one stale tripwire: COALCREOSOTE now exists (ported with
  the combination oven) but must still not have a coker recipe. The recipe assertions are unchanged.
- `machine/chemical/ChemicalPlantGameTests.java` - the same stale tripwire: COALCREOSOTE and ETHANOL are
  ported now; the chemical plant recipes that need them stay skipped.
- `data/minecraft/tags/blocks/mineable/pickaxe.json` - one `#hbm:utilmachines_mineable` line.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Combination oven (`TileEntityFurnaceCombination`)

- `processTime = 20,000` TU; `maxHeat = 100,000`; `diffusion = 0.25`.
- `super(4, 50)`: four slots and three 50 mB smoke tanks; `new FluidTank(Fluids.NONE, 24_000)` byproduct
  tank. Slots: 0 input, 1 output, 2 fluid container in, 3 fluid container out.
- `tryPullHeat`: from an `IHeatSource` directly below, `ceil((source - heat) * 0.25)` is pulled while the
  source is warmer and `heat` is clamped to 100,000 afterwards; an equal source returns before decay; no
  (or a colder) source decays `max(heat / 1000, 1)` per tick.
- Burn: `burn = heat / 100`; `progress += burn`, `heat -= burn`; at `progress >= 20,000` the operation
  copies the recipe item into slot 1 (stack grow), retypes the tank and adds the fluid, then shrinks the
  input by one.
- `canSmelt`: recipe found; output stack must match item + damage and fit; the tank must be empty or of the
  recipe type and have room.
- Every running tick sets every `Entity` in the original box `x - 0.5 .. x + 1.5`, `y + 2 .. y + 4`,
  `z - 0.5 .. z + 1.5` on fire for five seconds.
- Pollution: `pollute(SOOT, SOOT_PER_SECOND * 3)` every 20 active ticks. With the 100 mB-per-unit buffer
  conversion that is `ceil(0.12 * 100) = 12` mB per call, so the 50 mB tank vents the 10 mB overflow as
  0.1 SOOT on the fifth call in a hundred ticks. The smoke buffer is a sendable tank, which is what the
  smokestacks consume.
- Ports: all 16 `TilePortShapes.comboven` cells (the eight rim cells of both layers) are item+fluid proxies;
  the top centre shell is a plain shell. Note 2 under "Deviations".
- Block: Material.rock, hardness 5, resistance 10, `brick_light_alt`, pickaxe, 3 x 2 x 3, offset 1.
- GUI: 176 x 186 `gui_furnace_combination.png`; slots (26, 36), (89, 36), (136, 18), (136, 54); player
  inventory (8, 104) and (8, 162); 38 x 5 progress bar at (45, 37); 37 x 5 heat bar at (45, 46); 16 x 52
  tank at (118, 18).
- NBT: `tank`, `tank_max`, `tank_type`, `tank_p`, `prog`, `heat`, `smoke0..2`, items.

### Fracking tower (`TileEntityMachineFrackingTower`)

- `maxPower = 5,000,000`; `consumption = 5,000` HE per active tick; `delay = 20`.
- Tanks: OIL 64,000, GAS 64,000, FRACKSOL 64,000.
- `super(8)`: slot 0 battery, 1/2 oil container in/out, 3/4 gas container in/out, 5..7 upgrades.
- `getPowerReqEff = (req + req/4*speed - req/4*power) * overdrive`;
  `getDelayEff = max((delay - delay/4*speed + delay/10*power) / overdrive, 1)`.
  Levels are `UpgradeManagerNT` values: the item tiers are summed per type and capped at 3.
- Afterburn: `toBurn = min(gas, afterburn * 10)` mB per tick for `toBurn * 5` HE.
- `canPump`: at least 10 mB FRACKSOL, otherwise indicator 3.
- One drill every delay ticks: scan `y - 1` downwards to the dimension build floor (the original stops at
  absolute Y 0), skip `oil_pipe`, then either suck a deposit or drill one block and place a pipe.
- `onSuck`: 1,000 mB OIL, 100..500 mB GAS, `-10` mB FRACKSOL, 2% chance to replace the deposit with
  `ore_oil_empty`, then `OilSpot.generateOilSpot(world, x, z, 75, 10, false)`.
- Bedrock oil constants (100 mB oil, 10..50 mB gas per bedrock deposit) are kept in the class for the
  documented dead branch; `ore_bedrock_oil` is not ported.
- Ports: `TilePortShapes.horizontal` of the core itself (four horizontals plus down); the 444 shells have no
  block entity. Note 3.
- Block: Material.iron, hardness 5, resistance 20, `block_steel`, pickaxe.
- Footprint: 445 cells (column `{3,0,0,0,0,0}`, 7 x 7 x 2 base, four 2 x 2 x 2 corner feet, 5 x 5 x 7 lower
  tower, 3 x 3 x 16 derrick and the 3 x 2 x 2 top nozzle). Offset 0.
- GUI: 184 x 190 `gui_well.png`; slots (8, 58), (94, 22), (94, 58), (130, 22), (130, 58), (156, 36),
  (156, 54); player inventory (12, 108) and (12, 166); energy bar (8, 22) 16 x 34; lamps (50, 19); OIL
  (76, 22) and GAS (112, 22) 16 x 52; FRACKSOL (54, 45) 6 x 32.
- NBT: `power`, `t0..t2`, items. No direct pollution call exists in the original.

### Smokestacks (`TileEntityChimneyBase` + the two subclasses)

- Three `1,000,000` mB tanks: SMOKE, SMOKE_LEADED, SMOKE_POISON. Demand `1,000,000`.
- `transferFluid`: only the three smoke types are accepted (anything else is returned unchanged); the batch
  is accepted in full (returns 0), sets `onTicks = 20`, adds to `ashTick` (and `sootTick` when the stack
  captures soot) and converts `(long) (amount * modifier) / 100` into SOOT / HEAVYMETAL / POISON.
- Brick stack: modifier 0.25, captures ash, not soot. Industrial stack: 0.1, captures both.
- Every tick hands `ashTick`/`sootTick` to an `AshpitEntity` directly below (`ashLevelFly`/`ashLevelSoot`)
  and clears them; there is no GUI.
- `canConnect`: only the four horizontals and only the three smoke types.
- Blocks: Material.iron, hardness 5, resistance 100, `brick_fire` / `concrete_colored_ext.machine`,
  3 x 13 x 3 and 3 x 23 x 3, offset 1; four port proxies at the core's horizontal neighbours.

## Recipes

### Combination oven (`CombinationRecipes`, 16 of the original 53 entries)

Direct item entries (the original `ComparableStack` keys):

| input | item out | fluid out |
|---|---|---|
| `hbm:powder_chlorocalcite` | 1 `hbm:powder_calcium` | 250 CHLORINE |
| `hbm:powder_molysite` | 1 `minecraft:iron_ingot` | 250 CHLORINE |
| `hbm:crystal_cinnebar` | 1 `hbm:sulfur` | 100 MERCURY |
| `minecraft:glowstone_dust` | 1 `hbm:sulfur` | 100 CHLORINE |
| `hbm:chunk_cryolite` | 1 `hbm:powder_aluminium` | 150 LYE |
| `hbm:powder_sodium` | - | 100 SODIUM |
| `hbm:powder_limestone` | 1 `hbm:powder_calcium` | 50 CARBONDIOXIDE |
| `hbm:oil_tar` (crude) | 1 `hbm:coke_petroleum` | - |
| `minecraft:sugar_cane` | 2 `minecraft:sugar` | 50 ETHANOL |
| `minecraft:clay` | 1 `minecraft:bricks` | - |

Ore-dictionary entries (now item tags):

| tag | item out | fluid out |
|---|---|---|
| `forge:gems/coal` | 1 `hbm:coke_coal` | 100 COALCREOSOTE |
| `forge:dusts/coal` | 1 `hbm:coke_coal` | 100 COALCREOSOTE |
| `forge:gems/lignite` | 1 `hbm:coke_lignite` | 50 COALCREOSOTE |
| `forge:dusts/lignite` | 1 `hbm:coke_lignite` | 50 COALCREOSOTE |
| `minecraft:logs` | 1 `minecraft:charcoal` | 250 WOODOIL |
| `minecraft:saplings` | 1 `hbm:ash_wood` | 50 WOODOIL |

Lookup keeps the original two passes: direct item entries first, tag entries afterwards.

Skipped entries (37), all missing an item the port does not have:

- `ModItems.briquette` COAL (-> coal coke + 150 COALCREOSOTE), LIGNITE (-> lignite coke + 100) and WOOD
  (-> charcoal + 500): the briquette item is not ported.
- `SODALITE.gem` (-> powder sodium + 100 CHLORINE): no sodalite gem.
- `oil_tar` CRACK, COAL and WOOD (-> petroleum coke / coal coke): the port has the crude `oil_tar` item
  only, without metadata subtypes.
- The 30 bedrock-ore roast entries (6 `BedrockOreType` x 5 grades -> roasted grade + 50 VITRIOL):
  `ItemBedrockOreNew` and VITRIOL are not ported.

### Machine crafting

All four machines are **creative-only**:

- `furnace_combination` is an anvil construction recipe (tier 2): 8 stone bricks, 16 any log, 2 cast copper
  plates, 16 brick blocks. All ingredients exist, but the ported anvil recipes are a code-defined set pinned
  by `AnvilRecipePortGameTests`; adding one is a code change, not a data file.
- `chimney_brick` is an anvil construction recipe (tier 2): 4 steel plates, 16 brick blocks, 2 steel grates.
- `chimney_industrial` is an anvil construction recipe (tier 3): 16 steel plates, 64 any concrete, 4 steel
  grates, 4 coal filters.
- `machine_fracking_tower` is the assembly recipe `ass.fracker`, 600 ticks / 100 HE/t: 24 steel shells,
  12 steel pipes, 64 smooth concrete, 1 `drill_titanium`, 2 `motor_desh`, 24 desh plates,
  16 capacitor circuits. Every ingredient exists in the port, but `AssemblyDataGameTests` and
  `AssemblyGameTests` pin the loaded assembly table at 16 entries, so a 17th JSON cannot be merged without
  changing those tests. The ready-to-add file is:

```json
{
  "type": "hbm:assembly_factory",
  "inputs": [
    {"ingredient": {"tag": "forge:shells/steel"}, "count": 24},
    {"ingredient": {"item": "hbm:pipes_steel"}, "count": 12},
    {"ingredient": {"item": "hbm:concrete_smooth"}, "count": 64},
    {"ingredient": {"item": "hbm:drill_titanium"}, "count": 1},
    {"ingredient": {"item": "hbm:motor_desh"}, "count": 2},
    {"ingredient": {"item": "hbm:plate_desh"}, "count": 24},
    {"ingredient": {"item": "hbm:circuit_capacitor"}, "count": 16}
  ],
  "output": {"item": "hbm:machine_fracking_tower"},
  "duration": 600,
  "power": 100
}
```

## Language fragments

`merge/utilmachines/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua,
zh_cn`, generated with Python UTF-8 from the original `assets/hbm/lang/*.lang`; an identical copy sits in
`port-1.20.1/merge/utilmachines/`. Keys (15):

- `block.hbm.furnace_combination` <- `tile.furnace_combination.name`
- `block.hbm.furnace_combination.desc` <- `tile.furnace_combination.desc` (`$` -> `\n`, `%%` -> `%`)
- `block.hbm.machine_fracking_tower` <- `tile.machine_fracking_tower.name`
- `block.hbm.chimney_brick` / `.desc` <- `tile.chimney_brick.name` / `.desc`
- `block.hbm.chimney_industrial` / `.desc` <- `tile.chimney_industrial.name` / `.desc`
- `container.hbm.furnaceCombination` <- `container.furnaceCombination`
- `container.hbm.frackingTower` <- `container.frackingTower`
- `hbmfluid.coalcreosote`, `hbmfluid.woodoil`, `hbmfluid.mercury`, `hbmfluid.lye`, `hbmfluid.sodium`,
  `hbmfluid.ethanol`

Per-key en_US fallback: `fr_fr` has none of these keys; `pl_pl` misses lye, sodium and the container keys;
`it_it` misses lye and mercury's neighbours; `ja_jp` misses the desc lines for the chimneys and the
combination oven. All other locales carry every original value. No existing lang JSON was edited.

## Deviations summary

1. No TESRs, particles, sounds or item renderers: the original `RenderFurnaceCombination`,
   `RenderChimneyBrick`/`Industrial`, the fracking derrick model, the flamethrower loop, the client lava
   particles and the chimney particle towers are replaced by static cube_all models / omitted. The GUI
   gauges are filled with the fluid colour instead of the 1.7.10 fluid atlas.
2. The combination oven's top centre shell has no block entity. The original gives every dummy a
   `TileEntityProxyCombo().inventory().fluid()`, but only the 16 `comboven` port cells carry a `TilePort`;
   giving the last shell a proxy would make it connectable in the port's adjacency scan.
3. The fracking tower shells have no block entity for the same reason: `getAllPorts` names the core only,
   and the original's proxy tiles are inert without a `TilePort`.
4. `networkPackNT` is replaced by `ContainerData` (heat, power, tank fills split into 15-bit words).
   `onTicks` on the chimneys is kept as a server counter but not synced.
5. The battery slot of the fracking tower is inert: the port has no `IBatteryItem`, exactly like the
   ported pumpjack.
6. `IFluidCopiable`, `IUpgradeInfoProvider` GUI panels, the look-overlay tooltips and the OpenComputers
   components are not ported.
7. `OilSpot` removes plants instead of replacing them with `plant_dead` (that block is not ported), skips
   the mustard-willow exceptions (`plant_flower` / `plant_tall` are not ported) and skips spots whose chunk
   is not loaded instead of generating chunks during a drill.
8. The fracking tower's `checkRequirement` rotates the redundant top nozzle box with the placement facing
   while `fillSpace` always uses WEST; the port uses the fill geometry for both, which is the set the
   machine really occupies (the nozzle sticks out on the +Z side).
9. The combination table is the original `registerDefaults` table in code (the 1.7.10 class only used its
   JSON file to serialise that table); no `hbm:combination` recipe type was invented.
10. Six fluids were appended to `HbmFluids` with their original ids, colours, temperatures and traits so
    the table could be transferred instead of dropped.

## Tests

`UtilMachinesGameTests`, 21 tests, template `utilmachines_layout` (17 x 40 x 17, oven core at 2/2/2, brick
stack at 6/2/2, industrial stack at 13/2/2, fracking tower at 8/10/8) or `empty`:

1. `registrationsKeepOriginalIdsAndValues` - eight block ids, four item ids, no part items, hardness and
   resistance, pickaxe tag, loot tables, description ids, menu ids, fluid ids 54..59 with their colours and
   traits.
2. `combinationRecipeTableIsExact` - all 16 entries with their items, fluids and amounts, and the absence of
   a diamond/empty match.
3. `combinationOvenRunsOneExactRecipe` - 1 coal -> 1 coal coke + 100 COALCREOSOTE in 20,000 TU at 1,000
   TU/t, then 1 lignite -> 50 mB into the same tank.
4. `combinationOvenNeedsHeatAndInputs` - no heat, no recipe, occupied mismatching output, foreign fluid and
   a full tank all stop the progress.
5. `combinationOvenPullsHeatAtOriginalRate` - 0.25 diffusion, the equal-source early return, the decay and
   the maxHeat clamp.
6. `combinationOvenPollutesThroughItsSmokeBuffer` - five 12 mB calls fill the 50 mB tank and vent 0.1 SOOT.
7. `combinationOvenBuildsItsSixteenPorts` - 18 cells, 16 port entities resolving to the core, one plain
   shell, dismantle from a shell.
8. `combinationOvenSavesOriginalKeys` - `prog`, `heat`, `tank*`, `smoke0`, items.
9. `combinationOvenMenuKeepsOriginalSlots` - 40 slots, original coordinates, take-only outputs, input filter,
   shift-click.
10. `frackingTowerBuildsAndDismantles` - 445 cells, 444 shells without block entities, dismantle from a
    shell.
11. `frackingTowerFracksOneDeposit` - 20 ticks, 100,000 HE, 1,000 OIL, 100..500 GAS, -10 FRACKSOL.
12. `frackingTowerNeedsPowerAndSolution` - indicator 3 and an intact deposit without solution, indicator 2
    below 5,000 HE.
13. `frackingTowerUpgradeMathMatchesOriginal` - speed 1 (6,250 HE / 15 t), power 1 (3,750 / 22), overdrive 1
    (10,000 / 10), speed + overdrive (12,500 / 7), EFFECT ignored, afterburn 2 burns 20 mB for 100 HE.
14. `frackingTowerSavesOriginalKeys` - `power`, `t0..t2`, items.
15. `frackingTowerMenuKeepsOriginalSlots` - 43 slots, original coordinates, take-only outputs.
16. `chimneyCapacityAndModifiersMatchOriginal` - three 1,000,000 mB tanks, the 1,000,000 demand, the
    horizontal smoke-only connections and both pollution modifiers.
17. `chimneyConvertsSmokeIntoPollution` - 1,000 mB of each smoke type -> 2.5 pollution, the long truncation
    of a 3 mB batch, non-smoke refusal, industrial 0.1 and its soot capture.
18. `chimneyConsumesSmokeFromTheNetworkAndFeedsTheAshpit` - 800 mB through a real duct, 2.0 SOOT and the
    800 fly ash into the ash pit below.
19. `ovenSmokeReachesTheChimneyThroughTheSharedDuct` - the oven and the brick stack share one duct; the
    50 mB oven buffer becomes 0.12 SOOT.
20. `frackingTowerSendsOilThroughItsCorePort` - 4,000 mB OIL through the core's east port into a test
    receiver tank.
21. `frackingTowerTakesPowerThroughItsCorePort` - 1,000 HE from a test provider through a real red cable
    into the core, with the tower subscribed as exactly one receiver.

## Final verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1081 required tests passed :)` and `BUILD SUCCESSFUL in 4m 42s` - the 1060 pre-existing tests
plus the 21 of this slice. The tail is in `TEST_OUTPUT.txt`; the full log is
`port-1.20.1/utilmachines_test_run.log`.
