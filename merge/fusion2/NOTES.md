# Fusion stage 2 — breeder, collector, boiler, MHDT, coupler, plasma forge

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-fusion2` (not committed).
Project: `port-1.20.1` (Forge 47.4.29, Java 17), package `com.hbm.port.machine.fusion`.
Original: `src/main/java/com/hbm` (1.7.10 NTM), files listed at the end.

## What was ported

Six machines, all as one functional block each, with the original ids, hardness, resistance,
textures, sounds-free static models, block entities, two menus and two screens:

| registry id | original block | original tile | GUI |
|---|---|---|---|
| `fusion_breeder` | `MachineFusionBreeder` (6x4x5 dummyable) | `TileEntityFusionBreeder` | `ContainerFusionBreeder` + `GUIFusionBreeder` |
| `fusion_collector` | `MachineFusionCollector` (6x4x9 dummyable) | `TileEntityFusionCollector` | none |
| `fusion_boiler` | `MachineFusionBoiler` (8x4x9 dummyable) | `TileEntityFusionBoiler` | none |
| `fusion_mhdt` | `MachineFusionMHDT` (8x3x14 + pods) | `TileEntityFusionMHDT` | none |
| `fusion_coupler` | `MachineFusionCoupler` (3x4x3 dummyable) | `TileEntityFusionCoupler` | none |
| `fusion_plasma_forge` | `MachineFusionPlasmaForge` (large frame) | `TileEntityFusionPlasmaForge` | `ContainerMachinePlasmaForge` + `GUIMachinePlasmaForge` |

Block properties come from `ModBlocks`: every one of the six is `Material.iron`,
`setHardness(5.0F)`, `setResistance(60.0F)`, `machineTab`, texture `block_steel` (the visible shape
was a TESR in the original). The port keeps `block_steel` as a static `cube_all` model with a
horizontal `facing` property; the port has no machine tab, so the six block items go to the
functional-blocks tab.

## Geometry: collapsed multiblocks and the node convention

The original classes extend `BlockDummyable` and build a body of proxy blocks plus, for some of
them, `MultiblockHandlerXR` extensions. The port collapses each machine into the single functional
block, exactly like stage 1's klystron:

* the block's front face is the side the player faces when placing (the original
  `getBlockMetadata() - 10` direction);
* fluid and energy participate per adjacent face, because the port's `FluidNodespace` and
  `UniNodespace` subscribe any neighbouring `IFluidUser`/`IEnergyHandler` (there is no port-cell
  layer any more);
* the fusion network node keeps the original `y + 2`. The original offsets are measured from the
  multiblock core; with the body gone the port shortens them to the cell just outside the block:
  * breeder, collector, boiler, MHDT: one cell **behind** the block (`rearNode`). The original nodes
    were 2 / 2 / 4 / 6 blocks in front of the core, facing away from the front face, each with an
    outward connection one cell further.
  * coupler, plasma forge: one cell to **each side** (`lateralNode`, the original
    `getRotation(UP)` axis). The coupler therefore keeps its klystron node on one side and its
    plasma node on the other.

A machine connects to a torus port when its node cell equals the torus node cell
(`core + dir * 7`, `y + 2`); the game tests place them that way.

## Machine values (all original)

### Breeder (`TileEntityFusionBreeder`)
* capacity `10_000` flux; progress completes when `progress > capacity` (strictly greater).
* two 16,000 mB tanks (`NONE`), slot 0 fluid identifier, slot 1 input, slot 2 output.
* `receivesFusionPower() == false`: it only uses the neutron flux.
* solid branch: `OutgasserRecipes`. The port reuses the existing
  `RbmkOutgasserRecipes` subset (thorium-232 ingot/nugget/billet -> thorium fuel, potato ->
  poisonous potato). The original `meteorite_sword_irradiated` special case is omitted (no such
  item).
* liquid branch: `FluidBreederRecipes`, 1,000 mB in -> 1,000 mB out, original table
  GAS -> SYNGAS, LIGHTOIL -> REFORMGAS, LIGHTOIL_CRACK -> REFORMGAS.
  **Neither SYNGAS nor REFORMGAS exists in `HbmFluids`**, so the resolved table is empty and the
  liquid mode is inert. The three declared entries are kept verbatim in
  `FusionBreederRecipes.DECLARED` and covered by a game test; no substitute recipe was invented.

### Collector (`TileEntityFusionCollector`)
* no inventory, no tanks, no tick logic beyond node registration.
* registers as a plasma receiver without being an `IFusionPowerReceiver` (as in the original) and
  implements `FusionTorusEntity.IFusionCollectorBonus`; the torus adds the original
  `collectors * 0.5` bonus speed per port.

### Boiler (`TileEntityFusionBoiler`)
* tanks: WATER 32,000 mB in, SUPERHOTSTEAM 32,000 mB out (fixed types).
* `steamCycles = min(fusionPower / heatReq, min(water, output space))`, water and steam move 1:1;
  `heatReq` is the first `FT_Heatable` step of the tank type, i.e. the original 200 TU per 1 mB for
  water. 10,000 TU -> 50 mB.
* `plasmaEnergy` is display state, synced once per tick and cleared; no plasma, no conversion.

### MHDT (`TileEntityFusionMHDT`)
* tanks: PERFLUOROMETHYL_COLD 4,000 mB in, PERFLUOROMETHYL 4,000 mB out.
* `power = floor(plasmaEnergy * 1.35)`; below `MINIMUM_PLASMA = 5_000_000` the result is halved.
* `COOLANT_USE = 50` mB per tick while cool; cooling needs 50 mB cold and 50 mB free hot space.
  The original moves the coolant every cool tick even without plasma; kept.
* energy provider with `getMaxPower() == power` (the original buffer semantics), so the power net
  can drain the whole tick output. The config override of `MINIMUM_PLASMA` is not ported, the
  constant keeps the original default.

### Coupler (`TileEntityFusionCoupler`)
* klystron node on one side subscribed as provider, plasma node on the other as receiver.
* every received plasma packet is added to the first loaded `FusionTorusEntity` of the klystron
  net (`torus.klystronEnergy += fusionPower`, original loop with `break`).

### Plasma forge (`TileEntityFusionPlasmaForge`)
* 16 slots: 0 battery (inert), 1 blueprint (inert), 2 booster, 3..14 twelve recipe inputs, 15 output.
* input tank 16,000 mB, grown to `max(fill, recipe_amount * 2, 16_000)` by the original
  `ModuleMachinePlasma.setupTanks`.
* `maxPower = recipe.power * 100` while a recipe is selected, never below 100,000 and never below
  the current buffer. Default 10,000,000.
* speed `booster > 0 ? 4 : 1`, progress `min(speed / duration, 1)` per tick, `recipe.power` HE per
  tick, input consumed and output produced on completion, `progress -= 1` only if the recipe can
  run again (`ModuleMachineBase.process`).
* ignition `recipe.ignitionTemp <= plasmaEnergySync`; no recipe means no ignition requirement.
* a running forge relays `ceil(plasmaEnergySync * 0.75)` TU, the neutron flux and its plasma colour
  to every receiver of its provider node.
* booster table: 14 of the original 20 entries (see below), 1 item -> its tick count, decremented
  once per processing tick.

## Recipe table: plasma forge

Seven of the original entries, all with the original `setInputEnergy`, `setup(duration, power)`,
input counts and output. The remaining original entries need items or fluids that are not ported
(chlorophyte/euphemium/dineutronium, singularities, ICF and DFC parts, the expensive-mode composite
items, sulfur acid/lubricant/solvent), so they are omitted instead of being replaced.

| recipe | ignition TU | duration | power HE/t | inputs | output |
|---|---|---|---|---|---|
| `plsm.weldiron` | 500,000 | 50 | 100 | 2x `plate_cast_iron` | `plate_welded_iron` |
| `plsm.weldsteel` | 500,000 | 50 | 500 | 2x `plate_cast_steel` | `plate_welded_steel` |
| `plsm.weldcopper` | 500,000 | 50 | 1,000 | 2x `plate_cast_copper` | `plate_welded_copper` |
| `plsm.weldtitanium` | 500,000 | 300 | 50,000 | 2x `plate_cast_titanium` | `plate_welded_titanium` |
| `plsm.weldaluminium` | 500,000 | 150 | 10,000 | 2x `plate_cast_aluminium` | `plate_welded_aluminium` |
| `plsm.weldtungsten` | 500,000 | 600 | 250,000 | 2x `plate_cast_tungsten` + 1,000 mB OXYGEN | `plate_welded_tungsten` |
| `plsm.fusionvessel` | 3,000,000 | 1,200 | 2,000,000 | 6x64 `fusion_component` (variant 0), 3x64 (variant 3), 2x64 (variant 2), 4x `circuit_quantum` | `fusion_torus` |

The six welded plates keep the original `autoswitch.weldPlates` group and its declaration order, so
the forge swaps to the material of the first input after a wrong recipe is selected (the original
`ModuleMachineBase.canProcess` autoswitch).

Boosters (`TileEntityFusionPlasmaForge.boosters`, original order and tick counts, ported items):

| item | ticks | item | ticks |
|---|---|---|---|
| `powder_co60` | 200 | `powder_i131_tiny` | 60 |
| `powder_sr90_tiny` | 40 | `powder_i131` | 600 |
| `powder_sr90` | 400 | `powder_xe135_tiny` | 60 |
| `nugget_au198` | 60 | `powder_xe135` | 600 |
| `billet_au198` | 360 | `powder_cs137_tiny` | 50 |
| `ingot_au198` | 600 | `powder_cs137` | 500 |
| `powder_au198` | 600 | `powder_at209` | 1,200 |

Skipped: CO60 nugget/billet/ingot and SR90 nugget/billet/ingot (no port item yet).

## Deviations and omissions

1. **Multiblocks collapsed** into single blocks; no dummyables, no proxy blocks, no
   `MultiblockHandlerXR` extensions, no render bounding boxes. See the node convention above.
2. **No TESRs.** The original machines are invisible without their renderers (the block texture is
   `block_steel`); the port renders the static steel cube. The breeder/collector/MHDT/forge rotor,
   ring and arm animations, the plasma colour on the vessel, the MHDT rotor and the boiler sight
   glass are not ported.
3. **No audio.** `hbm:block.boilerGroan` (boiler, 1 in 200 per conversion) and
   `hbm:turbineLargeLoop` (MHDT) are not in the port's sound assets; the calls are omitted.
4. **No battery item.** `IBatteryItem` is not ported, so the forge battery slot is inert and the
   buffer is fed by the energy network (`IEnergyReceiver`) instead of `Library.chargeTEFromItems`.
   The klystron and torus already made the same choice.
5. **No blueprints.** The blueprint slot of the forge is inert and recipes are not pooled (the
   original pools them only in 528 mode, which the port does not have), so every ported recipe is
   always selectable. The original scrollable recipe list becomes "click the selector box to cycle
   to the next ported recipe", sent over a slice-local control channel.
6. **No OpenComputers / redstone-over-radio.** The six components (`ntm_fusion_breeder`,
   `ntm_fusion_boiler`, `ntm_fusion_mhdt`) and their callbacks, and the ROR values of the MHDT and
   the forge (`output`, `progress`, `recipe`, `active`, `booster`, `plasma`), are not ported.
7. **No config.** The MHDT `L:minimumPlasma` config key is not ported; the constant keeps the
   original default 5,000,000.
8. **Liquid breeder inert** until SYNGAS/REFORMGAS exist (see above).
9. **Outgasser table is the port subset** (thorium and potato); the lithium, gold, mushroom, coal
   and PVC recipes need items or fluids that are not ported.
10. **Forge table is the port subset** (7 of the original entries) and the booster table is 14 of
    the original 20 rows.
11. **Breeder GUI tank rendering** uses coloured fills instead of the original tank overlay
    sprites; the tank, progress and gauge positions are the original ones.
12. **Menu quick-move** is implemented (`ContainerFusionBreeder.transferStackInSlot`,
    `ContainerMachinePlasmaForge.transferStackInSlot`), but `SlotCraftingOutput`'s achievement hook
    and `SlotNonRetarded`'s extra checks have no counterpart and are replaced by plain slots with
    `mayPlace` guards.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/fusion/`):

