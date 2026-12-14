# Autosaw and ICF press (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.autosawicf`.

Original sources: `com.hbm.blocks.machine.MachineAutosaw`, `MachineICFPress`;
`com.hbm.tileentity.machine.TileEntityMachineAutosaw`, `TileEntityICFPress`;
`com.hbm.items.machine.ItemICFPellet` (`EnumICFFuel`, `fluidMap`, `materialMap`, the NBT/heat
arithmetic); `com.hbm.inventory.container.ContainerICFPress`, `com.hbm.inventory.gui.GUIICFPress`;
`com.hbm.inventory.fluid.tank.FluidTank.setType(int, ItemStack[])`; the `ModBlocks` registrations,
`ModDamageSource.turbofan`; `TileEntityMachineAutosaw.acceptedFuels`.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/autosawicf`):

- `AutosawBlock.java` - `MachineAutosaw`: the `block_steel` cube, the fluid-identifier right click,
  the screwdriver suspension toggle.
- `AutosawEntity.java` - `TileEntityMachineAutosaw`: fuel tank and burn, 360 degree search sweep,
  5 degree cut wedge, arm extension/retraction, the 0-1 BFS tree felling with replanting, the
  arm-tip mob damage, NBT and the typed fluid receiver.
- `IcfPressBlock.java` / `IcfPressEntity.java` - `MachineICFPress` / `TileEntityICFPress`: the eight
  slots, two 16,000 mB tanks, the muon buffer and the instantaneous `press()`.
- `IcfPressMenu.java` / `IcfPressScreen.java` - `ContainerICFPress` / `GUIICFPress`.
- `IcfPelletItem.java` - `ItemICFPellet`: `type1`/`type2`/`muon`/`depletion` NBT, the depletion and
  fusing-difficulty arithmetic, the depletion bar and the original five tooltip lines.
- `IcfFuel.java` - `EnumICFFuel` plus the fluid/material lookup tables of `ItemICFPellet.init()`.
- `BlenderDamageType.java` - `ModDamageSource.turbofan` (`new DamageSource("blender")`).
- `MachineInfoItem.java` - the `ITooltipProvider` LSHIFT description of both machines.
- `AutosawIcfRegistration.java` - blocks, items, block entities, menu, creative entries and the
  required `register(IEventBus)` entry point.
- `AutosawIcfAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `AutosawIcfClientSetup.java` - the `MenuScreens` binding and the pellet tint.
- `AutosawIcfGameTests.java` - the 17 game tests.

New assets:

- `assets/hbm/blockstates/{machine_autosaw,machine_icf_press}.json`,
  `models/block/*.json`, `models/item/{machine_autosaw,machine_icf_press,icf_pellet}.json`.
  The autosaw uses the block's own `block_steel` texture (the original block is invisible and only
  the TESR gave it a shape); the press is a `cube_bottom_top` with the original
  `machine_icf_press_top`/`machine_icf_press_side` textures.
- `textures/block/machine_icf_press_side.png`, `textures/block/machine_icf_press_top.png`,
  `textures/item/icf_pellet.png`, `textures/item/icf_pellet_bg.png`,
  `textures/gui/processing/gui_icf_press.png` - copied byte for byte from the original pack.
- `data/hbm/loot_tables/blocks/{machine_autosaw,machine_icf_press}.json`.
- `data/hbm/tags/blocks/autosawicf_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:autosawicf_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`, exactly
  the way the earlier slices reference their own lists. The two blocks do **not** set
  `requiresCorrectToolForDrops`, because 1.7.10 registers no harvest level for them: any tool drops
  them, the tag only adds the pickaxe speed.
- `data/hbm/damage_type/blender.json` - the data-driven `blender` type of `ModDamageSource.turbofan`.
- `data/hbm/structures/autosawicf_layout.nbt` - 25 x 12 x 25 all-air game-test template (the shared
  `empty` template is only 3 x 3 x 3 and the saw has to see a tree about four blocks away).

Helper scripts, kept next to the build like the earlier slices: `build_autosawicf_assets.py`,
`build_autosawicf_lang.py` (worktree root), `build_autosawicf_layout.py`. The full game-test log is
`port-1.20.1/autosawicf_test_run.log`.

