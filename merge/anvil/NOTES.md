# Anvil subsystem port (NTMAnvil)

## Build / test result

Command run from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result:

```
========= 17 GAME TESTS COMPLETE ======================
All 17 required tests passed :)
BUILD SUCCESSFUL
```

The 11 pre-existing tests plus the 6 new anvil tests pass. Test log tail is in
`merge/anvil/TEST_OUTPUT.txt`.

## Files added

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/anvil/`):

- `AnvilBlock.java` – block, facing, collision/selection shape, menu opening.
- `AnvilItem.java` – block item with the original gold "Tier N Anvil" tooltip.
- `AnvilRegistration.java` – DeferredRegisters, menu type, network, creative tab,
  client screen registration.
- `AnvilBootstrap.java` – temporary standalone mod-bus bootstrap (see Integration).
- `AnvilMenu.java` – container/menu, smithing input/output slots, pickup consumption.
- `AnvilScreen.java` – GUI, recipe browser, paging, overlay cycle, info panel.
- `AnvilCrafting.java` – server craft path, inventory scanning/consumption, chance outputs.
- `AnvilCraftMessage.java` – recipe index + shift mode packet.
- `AnvilNetwork.java` – Forge `SimpleChannel` registration.
- `AnvilRecipes.java` – smithing + construction registry, construction recipe/output
  model, `OverlayType`, display stacks.
- `AnvilSmithingRecipe.java` – base smithing recipe semantics.
- `AnvilIngredient.java` – port of the relevant `AStack` behavior: fixed item or tag + count.
- `AnvilGameTests.java` – 6 game tests.

Resources:

- `assets/hbm/blockstates/anvil_iron.json`, `anvil_lead.json`, `anvil_steel.json`
- `assets/hbm/models/block/anvil_iron.json`, `anvil_lead.json`, `anvil_steel.json`
- `assets/hbm/models/item/anvil_iron.json`, `anvil_lead.json`, `anvil_steel.json`
- `assets/hbm/models/blocks/anvil.obj` (copy with the platform translation described below)
- `assets/hbm/models/blocks/anvil_iron.mtl`, `anvil_lead.mtl`, `anvil_steel.mtl`
- `assets/hbm/textures/block/anvil_iron.png`, `anvil_lead.png`, `anvil_steel.png`
- `assets/hbm/textures/gui/processing/gui_anvil.png`
- `data/hbm/loot_tables/blocks/anvil_iron.json`, `anvil_lead.json`, `anvil_steel.json`
- `data/hbm/recipes/anvil_iron.json`, `anvil_lead.json`

Merge material (outside `src`, not packed):

- `merge/anvil/lang_*.json` for all 10 port locales.
- `merge/anvil/NOTES.md` (this file).
- `merge/anvil/TEST_OUTPUT.txt`.

## Behavior mapping (original -> port)

| Original | Port |
|---|---|
| `NTMAnvil` (`BlockFallingNT`, `Material.iron`) | `AnvilBlock extends FallingBlock` |
| hardness 5.0, resistance 100.0, `soundTypeAnvil` | `strength(5.0F, 100.0F).sound(SoundType.ANVIL)` |
| `onBlockPlacedBy` yaw -> metadata 2/3/4/5 | `getStateForPlacement` -> `FACING` = player's horizontal direction |
| renderer metadata rotations 0/90/180/270 | blockstate `y` = 0/270/90/180 (see orientation note) |
| bounds meta 2/3: `(0,0,0.25)-(1,0.75,0.75)`; meta 4/5: `(0.25,0,0)-(0.75,0.75,1)` | same boxes selected by `FACING` north/south vs east/west |
| `BlockFallingNT` 2-tick fall, replaces land position or drops item | vanilla `FallingBlock` (`getDelayAfterPlace=2`, `FallingBlockEntity` drop-on-failure) |
| fall damage | not enabled. `NTMAnvil` never called `setCanHurtEntities`; the original entity defaults to no damage for NTM anvils |
| `ContainerAnvil` | `AnvilMenu` |
| input 8-slot `InventoryBasic`, exposed slots 0/1 at 17,27 / 53,27 | same hidden `SimpleContainer(8)` and slot coordinates |
| output 89,27, pickup consumes matched recipe amounts | `AnvilMenu.consumeSmithing()` via output slot `onTake` |
| player inventory 8,140 / 8,158 / 8,176 / hotbar 8,198 | identical |
| on close, drop input | `removed(Player)` drops the hidden input on the server |
| `GUIAnvil` 176x222, `gui_anvil.png` | `AnvilScreen`, same texture/size |
| 10 recipes/page in a 5-column x 2-row grid at (16,71), step 18 (`x=16+18*(ind/2)`, `y=71+18*(ind%2)`) | identical |
| page buttons (7,71), (106,71); overlay (88,53); craft (52,53) | identical |
| original paging `index*2` / `ceil((size-10)/2)` | identical |
| overlay order NONE, CONSTRUCTION, RECYCLING, SMITHING | identical ordinals, frames at `18 + 18*ordinal` |
| right-side scaled ingredient/output list | `recipeToList` + 54x108 tiled panel + 0.5 text scale |
| search field (click handler commented out in original) | omitted; no filtering field |
| `AnvilSmithingRecipe` | `AnvilSmithingRecipe` (tier, output, left/right, shapeless, `matchesInt`, `amountConsumed`, `getOutput`) |
| `AnvilRecipes.smithingRecipes` steel anvil upgrades | iron OR lead anvil + 10 `forge:ingots/steel` -> steel anvil, tier 1 |
| `AnvilConstructionRecipe` / `AnvilOutput` / `OverlayType` | nested classes with the same fields, overloads, tier range, overlay, `getDisplay` |
| `AnvilCraftPacket.Handler` | `AnvilCraftMessage.handle` -> `AnvilCrafting.craft` |
| index range, open-container and tier validation | same checks in `handle` / `craft`; client data is not trusted |
| shift count formula | `AnvilCrafting.countFor` (64 for multi-output, else max stack / output count) |
| `InventoryUtil.doesPlayerHaveAStacks` / `giveChanceStacksToPlayer` | `AnvilCrafting.doesPlayerHaveAStacks` / `giveChanceStacksToPlayer` |
| `CraftingManager` anvil_iron/anvil_lead III/" B "/III | shaped JSON recipes using `forge:ingots/*` and `forge:storage_blocks/*` |

## Recipes ported

Smithing (tier 1):

- Iron anvil + 10 steel ingots -> steel anvil.
- Lead anvil + 10 steel ingots -> steel anvil.

Construction:

- 4 stone bricks + 32 firebricks (`hbm:ingot_firebrick`) + 8 copper plates
  (`forge:plates/copper`, which contains `hbm:plate_copper`) -> 1 blast furnace,
  tier 1, CONSTRUCTION overlay.
- Flat stamp -> plate stamp for stone, iron, steel, titanium and obsidian.
  Inputs/outputs are the registered `hbm:stamp_<mat>_flat` / `hbm:stamp_<mat>_plate`
  items, tier 1, SMITHING overlay.

Crafting table:

- `hbm:anvil_iron`: III / " B " / III, `forge:ingots/iron` + `forge:storage_blocks/iron`.
- `hbm:anvil_lead`: III / " B " / III, `forge:ingots/lead` + `forge:storage_blocks/lead`.

## Assets and orientation

- `anvil.obj` is the original model. The 1.7.10 renderer translated it by
  `(+0.5, 0, +0.5)` before drawing; Forge's OBJ loader bakes block-local coordinates,
  so that same translation is applied to the vertex positions. Y, UVs, normals and
  face order are untouched. The model intentionally overhangs the block in Z, exactly
  as the original does.
- `usemtl anvil` was added and one MTL per material supplies `hbm:block/anvil_<mat>`.
  The three original textures are used unchanged.
- `flip_v: true` matches `HFRWavefrontObject`'s `1 - v` texture-coordinate handling.
  `automatic_culling` is false, as in the original renderer.
- Blockstate rotation mapping (placement direction = direction the player looks):
  north -> y 270, east -> y 0, south -> y 90, west -> y 180. These are the original
  metadata 2/3/4/5 renderer rotations converted to blockstate `y` rotations.
- Item models use the vanilla `block/block` display transform block. The 1.7.10
  inventory renderer used the standard block-item transform; the anvil geometry itself
  is unchanged.

## Intentionally left out

- Achievements (`AchievementHandler.fire` in the original packet).
- All other anvil tiers (desh, saturnite, ferrouranium, bismuth bronze, arsenic bronze,
  schrabidate, DNT, osmiridium, murky, meteorite, starmetal).
- Hot smithing (`AnvilSmithingHotRecipe`), rename, mold, cyanide and desh recipes.
- All other construction/recycling recipes whose inputs or outputs are not ported.
- `GeneralConfig.enableLBSM` / `enableLBSMUnlockAnvil` tier overrides; GeneralConfig is
  not ported.
- The `SerializableRecipe` / `hbmAnvil.json` datapack loader for construction recipes;
  the listed recipes are registered in code, and there is no generated datapack file.
- NEI `focusRecipe` / overlay handler integration.
- The search text field. In the original its click handler was commented out, so it was
  never an operable control; paging, overlay and tier filtering are unaffected.
- Falling-block entity damage. The original NTM anvil did not opt into
  `canHurtEntities`, so it never damaged entities; vanilla `FallingBlock` therefore
  matches by default.

## Deviations / notes for the lead

1. **Registration bootstrap.** `AnvilBootstrap` is a temporary `@Mod.EventBusSubscriber`
   that calls `AnvilRegistration.register(...)` during `FMLConstructModEvent`. It exists
   so this worktree builds and runs its tests without editing `HbmPort.java`. Add the
   one-line call below to `HbmPort`'s constructor; `register()` is idempotent, and
   `AnvilBootstrap` can then be deleted (or left in place, it will no-op).
2. **Stamp conversion tiers.** The task specifies tier 1 for all five flat-to-plate
   conversions, so all five are tier 1. The original `registerConstructionStamps` uses
   tier 1 for stone/iron and tier 2 for steel/titanium/obsidian. If exact original parity
   is preferred, change the last three `stamp(...)` calls in `AnvilRecipes` to `2` and
   update the tier assertion in `AnvilGameTests`.
3. **Tool requirement.** The anvils do not use `requiresCorrectToolForDrops()`. The
   `minecraft:mineable/pickaxe` tag is an existing shared file that this task forbids
   editing, and without that tag a requires-tool block would never drop. To restore the
   1.7.10 iron-material behavior later, add `hbm:anvil_iron`, `hbm:anvil_lead` and
   `hbm:anvil_steel` to `data/minecraft/tags/blocks/mineable/pickaxe.json` and add
   `.requiresCorrectToolForDrops()` in `AnvilRegistration.properties()`.
4. **fr_fr translations.** The 1.7.10 `fr_FR.lang` has no `container.anvil` or
   `tile.anvil_*` keys. `lang_fr_fr.json` uses the en_US values as a fallback rather than
   inventing French text.
5. **Lang keys.** The original `container.anvil` key is emitted as
   `container.hbm.anvil` for the port, matching the required title key.
6. **Item transform.** The `display` block in the item models is the vanilla
   `block/block` transform, not original NTM data (the original had no item JSON).
7. **Overlay hint / shading.** GUIAnvil's `drawCustomInfoStat` overlay-button hint is
   rendered with the standard 1.20.1 tooltip. RenderAnvil's custom per-face brightness
   formula is replaced by Forge's standard OBJ quad shading; geometry, UVs and normals
   are unchanged. These are presentation adaptations of the mandatory `forge:obj`
   pipeline, not new art.

## Integration (one line in HbmPort)

In `HbmPort`'s constructor, next to the existing subsystem registrations:

```java
AnvilRegistration.register(modBus);
```

Then merge the ten `merge/anvil/lang_*.json` key sets into the matching existing
`assets/hbm/lang/*.json` files. Do not replace those files.

## Test coverage

`AnvilGameTests` verifies:

- block tiers (1/1/2), hardness 5, resistance 100, anvil sound, falling block, and the
  original north/south and east/west collision/selection boxes;
- menu slot count (39) and every slot coordinate, plus tier round-trip through the
  menu-open `FriendlyByteBuf` constructor;
- the steel-anvil smithing recipe matches iron anvil + 10 steel ingots, rejects the
  mirrored order, and consumes exactly 1 anvil + 10 ingots; tier-0 menu produces no
  output;
- the blast furnace construction recipe consumes 4 stone bricks + 32 firebricks +
  8 copper plates, yields one blast furnace, and consumes nothing when an ingredient is
  missing; shift count is 64;
- tier filtering rejects a tier-0 anvil and accepts a tier-1 anvil for the steel plate
  stamp conversion;
- both crafting-table anvil recipes exist and match the original pattern.