* `FusionStage2Registration` – blocks, block items, six block entities, two menus, creative tab,
  control channel; called from `FusionRegistration.register` (one added line).
* `FusionMachineBlock` – the six blocks, facing, tickers, `rearNode` / `lateralNode`.
* `FusionBreederEntity`, `FusionCollectorEntity`, `FusionBoilerEntity`, `FusionMhdtEntity`,
  `FusionCouplerEntity`, `FusionPlasmaForgeEntity`.
* `FusionBreederMenu`, `FusionPlasmaForgeMenu`, `FusionBreederScreen`, `FusionPlasmaForgeScreen`,
  `FusionStage2Client`.
* `FusionBreederRecipes`, `FusionForgeRecipes`, `Fusion2Data`, `FusionForgeControlNetwork`.
* `FusionStage2GameTests` – 13 game tests.

Resources:

* `assets/hbm/blockstates/fusion_{breeder,collector,boiler,mhdt,coupler,plasma_forge}.json`
* `assets/hbm/models/block/…json`, `assets/hbm/models/item/…json` (same six)
* `assets/hbm/textures/gui/reactors/gui_fusion_breeder.png`, `gui_fusion_plasmaforge.png`
  (copied from the original assets)
* `data/hbm/loot_tables/blocks/…json` (same six)
* `data/hbm/tags/blocks/fusion2_mineable.json` (slice-local pickaxe list) and the single tag
  reference `#hbm:fusion2_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`
  (the merged pickaxe tag is a single file, so the reference has to live there; the block list
  itself stays slice-local, like stage 1's `#hbm:fusion_mineable`).

Lang: `merge/fusion2/lang_<code>.json` for the ten locales, generated by
`merge/fusion2/build_lang.py` from the original `.lang` files:
`block.hbm.fusion_{breeder,collector,boiler,mhdt,coupler,plasma_forge}` =
`tile.fusion_*.name`, `container.hbm.fusion_breeder` = `container.fusionBreeder`,
`container.hbm.fusion_plasma_forge` = `container.machinePlasmaForge`. Locales without those keys
(fr_FR, it_IT, pl_PL) fall back to en_US. No existing lang JSON is edited.

## Tests

`FusionStage2GameTests`, 13 tests on the existing `fusion_layout` template:

1. `blocksMatchTheOriginal` – hardness 5, resistance 60, pickaxe tag, item, facing for all six.
2. `blockEntitiesAndMenusAreRegistered` – each block spawns its entity type; both menus exist; only
   the breeder and the forge have a GUI.
3. `nodesKeepTheOriginalHeight` – rear node and lateral nodes at `y + 2`.
4. `breederConsumesFluxAndOutputsTheOriginalItem` – capacity 10,000, `>` comparison, potato ->
   poisonous potato, no flux no progress.
5. `breederFluidTableKeepsTheOriginalValues` – the three declared fluid entries and the empty
   resolved table.
6. `boilerTurnsWaterIntoSuperhotSteam` – 10,000 TU -> 50 mB, sync/clear, no plasma, output cap.
7. `mhdtConvertsPlasmaToPower` – 13,500,000 HE, 50 mB coolant, sub-minimum halving, no coolant.
8. `collectorAddsTheOriginalBonusSpeed` – one collector -> 0.005 bonus.
9. `couplerFeedsTheKlystronNet` – 1,000,000 KyU reaches the torus through the real node net.
10. `plasmaForgeTableMatchesTheOriginal` – 7 recipes, values, group, boosters.
11. `plasmaForgeRunsAnExactRecipe` – `plsm.weldiron` in 50 ticks, 5,000 HE, output and input.
12. `plasmaForgeNeedsPlasmaAndBoostsSpeed` – no plasma, below ignition, 4x booster completes in 13
    ticks and burns 1,200-tick lifetime.
13. `nbtRoundTrips` – breeder, boiler, MHDT, forge (plus collector/coupler save).

## Verification

From `port-1.20.1`, with `run/world` deleted first:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (`merge/fusion2/TEST_OUTPUT.txt`):

```
[02:49:28] [Server thread/INFO] [minecraft/GameTestServer]: ========= 913 GAME TESTS COMPLETE ======================
[02:49:28] [Server thread/INFO] [minecraft/GameTestServer]: All 913 required tests passed :)
BUILD SUCCESSFUL in 1m 52s
```

913 = the 900 pre-existing tests plus the 13 fusion stage 2 tests; exit code 0.
