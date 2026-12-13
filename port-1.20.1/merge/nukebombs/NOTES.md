# Nuclear bomb stage 1 — The Gadget / Little Boy / Fat Man / Ivy Mike

Slice root: `com.hbm.port.block.bomb.nuke` (port project `port-1.20.1`).
Original source of truth: `com.hbm.blocks.bomb.NukeGadget/NukeBoy/NukeMan/NukeMike`,
`com.hbm.tileentity.bomb.TileEntityNukeGadget(266)/NukeBoy(204)/NukeMan(240)/NukeMike(225)`,
`ContainerNukeGadget/Boy/Man/Mike`, `GUINukeGadget/Boy/Man/Mike`, the `ModBlocks` /
`ModItems` registration entries and the `BombConfig` radius block.

## What is ported

* `nuke_gadget`, `nuke_boy`, `nuke_man`, `nuke_mike`: original ids, `Material.iron` mapped to
  `SoundType.METAL` + pickaxe, hardness 5, resistance 200, the original 16 x 16 textures
  (`theGadget`, `lilBoy`, `fatMan`, `ivyMike`), horizontal facing from the original placement
  metadata table, right-click GUI, self loot, inventory drop on break.
* One `NukeBombBlock` / `NukeBombEntity` / `NukeBombMenu` / `NukeBombScreen` family, parameterised
  by `NukeBombKind`, because the four originals differ only in slot count, stack limit, radius,
  GUI texture/size and component check. Four block-entity types and four menu types are registered
  under the original per-bomb ids.
* The full original component gating: Gadget (4 early lenses + wiring + core), Boy (shielding,
  target, bullet, propellant, igniter), Man (4 early lenses + igniter + core), Mike (4 explosive
  lenses + man core, plus the three stage-2 parts for `isFilled()`).
* Ignition: redstone (`isBlockIndirectlyGettingPowered` → `hasNeighborSignal`), the `IBomb`
  detonator (`BombBlock.explode`, original `DETONATED` / `ERROR_MISSING_COMPONENT` / `UNDEFINED`
  codes), and the exact MK5 + cloud spawn of `igniteTestBomb`.
* The original 14 component items (`ModItems` stack sizes, rarities and textures), registered so
  the bombs can actually be armed.
* The original GUI layouts: slot coordinates, player-inventory offsets, the 176 x N schematic
  textures, the four lens quadrants, the Boy component ghosts, the Mike casing/lens ghosts and the
  green readiness lamp. The original GUIs have **no buttons and no text fields**; the only
  interactive element is the info panel with `desc.gui.nuke*.desc`.
* Original NBT: item list plus the custom name (`name`); original container slot ranges and the
  original "bomb to player only" shift-click behaviour.

## Bomb table (verified by `eachBombSpawnsTheExactOriginalExplosion`)

| id | texture | slots | stack limit | radius | strength | speed | length | fallout | fallout scale | cloud |
|---|---|---|---|---|---|---|---|---|---|---|
| nuke_gadget | the_gadget | 6 | 1 | 150 | 300 | 334 | 150 | yes | 375 | `statFacStandard` (1.4579) |
| nuke_boy | lil_boy | 5 | 64 | 120 | 240 | 417 | 120 | yes | 300 | bare torex, scale 1.5, y+1 |
| nuke_man | fat_man | 6 | 1 | 175 | 350 | 286 | 175 | yes | 437 | `statFacStandard` (1.6242) |
| nuke_mike | ivy_mike | 8 | 1 | 250 | 500 | 200 | 250 | yes | 625 | `statFacStandard` (2.0617) |

`strength = radius * 2`, `speed = ceil(100000 / strength)`, `length = strength / 2`,
`fallout = true` — all from `EntityNukeExplosionMK5.statFac`, which the port's
`com.hbm.port.nuke.NukeExplosion` already implements with the same defaults. Fallout scale is
`(int)(length * 2.5) * 100 / 100`. The radii are the original `BombConfig` defaults, carried by
`com.hbm.port.nuke.NukeConfig` (GADGET_RADIUS 150, BOY_RADIUS 120, MAN_RADIUS 175,
MIKE_RADIUS 250).

