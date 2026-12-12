# RBMK stage 2b — auxiliary columns

Port of the RBMK boiler, cooler, heater, outgasser, storage and autoloader, plus the ReaSim water
inlet/steam outlet, from HBM's Nuclear Tech Mod 1.7.10 to Minecraft 1.20.1 / Forge 47.4.29.

## Files

New (all under `port-1.20.1/src/main/java/com/hbm/port/machine/rbmk`):

- `RbmkAuxRegistration.java` — blocks, items, block entity types, menu types, creative tab.
- `RbmkAuxClient.java` — client screen binding.
- `RbmkAuxColumnBlock.java` — single-block column that opens the entity's menu.
- `RbmkSlottedEntity.java` — slot array / `WorldlyContainer` / `items` NBT base.
- `RbmkBoilerEntity.java`, `RbmkBoilerMenu.java`, `RbmkBoilerScreen.java`.
- `RbmkCoolerEntity.java`.
- `RbmkHeaterEntity.java`, `RbmkHeaterMenu.java`, `RbmkHeaterScreen.java`.
- `RbmkOutgasserEntity.java`, `RbmkOutgasserRecipes.java`, `RbmkOutgasserMenu.java`,
  `RbmkOutgasserScreen.java`.
- `RbmkStorageEntity.java`, `RbmkStorageMenu.java`, `RbmkStorageScreen.java`.
- `RbmkAutoloaderBlock.java`, `RbmkAutoloaderEntity.java`, `RbmkAutoloaderMenu.java`,
  `RbmkAutoloaderScreen.java`.
- `RbmkSteamPortEntity.java`, `RbmkSteamInletEntity.java`, `RbmkSteamOutletEntity.java`,
  `RbmkSteamPortBlock.java`, `RbmkSteamPortItem.java`.
- `RbmkAuxGameTests.java`.

Modified (stage 1/2a files, additive only):

- `RbmkRegistration.java` — one call to `RbmkAuxRegistration.register(modBus)`.
- `RbmkRodEntity.java` — `coldEnoughForAutoloader()` (hull heat <= 1,000 TU).
- `RbmkNeutronStream.java` — the original `OUTGASSER` receiver branch.
- `HbmFluids.java` — six appended fluid types (ids 32..37), see below.

Resources: blockstates, block/item models, side/top textures, five GUI textures, eight loot
tables and `data/hbm/tags/blocks/rbmk_aux.json` under `port-1.20.1/src/main/resources`.

Lang fragments: flat `merge/rbmk3/lang_<code>.json` objects (the same format as
`build_pwr_lang.py`) for `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`,
`uk_ua`, `zh_cn`. Values come from the original `tile.rbmk_*.name`,
`container.rbmk*` and `tile.rbmk_steam_*.desc` entries; missing translations fall back to
`en_US`. The `$` newlines of the 1.7.10 lang files became JSON `\n`.

## Blocks

| id | class | hardness / resistance | texture |
|---|---|---:|---|
| `rbmk_boiler` | `RbmkBoilerEntity` | 3 / 30 | `rbmk_boiler_side`, `rbmk_boiler_top` |
| `rbmk_cooler` | `RbmkCoolerEntity` | 3 / 30 | `rbmk_cooler_side`, `rbmk_cooler_top` |
| `rbmk_heater` | `RbmkHeaterEntity` | 3 / 30 | `rbmk_heater_side`, `rbmk_heater_top` |
| `rbmk_outgasser` | `RbmkOutgasserEntity` | 3 / 30 | `rbmk_outgasser_side`, `rbmk_outgasser_top` |
| `rbmk_storage` | `RbmkStorageEntity` | 3 / 30 | `rbmk_storage_side`, `rbmk_storage_top` |
| `rbmk_autoloader` | `RbmkAutoloaderEntity` | 50 / 60 | `rbmk_autoloader` |
| `rbmk_steam_inlet` | `RbmkSteamInletEntity` | 50 / 60 | `rbmk_steam_inlet` |
| `rbmk_steam_outlet` | `RbmkSteamOutletEntity` | 50 / 60 | `rbmk_steam_outlet` |

All are pickaxe blocks in the original. Static cube models only: no TESR, no lids, no covers, no
pipe overlay, no sounds.

## Original values carried over

