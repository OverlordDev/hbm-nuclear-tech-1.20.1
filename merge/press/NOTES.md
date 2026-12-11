# Burner Press (machine_press) – 1.20.1 port

## Summary

Ported `MachinePress`, `TileEntityMachinePress`, `ContainerMachinePress`, `GUIMachinePress`,
`PressRecipes` (PLATE subset), the stamp-based processing loop, the 3-block dummyable structure,
the crafting recipe, GUI, body/head models and game tests. `HbmPort.java` and all existing shared
files were left untouched; registration is bootstrapped from `PressRegistration`.

## Files

Java (`src/main/java/com/hbm/port/machine/press/`):

- `PressBlock.java` – core block, 3-block placement/removal, GUI opening
- `PressPartBlock.java` – invisible parts, DY=1/2, opens the core GUI, dismantles the structure
- `PressPartEntity.java` – inventory capability proxy for the parts (original `TileEntityProxyCombo`)
- `PressItem.java` – block item that checks all three placement positions
- `PressEntity.java` – block entity, 13 slots and the full press state machine
- `PressMenu.java` – `ContainerMachinePress` port, 49 slots
- `PressScreen.java` – `GUIMachinePress` port
- `PressRenderer.java` – moving head renderer
- `PressClient.java` – screen, cutout layer, BER and OBJ model registration
- `PressRecipes.java` – PLATE recipes and `getOutput` lookup
- `PressRegistration.java` – blocks, items, BE types, menu and creative tab entry
- `PressGameTests.java` – 9 game tests

Resources:

- `assets/hbm/blockstates/machine_press.json`
- `assets/hbm/blockstates/machine_press_part.json`
- `assets/hbm/models/block/machine_press.json`
- `assets/hbm/models/block/press_head.json`
- `assets/hbm/models/item/machine_press.json`
- `assets/hbm/models/press_body.obj`, `press_body.mtl`
- `assets/hbm/models/press_head.obj`, `press_head.mtl`
- `assets/hbm/textures/models/press_body.png`, `press_head.png` (original copies)
- `assets/hbm/textures/block/press_body.png`, `press_head.png` (atlas-visible copies)
- `assets/hbm/textures/gui/processing/gui_press.png`
- `data/hbm/loot_tables/blocks/machine_press.json`
- `data/hbm/loot_tables/blocks/machine_press_part.json`
- `data/hbm/recipes/machine_press.json`

Merge artifacts (`merge/press/`):

- `lang_<locale>.json` for all ten port locales
- `TEST_OUTPUT.txt` – game test/build log tail
- `NOTES.md` – this file

## Original -> port mapping

| 1.7.10 | 1.20.1 |
| --- | --- |
| `blocks.machine.MachinePress` | `PressBlock` + `PressPartBlock` + `PressItem` |
| `tileentity.machine.TileEntityMachinePress` | `PressEntity` |
| `TileEntityProxyCombo(true,false,false)` on dummies | `PressPartEntity` capability forwarding |
| `inventory.container.ContainerMachinePress` | `PressMenu` |
| `inventory.gui.GUIMachinePress` | `PressScreen` |
| `inventory.recipes.PressRecipes` | `PressRecipes` (PLATE recipes only) |
| `items.machine.ItemStamp` | existing `com.hbm.port.item.ItemStamp` / `HbmStamps` |
| `render.tileentity.RenderPress` | `PressRenderer` + `PressClient` model registration |
| `CraftingManager` machine_press recipe | `data/hbm/recipes/machine_press.json` |
| `ModBlocks` registration | `PressRegistration` |
| GUI texture `gui_press.png` | copied to `textures/gui/processing/gui_press.png` |

## Behavior carried over

- 13 slots: 0 fuel, 1 stamp, 2 input, 3 output, 4..12 storage.
- Speed 0..400, +1/tick, decays by 1 when idle; progress speed is `speed * 25 / 400`.
- Press travel 0..200, delay 5 between direction changes, retraction flag.
- Fuel is topped up only while `burnTime < 200`, using vanilla furnace burn values.
- An operation at press >= 200 consumes 1 input, adds the recipe output, damages the stamp by 1,
  clears the stamp at max damage, starts retraction, sets delay 5 and consumes 200 burnTime.
