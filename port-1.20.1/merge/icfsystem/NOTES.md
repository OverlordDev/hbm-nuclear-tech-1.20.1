# ICF system (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.icf`.

Original sources: `com.hbm.blocks.machine.MachineICF`, `MachineICFController`,
`BlockICFStruct`, `BlockICFComponent`, `BlockICFLaserComponent`, `BlockICF`;
`com.hbm.tileentity.machine.TileEntityICF`, `TileEntityICFController`,
`TileEntityICFStruct`; `com.hbm.inventory.container.ContainerICF`,
`com.hbm.inventory.gui.GUIICF`; the `ModBlocks` registrations, the `Fluids.SODIUM` heating
trait and the `TileMappings` names.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/icf`):

- `IcfStructureLayout.java` - the exact `BlockDummyable` geometry of the 17 x 6 x 3 vessel, the
  408 body cells, the five port cells, the component variant scan, placement and dismantling.
- `IcfReactorBlock.java` / `IcfReactorEntity.java` - `MachineICF` / `TileEntityICF`: twelve slots,
  three tanks, the laser reaction, pellet depletion, sodium heating, the menu and NBT.
- `IcfPartBlock.java` / `IcfPartEntity.java` - the invisible dummies and the five
  inventory/fluid port proxies (`TileEntityProxyCombo().inventory().fluid()`).
- `IcfComponentBlock.java` - `BlockICFComponent`, the five vessel component variants.
- `IcfLaserComponentBlock.java` - `BlockICFLaserComponent`, the six laser array variants.
- `IcfStructBlock.java` / `IcfStructEntity.java` - `BlockICFStruct` / `TileEntityICFStruct`, the
  construction scan that converts the component shell into the core.
- `IcfControllerBlock.java` / `IcfControllerEntity.java` - `MachineICFController` /
  `TileEntityICFController`: flood-fill assembly, energy capacity, beam and damage.
- `IcfBlock.java` / `IcfBlockEntity.java` - `BlockICF` / `TileEntityBlockICF`, the assembled laser
  block that restores its original component and forwards energy from the five port cells.
- `IcfVariantItem.java` - the block item with the original metadata names (`icf_component.vessel`,
  `icf_laser_component.cell`, ...) read from the vanilla `BlockStateTag`.
- `IcfMenu.java` / `IcfScreen.java` - `ContainerICF` / `GUIICF`, 248 x 222.
- `IcfRegistration.java` - the six blocks, six items, five block entities, the menu and the
  original `Fluids.SODIUM` heating trait.
- `IcfAutoRegistration.java` - mod-bus subscriber calling `register(IEventBus)` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `IcfClient.java` - the `MenuScreens` binding.
- `IcfGameTests.java` - the 17 game tests.

Assets: blockstates and models for the six blocks, the seven block textures plus the five
component and six laser textures (copied byte for byte from the original pack), the original
`textures/gui/reactors/gui_icf.png`, loot tables for `icf`, `icf_controller`,
`struct_icf_core`, `icf_component` and `icf_laser_component` (the two variant blocks use the
vanilla `minecraft:copy_state` function so the dropped item keeps `variant`), the slice-local
`data/hbm/tags/blocks/icfsystem_mineable.json`, one appended reference line in
`data/minecraft/tags/blocks/mineable/pickaxe.json`, and the 40 x 12 x 24 all-air game-test
template `data/hbm/structures/icfsystem_layout.nbt`.

Helper scripts, kept next to the build like the earlier slices:
`port-1.20.1/build_icfsystem_assets.py`, `build_icfsystem_lang.py`,
`build_icfsystem_layout.py`.

## Exact values transferred

### Blocks (`ModBlocks`)

| id | original class | hardness / resistance | texture | light | item |
|---|---|---|---|---|---|
| `icf` | `MachineICF` (`BlockDummyable`) | 5 / 60 | `block_steel` | 0 | yes |
| `icf_controller` | `MachineICFController` | 5 / 60 | `icf_casing` + `icf_controller` front | 0 | yes |
| `struct_icf_core` | `BlockICFStruct` | 5 / 10 | `struct_icf_core` | 1 | yes |
| `icf_component` | `BlockICFComponent` (`BlockToolConversion`) | 5 / 60 | `icf_component` + `.vessel`, `.vessel_welded`, `.structure`, `.structure_bolted` | 0 | yes |
| `icf_laser_component` | `BlockICFLaserComponent` (`BlockEnumMulti`) | 5 / 60 | `icf_casing`, `icf_port`, `icf_cell`, `icf_emitter`, `icf_capacitor_side/top`, `icf_turbocharger` | 0 | yes |
| `icf_block` | `BlockICF` | 5 / 10 | `icf_block`, `icf_block_port` (metadata 1) | 0 | technical item, no creative entry |

All six are Material.iron in the original and set no step sound, so the port uses the default
stone sound. None of the original registrations sets a harvest level, so none of the port
blocks calls `requiresCorrectToolForDrops`; `#hbm:icfsystem_mineable` only adds pickaxe speed.
`icf_part` is the invisible dummy block and has no item and no loot.

