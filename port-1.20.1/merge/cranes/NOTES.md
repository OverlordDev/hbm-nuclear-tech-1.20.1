# Crane logistics network (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.block.crane`.

Original sources: `com.hbm.blocks.network.BlockCraneBase`, `CraneExtractor`, `CraneInserter`,
`CraneGrabber`, `CraneRouter`, `CraneBoxer`, `CraneUnboxer`, `CraneSplitter`, `CranePartitioner`;
`com.hbm.tileentity.network.TileEntityCraneBase`, `TileEntityCraneExtractor`,
`TileEntityCraneInserter`, `TileEntityCraneGrabber`, `TileEntityCraneRouter`,
`TileEntityCraneBoxer`, `TileEntityCraneUnboxer`, `TileEntityCraneSplitter` and the nested
`CranePartitioner.TileEntityCranePartitioner`; the six containers and GUIs
(`ContainerCrane*`/`GUICrane*`); `ModulePatternMatcher`, `CraneInserter.addToInventory`,
`InventoryUtil.tryAddItemToInventory`/`masquerade`, the `CrystallizerRecipes.getAmount` lookup and
the `ModBlocks`/`ModItems` registrations.

## Files

New Java (38 files, all under `port-1.20.1/src/main/java/com/hbm/port/block/crane`):

- `CraneBlock.java` - `BlockCraneBase` port: six-direction facing placed like
  `BlockPistonBase.determineOrientation`, the screwdriver `onScrew` dispatch, GUI opening and the
  break-time content drop.
- `CraneBlockEntity.java` - `TileEntityCraneBase` port: input/output sides, output override,
  `WorldlyContainer`, item handler capability, NBT and the common drop helper.
- `CraneTransfer.java` - the two original inventory algorithms (`addToInventory`,
  `tryAddItemToInventory`), sided slot lookup with the furnace `masquerade`, package hand-over and
  drop helpers.
- `CranePatternMatcher.java` - `ModulePatternMatcher` port (exact / wildcard / item-tag modes).
- `CraneUpgradeItem.java`, `CraneBlockItem.java` - the two upgrade kinds and the LSHIFT description
  item.
- `CraneMenu.java` - shared slot factories, the filter right-click mode cycle and the player
  inventory grid.
- `CraneRegistration.java` - blocks, items, eight block entity types, six menus, creative entries
  and the required `register(IEventBus)`; self-registers from `FMLConstructModEvent`.
- `CraneClientSetup.java` - `MenuScreens` wiring for the six GUIs.
- `CraneExtractorBlock/Entity/Menu/Screen`, `CraneInserterBlock/Entity/Menu/Screen`,
  `CraneGrabberBlock/Entity/Menu/Screen`, `CraneRouterBlock/Entity/Menu/Screen`,
  `CraneBoxerBlock/Entity/Menu/Screen`, `CraneUnboxerBlock/Entity/Menu/Screen`.
- `CraneSplitterBlock/Entity`, `CranePartitionerBlock/Entity`.
- `CraneGameTests.java` - 12 contract tests.

New assets:

- `assets/hbm/blockstates/crane_*.json` (8; six `facing` variants each).
- `assets/hbm/models/block/crane_*.json` (43; six per machine and per conveyor, one router).
- `assets/hbm/models/item/crane_*.json` (8) and `upgrade_{stack,ejector}_{1,2,3}.json` (6).
- `data/hbm/loot_tables/blocks/crane_*.json` (8, each drops itself).
- `data/hbm/tags/blocks/cranes_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:cranes_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`, exactly the
  way the earlier slices reference their own lists.
- `assets/hbm/textures/block/` - the 22 original crane textures plus
  `crane_splitter_belt.png.mcmeta`.
- `assets/hbm/textures/gui/storage/` - the six original GUI textures.
- `assets/hbm/textures/item/` - the six original upgrade sprites.

Helper scripts (kept next to the build, like the earlier slices): `build_cranes_assets.py`,
`build_cranes_lang.py`. Full game-test log: `port-1.20.1/cranes_test_run.log`.