- Output slot accepts no placement; output must match item/damage and have room.
- Sided automation: slots 0..3 on every side, insertion validated per slot, extraction from slot 3.
- NBT fields: `press`, `burnTime`, `speed`, `ret` (delay is not persisted, matching the original).
- Client interpolation fields `renderPress`, `lastPress`, `syncPress`, `turnProgress`; a sync packet
  is sent whenever the state changes (and at least once per second).
- Core and both parts open the same menu; any part or the core removes all three blocks and drops
  one machine item plus the contents exactly once (part and core loot tables).
- Menu coordinates: fuel (26,53), stamp (80,17), input (80,53), output (140,35),
  storage (8+i*18,84), player inventory (8,132/150/168), hotbar (8,190).
- Progress bar at (79,35) from `renderPress / 200`; burn icon at (26,36) when `burnTime >= 20`;
  tooltips `speed * 100 / 400 + "%"` and `burnTime / 200 + " operations left"`.
- Crafting recipe: `IRI / IPI / IBI`, I = `forge:ingots/iron`, R = furnace, P = piston,
  B = `forge:storage_blocks/iron`.

## Recipes

Only fully supported PLATE recipes are registered (1 input -> 1 output):

| input tag | output |
| --- | --- |
| `forge:ingots/copper` | `hbm:plate_copper` |
| `forge:ingots/steel` | `hbm:plate_steel` |
| `forge:ingots/lead` | `hbm:plate_lead` |
| `forge:ingots/aluminum` | `hbm:plate_aluminium` |
| `forge:ingots/titanium` | `hbm:plate_titanium` |

No FLAT recipes were added: every original FLAT recipe needs dusts, biomass, briquettes or other
items that are not ported. Flat stamps therefore produce nothing.

## Assets

`press_body.obj` and `press_head.obj` are the original models. Forge's OBJ loader only emits faces
that have a material, so the copies add `mtllib`/`usemtl` and a one-material MTL using the original
textures. The body copy is translated by +0.5 in X/Z and the blockstate uses `"y": 180`, which is
exactly the `glTranslated(+0.5, 0, +0.5)` + 180-degree rotation from `RenderPress`. The head keeps
its original coordinates and is translated in the BER with the original formula
`clamp(1 - p, 0, 1) * 0.875`.

The original textures live at `textures/models/`; copies are also placed at `textures/block/`
because the 1.20.1 block atlas only stitches `textures/block` and `textures/item`, and the shared
atlas file must not be edited.

## Omissions / deviations

- `press_preheater` is not ported, so the `+4` preheated speed is omitted; speed always rises by 1.
- The floating input item display (`syncStack`, `RenderPress.renderTileEntityAt3`) is omitted.
- The `hbm:block.pressOperate` sound is omitted because the port has no sound assets.
- NEI/JEI recipe display is omitted.
- The smooth rotating speed gauge is approximated by a small bar at the same location.
- Input slot 2 accepts only stacks with a recipe for the installed stamp, as required by the task.
  The original accepted any non-fuel/non-stamp item there.
- No `requiresCorrectToolForDrops()`/pickaxe tag entry was added because tag files are out of scope.
  Hardness 5.0 and resistance 10.0 match `ModBlocks.machine_press`.
- The hand-drill un-multiblock behavior and the legacy monoblock fix are not ported (the tool API
  and legacy metadata do not exist in the port).
- Head animation is implemented as a block entity renderer using the head OBJ as an additional
  baked model. The GameTestServer does not exercise client rendering.

## Integration

1. Add `PressRegistration.register(modBus)` to `HbmPort` if the bootstrap subscriber is removed;
   the bootstrap calls it once from `FMLConstructModEvent`, and an internal guard prevents double
   registration. `HbmPort.java` was intentionally not edited.
2. Merge `merge/press/lang_<locale>.json` into the port language files. The merge files keep the
   original 1.7.10 keys `tile.machine_press.name` and `container.press`; the Java code uses the
   modern keys `block.hbm.machine_press` and `container.hbm.press`, so remap the two entries
   (`tile.machine_press.name` -> `block.hbm.machine_press`, `container.press` -> `container.hbm.press`)
   or add both key sets.
3. Copy the resource files and the Java package. No shared registration, tag, atlas or README file
   needs editing.

## Verification

Command, from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: 20 game tests completed (11 existing + 9 press tests), all passed, and the build succeeded.
The tail is saved in `TEST_OUTPUT.txt`.
