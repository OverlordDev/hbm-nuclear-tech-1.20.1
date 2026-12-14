# Locksmith table, microwave and RTG (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.keyforgemisc`.

Original sources: `com.hbm.blocks.machine.MachineKeyForge`, `MachineMicrowave`, `MachineRTG`;
`com.hbm.tileentity.machine.TileEntityMachineKeyForge`, `TileEntityMicrowave`,
`TileEntityMachineRTG`; `com.hbm.inventory.container.ContainerMachineKeyForge`, `ContainerMicrowave`,
`ContainerMachineRTG`; `com.hbm.inventory.gui.GUIMachineKeyForge`, `GUIMicrowave`, `GUIMachineRTG`;
`com.hbm.items.tool.ItemKeyPin`, `ItemKey`; `com.hbm.util.RTGUtil`; the `ModBlocks` / `ModItems`
registrations, the two `CraftingManager` recipes and the RTG assembly recipe.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/keyforgemisc`):

- `KeyForgeBlock.java` / `KeyForgeEntity.java` / `KeyForgeMenu.java` / `KeyForgeScreen.java`.
- `MicrowaveBlock.java` / `MicrowaveEntity.java` / `MicrowaveMenu.java` / `MicrowaveScreen.java`.
- `RtgBlock.java` / `RtgEntity.java` / `RtgMenu.java` / `RtgScreen.java`.
- `ItemKeyPin.java` / `ItemKey.java` - the original pin base and key item; the keyforge has no
  function without them.
- `KeyForgeMiscRegistration.java` - blocks, block items, two key items, three block entity types,
  three menus, creative entries and the `register(IEventBus)` entry point.
- `KeyForgeMiscAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `KeyForgeMiscClient.java` - `MenuScreens` wiring.
- `KeyForgeMiscGameTests.java` - 9 game tests.

New assets:

- `assets/hbm/blockstates/{machine_keyforge,machine_microwave,machine_rtg}.json` (single variant).
- `assets/hbm/models/block/machine_keyforge.json` (`cube_bottom_top` with the original side/top/bottom
  sprites), `machine_microwave.json` and `machine_rtg.json` (`cube_all`), plus the three item models
  and `key` / `key_fake`.
- Textures copied from the original pack: `textures/block/machine_keyforge_{side,top,bottom}.png`,
  `textures/block/machine_microwave.png`, `textures/block/rtg.png`, `textures/item/key.png`,
  `textures/item/key_gold.png`, `textures/gui/machine/gui_keyforge.png`,
  `textures/gui/processing/gui_microwave.png`, `textures/gui/gui_rtg.png`.
- `data/hbm/loot_tables/blocks/{machine_keyforge,machine_microwave,machine_rtg}.json`.
- `data/hbm/recipes/machine_microwave.json`, `data/hbm/recipes/key.json`.
- `data/hbm/tags/blocks/keyforgemisc_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:keyforgemisc_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`.

Helper script (next to the build, like the earlier slices): `build_keyforgemisc_lang.py`. Language
fragments: `merge/keyforgemisc/lang_<code>.json` for all ten locales. The local game-test log is
`port-1.20.1/keyforgemisc_test_run.log`.

Edited port files (minimal, documented):

- `data/minecraft/tags/blocks/mineable/pickaxe.json` - one `#hbm:keyforgemisc_mineable` line.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Locksmith table (`TileEntityMachineKeyForge`, block id 191)

- Three slots, no power, no recipes, no progress. Slot 0 is the source, slot 1 receives its pin
  code and slot 2 is randomised every tick.
- Tick, in the original order: if slot 0 and slot 1 are `ItemKeyPin` and both `canTransfer()`,
  `setPins(slot 1, getPins(slot 0))`; if slot 2 is an `ItemKeyPin` with `canTransfer()`,
  `setPins(slot 2, rand.nextInt(900) + 100)`.
- `ItemKeyPin`: the pin lives in the `pins` integer tag, created on first read; the tooltip is
  `Pin configuration: N` or `Pins not set!`. `canTransfer()` is false for `key_fake` only, which
  also gets the original "Pins can neither be changed, nor copied." line.
- Side map: down -> slot 1, up -> slot 0, the four horizontals -> slot 2. Automation cannot insert
  (`isItemValidForSlot` is false) but can extract; the GUI slots accept anything by hand.
- NBT: `items` (list of `{slot, ...}`) and `name`; the original container title is
  `container.keyForge`.
