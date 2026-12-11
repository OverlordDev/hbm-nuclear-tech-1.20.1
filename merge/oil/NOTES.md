# Oil slice: pumpjack, oil deposits, OIL/GAS

Package: `com.hbm.port.machine.oil` (port-1.20.1). Worktree only; nothing committed.

## What was ported

### Fluids

`com.hbm.port.api.fluid.HbmFluids` gained two internal UNINOS types appended after `SPENTSTEAM`:

| fluid | id | colour | temperature |
|---|---|---|---|
| `OIL` | 6 | `0x020202` | 20 C (`HbmFluid.ROOM_TEMPERATURE`) |
| `GAS` | 7 | `0xFFFEED` | 20 C (`HbmFluid.ROOM_TEMPERATURE`) |

Existing ids were not touched. The reduced port `HbmFluid` does not model the original
`FT_Flammable` / `FT_Combustible` / `LIQUID` / `VISCOUS` / `GASEOUS` traits; only the colour,
temperature and id are kept. `com.hbm.port.fluid.HbmFluids` (the separate Forge `Fluid` layer) is
unchanged: the pumpjack tanks and UNINOS ports use the internal typed network, like the already
ported WATER/STEAM consumers.

### Blocks and items

| id | original values |
|---|---|
| `hbm:ore_oil` | Material.rock, hardness 5, resistance 10, `ore_oil` texture, drops one `oil_tar` (fortune `ore_drops`, never silk), pickaxe tag |
| `hbm:ore_oil_empty` | Material.rock, hardness 5, resistance 10, drops itself, pickaxe tag |
| `hbm:ore_oil_sand` | Material.sand falling block, hardness 0.5, resistance 1, step sound sand, `ore_oil_sand_alt` texture, drops itself, pickaxe tag |
| `hbm:oil_pipe` | Material.iron, hardness 5, resistance 10, `oil_pipe` texture, no item, no loot, pickaxe tag |
| `hbm:machine_pumpjack` | Material.iron, hardness 5, resistance 20, `block_steel` texture, drops itself, pickaxe tag |
| `hbm:machine_pumpjack_part` | invisible dummy, no item, no loot, pickaxe tag |
| `hbm:oil_tar` | the crude subtype (metadata 0) of the original six-subtype `oil_tar`; original texture, ingredients tab |

`ore_oil` keeps `BlockOre.onNeighborBlockChange`: if the block below is an empty deposit, the two
swap, so a pumped-out deposit column sinks one cell.

There is intentionally **no worldgen** for the deposits in this slice (no configured/placed
features, no `ore_oil_sand` feature). The blocks are registered, placeable and in the creative
tabs.

### Pumpjack

`PumpjackBlock` / `PumpjackPartBlock` / `PumpjackEntity` are the port of
`MachinePumpjack` + `TileEntityMachinePumpjack` + the shared `TileEntityOilDrillBase`:

* `getDimensions()` = `{3, 0, 0, 0, 0, 6}`, placement offset 0 (the clicked block is the core).
* `getAllDimensions()` = the exact five original arrays, including the two 9-element extras with
  `{backward, up, left}` offsets `{0, 0, -3}`.
* `getPorts()` = four ports at two and four blocks along `facing.getRotation(DOWN)`
  (`Direction.getCounterClockWise()` in 1.20), one cell to each side of the beam, pointing outward.
  All other dummy cells are invisible and have no block entity; the four port cells carry
  `PumpjackPartEntity`, which is both `IFluidProxy` and `IEnergyProxy`, like the original
  `TileEntityProxyCombo(false, true, true)`.
* The footprint is 36 blocks (4 layers of the 7-block main beam plus the two extra groups).
  Placement checks the same union the original `checkRequirement` checks (main box + the two
  irregular `{0,0,-1,1,-2,4}` / `{0,0,1,-1,-1,5}` shapes), not only the filled cells.
* `PumpjackEntity`: `maxPower = 250,000`, `consumption = 200 HE/t`, `delay = 25`,
  `oilPerDeposit = 750`, gas `50..250`, `drainChance = 0.025`, OIL and GAS `HbmFluidTank`s of
  64,000 each, `IFluidStandardTransceiver` (both tanks send, nothing receives) and
  `IEnergyReceiver` (250,000 buffer).