Edited port files (minimal, documented): `data/minecraft/tags/blocks/mineable/pickaxe.json` (one
line). Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original
source.

## Exact values transferred

### Autosaw (`TileEntityMachineAutosaw`)

- Distances: `MIN_DIST = 2`, `MAX_DIST = 9`, `FELL_HORIZONTAL_RANGE = 10`,
  `FELL_BFS_RADIUS = 19`, `FELL_VERTICAL_RANGE = 32`, `FELL_MAX_BASE_DEPTH = 16`,
  `CUT_ANGLE = 5 deg`, 18-connectivity direction table.
- Tank: `new FluidTank(Fluids.WOODOIL, 100)`; accepted fuels `WOODOIL, ETHANOL, FISHOIL, HEAVYOIL,
  COALCREOSOTE`.
- Burn: every 20 ticks one mB is drained while not suspended; `isOn` is set while the tank is not
  empty and cleared when it is. A running saw therefore uses 1 mB/s, i.e. 100 s per full tank.
- Sweep: while `isOn && !isSuspended`, yaw advances by 1 degree per tick (wrapping at 360). In
  search state the first wood/leaves/plant block inside the 5 degree wedge `(yaw + 270) % 360` and
  the 2..9 block annulus at `y + 1` sets state 1. `forceSkip` (5 after a wall hit) suppresses the
  scan for that many ticks.
- Arm: `pivot = (x + 0.5, y + 1.75, z + 0.5)`, two 4-block segments rotated `80 - pitch` around X
  and `-yaw` around Y plus a 2-block tip; the hit plane is `floor(pivot.y) = y + 1` and the four
  cells are the floor of the tip centre +/- 0.5 in X and Z.
- Extension: +2 pitch per tick to 80, then state 2 retracts -2 per tick to 0.
- Interaction: leaves and plants are cut (`cutCrop`: block-break level event 2001, the block's own
  drops spawned with the original 0.7 delta and a 10 tick pickup delay, then air); wood runs
  `fellTree`; a full collision block in state 1 stops the arm and sets `forceSkip = 5`.
- `fellTree`: step A scans the 2..9 annulus at the saw plane for trunk columns, walks down at most
  16 blocks to the base and keeps only columns whose base can sustain a sapling; the hit column is
  always added. Step B is the original 0-1 BFS (vertical neighbours first, horizontal last) over
  wood/leaves with the hit-column early exit. Step C cuts every block owned by the hit column:
  wood inside the working area whose block below sustains a sapling is destroyed and replaced by
  the matching sapling (`meta & 3` for the first four species, `+ 4` for acacia/dark oak, oak for
  anything else), everything else is destroyed with drops.
- Mob damage: 100 damage from `hbm:blender` (absolute, bypasses armour) in the original
  `x +/- 1, y +/- 0.25, z +/- 1` box at the arm tip.
- NBT: `isOn`, `isSuspended`, `skip`, `yaw`, `pitch`, `state`, `t`, `t_max`, `t_type`, `t_p`.
- Block: Material.iron, hardness 5, resistance 10, `block_steel`, no harvest level.

### ICF press (`TileEntityICFPress`)

- `super(8)`; slots 0 empty pellet, 1 filled pellet (`SlotTakeOnly`), 2 muon capsule, 3 empty
  capsule (`SlotTakeOnly`), 4 left fuel, 5 right fuel, 6/7 fluid identifiers.
- Tanks: DEUTERIUM 16,000 and TRITIUM 16,000. `tanks[0].setType(6, slots)`,
  `tanks[1].setType(7, slots)`.
- Muon: `maxMuon = 16`; a muon capsule refills the buffer when it is 0, the `getContainerItem`
  (`particle_empty`) goes to slot 3 (or is dropped by the original container logic when full).
- `press()`: empty pellet in slot 0, empty slot 1, two different fuels; the output pellet carries
  `type1`/`type2` and `muon = muon > 0`; one muon is spent; one empty pellet is consumed; each used
  tank loses 1,000 mB, otherwise one item is consumed from slot 4/5.
- `getFuel`: a tank with at least 1,000 mB of a mapped fluid wins; otherwise the slot must hold one
  mapped material (the original required exactly `MaterialShapes.INGOT.q(1)`, which is also one
  dust).