## Components

| item | stack | rarity | used by | texture |
|---|---|---|---|---|
| early_explosive_lenses | 64 | common | Gadget/Man slots 1..4 | gadget_explosive8 |
| explosive_lenses | 64 | common | Mike slots 0..3 | man_explosive8 |
| gadget_wireing | 1 | common | Gadget slot 0 | gadget_wireing |
| gadget_core | 1 | uncommon | Gadget slot 5 | gadget_core |
| boy_shielding | 1 | common | Boy slot 0 | boy_shielding |
| boy_target | 1 | uncommon | Boy slot 1 | boy_target |
| boy_bullet | 1 | uncommon | Boy slot 2 | boy_bullet |
| boy_propellant | 1 | common | Boy slot 3 | boy_propellant |
| boy_igniter | 1 | common | Boy slot 4 | boy_igniter |
| man_igniter | 1 | common | Man slot 0 | man_igniter |
| man_core | 1 | uncommon | Man slot 5, Mike slot 4 | man_core |
| mike_core | 1 | common | Mike slot 5 (stage 2) | mike_core |
| mike_deut | 1 | common | Mike slot 6 (stage 2) | mike_deut |
| mike_cooling_unit | 1 | common | Mike slot 7 (stage 2) | mike_cooling_unit |

The original lore lines (`item.early_explosive_lenses.desc`, `item.explosive_lenses.desc`) are in
the lang fragments; the port has no item-tooltip infrastructure yet, so they are not rendered.

## Registration / bootstrap

`NukeBombRegistration.register(IEventBus)` owns five `DeferredRegister`s (blocks, items, block
entities, menus) and the four bombs plus the 14 components. `HbmPort` must not be edited, so
`NukeBombEvents` is a `@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Bus.MOD)` that calls
`register` from `FMLConstructModEvent` — after mod construction and before the registry events; the
`registered` guard makes a second call harmless. Client screens are registered from
`FMLClientSetupEvent` through `NukeBombClient`.

The original `MainRegistry.nukeTab` does not exist in the port, so the 18 items are appended to
`CreativeModeTabs.COMBAT` (same choice as the explosives slice).

## Recipes

None. The four original assembly-machine recipes need `sphere_steel`, `pedestal_steel`,
`fins_flat`/`fins_small_steel`/`fins_big_steel`, the `CONTROLLER`/`CONTROLLER_ADVANCED` circuit and
the `STEEL.shell`/`AL.shell`/paint oredict entries; none of these items exist in this port. The
bombs and every component are therefore creative-only. Original costs, for the future:

* gadget: 300 ticks, `sphere_steel x1`, `fins_flat x2`, `pedestal_steel x1`, controller circuit x3,
  gray paint x8.
* little boy: 300 ticks, steel shell x2, `fins_small_steel x1`, controller circuit x2, blue paint x4.
* fat man: 300 ticks, `sphere_steel x1`, steel shell x2, `fins_big_steel x1`, controller circuit x3,
  yellow paint x6.
* ivy mike: 600 ticks, `sphere_steel x1`, aluminium shell x4, advanced controller circuit x8,
  light gray paint x16.

## Assets, tags, loot, lang

* `assets/hbm/textures/block/{the_gadget,lil_boy,fat_man,ivy_mike}.png` — the original
  `theGadget`/`lilBoy`/`fatMan`/`ivyMike` pixels; the names are lowercased because 1.20.1 resource
  locations reject uppercase characters.
* `assets/hbm/textures/gui/weapon/{gadget,lil_boy,fat_man,ivy_mike}_schematic.png` and
  `assets/hbm/textures/gui/gui_utility.png` — the original GUI and info-panel textures.
* `assets/hbm/textures/item/*.png` + `models/item/*.json` — the 14 component items.
* `models/block/nuke_*.json` — a static full cube with the original bomb texture; `blockstates`
  rotate it with the original facing.
* `data/hbm/loot_tables/blocks/nuke_*.json` — self drop with `survives_explosion`, replacing
  `getItemDropped()`.