* Scan: from `y - 1` downward; oil pipes are skipped, a deposit is sucked, otherwise one block is
  drilled and replaced with `oil_pipe`; blocks with blast resistance >= 1000 set indicator 2;
  reaching the floor with only pipes sets indicator 1. `suckRec` is the original depth-first flood
  fill through `ore_oil_empty` with a 64-layer limit; one real deposit is drained per operation.
  `onSuck` adds 750 OIL, `50 + rand(201)` GAS, and replaces the deposit with `ore_oil_empty` with
  a 2.5% chance.
* NBT: `power`, `t0*`, `t1*` (tank prefix scheme) plus the normal item list. `indicator` is not
  saved, exactly like the original (it was only network state). `isLoaded` is cleared on chunk
  unload and removal.
* Container: the original `ContainerMachineOilWell` slots: battery `(8,58)`, oil container in/out
  `(94,22)`/`(94,58)`, gas in/out `(130,22)`/`(130,58)`, upgrades `(156,36)`/`(156,54)`, player
  inventory `(12,108)` and hotbar `(12,166)` on the 184 x 190 canvas. Inventory size is 8, so the
  seventh upgrade slot exists but is not in the menu, exactly as in the original container.
  Output slots are take-only; shift-click routes `MachineUpgradeItem` to slots 5..7.
* GUI: `GUIMachineOilWell` layout on `gui_well.png`: oil gauge `(76,22,16,52)`, gas gauge
  `(112,22,16,52)`, energy bar `(8,22,16,34)`, status lamp `(50,19)` using the original sprites,
  third-tank cover `(48,44)`. Power and tank amounts are split into low/high 16-bit words in
  `ContainerData` because 1.20 syncs data slots as shorts. The title is
  `container.hbm.pumpjack`.

### Registration

`OilRegistration` registers blocks, block items, block entities and the menu through
`DeferredRegister`. It is annotated `@Mod.EventBusSubscriber` and its static initialiser calls
`register(IEventBus)` with the HBM container's bus, because the task forbids editing `HbmPort`.
`register(IEventBus)` is public and idempotent for future central wiring. No `HbmPort.java`,
existing lang JSON or original source was edited. `data/minecraft/tags/blocks/mineable/pickaxe.json`
was extended with the six new blocks.

## Deviations (all deliberate, all documented here)

1. **Drill floor.** The original `getDrillDepth()` returns absolute world Y 5, i.e. the first
   layer above the five bedrock layers of a 1.7.10 world. 1.20 dimensions can start at -64, so the
   port uses `level.getMinBuildHeight() + 5`; this is identical to the original on a world whose
   floor is Y 0 and otherwise preserves the intended "five layers above the build floor".
2. **Drill interval phase.** The original gates the drill with
   `world.getTotalWorldTime() % delay == 0`; the port uses an internal 25-tick counter. Cadence
   (one operation every 25 active ticks) and per-tick power drain (200 HE) are unchanged; the
   counter makes the game tests deterministic and avoids the world-time phase, which has no
   gameplay meaning here.
3. **Upgrades.** `UpgradeManagerNT`, `AFTERBURN` and the upgrade info provider are not ported.
   Slots 5 and 6 accept `MachineUpgradeItem` for compatibility but have no effect; `speedLevel`,
   `energyLevel` and `overLevel` stay at their level-0 values (200 HE, 25 ticks, no afterburn).
   The GUI's upgrade info panel is omitted.
4. **Radiation/asbestos venting.** `onDrill` is empty. The original places `gas_radon_dense` for
   uranium ore and `gas_asbestos` for asbestos ore; neither gas block nor the radiation system is
   in this port, and no substitute block was invented.
5. **Client animation.** `RenderPumpjack` (model, beam, rod, carriage) is not ported. The machine is
   a single visible steel core with invisible dummy cells, which matches the original
   `BlockDummyable` render type (-1) minus its TESR. `rot`, `prevRot` and `speed` are therefore not
   kept and there is no client ticker.
6. **Battery slot.** Slot 0 stays an item slot but cannot charge the buffer: the port has no
   `IBatteryItem`/`Library.chargeTEFromItems` API yet. Power comes from the energy network or
   directly (tests).
7. **Afterburn.** GAS is collected but never burned for HE. With the upgrade manager absent the
   original afterburn level is 0, so the original code would also burn 0 mB; only the level>0
   behaviour is missing.
8. **Direct core connections.** The fluid/power nodespaces resolve a proxy to its core and then
   call `canConnect(type, side)` without the originating port position. A duct or cable placed
   directly against the core can therefore subscribe the machine, whereas the original only
   exposed the four proxy cells. The four original ports are exact and all connect; the practical
   difference is limited to flush-against-core connections.