### Vessel geometry (`MachineICF` + `BlockICFStruct`)

- `getDimensions()` = `{5, 0, 1, 1, 8, 8}`; extras `{1, 1, -1, 2, 8, 8}` and
  `{1, 1, 2, -1, 8, 8}` at `y + 3`; `getOffset()` = 1.
- Union: y 0..1 depth -1..1, y 2..4 depth -2..2, y 5 depth -1..1, lateral -8..8 =
  **408** cells. The core is the bottom centre; the 407 other cells are `icf_part`.
- Ports: `{0, 5, 0}` top and `{+/-6, 3, +/-2}` sides = **5** cells. The original
  `getPorts()` also has the bottom core cell itself.
- Component scan: variant 0 floor; variant 2 on `|dx| <= 2` and the `y = 3, dz = 0` spine;
  variant 4 outside `|dx| <= 2`; the struct block sits in the `(0, 0, 0)` hole.
- The struct scan runs every 20 ticks and converts itself to `icf` at metadata `structMeta + 10`
  (facing), then `fillSpace` replaces the component shell with the dummies.

### Laser controller (`TileEntityICFController`)

- `capacitorPower = 2,500,000`; `turboPower = 5,000,000`.
- `getMaxPower() = sqrt(capacitors) * 2,500,000 + sqrt(min(turbos, capacitors)) * 5,000,000`.
- `getPower()` clamps the buffer to the capacity; `setPower(0)` after each beam.
- Assembly: six-connected flood fill, max 1,024 blocks; casing/port terminate, cell/emitter/
  capacitor/turbo continue. `cellCount` is the contiguous cell chain from the controller,
  `emitterCount` the emitters adjacent to a valid cell, `capacitorCount` capacitors adjacent to
  a valid emitter, `turbochargerCount` turbos adjacent to a valid capacitor.
- Beam: up to 49 blocks; at every step a non-air block with blast resistance < 6,000 is
  destroyed and the beam stops. When the block is `icf`, the reactor at
  `beam + dir * 8` and `y - 3` receives `getPower()` as `laser` and `getMaxPower()` as
  `maxLaser`. Entities in the beam box take 50 fire damage and burn for 5 seconds.
- NBT: `power`, `assembled`, `cellCount`, `emitterCount`, `capacitorCount`,
  `turbochargerCount`, `portCount`, `p0..pN`.

### Reactor (`TileEntityICF`)

- `maxHeat = 1,000,000,000,000 TU`; tanks SODIUM 512,000 mB, SODIUM_HOT 512,000 mB,
  STELLAR_FLUX 24,000 mB.
- 12 slots: 0-4 fresh pellets, 5 active pellet, 6-10 depleted output, 11 fluid identifier.
  Sided slots `{0,1,2,3,4,6,7,8,9,10}`; insert only slots < 5 and only `icf_pellet`; extract only
  slots > 5.
- Fusing gate: `ItemICFPellet.getFusingDifficulty(pellet) <= laser`. Deuterium/tritium is
  **10,500,000 TU** (10,000,000 * 1.00 * 1.05). A muon pellet needs a quarter.
- On fuse: the laser is added to the pellet `depletion`; released heat is
  `laser * reactionMult(type1) * reactionMult(type2)` (deuterium/tritium = 1.25 * 1.50 = 1.875).
  At depletion >= max the active slot becomes `icf_pellet_depleted`. The pellet is not consumed
  on ignition; it is depleted over the ticks and only then replaced, exactly like the original.