Edited port files (minimal, documented):

- `data/minecraft/tags/blocks/mineable/pickaxe.json` - one `#hbm:cranes_mineable` reference line,
  the same pattern as every earlier slice.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.
`git status` shows the crane Java/assets as new files plus the single pickaxe-tag line.

## Exact values transferred

### Shared (`BlockCraneBase` / `TileEntityCraneBase`)

- Material.iron, hardness 5.0F, resistance 10.0F, pickaxe.
- Six-direction facing. Placement is the original `BlockPistonBase.determineOrientation`: within two
  blocks horizontally the vertical look decides `UP`/`DOWN`, otherwise the horizontal look direction
  reversed.
- `getInputSide()` is the facing; `getOutputSide()` is the opposite unless an output override is set.
- Screwdriver: plain click `setInput(clicked side)`, shift-click `setOutputOverride(clicked side)`;
  both keep the original swap-when-equal branches.
- NBT key `CraneOutputOverride`: byte, `ForgeDirection` ordinal 0..5, `6` when unset.

### Extractor (`TileEntityCraneExtractor`)

- 20 slots: 0..8 filters, 9..17 buffer, 18 stack upgrade, 19 ejection-speed upgrade.
- Delay 20 ticks; ejector tiers 0/1/2 give 10/5/2. Amount 1; stack tiers 0/1/2 give 4/16/64.
- Pulls from the container on the **output** face (the original switcheroo) through the sided slot
  list (furnace: always slot 2), with `canExtractItem` and the `maxEject` gate
  `sourceCount < min(amount, maxStackSize)`.
- Filter rule: whitelist takes matching stacks, blacklist takes everything else. The same rule gates
  the buffer slots in `isItemValidForSlot`.
- Ejection after a pull-less tick: first non-empty buffer slot, `min(amount, count)`, to the
  container on the input face.
- NBT: `isWhitelist`, `maxEject`, `mode0..8`, `Items`.
- Break drop range 9..19 (the filters are settings and are not dropped).

### Inserter (`TileEntityCraneInserter`)

- 21 slots, no cooldown, runs every tick while unpowered.
- Whole-stack insert through `addToInventory`; if nothing changed, a second pass with single items.
- `destroyer` default true. Package ingress: target container first, then the buffer; the remainder
  is voided when true and dropped when false.
- NBT: `destroyer`, `Items`. Break drop 0..20.

### Grabber (`TileEntityCraneGrabber`)

- 11 slots: 0..8 filters, 9 stack upgrade, 10 ejection-speed upgrade.
- Same delay (20/10/5/2) and amount (1/4/16/64) tables.
- Cooldown `gameTime >= lastGrabbedTick + delay`; `lastGrabbedTick` is persisted.
- Filter rule same as the extractor. The original grabbed `EntityMovingItem`s from the lane on the
  input face; the port reads the container on that face and inserts into the container on the output
  face.
- NBT: `isWhitelist`, `mode0..8`, `lastGrabbedTick`, `Items`. Break drop 9..10.

### Router (`TileEntityCraneRouter`)

- 30 filter slots (six sides x five), modes `0 OFF`, `1 WHITELIST`, `2 BLACKLIST`,
  `3 WILDCARD`.
- `getOutputDir`: skip OFF/WILDCARD in the first pass; whitelist is valid when any filter matches,
  blacklist when none does; wildcard sides are added only when the first pass found nothing; a
  uniform random pick among the valid sides; no valid side drops the item.
- Packages are sorted stack by stack and regrouped per side.
- NBT: `pattern0..5` (each `mode0..4`) and `modes` (int[6]), `Items`. Break drop: nothing (the
  original does not override `breakBlock`).

### Boxer (`TileEntityCraneBoxer`)

- 21 slots, modes `0` = 4 stacks, `1` = 8, `2` = 16, `3` = redstone.
- Non-redstone modes run every even game tick and pack exactly 4/8/16 stacks whose count equals
  `getMaxStackSize()`.
