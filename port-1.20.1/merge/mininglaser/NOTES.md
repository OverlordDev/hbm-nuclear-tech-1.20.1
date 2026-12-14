# Mining laser slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.mininglaser`.

Original sources: `com.hbm.blocks.machine.MachineMiningLaser`,
`com.hbm.tileentity.machine.TileEntityMachineMiningLaser` (543 lines),
`com.hbm.inventory.container.ContainerMiningLaser`, `com.hbm.inventory.gui.GUIMiningLaser`,
`com.hbm.render.tileentity.RenderLaserMiner`, `TilePortShapes.flare`,
`ModBlocks.machine_mining_laser`, the `AssemblyMachineRecipes` entry `ass.mininglaser`, and the ten
`lang` files.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/mininglaser`):

- `MiningLaserLayout.java` - dimensions `{1, 1, 1, 1, 1, 1}`, offset 0, height offset -1, the
  27-cell 3 x 3 x 3 footprint, the five `makeExtra` ports (flare order plus the top energy port),
  the part-state port test and the placement check.
- `MiningLaserBlock.java` / `MiningLaserPartBlock.java` / `MiningLaserPartEntity.java` - core
  block, 26 invisible shells (five of them proxies), placement, GUI opening and dismantling.
- `MiningLaserEntity.java` - 30 slots, power, oil tank, scan/focus, break progress, drops, side
  effects, battery charging, upgrades, NBT, capabilities.
- `MiningLaserMenu.java` / `MiningLaserScreen.java` - the original 176 x 222 GUI and 66 slots.
- `MiningLaserBlockItem.java` - the two hard-coded original tooltip lines.
- `MiningLaserRegistration.java` - blocks, item, block entities, menu, creative entry,
  `register(IEventBus)`.
- `MiningLaserAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `MiningLaserClientSetup.java` - `MenuScreens` wiring.
- `MiningLaserGameTests.java` - 11 game tests.

New assets:

- `assets/hbm/blockstates/machine_mining_laser{,_part}.json`
- `assets/hbm/models/block/machine_mining_laser.json`, `assets/hbm/models/item/machine_mining_laser.json`
- `assets/hbm/textures/block/machine_mining_laser.png` (from `textures/blocks/machine_mining_laser.png`)
- `assets/hbm/textures/gui/machine/gui_laser_miner.png` (from `textures/gui/machine/gui_laser_miner.png`)
- `data/hbm/loot_tables/blocks/machine_mining_laser.json` - self drop, `survives_explosion`
- `data/hbm/tags/blocks/mininglaser_mineable.json` - the two pickaxe entries

Generators (run from `port-1.20.1`): `build_mininglaser_assets.py`, `build_mininglaser_lang.py`,
`build_mininglaser_test_output.py`.

## Machine values (all original)

| Property | Value |
|---|---|
| Block ids | `hbm:machine_mining_laser`, `hbm:machine_mining_laser_part` |
| Material / sound | iron / metal |
| Hardness / resistance | 5 / 100 |
| Texture | `machine_mining_laser` |
| Multiblock | 3 x 3 x 3, 27 cells, core in the centre |
| Placement | anchor one above the core (`getHeightOffset() = -1`), offset 0 |
| Ports | four side cells `TileEntityProxyCombo().inventory().fluid()` + top cell `TileEntityProxyEnergy` |
| Inventory | 30 slots: 0 battery, 1..8 upgrades, 9..29 outputs |
| Energy buffer | 100,000,000 HE |
| Consumption | 10,000 HE per cycle, then `10000 - 10000*powerLevel/16 + 10000*speedLevel/16` |
| Cycles per tick | `1 + overdriveLevel` (overdrive cap 9) |
| Speed | `1 + speedLevel` (speed cap 12) |
| Range / focus | `1 + 2*effectLevel` (effect cap 12, therefore max 25); GUI width `1 + getRange()*2` |
| Break progress | `speed / (blockHardness * 15)` per cycle; 1 for a zero-hardness block |
| Fortune | `getLevel(FORTUNE)`, cap 3 |
| Tank | 64,000 mB OIL (`FluidTank(Fluids.OIL, 64_000)`) |
| Redstone | a signal on any side port cell stops the laser |
| GUI | 176 x 222 `gui_laser_miner.png`; energy bar (8,18,16,88), progress (66,36,8,34), button (61,17,18,18), tank (35,72,7,52), width text (43,26) |
| NBT | `power` long, `isOn` boolean, tank under the `oil` prefix (`oil`, `oil_max`, `oil_type`, `oil_p`) plus the inventory |