- Sided access: `topBottom = {0,1,2,3,4}`, `sides = {0,1,2,3,5}`; extract only slots 1 and 3.
- NBT: `t0*`, `t1*`, `muon`, items.
- Block: Material.iron, hardness 5, resistance 60, top/side textures, drops its contents on break.

## Recipes

There is no `ICFPressRecipes` class in this 1.7.10 tree: the press recipes are the two lookup
tables of `ItemICFPellet.init()`. The port keeps both tables, in the original order.

| table | entries | state |
|---|---|---|
| `fluidMap` | HYDROGEN, DEUTERIUM, TRITIUM, HELIUM3, HELIUM4, OXYGEN, CHLORINE | complete (7/7) |
| `materialMap` | LITHIUM, BERYLLIUM, BORON, CARBON (graphite), SODIUM, CALCIUM | 5 of 6 materials |

The material half needs the item that represents one ingot of each material. The port has
`hbm:lithium`, `hbm:ingot_beryllium`/`powder_beryllium`, `hbm:ingot_boron`/`powder_boron`,
`hbm:ingot_graphite`, `hbm:ingot_calcium`/`powder_calcium`; it has no sodium ingot or sodium dust
(`ModItems.ingot` metadata subtype `MAT_SODIUM` is not ported as a standalone item), so the SODIUM
entry is unreachable and documented. Both the ingot and the dust form are listed because the
original amount check (`mat.amount != MaterialShapes.INGOT.q(1)`) matches either.

Machine crafting: both blocks are **creative-only**.

- `machine_autosaw` is the original anvil construction recipe of tier 2: 4 steel plates, 12 iron
  ingots, 2 copper ingots, 2 vacuum-tube circuits, 1 sawblade. Every ingredient exists in the port,
  but the ported anvil table is a code-defined list of 46 entries pinned entry by entry by
  `AnvilRecipePortGameTests.TOTAL_CONSTRUCTION`; a 47th code entry cannot be merged without editing
  that test. The ready-to-add entry is:

  ```java
  constructionRecipes.add(new AnvilConstructionRecipe(
          new AStack[] {
                  new OreDictStack(STEEL.plate(), 4),
                  new OreDictStack(IRON.ingot(), 12),
                  new OreDictStack(CU.ingot(), 2),
                  new ComparableStack(ModItems.circuit, 2, EnumCircuitType.VACUUM_TUBE.ordinal()),
                  new ComparableStack(ModItems.sawblade)
          }, new AnvilOutput(new ItemStack(ModBlocks.machine_autosaw))).setTier(2));
  ```

- `machine_icf_press` is the Plasma Forge recipe `plsm.icfpress` (1,000,000 HE input energy, 800 TU
  duration, 10,000,000 TU per tick): 8 cast gold plates, 4 motors, 1 bismoid circuit. The plasma
  forge itself is only ported as the stage-1/2 machine set, and `POOL_PREFIX_528 + "chlorophyte"`
  needs the chlorophyte pool, so the recipe cannot be registered in this slice.
- Nothing was invented.

## Language fragments

`merge/autosawicf/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn`, generated with Python UTF-8 from the original `assets/hbm/lang/*.lang`; an identical
copy sits in `port-1.20.1/merge/autosawicf/`. Keys (21):

- `block.hbm.machine_autosaw` <- `tile.machine_autosaw.name`
- `block.hbm.machine_autosaw.desc` <- `tile.machine_autosaw.desc` (`$` -> `\n`)
- `block.hbm.machine_autosaw.suspended` <- `tile.machine_autosaw.suspended`
- `block.hbm.machine_icf_press` / `.desc` <- `tile.machine_icf_press.name` / `.desc`
- `item.hbm.icf_pellet` <- `item.icf_pellet.name`
- `container.hbm.machineICFPress` <- `container.machineICFPress`
- `death.attack.blender` <- `death.attack.blender` (`$` kept, it is `%1$s`)
- `icffuel.{hydrogen,deuterium,tritium,helium3,helium4,lithium,beryllium,boron,carbon,oxygen,sodium,chlorine,calcium}`

Per-key en_US fallback: `fr_fr` has none of these keys; `pl_pl` misses the machine names, the
container, the pellet, the death message and all thirteen fuel names; `de_de` misses only the press
description; `ja_jp` misses both descriptions and the suspended line. Every other locale carries the
original value. No existing lang JSON was edited.