- GUI: 176 x 186 `gui_keyforge.png`; slots (44, 36), (80, 36), (116, 36); player inventory (8, 104)
  and hotbar (8, 162); two 16 x 16 large info panels of `gui_utility.png` at (12, 28) and (12, 44).
- Original shift-click rules kept: slot 0 -> player, every other index -> slot 0 only.
- Block: Material.iron, hardness 5, resistance 10, side/top/bottom sprites, no facing.
- Original crafting recipe `PCP / WSW / WSW` (steel plate, padlock, tungsten ingot, planks) is
  **not ported**: `padlock` does not exist in this port (the lock system is not ported), so the
  table is creative-only.

### Microwave (`TileEntityMicrowave`, block id 266)

- `maxPower = 50,000`, `consumption = 50`, `maxTime = 300`, `maxSpeed = 5`; `speed` starts at 0.
- `Library.chargeTEFromItems(slots, 2, power, maxPower)` is ported through
  `BatteryEntity.chargeTEFromItems`; slot 2 is the battery/charging slot.
- `canProcess`: speed != 0, power >= 50, slot 0 has a smelting result, the input or the result is
  edible, and slot 1 is empty or the same item+tags with room up to the max stack size.
- Working tick: at speed 5 the machine removes itself and explodes with radius 5
  (`speed >= maxSpeed`); at 300 progress it copies the smelting result into slot 1 (grow if
  present), shrinks slot 0 by one, then resets progress. Otherwise it subtracts 50 HE and adds
  `speed * 2` progress. Speed 1 cooks in 150 ticks, speed 4 in 39 (38 ticks to reach 304 progress,
  the 39th processes).
- Original `FurnaceRecipes` is the 1.20.1 `RecipeType.SMELTING` lookup.
- Side map: down -> output slot 1, everything else -> input slot 0; insert only the input with a
  smelting result, extract only the output.
- NBT: `power` (long), `speed` (int), `items`; `time` is transient in the original and stays
  transient.
- GUI: 176 x 168 `gui_microwave.png`; input (80, 35), output (140, 35), battery (8, 53); player
  inventory (8, 84) and hotbar (8, 142); power bar 16 x 34 at (8, 17), progress 23 px at (104, 34),
  speed bar 4 x 34 at (62, 26); plus/minus buttons at (43, 25) and (43, 43) send menu buttons 0/1.
- Block: Material.iron, hardness 5, resistance 10, `machine_microwave` texture.
- Crafting recipe: `III / SGM / IDI` with `I` = polymer plate, `S` = steel plate, `G` = any glass
  pane, `M` = magnetron, `D` = motor. All ingredients exist and the recipe is a real data file.

### RTG (`TileEntityMachineRTG`, block id 125)

- Fifteen slots, all input/output of the same pellet grid; no GUI-side automation at all (the
  original inherits `isItemValidForSlot == false` and overrides `canExtractItem == false`).