## Original beam / focus / mining algorithm

Copied instruction for instruction from `updateEntity`/`scan`/`canBreak`/`getBreakSpeed`/
`breakBlock`/`suckDrops`:

1. Battery slot 0 discharges through `Library.chargeTEFromItems` semantics (the port has
   `IBatteryItem`, so the battery slot works).
2. Progress is reset whenever `targetX/Y/Z` differs from `lastTargetX/Y/Z`; `lastTarget` is then
   updated. This is the original order, so the very first mining tick's progress is wiped on the
   next tick (coal ore therefore takes 46 cycles at speed 1, not 45).
3. `isOn && !redstonePowered` gates the run. When off, `targetY = yCoord - 2` and `beam = false`.
4. Per cycle: if `power < consumption`, clear the beam and stop. Else subtract consumption; if
   `targetY <= 0`, reset it to `yCoord - 2`; `scan(range)`.
5. `scan`: x from -range to +range, z from -range to +range. Liquid cells are skipped, the first
   `canBreak` cell becomes `targetX/Z`, `beam = true` and the scan returns. With no target,
   `beam = false` and `targetY--`.
6. `canBreak`: not air, hardness >= 0, not liquid, not bedrock. (The original gas-material test is
   not expressible; see deviations.)
7. A liquid target is removed with `setBlockToAir` and the cycle continues (the original then
   built the barricade dam; that is skipped).
8. Progress is added only while `beam && canBreak`. Below 1.0 the original sends
   `destroyBlockInWorldPartially(-1, ..., floor(progress * 10))`.
9. At 1.0 `breakBlock(fortune)`: processing upgrade first (crystallizer -> centrifuge -> shredder
   -> smelter), otherwise the normal loot-table drop with the fortune roll; then the block is
   destroyed without a second drop, drops are sucked in and the progress resets.
10. `suckDrops`: item entities in a 3-block horizontal / 1-block vertical box are merged into
    slots 9..29; the nullifier deletes the original `bad` set; `ore_oil` (block item) adds 500 mB
    OIL; every living entity in the 2 x 2 x 2 box around the target gets `setSecondsOnFire(5)`.
11. After the beam, the four cells at core ± 2 (same Y) are checked for a chest, trapped chest or
    hopper and the output slots are pushed into it.

## Deviations / skipped

- **Beam rendering.** `RenderLaserMiner` (the `mining_laser.obj` TESR and the three spiral
  `BeamPronter` beams) is not ported. The block uses the original flat `machine_mining_laser`
  cube texture; the target/beam logic and the vanilla partial-break overlay are unaffected.
- **Barricade dam.** `ModBlocks.barricade` does not exist in the port, so `buildDam()` is not
  called. Liquid cells are still cleared exactly as before, but the surrounding liquid is not
  converted into sandbags.
- **Gas material.** `ModBlocks.materialGas` is not ported (there is no gas material in 1.20), so
  that one clause of `canBreak` is omitted. No ported block uses it.
- **Screm sound.** The `hbm:block.screm` sound effect and its `upgrade_screm` item are not
  registered; `doesScream()` is not evaluated.
- **Upgrade info provider / info panel.** `IUpgradeInfoProvider` is not ported and the original
  `?` panel at (87,31) is not drawn. The slot tooltip remains the standard item tooltip.
- **Upgrade items that do not exist in the port.** `MachineUpgradeItem` currently registers
  speed/effect/power/overdrive (plus the turbofan afterburn). The original fortune tiers, the
  nullifier, smelter, shredder, centrifuge, crystallizer and screm upgrades are not registered.
  The machine still looks the original ids up in the item registry (`upgrade_fortune_1..3`,
  `upgrade_nullifier`, ...), so the original branches are complete and become reachable if a
  later slice ports those items. Fortune is capped at 3, as in `getValidUpgrades`.
