# Iron Furnace (furnace_iron) - 1.20.1 port

Faithful port of the 1.7.10 `FurnaceIron` multiblock machine into
`com.hbm.port.machine.ironfurnace`. No existing file was modified; everything below is new.

## Files added

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/ironfurnace/`):

| File | Origin |
| --- | --- |
| `IronFurnaceBlock.java` | `blocks/machine/FurnaceIron.java`, the core/dummy handling of `BlockDummyable` |
| `IronFurnacePartBlock.java` | the `TileEntityProxyCombo` dummies of `FurnaceIron`, encoded in blockstate (dx/dy/dz + facing) like `BlastFurnacePartBlock` |
| `IronFurnaceItem.java` | `BlockDummyable.onBlockPlacedBy` placement validation |
| `IronFurnaceLayout.java` | `MultiblockHandlerXR` with `getDimensions() = {1,0,1,0,1,0}` and `getOffset() = 0` |
| `IronFurnaceEntity.java` | `tileentity/machine/TileEntityFurnaceIron.java` |
| `IronFurnaceMenu.java` | `inventory/container/ContainerFurnaceIron.java` |
| `IronFurnaceScreen.java` | `inventory/gui/GUIFurnaceIron.java` |
| `ModuleBurnTime.java` | `module/ModuleBurnTime.java`, burn time half only |
| `IronFurnaceRegistration.java` | registration (blocks, item, block entity, menu, creative tab, client screens) |
| `IronFurnaceClient.java` | client-only `MenuScreens.register` (kept out of the common class path) |
| `IronFurnaceGameTests.java` | new tests (9) |

Resources (`port-1.20.1/src/main/resources/`):

| File | Origin |
| --- | --- |
| `assets/hbm/blockstates/furnace_iron.json` | `RenderFurnaceIron` rotation table, `facing` + `lit` variants |
| `assets/hbm/blockstates/furnace_iron_part.json` | invisible part (same pattern as `blast_furnace_part.json`) |
| `assets/hbm/models/block/furnace_iron_off.json` | `furnace_iron.obj` groups `Main` + `Off` |
| `assets/hbm/models/block/furnace_iron_on.json` | `furnace_iron.obj` groups `Main` + `On` |
| `assets/hbm/models/item/furnace_iron.json` | item model (parent: off model) |
| `assets/hbm/models/machines/furnace_iron_off.obj` | split of the original `models/machines/furnace_iron.obj` |
| `assets/hbm/models/machines/furnace_iron_on.obj` | split of the original `models/machines/furnace_iron.obj` |
| `assets/hbm/models/machines/furnace_iron.mtl` | generated material, `map_Kd hbm:block/furnace_iron` |
| `assets/hbm/textures/block/furnace_iron.png` | byte-identical copy of `textures/models/machines/furnace_iron.png` |
| `assets/hbm/textures/gui/processing/gui_furnace_iron.png` | byte-identical copy of the original GUI texture |
| `data/hbm/loot_tables/blocks/furnace_iron.json` | drops one core item |
| `data/hbm/recipes/furnace_iron.json` | `CraftingManager` line 302: `III / IFI / BBB` |

Merge material (`merge/iron_furnace/`): `lang_<code>.json` for de_de, en_us, fr_fr, it_it,
ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn; `TEST_OUTPUT.txt`; `generate_assets.py`;
`generate_lang.py`; this file.

## Behaviour mapping

* Multiblock: core `hbm:furnace_iron` plus 7 `hbm:furnace_iron_part` blocks in a 2x2x2 volume.
  The core is the block that was clicked (original offset 0); the machine fills the cells towards
  `facing.getOpposite()` and `facing.getClockWise()` plus the y+1 layer, which reproduces
  `MultiblockHandlerXR.rotate` for all four facings:
  south -> `-x/-z`, north -> `+x/+z`, east -> `-x/+z`, west -> `+x/-z`.
  `FACING` is the original placement direction (`getHorizontalDirection().getOpposite()`), i.e. the
  door faces the player. Parts store `dx/dy/dz` (0..1) and the core facing, from which
  `IronFurnacePartBlock.core` reconstructs the core position.
* Placement: `IronFurnaceItem.updatePlacementContext` and `IronFurnaceBlock.getStateForPlacement`
  both run `IronFurnaceLayout.canPlace` (all other 7 positions must be replaceable, like
  `MultiblockHandlerXR.checkSpace`); otherwise nothing is placed and no item is consumed.
* Breaking: removing any block of the structure destroys all 8 blocks. A guard prevents recursion,
  the core is destroyed with drops exactly once (loot table) and the inventory is dropped once by
  the core's `onRemove`.
* Inventory: 5 slots (input, fuel, fuel, output, upgrade). Slot rules:
  `getSlotsForFace = {0,1,2,3}` on every side, `canPlaceItem(0)` = has a smelting recipe,
  `canPlaceItem(1/2)` = `burnModule.getBurnTime > 0`, `canTakeItemThroughFace` = slot 3 only
  (the original `getAccessibleSlotsFromSide` / `isItemValidForSlot` / `canExtractItem`).
* Processing: `processingTime = 160`; fuel refills from slot 1 then 2 when the burn buffer is empty;
  `progress`/`burnTime` advance only while a smelting recipe can be made, otherwise `progress = 0`;
  result is added with the original `isItemEqual` + max stack checks (NBT-insensitive
  `ItemStack.isSameItem`); input shrinks by one; burn buffer and progress are saved as
  `maxBurnTime` / `burnTime` / `progress`.
* `LIT` mirrors the original `wasOn` render flag (true while actually smelting, not merely while the
  burn buffer is loaded), because that is what `RenderFurnaceIron` used to pick `On`/`Off`.
* Fuel categories: `ModuleBurnTime` keeps all eight original categories and bonuses
  (lignite 1.25, coal 1.25, coke 1.5, solid 2, rocket 2, balefire 2, logs/wood 1.0). Base times come
  from `ForgeHooks.getBurnTime(stack, RecipeType.SMELTING)`. Detection uses `forge:` item tags
  (`.../coal`, `.../coke`, `.../lignite`, logs/wood) and registry ids for the mod fuels. The mod
  fuel ids (`hbm:solid_fuel*`, `hbm:rocket_fuel`) do not exist in the port yet: those branches are
  present but inert. No coke item exists either, so the coke tag branch cannot fire yet; its 1.5
  multiplier is configured and covered by a test.
* GUI: texture `gui_furnace_iron.png`, 176x166; slots (53,17), (53,53), (71,53), (125,35), (17,35);
  player inventory y 84/102/120/142; progress bar 70x5 at (53,36) from `progress/160`, burn bar
  70x5 at (53,45) from `burnTime/maxBurnTime`, "can smelt" icon 18x18 at (70,16); tooltips
  `progress*100/160 %` and `burnTime/20 s`; burn bonus tooltip over empty fuel slots; title
  `container.hbm.furnace_iron`; shift-click ranges from `ContainerFurnaceIron` (machine slots out to
  the player inventory, player inventory into slots 0-4).
* Rendering: the original OBJ is split into `Main+Off` and `Main+On`; the complete vertex/uv/normal
  pool of the source file is kept so face indices stay valid, only the unused faces are dropped.
  The original `glRotatef` values (south 0, east 90, north 180, west 270) become blockstate `y`
  rotations (0, 270, 180, 90) because Forge rotates `forge:obj` models by `-y` around the block
  centre (`BlockModelRotation` uses `rotateYXZ(-y, ...)`, `ObjModel.addQuads` consumes the
  `ModelState`). Parts are `RenderShape.INVISIBLE`.
* Recipe: `III / IFI / BBB` with iron ingot, vanilla furnace, stone bricks -> 1 `hbm:furnace_iron`.

## Intentional omissions (not ported, not replaced)

* Machine upgrade system (`UpgradeManagerNT`, `UpgradeType.SPEED`, `ItemMachineUpgrade`,
  `SlotUpgrade`): the upgrade slot exists but rejects every item and `processingTime` is fixed at
  160 instead of `160 - (80 * level / 3)`. `IUpgradeInfoProvider` tooltips are therefore absent.
* `muffled` upgrade check around the fire sound: the sound always plays.
* Pollution (`PollutionHandler.incrementPollution(..., SOOT, ...)`): no pollution system in the port.
* Client particles (`smoke`/`flame` in the original `updateEntity` client branch) and the
  `networkPackNT(50)` progress sync: omitted, they would need a client block-entity sync channel.
  The GUI bars and the LIT blockstate are synced through the menu/blockstate instead.
* `ITooltipProvider` item tooltip ("Hold <LSHIFT>" description): the description strings are still
  provided in the lang fragments, but no tooltip renderer was added.
* Custom inventory names (`hasCustomInventoryName`): the title is the fixed translation key.
* The `On` overlay is not fullbright (a per-part emissive layer would need a custom render type);
  the lit model is still switched by `LIT`.
* No `requiresCorrectToolForDrops` and no pickaxe tag entry: the original block had no harvest level
  (hand-breakable) and the existing tag files must not be edited.

## Known deviations

* The fuel item is moved into the burn buffer on the first tick when the buffer is empty, even if
  nothing is currently smeltable - this is exactly `TileEntityFurnaceIron`; the buffer itself never
  drains while idle, so no fuel is wasted. The test checks both halves of that behaviour.
* Sound event: 1.7.10 `fire.fire` no longer exists in 1.20.1; the port uses
  `SoundEvents.FURNACE_FIRE_CRACKLE` with the original volume 1.0 and pitch `0.5 + rand * 0.5`.
* Smelting experience: `FurnaceResultSlot` only awards XP for `AbstractFurnaceBlockEntity`, so the
  port accumulates `recipe.getExperience()` and awards it when the output is taken (same visible
  result as `SlotSmelting`), persisted as `storedExperience`.
* Breaking a part in creative mode still drops the core item: `onRemove` has no player context.
  Survival behaviour matches the original (one core drop plus contents).
* `textures/models/machines/furnace_iron.png` was copied to `textures/block/furnace_iron.png`
  because the 1.20 block atlas can only address the `textures/block` tree; the copied file is
  byte-identical (same approach as the ported blast furnace texture).
* The item model uses display-only transforms for the 2x2x2 model. The 1.7.10 block item used the
  flat `block_aluminium` texture (no item renderer existed), so there is no original item transform
  to copy.
* `fr_fr` has no entry in the original `fr_FR.lang`; `ja_jp` has no description, and `it_it` /
  `pl_pl` carry English strings in the original. Those fragments use the original values where they
  exist and fall back to English otherwise, matching how the port filled the other machines.

## Integration

1. One line in `HbmPort`'s constructor (after the other module registrations):

   ```java
   IronFurnaceRegistration.register(modBus);
   ```

   The class is idempotent. It also self-installs from a static initializer via
   `@Mod.EventBusSubscriber` so the module builds and tests standalone without touching
   `HbmPort.java`; the explicit call remains the supported path and simply becomes a no-op.
   If explicit integration only is preferred, delete the `@Mod.EventBusSubscriber` annotation and
   the `static { ... }` block at the bottom of `IronFurnaceRegistration`.
2. Merge the ten `merge/iron_furnace/lang_<code>.json` fragments into
   `assets/hbm/lang/<code>.json` (`tile.furnace_iron.name/desc`, `container.furnaceIron`,
   `block.hbm.furnace_iron`, `container.hbm.furnace_iron`).
3. Nothing else: no shared registry, tag, atlas or existing asset was modified.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` in `port-1.20.1`:

```
========= 20 GAME TESTS COMPLETE ======================
All 20 required tests passed :)
BUILD SUCCESSFUL in 29s
```

The 11 pre-existing tests and the 9 new iron furnace tests pass; the log tail is in
`TEST_OUTPUT.txt`. New tests cover placement for all four facings, obstruction refusal, menu slots,
160-tick coal smelting, idle fuel behaviour, fuel multipliers, save/load, part-break dismantling
with a single core drop, sided automation and the crafting recipe.