- Redstone mode packs every non-empty slot on the rising edge (`!lastRedstone`).
- The box array is filled from the end, so the package order is the reverse slot order.
- NBT: `mode`, `lastRedstone`, `Items`. Break drop 0..20.

### Unboxer (`TileEntityCraneUnboxer`)

- 23 slots: 0..20 unpacking buffer, 21 stack upgrade, 22 ejection-speed upgrade.
- Same delay (20/10/5/2) and amount (1/4/16/64) tables.
- Every delay ticks while unpowered, the first non-empty buffer slot sends `min(amount, count)`
  through the **input** face (the second original switcheroo).
- Package ingress inserts into 0..20 and drops the remainder.
- NBT: `Items` only. Break drop 0..22.

### Splitter (`TileEntityCraneSplitter`)

- State: `position` (false = left preferred), `remaining`, `leftRatio` 1..16, `rightRatio` 1..16.
- `splitStack` is the original loop verbatim: `remaining` starts at the active ratio, the stack is
  drawn down in ratio-sized chunks, the side flips whenever the counter reaches zero.
- Screwdriver: front/left face raises the left ratio, back/right face the right ratio, shift lowers,
  both clamp 1..16. The original edited the core (left) and dummy (right).
- NBT: `pos`, `count`, `left`, `right`, `Items`. Break drop: nothing.

### Partitioner (`TileEntityCranePartitioner`)

- 90 slots: 0..44 crystallizer queue, 45..89 declog queue.
- Every tick the first queue is sorted by ascending stack count
  (`(int) Math.signum(a.count - b.count)`) and each stack is ejected in batches of
  `CrystallizerRecipes.getAmount(stack)` until less than one batch remains. `getAmount` maps to the
  port's `CrystallizerRecipe.itemAmount()` for the first matching recipe; 0 means the whole stack is
  ejected and the entry is invalid.
- Only slots 45..89 can be pulled through the sided inventory; slots 0..44 accept only stacks with
  a crystallizer batch size.
- NBT: `Items`. Break drop 0..89.

### Menus (original `ContainerCrane*` coordinates)

| machine | image | filter slots | machine slots | upgrades | player inv |
|---|---|---|---|---|---|
| extractor (ejector) | 212 x 185 `gui_crane_ejector` | 3 x 3 at (71, 17), slot 0..8 | buffer 3 x 3 at (8, 17), slot 9..17 | (152, 23), (152, 47) | (26, 103), (26, 161) |
| grabber | 176 x 185 `gui_crane_grabber` | 3 x 3 at (40, 17) | - | (121, 23), (121, 47) | (8, 103), (8, 161) |
| inserter | 176 x 185 `gui_crane_inserter` | - | 7 x 3 at (8, 17) | - | (8, 103), (8, 161) |
| boxer | 176 x 185 `gui_crane_boxer` | - | 7 x 3 at (8, 17) | - | (8, 103), (8, 161) |
| unboxer | 176 x 185 `gui_crane_unboxer` | - | 7 x 3 at (8, 17) | (152, 23), (152, 47) | (8, 103), (8, 161) |
| router | 256 x 201 `gui_crane_router` | 2 panels x 3 rows x 5 at (34 + k*18 + j*98, 17 + i*26) | - | - | (47, 119), (47, 177) |

Buttons: extractor `maxEject` at (187, 34) 18 x 18 and the whitelist toggle at (128, 30) 14 x 26;
grabber whitelist at (97, 30); inserter `destroyer` and boxer mode at (151, 34) 18 x 18; router six
mode buttons at (7 + j*222, 16 + k*26) 18 x 18. Filter slots cycle their matcher mode on right-click,
like the original `slotClick`.

## Recipes

All eight machines are **creative-only**. The original `CraftingManager` recipes need items this
port does not have:

- inserter, extractor, grabber: `casing` (stone bricks / iron / steel), `conveyor_wand` or
  `ModBlocks.conveyor`, and `part_generic:PISTON_PNEUMATIC`; none of `conveyor`, `conveyor_wand` or
  `part_generic` is ported.