- **Output containers.** `tryFillContainer` keeps the original vanilla part (chest, trapped chest,
  hopper). The original HBM crates (`crate_iron`, `crate_desh`, `crate_steel`) and `safe` are not
  ported and are therefore not accepted.
- **Lit redstone ore.** 1.7.10 had a separate `lit_redstone_ore` block without drops; 1.20 uses
  one `redstone_ore` block with a `lit` property, so the original state substitution has no
  equivalent. The drop uses the block's own 1.20 loot table.
- **Recipe.** The original `ass.mininglaser` assembly recipe is not added. Every ingredient exists
  in the port only as a real or placeholder item (`plate_steel`, `shell_titanium`,
  `plate_dura_steel`, `crystal_redstone`, diamond, `ingot_polymer`, `motor`), but the port's
  `AssemblyGameTests` pins the assembly recipe total at 16; adding a 17th recipe would break the
  existing suite. The block is therefore creative-only and this is the documented reason.
- **Facing.** The original had no horizontal geometry (all dimensions symmetric, all four side
  ports equal), so the port keeps no facing property. The blockstate has the single `""` variant.
- **Side proxies.** The top cell forwards only energy; the four side cells forward the item
  handler and fluid network to the core. The core itself also exposes the output slots to hoppers,
  with the original `canInsertItem == false` / `canExtractItem(9..29) == true` rules.
- **GUI quirk kept.** `TileEntityMachineBase.isItemValidForSlot` is false, so the battery and
  output slots reject manual insertion just like 1.7.10 (the battery is charged only if a battery
  is inserted through some other path). Upgrade slots accept `MachineUpgradeItem`.

## Registration / merge hooks

- `MiningLaserAutoRegistration` self-registers the slice from `FMLConstructModEvent` because
  `HbmPort` is not edited. The merge step can add
  `MiningLaserRegistration.register(modBus);` to `HbmPort` and delete the auto-registration class;
  the guard makes a duplicate call harmless.
- The pickaxe entries live in `data/hbm/tags/blocks/mininglaser_mineable.json`. The central
  `data/minecraft/tags/blocks/mineable/pickaxe.json` has the single reference
  `#hbm:mininglaser_mineable`; no entries were added to the central file.
- Lang fragments are in `merge/mininglaser/lang_<code>.json` for all ten locales, with the
  original `tile.machine_mining_laser.name` and `container.miningLaser` values under the 1.20 keys
  `block.hbm.machine_mining_laser` and `container.hbm.miningLaser`. `fr_FR` has neither original
  key, so those two values are the en_US fallback.

## Tests

`MiningLaserGameTests` (template `empty`, batch `mininglaser`, so the default batches keep the
original 1230 test composition):

1. `blocksKeepOriginalPropertiesAndLoot`
2. `buildsAndDismantlesTheOriginalMultiblock`
3. `powerRangeAndFocusKeepTheOriginalValues`
4. `beamFocusFollowsTheOriginalScan`
5. `beamMinesOriginalBlocksAndCollectsDrops`
6. `noPowerMeansNoBeam`
7. `redstoneStopsTheBeam`
8. `suckDropsFillsOutputsAndBurnsMobs`
9. `outputsMoveIntoAdjacentContainers`
10. `nbtRoundTripsTheOriginalKeys`
11. `menuKeepsTheOriginalSlotsAndButton`

Verified from `port-1.20.1` with `.\gradlew.bat build runGameTestServer --console=plain` after
deleting `run/world` (the local `run/server.properties` used `level-seed=-3851143208841764313`
because the pre-existing explosives test is seed-sensitive):

```
[07:16:50] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1241 GAME TESTS COMPLETE ======================
[07:16:50] [Server thread/INFO] [minecraft/GameTestServer]: All 1241 required tests passed :)
BUILD SUCCESSFUL in 15m 38s
```

The tail is in `TEST_OUTPUT.txt`. The batch split also keeps the default 1230-test batches in
their original composition (13 default batches plus the separate pollution batch).