- `heatMax = 600` and `powerMax = 100,000`; every tick
  `heat = RTGUtil.updateRTGs(slots, slot_io)` (the port's `RtgPellets.updateRtgs`), clamp heat to
  600, `power += heat * 5`, clamp power to 100,000.
- Pellet decay is the ported `ItemRTGPellet` logic: `PELLET_DEPLETION` long, one tick per update,
  replacement by the depleted item (with its `material` tag) on the tick after the counter reaches
  zero. The heat of that final tick is still added, exactly like the original order.
- NBT: `power` (long), `heat` (int), `items`.
- GUI: 176 x 188 `gui_rtg.png`; 5 x 3 pellet grid at (16, 18), player inventory (8, 106) and hotbar
  (8, 164); heat bar 16 x 51 at (124, 10), power bar 16 x 51 at (146, 10), info panel at
  (-12, 25) listing every pellet and `heat * 5` HE/tick.
- Block: Material.iron, hardness 5, resistance 10, `rtg` texture, original unlocalized name
  `machine_rtg_grey`.
- Acquisition: the original is an assembly-machine recipe (`ass.rtg`, 200 ticks / 100 HE:
  3 `rtg_unit`, 4 steel plates, 16 fine red-copper wire, 4 any plastic ingots). Every ingredient
  exists, but the ported assembly table is a data-driven set pinned at 27 entries by
  `AssemblyGameTests` and `AssemblyDataGameTests`; adding the RTG entry would require editing those
  existing tests, so the RTG is creative-only and the recipe is documented here.

## Deviations (all deliberate)

1. **Rendering.** The microwave and RTG custom renderers (TESR/ISBRH and their OBJ models) are not
   ported; both blocks use a static cube with the original texture. The microwave's horizontal
   facing metadata is therefore dropped and the RTG world block is a normal cube instead of an
   invisible block with a tile renderer. The keyforge keeps its original three-face texture split.
   No particles, sounds or TESRs are added.
2. **Microwave explosion.** The original destroys the block and runs an `ExplosionVNT` radius-5
   weapon explosion with cross-smooth entity damage, player processing and weapon SFX. The port
   removes the block and calls the vanilla radius-5 `Level.explode` (TNT interaction) instead; the
   VNT entity/player processors are not reproduced. The branch itself is kept and is not covered by
   a game test (a radius-5 explosion inside a test structure is destructive).
3. **Microwave output slot.** `SlotCraftingOutput` (crafting-output behaviour, recipe remainders,
   experience) is replaced by a plain no-place slot. The machine itself never awards XP and food
   recipes have no remainders, so this only affects drag/quick-move corner cases.
4. **RTG config.** `VersatileConfig.rtgDecay()` selects 600 vs 200 heat; the ported pellet slice
   documents the config default as on, so `heatMax` is fixed at 600.
5. **Energy and ports.** The original routes power through `TilePortShapes.around` proxies. The
   port subscribes block entities next to cable nodes directly, so the microwave receives and the
   RTG provides on all six sides. The 1.20.1 power net ticks at server-start and calls
   `transferPower`/`usePower`; no per-machine `receivePower`/`providePower` loop is needed.
6. **OpenComputers / ICopiable / Energy Control.** The microwave's `SimpleComponent` callbacks and
   `ICopiable` settings, and the RTG's `IInfoProviderEC` extra info, are omitted because those APIs
   are not part of this port.
7. **Creative tabs.** 1.7.10 had the keyforge in the consumable tab and the two machines in the
   machine tab; the port puts the three machines in `FUNCTIONAL_BLOCKS` and the key items in
   `TOOLS_AND_UTILITIES`.
8. **Keyforge recipe.** Not ported because `padlock` is absent (see above). The keyforge is
   creative-only. The simple `key` item recipe is ported because steel plates and bolts exist.
9. **`key_kit` / padlocks / lock placement.** `ItemCounterfeitKeys` and `ItemLock`'s block-locking
   use are out of this slice; only `key` and `key_fake` are ported, with the original pin tag and
   transfer rule.
10. **Block breaking.** The original scatters stacks with random motion; the port calls
    `Containers.dropContents`. Slot contents and NBT survive either way.

## Language keys

`tile.machine_keyforge.name`, `tile.machine_microwave.name`, `tile.machine_rtg_grey.name`,
`container.keyForge`, `container.microwave`, `container.rtg`, `desc.gui.keyforge.key`,
`desc.gui.keyforge.random`, `desc.gui.rtg.heat`, `desc.gui.rtg.pellets`,
`desc.gui.rtg.pelletPower`, `item.hbm.key`, `item.hbm.key_fake`.

The original values are used per locale (section-sign colour codes restored, `$` line breaks
converted to `\n`); keys a locale does not define fall back to en_US as required. The fallback list
is printed by `build_keyforgemisc_lang.py` and is: de_de 5, fr_fr 11, it_it 2, pl_pl 2, the rest 0.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`, after deleting
`run/world`:

```
[13:33:57] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1427 GAME TESTS COMPLETE ======================
[13:33:57] [Server thread/INFO] [minecraft/GameTestServer]: All 1427 required tests passed :)
[13:33:57] [Server thread/INFO] [minecraft/GameTestServer]: ====================================================
...
BUILD SUCCESSFUL in 7m 1s
```

That is the 1,418 tests that were green before this slice plus the 9 `KeyForgeMiscGameTests`.
The complete tail is in `merge/keyforgemisc/TEST_OUTPUT.txt`, the full log in
`port-1.20.1/keyforgemisc_test_run.log`.

The first run of the same command failed one pre-existing test, `blastradiiandblockdestruction`
("tnt_ntm did not destroy a stone block two blocks away"); that test fires a vanilla random-ray
explosion at far-away coordinates and is unrelated to this slice (no keyforgemisc test failed, and
the slice adds no explosion outside the guarded microwave branch). A clean rerun with a fresh
`run/world` passed all 1,427.