- boxer: planks + pneumatic piston + conveyor wand.
- unboxer: sticks + shears + conveyor wand.
- router: pneumatic pistons + polymer plates + `circuit:BASIC`; the port has no `circuit_basic`.
- splitter: steel ingots + pneumatic pistons + `circuit:VACUUM_TUBE`; the pneumatic piston is missing.
- partitioner: `circuit:CHIP` (missing) + conveyor wand + `crate_steel` (missing).

The six upgrade items are also creative-only (the original upgrade crafting chain is not ported).
No recipe JSON was invented.

## Language fragments

`merge/cranes/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua,
zh_cn`, generated with Python UTF-8 from the original `assets/hbm/lang/*.lang`; an identical copy
sits in `port-1.20.1/merge/cranes/`. Keys (28 per locale):

- `block.hbm.<id>` and `block.hbm.<id>.desc` <- `tile.<id>.name` / `tile.<id>.desc` for all eight
  blocks (`$` -> newline, `%%` -> `%`).
- `container.hbm.craneExtractor/Inserter/Grabber/Router/Boxer/Unboxer` <- the original
  `container.crane*` values.
- `item.hbm.upgrade_stack_1..3` and `item.hbm.upgrade_ejector_1..3` <- the original
  `item.upgrade_*_N.name` values.

Per-key en_US fallback: `fr_fr` has none of the 28 keys; `it_it` misses the partitioner name and
description; `ja_jp` misses the eight `.desc` lines; `pl_pl` misses the eight `.desc` lines and the
partitioner name. All other locales carry every original value
(`lang_fallback_report.txt`).

## Deviations summary

1. **No conveyor network.** The port has no `IConveyorBelt`, `EntityMovingItem` or
   `EntityMovingPackage`. Belts become the adjacent `Container`; the original belt endpoints and
   moving-item scans are documented per machine. Box/unbox packages stay as real package hand-overs:
   the boxer builds the list, a `CraneTransfer.PackageReceiver` (inserter, router, boxer, unboxer)
   takes it whole, and a plain container receives it stack by stack.
2. **Extractor/grabber/unboxer endpoints.** The extractor ejects only when a container exists on the
   input face (the original only when a belt exists). The grabber reads the input container instead
   of the moving-item lane; the double/triple-lane reach (0.5/0.33) is dead code in the port. The
   unboxer sends batches to the container on the input face and drops the remainder there.
3. **Router buffer.** The original router had no item storage (moving items passed through). The port
   adds one hidden buffer slot (slot 30) so hoppers and adjacent cranes can feed it; the GUI still
   has the original 30 pattern slots and the six modes.
4. **Splitter shape.** The original two-block `BlockDummyable` (core = left lane) is one horizontal
   block here; the ratio edit moved from core/dummy to the front/back faces; `splitStack`, both
   ratios, clamping and the state machine are exact.
5. **Partitioner output.** `EntityMovingItem` spawns at `y + 0.25` become insertion into the facing
   container, with a drop at that face when the container is full or absent. The original dead
   `markDirty = false` flag now calls `setChanged()`.
6. **Boxer output.** Packs only when the output neighbour is a container or package receiver (the
   original packed only when a belt was present). The reversed package order and the two-tick /
   rising-edge rules are exact.
7. **Upgrade items.** 1.20 removed metadata subtypes, so the two `ItemMetaUpgrade(3)` items are the
   six typed items `upgrade_stack_1..3` and `upgrade_ejector_1..3`; the tier tables are unchanged.
8. **Face rendering.** The 1.7.10 two-pass face renderer (in/out faces, twelve directional
   overlays, router multipass tint) becomes six static cube models per machine, using the original
   top/side/in/out textures. The output override still affects item movement but is not drawn as a
   rotated overlay; the router mode colours live in the GUI only.
9. **No TESRs, particles or sounds.** The original upgrade-insert sound and the client face/overlay
   renderers are omitted. `SoundType.METAL` follows the port's Material.iron machines instead of the
   1.7.10 default stone step sound.