9. **No worldgen** for `ore_oil` / `ore_oil_sand`, as requested. No crafting, assembly or anvil
   recipe, as requested.
10. **Machine item persistence.** `IPersistentNBT` is not ported. Breaking a shell destroys the
    core with its loot and drops its inventory contents; breaking the core removes all parts and
    drops the machine item, but the item does not carry power/tank NBT.
11. **Oil tar subtypes.** The original `oil_tar` has six metadata subtypes (crude, crack, coal,
    wood, wax, paraffin). This slice registers the crude subtype only, which is the stack
    `ore_oil` drops. Other subtypes belong with the refinery chemistry.

## Tests

`PumpjackGameTests` (13 new game tests, template `oil_layout`, a 17 x 16 x 17 all-air structure):

1. `blocksKeepOriginalPropertiesAndLoot` — hardness/resistance, pickaxe tag, falling sand, loot
   tables, name keys, `ore_oil` -> one crude oil tar, `ore_oil_empty` -> itself.
2. `fluidsKeepOriginalValues` — ids 6/7, colours, 20 C, `hbmfluid.*` keys.
3. `buildsAndDismantlesMultiblock` — exact five `getAllDimensions` arrays, literal four port
   positions/directions, 36-block footprint, parts/proxies, shell break and core break.
4. `drillsDepositAfterTwentyFiveTicks` — nothing at 24 ticks, 750 OIL + 50..250 GAS at tick 25,
   200 HE per active tick.
5. `noPowerStopsDrilling` — 199 HE, 100 ticks, no production, indicator 2.
6. `bedrockBlocksTheDrill` — resistance >= 1000, no production, bedrock untouched.
7. `drillsShaftAndSkipsExistingPipes` — two pipe cells, then the deposit under them.
8. `tanksCapAtSixtyFourThousand` — clamping and stop with indicator 2.
9. `depositTurnsIntoEmptyDeposit` — 2.5% chance checked over 5,000 drains.
10. `portsConnectThroughFluidNodespace` — real duct + barrel through a port proxy.
11. `portsAcceptPowerFromCables` — real cable + provider through a port proxy into the buffer.
12. `savesAndLoadsOriginalKeys` — `power`/`t0`/`t1` round trip, no `indicator` key.
13. `menuKeepsOriginalSlotsAndValues` — 43 slots, original coordinates, take-only outputs,
    split values, upgrade shift-click.

Command (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 314 required tests passed :)` (301 existing + 13 new) and `BUILD SUCCESSFUL`.
The tail is in `merge/oil/TEST_OUTPUT.txt`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/`):

* `machine/oil/OilRegistration.java`
* `machine/oil/OilDepositBlock.java`
* `machine/oil/PumpjackBlock.java`
* `machine/oil/PumpjackPartBlock.java`
* `machine/oil/PumpjackPartEntity.java`
* `machine/oil/PumpjackEntity.java`
* `machine/oil/PumpjackLayout.java`
* `machine/oil/PumpjackMenu.java`
* `machine/oil/PumpjackScreen.java`
* `machine/oil/OilClientSetup.java`
* `machine/oil/PumpjackGameTests.java`
* `api/fluid/HbmFluids.java` (edited: OIL/GAS and id documentation)

Resources (`port-1.20.1/src/main/resources/`):

* `assets/hbm/blockstates/`: `ore_oil`, `ore_oil_empty`, `ore_oil_sand`, `oil_pipe`,
  `machine_pumpjack`, `machine_pumpjack_part`
* `assets/hbm/models/block/`: `ore_oil`, `ore_oil_empty`, `ore_oil_sand`, `oil_pipe`,
  `machine_pumpjack`
* `assets/hbm/models/item/`: `ore_oil`, `ore_oil_empty`, `ore_oil_sand`, `machine_pumpjack`,
  `oil_tar`
* `assets/hbm/textures/block/`: `ore_oil.png`, `ore_oil_empty.png`, `ore_oil_sand_alt.png`,
  `oil_pipe.png`
* `assets/hbm/textures/gui/machine/gui_well.png`
* `assets/hbm/textures/item/oil_tar_crude.png`
* `data/hbm/loot_tables/blocks/`: `ore_oil`, `ore_oil_empty`, `ore_oil_sand`,
  `machine_pumpjack`
* `data/hbm/structures/oil_layout.nbt`
* `data/minecraft/tags/blocks/mineable/pickaxe.json` (edited: six block ids)

Merge deliverables (`merge/oil/`): `lang_<code>.json` for all 10 locales, `TEST_OUTPUT.txt`,
`NOTES.md`.