## Deviations summary

1. **No energy.** Neither 1.7.10 machine has a power buffer or a power requirement
   (`TileEntityMachineAutosaw` has only the fluid tank, `TileEntityICFPress` has none at all and
   presses instantly). The brief's "power/press values" therefore transfer as "no power"; the gate
   is the fuel tank for the saw and the pellet plus two fuels for the press. A game test pins this
   so a later slice cannot silently add a power field.
2. **No TESR/OBJ, no particles, no sounds.** `RenderAutosaw` (animated yaw/pitch/blade OBJ) is not
   ported, so the block is a `block_steel` cube; the client yaw/pitch interpolation fields are kept
   but only fed by the block update tag. The `AuxParticlePacketNT` redstone burst and the
   `mob.zombie.woodbreak` sound of a mob hit are dropped; the damage itself is ported.
3. **`TilePort` fluid ports** of both machines are replaced by the ordinary typed fluid receiver
   (`getReceivingTanks`, `canConnect` on the tank type). The `TileEntityICFPress` item ports become
   the ordinary sided inventory of `WorldlyContainer`.
4. **No saw blade item or wear.** The blade is a fixed part of the original OBJ with no item, no
   slot and no durability, so there is no wear to transfer; the fuel is the only consumable. The
   18-connectivity felling BFS, the replanting and the exact drops are ported.
5. `shouldIgnore` (the immature-willow check of `ModBlocks.plant_tall`) is a constant `false`: the
   `plant_tall` block is not ported. The method is kept so the call sites and their order match.
6. `Material.wood/leaves/plants` do not exist in 1.20.1. The port classifies wood as
   `#minecraft:logs` or `#minecraft:planks`, leaves as `#minecraft:leaves` or any `LeavesBlock`,
   and plants as any `BushBlock` or sugar cane. The sapling replant maps the six 1.7.10 species and
   falls back to oak for any other wood, like the original `sapMeta = 0`.
7. The felling BFS vertical bounds use `level.getMinBuildHeight()`/`getMaxBuildHeight()` instead of
   the hard-coded 0..255.
8. `usedFluid` of `TileEntityICFPress` is a per-instance array instead of the static one; the value
   is only read inside one `press()` call, so behaviour is identical without the cross-machine
   static state.
9. The autosaw's `ILookOverlay` hook (tank line and suspension flag) is not ported; there is no
   look-overlay API in the port yet. The suspension state is shown in the action bar instead.
10. The ICF pellet's two-render-pass colour becomes a two-layer item model with the same average
    colour tint; the layer order and the tint formula are the original ones.

## Tests

`AutosawIcfGameTests`, 17 tests on the `autosawicf_layout` template (registration and table audits
use `empty`):

1. `registrationsKeepOriginalIdsAndValues`
2. `fuelTableKeepsTheOriginalThirteenEntries`
3. `pelletNbtAndDepletionKeepTheOriginalMath`
4. `pressFillsOneExactPelletFromFluidFuels`
5. `pressUsesItemFuelAndSpendsOneMuon`
6. `pressRefusesEqualFuelsAnOccupiedOutputAndAMissingPellet`
7. `pressMuonCapsuleRefillsTheBuffer`
8. `pressNbtRoundTrip`
9. `pressMenuKeepsTheOriginalLayout`
10. `autosawBurnsOneMilliBucketPerSecondAndStopsWhenDry`
11. `autosawCutsTheOriginalTreeWithExactDrops`
12. `autosawSweepFindsAndCutsTheTreeInFrontOfTheArm`
13. `autosawSuspensionStopsTheSweepAndTheCut`
14. `autosawNbtRoundTrip`
15. `autosawIdentifierAndScrewdriverKeepTheOriginalActions`
16. `autosawFluidReceiverTakesOnlyTheTankType`
17. `neitherMachineUsesEnergySoTheGateIsFuelAndInputs`

Build and tests, from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (full log in `port-1.20.1/autosawicf_test_run.log`, tail in `TEST_OUTPUT.txt`):
All 1270 required tests passed (the 1253 pre-existing tests plus the 17 of this slice),
BUILD SUCCESSFUL.