10. **Copy tool.** `TileEntityCraneBase.getSettings`/`pasteSettings` (copy-tool support) is not
    ported because the copy tool is not in the port.
11. **Redstone.** `isBlockIndirectlyGettingPowered` becomes `level.hasNeighborSignal(position)`;
    `getTotalWorldTime` becomes `level.getGameTime()`. The "powered" gate is unchanged.
12. **Pickaxe tag.** The slice-local list is `data/hbm/tags/blocks/cranes_mineable.json`,
    referenced by one line `"#hbm:cranes_mineable"` in
    `data/minecraft/tags/blocks/mineable/pickaxe.json` (the same pattern as the earlier slices).
13. **Router NBT robustness.** A missing or malformed `modes` array keeps the default six zeros
    instead of throwing an index error; well-formed values are read exactly.
14. **Filter modes.** Ore-dictionary names become item tag ids in the same `mode0..N` string keys;
    `exact` compares item + damage and ignores NBT (`isItemEqual`), `wildcard` compares the item,
    and any other value is a tag id.

## Tests

`CraneGameTests`, 12 tests, template `empty` (3 x 3 x 3): machine at (1,1,1), west (0,1,1), east
(2,1,1), north (1,1,0), south (1,1,2). The machines are driven through their deterministic methods
(`pull`, `eject`, `insertTick`, `grab`, `packFullStacks`, `ejectTick`, `splitStack`, `tick`) because
the original 20-tick gates depend on world time; `delayTicks()` and `amountPerOperation()` are
asserted separately, so the timing tables are still covered.

1. `registrationsKeepOriginalIdsAndValues` - eight block ids, hardness/resistance, description ids,
   loot tables, slice pickaxe tag, six menu ids, no part items, six upgrade ids/kinds/tiers.
2. `extractorTransfersAtOriginalRate` - 20 ticks / 1 item defaults, the 1 item pull/eject, stack
   tiers 4/16/64, ejector tiers 10/5/2, and the `maxEject` source-count gate.
3. `extractorFiltersAndPatternModes` - whitelist/blacklist `matchesFilter` and buffer validity, the
   9-slot sided buffer, smart tag pattern (`forge:ingots/steel`), exact mode ignoring NBT, wildcard,
   and the cycle order.
4. `inserterMovesWholeStacksAndSingles` - whole stack, then the single-item retry through a
   dedicated one-item container, and `destroyer` package handling.
5. `grabberCooldownFilterAndAmount` - 20/1 defaults, `lastGrabbedTick`, whitelist skip, 16-item
   budget, Mk.III delay 2 and a blocked cooldown.
6. `routerRulesAndRouting` - whitelist, blacklist, wildcard fallback, wildcard never stealing a
   match, no-valid-side drop, real delivery to two chests and per-side package routing.
7. `splitterRatioStateMachine` - 64 items at 1:1, 8 items at 1:3, front/back screwdriver edits,
   shift decrease, 1..16 clamp and the non-screwdriver refusal.
8. `partitionerSortsAndEjectsBatches` - crystallizer batch size 1, dirt 0, queue validity, declog
   extraction, sorted ejection of 3 redstone and 5 flesh, and the invalid full-stack branch.
9. `boxerPacksAndUnboxerUnpacks` - four full stacks in reversed slot order, partial stack left
   behind, unboxer 1/16 batches, redstone rising edge and no double pack.
10. `machinesKeepOriginalNbtKeys` - every machine's original keys plus the base
    `CraneOutputOverride` byte (2 for NORTH, 6 unset).
11. `menusKeepOriginalSlots` - all six slot counts, coordinates, upgrade validity and player
    inventory origins.
12. `outputOverrideKeepsOriginalSwaps` - default faces, override, `setInput` keeping the saved
    output, the equal-side flip and the block-level screwdriver dispatch.

## Final verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1472 required tests passed :)` and `BUILD SUCCESSFUL in 6m 16s` - the 1460 pre-existing
tests plus the 12 of this slice. The tail is in `merge/cranes/TEST_OUTPUT.txt`; the full log is
`port-1.20.1/cranes_test_run.log`.