| column | values |
|---|---|
| boiler | feed `WATER` 10,000 mB; steam `STEAM` 1,000,000 mB; `HEAT_PER_MB_WATER = RBMKDials.getBoilerHeatConsumption` = 0.1; steam output `waterUsed * 100 / steamFactor`; factors STEAM 1, HOTSTEAM 10, SUPERHOTSTEAM 100, ULTRAHOTSTEAM 1000; heat floors 100 / 300 / 450 / 600; ULTRAHOTSTEAM branch uses `steamProduced = (heatProvided / 0.1) * 100 / 1000` and limits by feed; compressor button cycles STEAM -> HOTSTEAM -> SUPERHOTSTEAM -> ULTRAHOTSTEAM -> STEAM; vent delay 20 + rand(10) when the tank overfills |
| cooler | cold `PERFLUOROMETHYL_COLD` 4,000 mB; warm `PERFLUOROMETHYL` 4,000 mB; 50 mB in/out per operation; 200 TU removed from every non-null RBMK column in the 5 x 5 area at the cooler's Y level, floor 20 TU; cache refreshed every 60 ticks |
| heater | `COOLANT` 16,000 mB in; `COOLANT_HOT` 16,000 mB out; 1 identifier slot; first `FT_Heatable` step; `TU_PER_DEGREE = 2,000 * heat-exchanger efficiency`; ops limited by feed, output space and `floor(tempRange * TU_PER_DEGREE / step.heatReq)`; heat cost `(step.heatReq * ops / TU_PER_DEGREE) * efficiency`; retype only with a fluid identifier while `heat <= 50` or the feed is empty |
| outgasser | 2 slots; `TRITIUM` 64,000 mB; `duration = 10,000`; progress `+= flux * min(1 - fluxRatio * 0.8, 1) * outgasserMod`; processes when progress > 10,000; input slot 0, output slot 1; no flux threshold other than `canProcess` |
| storage | 12 rod slots; one compaction pass every 10 game ticks; load into slot 11, unload from slot 0; only `RbmkFuelRodItem` accepted |
| autoloader | 18 slots (0..8 input, 9..17 output); piston speed 0.005/tick (about 200 ticks); 40-tick delay at each end; start scan every 20 ticks; cycle default 50, adjustable 5..95 in steps of 5; `hasFuel` needs enrichment * 100 >= cycle; `hasSpace` needs an empty output slot; unloads a rod with hull heat <= 1,000 TU and inserts an input rod with enrichment >= cycle |
| inlet | `WATER` 32,000 mB; with ReaSim boilers enabled moves up to 16,000 mB into each horizontal column's `reasimWater` |
| outlet | `SUPERHOTSTEAM` 32,000 mB; with ReaSim boilers enabled pulls up to 16,000 mB from each horizontal column's `reasimSteam` |

Console integration: `BOILER`, `COOLER`, `HEATEX`, `OUTGASSER` and `STORAGE` column types and the
original `getNBTForConsole` keys (`water`/`maxWater`/`steam`/`maxSteam`/`type`/`hottype`/`gas`/
`maxGas`/`progress`) are produced, so the stage 2a console sees these columns.

## Fluids added to `HbmFluids`

Appended after `PUF6` so existing ids stay stable:

| id | fluid | original values |
|---:|---|---|
| 32 | `HOTSTEAM` | `0xE7D6D6`, 300 K, GASEOUS, UNSIPHONABLE, coolable to STEAM 1->10 at 2 TU |
| 33 | `ULTRAHOTSTEAM` | `0xE39393`, 600 K, GASEOUS, UNSIPHONABLE, coolable to SUPERHOTSTEAM 1->10 at 120 TU |
| 34 | `TRITIUM` | `0x000099`, room temperature, FT_Flammable(5,000), FT_Combustible(HIGH, 10,000), GASEOUS, FT_VentRadiation(0.001) |
| 35 | `PERFLUOROMETHYL` | `0xBDC8DC`, 15 K, LIQUID, FT_Heatable 300 TU / 1 mB -> PERFLUOROMETHYL_HOT |
| 36 | `PERFLUOROMETHYL_COLD` | `0x99DADE`, -150 K, LIQUID, FT_Heatable(PA) 300 TU / 1 mB -> PERFLUOROMETHYL |
| 37 | `PERFLUOROMETHYL_HOT` | `0xB899DE`, 250 K, LIQUID, FT_Coolable(PERFLUOROMETHYL, 1, 1, 300) |

`SUPERHOTSTEAM` now also has its original `FT_Coolable(HOTSTEAM, 1, 10, 18)` step. The three
higher-pressure WATER heatable steps are deliberately not added to `HbmFluids`: the ported heat
boiler contract asserts exactly one WATER step, and the RBMK boiler implements the pressurization
with its own original compressor arithmetic.

## Structural simplifications / deviations

1. **Single block instead of dummyable columns.** The original boiler/cooler/heater/outgasser/
   storage are `RBMKBase` four-block dummyable columns and the autoloader is a nine-block
   `BlockDummyable` tower. Stage 2b has no dummyable RBMK shell, so each is one cube with the core
   behavior and the original base texture. Column height and lids do not exist.
2. **Ports.** `ModulePortManFluidAdaptive`, the `rbmk_loader` connector variants and the
   `TilePort`/`TilePortShapes` FIFO are not ported. The boiler/heater/cooler/outgasser implement
   the standard `IFluidStandardTransceiver`/`IFluidStandardSender` tanks instead, so any adjacent
   UNINOS duct subscribes directly. The inlet/outlet blocks themselves are the connection points.