- Without a fuse the core gains `laser * 0.25` heat.
- There is no separate progress/timer field in the original: every reaction and every sodium
  conversion is per tick, and `consumption`/`output` are the current tick's mB.
- Each tick: heating with the first `FT_Heatable` step of the input tank
  (SODIUM: 400 TU + 1 mB -> 1 mB SODIUM_HOT, ICF efficiency 3). `coolingCycles`, `heatingCycles`
  and `heatCycles` are the original minima; `consumption`/`output` are the per-tick mB.
- `stellarFlux += ceil(heat * 10 / maxHeat)` while fusing.
- Then `heat *= 0.999` and is capped at `maxHeat`; `laser`/`maxLaser` are cleared.
- Depleted pellet ejection to the first free slot 6..10 and fresh pellet insertion from 0..4.
- NBT: items, `heat`, `t0..t2` (tank fill/max/type/pressure). `laser`, `maxLaser`, `heatup`,
  `consumption` and `output` are transient, exactly like the original.

### GUI (`ContainerICF` / `GUIICF`)

- 248 x 222 `gui_icf.png`, top 248 x 114 and inventory 176 x 108 at (36, 122).
- Slots 0-4 at (80 + 18i, 18), active at (116, 54), outputs at (80 + 18i, 90), identifier at
  (44, 90), player inventory at (44, 140) and hotbar at (44, 198).
- Tanks at x 44/188/224, y 18, 16 x 70; laser bar at x 8; heat gauge at (196, 98).
- The original controller has **no GUI**; its right click is the assembly action only. This is
  transferred as-is.

## Recipes

The 1.7.10 tree has no crafting table recipes for these blocks. All eleven original Plasma Forge
recipes (`plsm.icfcell`, `icfemitter`, `icfcapacitor`, `icfturbo`, `icfcasing`, `icfport`,
`icfcontroller`, `icfscaffold`, `icfvessel`, `icfstructural`, `icfcore`) are gated behind
`POOL_PREFIX_528 + "chlorophyte"` and require ingredients that are not in the port
(`glass_quartz`, hard plastic ingots, `wireDense` ND/SBD/DNT/MAGTUNG, `item_expensive`, CMB
tubes, `bolt_dura`). The ported plasma forge is the stage-2 machine, not the recipe-adding
step, so **all ICF blocks and both variant blocks are creative-only**. The `icf_component`
torch upgrade (1 -> 2) needs a bismoid bronze cast plate and the bolt upgrade (3 -> 4) needs a
steel cast plate plus four dura bolts; neither exists in the port, so the welded/riveted
variants are creative-only too. Nothing was invented.

## Language

`merge/icfsystem/lang_<code>.json` and the identical `port-1.20.1/merge/icfsystem/` copy for the
ten locales `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`, generated
with Python UTF-8 from the original `.lang` files. Keys (18):

- `block.hbm.icf` <- `tile.icf.name`
- `block.hbm.icf_controller` <- `tile.icf_controller.name`
- `block.hbm.icf_block` <- `tile.icf_block.name`
- `block.hbm.struct_icf_core` <- `tile.struct_icf_core.name`
- `block.hbm.icf_component` / `.vessel` / `.vessel_welded` / `.structure` / `.structure_bolted`
- `block.hbm.icf_laser_component` and `.casing` / `.port` / `.cell` / `.emitter` /
  `.capacitor` / `.turbo`
- `container.hbm.machineICF` <- `container.machineICF`
- `hbmfluid.trait.coolantICF`

Per-key en_US fallback: `fr_fr` and `pl_pl` have none of these keys; `de_de` and `it_it` miss
only `hbmfluid.trait.coolantICF`; every other locale carries the original value. No existing
lang JSON was edited.

## Deviations

1. **No controller GUI.** The original `TileEntityICFController` has no container or screen; its
   only interaction is the assembly click. The reactor GUI (`GUIICF`) is ported in full. The
   brief's "controller GUI" is therefore represented by the assembly interaction, not invented.