* `data/hbm/tags/blocks/nukebombs_mineable.json` + one `#hbm:nukebombs_mineable` entry in
  `data/minecraft/tags/blocks/mineable/pickaxe.json` — the slice-local pickaxe tag, same pattern as
  the explosives/turret slices.
* `merge/nukebombs/lang_<code>.json` for all ten locales (`en_us`, `de_de`, `fr_fr`, `it_it`,
  `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`), 28 keys each, generated by
  `build_nukebombs_lang.py` from the original `.lang` files. Values are the original ones; only
  keys genuinely missing from a locale fall back to en_US (de/fr: 8, ja: 2). Keys are normalised to
  the port style: `block.hbm.nuke_*`, `container.hbm.nuke_*`, `gui.hbm.nuke_*.desc`,
  `item.hbm.*`. Colour codes (`§`) and the `$` line separator are preserved; the screen splits on
  `$` and `Graphics.drawString` interprets the legacy colours.

## Tests

`NukeBombGameTests` (10 tests, `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
template `empty`):

1. `bombsAndComponentsAreRegistered` — ids, hardness/resistance, pickaxe tag, loot table, block
   entity/menu types, block items, component stack sizes/rarities, creative list size.
2. `placementFacingMatchesTheOriginalMetadataTable` — yaw 0/90/180/270/359/-90 → east/south/west/
   north/east/north.
3. `armingRequiresTheExactOriginalComponents` — empty/wrong/partial/full component sets, Mike stage
   2 gating, Boy's 64 vs. the others' 1 item slot limit.
4. `guiMenusMatchTheOriginalLayout` — slot count, every bomb slot coordinate, player inventory
   offsets, title translation key, `stillValid`, shift-click out works and shift-click in does
   nothing.
5. `redstoneIgnitesOnlyArmedBombs` — unarmed and partly armed survive a redstone block; armed
   detonates and spawns the exact nuke.
6. `eachBombSpawnsTheExactOriginalExplosion` — all four radii with strength/speed/length/fallout/
   position/cloud, plus the unarmed `ERROR_MISSING_COMPONENT` path.
7. `mikeUsesTheMikeRadiusForBothStages` — stage 1 and stage 2 both use 250 (see deviation 6).
8. `detonatorTriggersOnlyArmedBombs` — the ported `DetonatorItem` link/fire path.
9. `nbtAndDropsSurvive` — `Items`/`name` NBT round trip, block + component drops.
10. `nukeEntitiesBecomeVisibleAfterTheChunkTicks` — the two spawned entity types are observable at
    the blast site.

Entity assertions run two ticks after the detonation (`runAfterDelay(2)`), because 1.20.1 exposes
freshly added entities through the level entity getter only after the target chunk ticks; the same
pattern is used by the nuclear missile tests. Each spawned explosion/cloud is discarded at the
first observation, so the large radii cannot touch another test's structure. Detonations happen at
y 200, far outside the game-test grid.

Verified command (run from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Tail saved in `merge/nukebombs/TEST_OUTPUT.txt`:

```
[09:32:10] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1070 GAME TESTS COMPLETE ======================
[09:32:10] [Server thread/INFO] [minecraft/GameTestServer]: All 1070 required tests passed :)
[09:32:10] [Server thread/INFO] [minecraft/GameTestServer]: ====================================================
...
BUILD SUCCESSFUL in 5m 5s
```

That is the 1060 pre-existing tests plus the 10 above.

Known pre-existing flake (not caused by this slice): `ExplosivesGameTests.fusevaluesandtriggersmatchoriginal`
queries a freshly primed TNT entity at far world coordinates in the same tick it is spawned. Depending
on the game-test world/chunk state that query can see the discarded predecessor or not see the new
entity; it failed twice during this slice's verification and then passed in the final run above. The port's own
detonation tests avoid this by asserting two ticks after the spawn.

## Deviations (documented, deliberate)

1. **Static model instead of the 3D renderer.** The original `NukeGadget/Boy/Man/Mike` return
   `getRenderType() == -1` and have custom `RenderNuke*` TESRs. The port uses a full-cube static
   model with the original 16 x 16 bomb texture, the `cutout` render type and `noOcclusion()` to map
   the original `isOpaqueCube() == false` (three of the four textures have transparent pixels).
   The original bomb silhouette/UV layout itself is not reproduced. Facing is still stored and
   rotated.
2. **No per-entity tracking range.** Little Boy's original cloud called
   `TrackerUtil.setTrackingRange(world, torex, 1000)`; 1.20.1 entity tracking range belongs to the
   `EntityType`, so the port spawns the cloud with the original position/scale but cannot override
   the range.
3. **Drop handling.** The 1.7.10 `breakBlock` item spray loop is replaced by
   `Containers.dropContents`, and the self drop by a generated loot table. NBT item lists use
   `ContainerHelper` keys (`Items`/`Slot`) instead of `items`/`slot`; the custom name key stays
   `name`.
4. **Slot validation.** 1.20.1 routes slot validity through `Container.canPlaceItem`; returning
   false there would block the GUI, whereas the original `isItemValidForSlot=false` only blocked
   automation (the sided inventory returned no slots). The port returns true for the GUI and exposes
   no item-handler capability, so automation is still locked out.
5. **GUI info tooltip.** The original `GuiInfoContainer.drawHoveringText` background/flip logic is
   replaced by a fixed panel at the same anchor (`guiLeft - 8`, `guiTop + 32`) with a simple
   dark/blue background. Icon, hover rectangle, text, colours and `$` splitting are preserved.
6. **Ivy Mike's dead radius parameter.** The original
   `NukeMike.igniteTestBomb(World, int x, int y, int z, int r)` ignores `r` and always spawns
   `BombConfig.mikeRadius`; both the `isReady() && !isFilled()` branch (which passes `manRadius`) and
   the `isFilled()` branch therefore detonate at 250. The port reproduces that exactly;
   `isFilled()` still drives the second GUI lamp and is tested.
7. **Recipes.** Creative-only (see above).
8. **Creative tab.** Combat instead of the absent `nukeTab`.
9. **Component lore.** The two original lore lines are shipped in lang but not rendered, because
   the port has no item tooltip pass yet.
10. **`mike_deut` container item.** The original returned `ModItems.tank_steel` as a crafting
    remainder; `tank_steel` does not exist in this port, so no remainder is set.
11. **Sound.** `random.explode` maps to `SoundEvents.GENERIC_EXPLODE` at the block centre instead of
    the block corner.
12. **`keepInventory`.** The original static `keepInventory` flag is never set true in 1.7.10 and is
    not carried over.
13. **Block entity sync.** No `getUpdatePacket` is needed: the screen recomputes the readiness flags
    from the menu's synchronised slots, so no block-entity payload is sent.
14. **Client rendering test coverage.** The game-test server has no client, so the screen class is
    compile-checked but its pixels are not asserted; the menu/layout data behind it is tested.

## Not ported (deferred, as instructed)

`nuke_custom`, `nuke_fleija`, `nuke_tsar`, `nuke_prototype`, `nuke_solinium`, `nuke_n2`,
`nuke_balefire`, the crashed-bomb block, the bomb starter kits, the bomb renderers and the original
nuke creative tab.

## Files

Java (`src/main/java/com/hbm/port/block/bomb/nuke/`): `NukeBombKind.java`, `NukeBombLogic.java`,
`NukeBombBlock.java`, `NukeBombEntity.java`, `NukeBombMenu.java`, `NukeBombScreen.java`,
`NukeBombClient.java`, `NukeBombEvents.java`, `NukeBombRegistration.java`,
`NukeBombGameTests.java`.

Resources: `assets/hbm/blockstates/nuke_*.json`, `assets/hbm/models/block/nuke_*.json`,
`assets/hbm/models/item/*.json` (4 bombs + 14 components), `assets/hbm/textures/block/*`,
`assets/hbm/textures/gui/weapon/*`, `assets/hbm/textures/gui/gui_utility.png`,
`assets/hbm/textures/item/*`, `data/hbm/loot_tables/blocks/nuke_*.json`,
`data/hbm/tags/blocks/nukebombs_mineable.json`, one added line in
`data/minecraft/tags/blocks/mineable/pickaxe.json`.

Scripts: `build_nukebombs_assets.py`, `build_nukebombs_lang.py`.