3. **Autoloader target.** The original resolves `findCore` of the `RBMKBase` directly below. With
   single-block columns the block below is the rod column itself. As an adaptation for the
   compact layout, the four horizontal neighbours are used when there is no rod column below.
   The transfer itself uses `IRbmkLoadable`.
4. **No effects.** No TESRs, lid models, pipe overlays, autoloader piston animation, looped
   sound, particles or steam vent sounds. The server-side vent delay, piston state and progress
   are kept. No client `renderPiston` interpolation.
5. **No explosion/meltdown debris.** The original column `onMelt` debris/port-network explosion
   handling is not ported; the inherited stage-1 meltdown path removes the block.
6. **GUI model.** Menus use `ContainerData` for the tank/progress fields; large tanks are scaled
   (boiler steam and outgasser gas to 0..1000) because vanilla container data is short-sized.
   Tanks are drawn as colour fills rather than the 1.7.10 fluid atlas.
7. **Tank clamp vs. boiler vent.** `HbmFluidTank.setFill` clamps every write to `[0, max]` (the
   stage-1 tank contract), while the original boiler let the steam tank overfill and only then
   clamped/vented. The boiler keeps the overfill branch and the 20 + rand(10) vent delay for
   parity, but the branch is unreachable in this port: steam is capped at 1,000,000 mB instead of
   venting. No particles/sound are produced either way.
8. **Outgasser recipes.** Only solid-output default recipes whose items exist are ported:
   `ingot_th232` -> `ingot_thorium_fuel`, `nugget_th232` -> `nugget_thorium_fuel`,
   `billet_th232` -> `billet_thorium_fuel`, `minecraft:potato` -> `minecraft:poisonous_potato`.
   Lithium, gold, mushroom-block, coal/tar and PVC recipes are omitted because their inputs or
   outputs (lithium forms, `ingot_au198`, `mush`, syngas/colloid/coaloil/radiosolvent) are not
   ported. The gas tank still uses the original `TRITIUM` type and 64,000 mB.
9. **No crafting recipes for the blocks.** The original recipes need components that are not in
   this slice; the blocks are registered in the Functional Blocks creative tab only.
10. **Fluid container side effect.** Adding the six fluids makes the generic fluid-container
    registry create their normal tank/barrel variants automatically; no item ids were added by
    hand.

## Pickaxe tag / merge note

The eight blocks are listed in `data/hbm/tags/blocks/rbmk_aux.json` (tag `#hbm:rbmk_aux`). The
shared `data/minecraft/tags/blocks/mineable/pickaxe.json` was **not** edited, per the slice rules.
At merge time add one line:

```json
"#hbm:rbmk_aux"
```

to that file, next to the existing `#hbm:rbmk_panels` entry. Until then the blocks have the
original `requiresCorrectToolForDrops()` property but no correct-tool tag, so they will not drop
when mined; this is a merge-time wiring issue, not a missing loot table. All eight loot tables are
present.

## Tests

`RbmkAuxGameTests` (10 tests, template `empty`, ticks driven directly):

1. `auxiliaryBlocksMatchTheOriginal` — ids, hardness/resistance, item forms, entity/menu types,
   slice pickaxe tag.
2. `boilerConvertsWaterAndDrawsOriginalHeat` — 900 TU -> 9,000 mB water -> 900,000 mB steam,
   heat 100; below-floor gate; HOTSTEAM factor 10.
3. `boilerCompressorCyclesTheFourSteamTypes` — the four-step compressor.
4. `coolerRemovesOriginalHeatAndConsumesCoolant` — 50 mB in/out and 200 TU from the cooler and
   its neighbour.
5. `heaterUsesOriginalHeatExchangerArithmetic` — 2,666 ops, 13,334 mB feed left, 2,666 mB hot
   coolant, heat 600.1; below-floor gate.
6. `outgasserFluxGateAndProgress` — 5,000 + 2,000 (ratio 1 -> 0.2 efficiency) + 4,000 crosses
   10,000, consumes the input and emits the output; empty input gives no progress.
7. `storageKeepsTwelveRodSlotsAndCompacts` — 12 slots, load slot 11, unload slot 0, rod-only rule,
   one-slot compaction pass.
8. `autoloaderLoadsAndUnloadsAnAdjacentRodColumn` — loads a fresh rod, then unloads the depleted
   rod and inserts the next one.
9. `steamPortsMoveReasimWaterAndSteam` — 16,000 mB water and 5,000 mB steam through the ports.
10. `auxiliaryNbtRoundTrips` — boiler, heater, outgasser, storage and autoloader.

Command, from `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Full tail in `merge/rbmk3/TEST_OUTPUT.txt`:

```
726 tests are now running!
========= 726 GAME TESTS COMPLETE ======================
All 726 required tests passed :)
====================================================
BUILD SUCCESSFUL in 1m 28s
```

That is the 716 tests that existed before this slice plus these 10.