2. **No TESRs, particles or sounds.** `RenderICF`, `RenderICFController` and
   `RenderICFMultiblock` are not ported; the blocks use their original static textures. The
   `AuxParticlePacketNT` hadron burst, the reddust beam particles and the satellite ray report
   are omitted. There was no sound in the original ICF code. The three GUI tank columns are
   drawn as flat fluid-colour fills at the original 16 x 70 coordinates; the original HBM tank
   sprite overlay is not ported.
3. **Controller config JSON not ported.** `IConfigurableMachine` (`icfLaser` with
   `I:capacitorPower`, `I:turboPower`) is replaced by the two constants
   `IcfControllerEntity.CAPACITOR_POWER`/`TURBO_POWER` with the same values.
4. **Assembly error markers omitted.** The original sends a red world marker packet with the
   failure text; a failed port assembly simply leaves `assembled = false`.
5. **Integration hooks omitted.** OpenComputers (`ntm_icf_reactor`), redstone-over-radio,
   EnergyControl and `IFluidCopiable` are not ported; they add no reactor arithmetic.
6. **Dummy metadata replaced by block states.** The original `BlockDummyable` metadata becomes a
   visible `icf_part` block with `dx`/`dy`/`dz`/`port`; parts dismantle the core like the other
   ported multiblocks and the core drops its contents.
7. **`icf_block` NBT uses a registry id.** Original `block` was the numeric block id and `meta`
   the metadata; the port stores the registry id string and the same integer `meta`, plus
   `cX`/`cY`/`cZ`.
8. **Variant item icons.** All five/six variants share the base block item model because 1.20.1
   item models cannot select on a `BlockStateTag`; placed blocks, names and dropped items keep
   the exact variant. The block textures themselves are all present and correct.
9. **Static assembly maps are local.** `MachineICFController.assembly/casings/...` were static;
   the port uses local maps so two players cannot corrupt each other's scan.
10. **`Fluids.SODIUM` heating trait installed by this slice.** The port's `HbmFluids` table
    omitted the original `FT_Heatable(400 TU, 1 mB, SODIUM_HOT, 1, ICF 3, PWR 2.5)`; it is added
    once in `IcfRegistration` so the ICF loop uses the original values without editing the shared
    fluid table.
11. **Laser block restoration.** Breaking an `icf_block` restores its original component state
    immediately (server `onRemove`) and the remaining blocks restore on their 20-tick core check,
    matching the original `breakBlock` + `TileEntityBlockICF` pair.
12. **No recipes.** See the recipe section; creative-only, original ingredients missing.
13. **Ported `FT_Heatable` guard.** The ICF loop ignores a heatable tank whose ported trait has no
    step instead of throwing, because the port's trait table can be incomplete; all ported ICF
    coolants (SODIUM, LEAD, MUG, ...) have their original first step.

## Tests

`IcfGameTests`, 17 tests on the slice-local 40 x 12 x 24 `icfsystem_layout` (registration,
variant tags and the six-block pickaxe audit use `empty`):

1. `registrationsKeepOriginalIdsAndValues`
2. `reactorStructureAssemblesFromComponentShell`
3. `incompleteComponentShellDoesNotAssemble`
4. `laserBelowTheExactThresholdDoesNotFuse`
5. `exactThresholdIgnitesAndAddsTheOriginalHeat`
6. `pelletDepletesIntoTheOriginalDepletedItemAndEjects`
7. `noLaserAndNoPelletDoesNothing`
8. `sodiumHeatingUsesTheExactOriginalCycles`
9. `fluidIdentifierRetypesTheSodiumTank`
10. `reactorNbtKeepsHeatTanksAndItems`
11. `controllerMaxPowerUsesTheOriginalSquareRoots`
12. `controllerFloodFillFindsTheChainsAndASinglePort`
13. `controllerBeamFeedsTheCoreAtTheOriginalOffset`
14. `controllerNbtRoundTripsTheOriginalKeys`
15. `assembledBlockNbtKeepsTheOriginalComponent`
16. `menuKeepsTheOriginalSlotLayout`
17. `allSixBlocksAreInTheSlicePickaxeList`

Build and tests, from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

The full log is `port-1.20.1/icfsystem_test_run.log`; the tail is `TEST_OUTPUT.txt`. Result:

```
All 1383 required tests passed :)
BUILD SUCCESSFUL
```
