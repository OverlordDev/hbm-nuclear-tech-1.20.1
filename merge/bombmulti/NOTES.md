# Multi purpose bomb - `bomb_multi` (`BlockBombMulti` / `TileEntityBombMulti` 278)

Slice root: `com.hbm.port.block.bomb.multi` (port project `port-1.20.1`).
Original source of truth: `com.hbm.blocks.bomb.BombMulti` (original name; the batch calls it
`BlockBombMulti`), `com.hbm.tileentity.bomb.TileEntityBombMulti` (tile entity id 278,
`TileMappings`: `tileentity_bombmulti`), `com.hbm.inventory.container.ContainerBombMulti`,
`com.hbm.inventory.gui.GUIBombMulti`, the `ModBlocks.bomb_multi` line, the `ExplosionLarge.explode` /
`ExplosionChaos.cluster` / `ExplosionChaos.igniteAllBlocks` /
`ExplosionNukeGeneric.wasteNoSchrab` helpers it calls, and the chlorine branch of
`com.hbm.entity.effect.EntityMist`.

## What is ported

* `bomb_multi`: original id, `Material.iron` mapped to `SoundType.METAL` + pickaxe, **hardness
  0.0F** and **resistance 200.0F** exactly as declared (`ModBlocks` never called `setHardness`),
  `noOcclusion()`, the original `block_steel` texture, the original half-height shape
  (`8/16` high, full footprint, for both outline and collision), the original horizontal facing
  table (yaw buckets 0..3 -> east/south/west/north, the original metadata 5/3/4/2), right-click GUI
  (sneak passes), self loot table and inventory drop on break.
* `BombMultiEntity` (`tileentity_bombmulti`): six slots, stack limit 1, the original
  `isLoaded()` casing gate (TNT in slots 0, 1, 3, 4), `return2type()` / `return5type()` payload
  readers for slots 2 and 5, `clearSlots()`, custom name key `name`, no ticker, no automation
  capability (the original `ISidedInventory` exposed no accessible slots and rejected every slot).
* `BombMultiBlock` ignition: redstone (`hasNeighborSignal`) and the `IBomb` detonator path
  (`BombBlock.explode` with the original `DETONATED` / `ERROR_MISSING_COMPONENT` / `UNDEFINED`
  codes). **There is no fuse and no timer** in the original: both paths detonate synchronously in
  the same tick.
* `BombMultiEffects`: the complete `igniteTestBomb` body in the original order - `ExplosionLarge`
  blast, cluster bullets, fire sphere, poison waste sphere, chlorine mist.
* `BombMultiMenu` (`bomb_multi`) and `BombMultiScreen` (`textures/gui/weapon/bomb_generic.png`):
  the original six bomb slot coordinates, player inventory offsets, "bomb -> player only"
  shift-click, title/inventory labels and the 18x18 payload indicator.
* `ChlorineMistEntity` (`entity_chlorine_mist`): the chlorine branch of `EntityMist`, including its
  damage traits, duration, area and the original offset scan-box quirk.
* Original NBT: `Items` / `Slot` via `ContainerHelper` (replacing the hand-rolled `items` / `slot`
  list) plus the custom name key `name`.

## Bomb values (verified by `payloadTypesAndBlastTableMatchOriginal` and the ignition tests)

Original `BombMulti.explosionBaseValue = 8.0F`. Each of the two payload slots (2 and 5) adds its
modifier independently through the two identical switches of `igniteTestBomb`:

| type | item in slot 2 / 5 | effect | max with both slots |
|---|---|---|---|
| 1 | `minecraft:gunpowder` | `explosionValue += 1.0F` | 9.0F |
| 2 | `minecraft:tnt` (block item) | `explosionValue += 4.0F` | 16.0F |
| 3 | `hbm:pellet_cluster` | `clusterCount += 50` | 100 bullets |
| 4 | `hbm:powder_fire` | `fireRadius += 10` | 20 |
| 5 | `hbm:powder_poison` | `poisonRadius += 15` | 30 |
| 6 | `hbm:pellet_gas` | `gasCloud += 50` | 100 |
| 0 | anything else / empty | no modifier | base 8.0F |

| value | original | port |
|---|---|---|
| base explosion value | `8.0F` | `BombMultiLogic.EXPLOSION_BASE_VALUE = 8.0F` |
| explosion strength range | `8.0F .. 16.0F` (8, 9, 10, 12, 13, 16) | same, passed as the `radius` of `Level.explode(null, x, y, z, radius, true, TNT)` at the integer block corner |
| cluster payload | `50` MK4 `cluster_submunition` bullets (`50F` base damage, spread `0`, yaw `0`, pitch `PI/2`, yaw spread `2*PI`, pitch spread `PI/8`, velocity scaled `0.375`), spawned at `x+0.5, y+0.5, z+0.5` | same, via `BulletMK4Entity` + `Guns8Registration.CLUSTER_SUBMUNITION` |
| fire payload | `igniteAllBlocks(x, y, z, 10)` -> fire above every non-air block with `dx^2+dy^2+dz^2 < r^2/2` (`50`) when the block above is air or a snow layer | same (`r^2/2`, snow layer replaced) |
| poison payload | `wasteNoSchrab(x, y, z, 15)` -> `r22 = r*r/2` (`112`), `ZZ < r22 + rand(r22/5)` (`+ 0..21`) | same |
| gas payload | `EntityMist` `CHLORINE` at `x+0.5, y+0.5, z+0.5`, `setArea(gasCloud * 15F / 50F, gasCloud * 7.5F / 50F)` -> `15 x 7.5` or `30 x 15`, `maxAge = 150` | same |
| mist corrosion | `FT_Corrosive(25)`: `25 / 60F` damage every tick through `ModDamageSource.acid` ignore-i-frame | same via `GlyphidDamage.attackIgnoreIFrame` + `GlyphidDamage.acid` |
| mist toxin | `ToxinDirectDamage(ModDamageSource.cloud, 2F, 20, GAS_LUNG, false)`: `2F * intensity` when `totalWorldTime % 20 == 0` | same via `hbm:cloud` (`bypasses_armor`, `bypasses_effects`), scaled by `1 - ticksExisted / maxAge` |
| component casing | TNT in slots `0, 1, 3, 4` | same (`Items.TNT`) |
| stack limit | `1` per slot | same |

`bomb_multi` is **not** a nuclear bomb: the original never called `EntityNukeExplosionMK5`, so the
port does not use `NukeExplosion`/`statFac` and spawns no MK5 and no `NukeTorex`. Its blast is the
same vanilla `world.createExplosion(null, x, y, z, explosionValue, true)` that `ExplosionLarge.explode`
performed; the only "fallout" in the block is the poison waste pass. The test
`detonatorAndExplodeUseOriginalReturnCodes` asserts that no `NukeExplosion` / `NukeTorex` entity is
produced by the maximal 16.0F payload.

## Components

No new items are registered. The four payload components already exist in the port:
`pellet_cluster`, `powder_fire`, `powder_poison`, `pellet_gas` from `MissingItems2Registration`;
the casing is vanilla `Items.TNT` and `Items.GUNPOWDER`.

## GUI

* 176 x 166, original texture `assets/hbm/textures/gui/weapon/bombGeneric.png` copied as
  `bomb_generic.png` (pixels unchanged, converted to RGBA for 1.20.1).
* Bomb slots: 0 `(44, 26)`, 1 `(62, 26)`, 2 `(80, 26)`, 3 `(44, 44)`, 4 `(62, 44)`, 5 `(80, 44)`.
* Player inventory: rows at `y = 84 + i*18` (`84, 102, 120`), hotbar at `y = 142`, `x = 8 + j*18`.
* Title centred at `y = 6`, inventory label at `(8, 72)` (`ySize - 96 + 2`), colour `4210752`.
* Payload indicator at `(guiLeft + 124, guiTop + 34)`, 18x18 from `u = 176`:
  matching types 1..6 -> sprite row `type - 1`; type 0 in both slots -> nothing;
  different types -> sprite row 7. The row arithmetic is `BombMultiLogic.indicatorRow`.
* No buttons, no text fields, no info panel (the original `GUIBombMulti` had none).
* `BombMultiMenu.quickMoveStack`: bomb slot -> player inventory only; player slot -> nothing.

## Registration / bootstrap

`BombMultiRegistration.register(IEventBus)` owns four `DeferredRegister`s plus an entity-type
register:

| registry | id | object |
|---|---|---|
| block / item | `hbm:bomb_multi` | `BombMultiBlock` / `BlockItem` |
| block entity | `hbm:tileentity_bombmulti` | `BombMultiEntity` (original `TileMappings` id) |
| menu | `hbm:bomb_multi` | `BombMultiMenu` |
| entity type | `hbm:entity_chlorine_mist` | `ChlorineMistEntity` |

`HbmPort` is **not edited**. `BombMultiRegistration` is annotated
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)` and calls `register(modBus)` from
`FMLConstructModEvent`, so the slice works in this isolated worktree. When the orchestrator adds
`BombMultiRegistration.register(modBus)` to `HbmPort`, the `registered` guard makes the
`FMLConstructModEvent` call a no-op. Client screens are registered from `FMLClientSetupEvent`
through `BombMultiClient` (`MenuScreens.register(MENU, BombMultiScreen::new)`).

The original `MainRegistry.nukeTab` does not exist in the port; the block item is appended to the
vanilla `COMBAT` tab like the other bomb slices.

## Recipes

None. Creative-only, like the other bomb slices. Original `CraftingManager.addRecipeAuto` entry for
the future: pattern `"AAD" / "CHF" / "AAD"` with `A` = `wireFine`, `C` = basic circuit, `H` = steel
shell, `F` = `fins_quad_titanium`, `D` = white key/paint. None of `shell`, paint keys or the
titanium fins exist in this port.

## Assets, tags, loot, lang

* `assets/hbm/blockstates/bomb_multi.json`, `assets/hbm/models/block/bomb_multi.json`,
  `assets/hbm/models/item/bomb_multi.json` - a static 8/16-high model using the original
  `block_steel` texture.
* `assets/hbm/textures/gui/weapon/bomb_generic.png` - original `bombGeneric.png` pixels.
* `data/hbm/loot_tables/blocks/bomb_multi.json` - self drop with `survives_explosion`, replacing
  `getItemDropped()`.
* `data/hbm/tags/blocks/bombmulti_mineable.json` - slice-local tag with `hbm:bomb_multi`;
  `data/minecraft/tags/blocks/mineable/pickaxe.json` gets one appended value
  `"#hbm:bombmulti_mineable"` (also listed in `pickaxe_entries.json`).
* Damage type `data/hbm/damage_type/cloud.json` (`message_id: cloud`, `exhaustion: 0.0`,
  `scaling: never`, `effects: hurt`); `"hbm:cloud"` is appended to
  `data/minecraft/tags/damage_type/bypasses_armor.json` and listed in the new
  `data/minecraft/tags/damage_type/bypasses_effects.json` (the 1.20.1 equivalent of
  `setDamageIsAbsolute()` on `ModDamageSource.cloud`).
* `merge/bombmulti/lang_<code>.json` for all ten locales (`en_us`, `de_de`, `fr_fr`, `it_it`,
  `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`), two keys each, generated by
  `build_bombmulti_lang.py` from the original `.lang` files:
  `block.hbm.bomb_multi` (from `tile.bomb_multi.name`) and `container.hbm.bomb_multi` (from
  `container.bombMulti`). Both original keys exist in all ten locales, so there are no fallbacks.
  `pl_pl` keeps the original untranslated `tile.bomb_multi.name` value "Multi Purpose Bomb"
  alongside the translated container name "Bomba wielozadaniowa". Existing lang JSONs were not
  edited.

## Tests

`BombMultiGameTests` (10 tests, `@GameTestHolder(HbmPort.MOD_ID)`,
`@PrefixGameTestTemplate(false)`, template `empty`):

1. `bombMultiIsRegisteredWithOriginalValues` - ids, hardness 0.0F, resistance 200.0F, pickaxe tag,
   loot table, half-height shape, block item, block entity/menu/mist entity types, payload
   components present, COMBAT creative-tab event.
2. `placementFacingMatchesOriginalMetadataTable` - yaw 0/90/180/270/359/-90 ->
   east/south/west/north/east/north.
3. `componentGatingMatchesOriginalIsLoaded` - all four casing slots required, dirt/empty rejected,
   payload TNT never substitutes, stack limit 1, `clearSlots`.
4. `payloadTypesAndBlastTableMatchOriginal` - type table for slots 2 and 5, all 7 x 7 payload
   combinations, named reference cases, mist area formulas, GUI indicator rows.
5. `guiMenusMatchOriginalLayout` - 42 slots, all bomb slot coordinates, all 36 player slot
   coordinates, menu payload mirroring, title key and custom name, `stillValid` radius, shift-click
   out/in, client factory slot limit, right-click/sneak `use`.
6. `redstoneIgnitesOnlyLoadedBombs` - empty and partly loaded bombs survive redstone, fourth TNT
   loads it, neighbour update detonates synchronously, 9.0F blast removes a 2-block stone probe,
   one 15 x 7.5 x 150-tick chlorine mist spawns, no bomb component leaks as an item.
7. `detonatorAndExplodeUseOriginalReturnCodes` - `ERROR_MISSING_COMPONENT` for unloaded/non-bomb,
   detonator refuses unloaded, loaded `explode` returns `DETONATED` and removes block/entity in the
   same call (no fuse), 16.0F blast removes a 2-block stone probe but not obsidian at 2 blocks or
   stone at 40, no MK5/NukeTorex, detonator fires a double-cluster bomb and 100
   `CLUSTER_SUBMUNITION` bullets with 50 damage and 0.375-scaled velocity appear.
8. `fireAndPoisonSpheresMatchOriginal` - `igniteAllBlocks(10)`, `igniteAllBlocks(20)` (including the
   snow-layer replacement and outside-sphere negatives) and `wasteNoSchrab(15)` / `(30)` across
   every converted block type and outside-sphere negatives.
9. `chlorineMistMatchesOriginalAreaAndDamage` - 15 x 7.5 cloud box, the original offset quadrant
   scan box, 30 x 15 double-gas cloud, corrosion damage applied only to the villager inside the
   quadrant, 20 HP untouched outside, 3-tick lifetime discarded.
10. `nbtAndDropsSurvive` - `Items` + `name` NBT round trip and break drops (block item + 4 TNT +
    gunpowder + gas pellet).

## Verification

Verified command (run from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result:

```
[17:24:59] [Server thread/INFO] [minecraft/GameTestServer]: 1470 tests are now running!
[17:39:52] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1470 GAME TESTS COMPLETE ======================
[17:39:52] [Server thread/INFO] [minecraft/GameTestServer]: All 1470 required tests passed :)
...
BUILD SUCCESSFUL in 17m 17s
6 actionable tasks: 3 executed, 3 up-to-date
```

That is the 1460 pre-existing tests plus the 10 tests above, all green in one run. Tail in
`merge/bombmulti/TEST_OUTPUT.txt`; the complete log is `merge/bombmulti/TEST_OUTPUT_full.txt`
(`bombmulti_test_run2.log` in `port-1.20.1`).

Harness notes from the first verification attempt (no production-code change was needed): far
chunks loaded only by `setBlockAndUpdate` are FULL but not entity-ticking, so freshly spawned
mist/bullets/villagers/items are neither visible to `getEntitiesOfClass` nor ticked until the
chunk is forced (`ServerLevel.setChunkForced`, the same mechanism the `NukeExplosion` force
ticket uses); the tests therefore force a 3x3 chunk area around their far positions and release it
in the assertion callback. The first attempt also used `FAR_BASE = 512`, which collided with the
nuke stage-1 tests' far positions; this slice now uses its own region at `300_000`.

## Deviations (documented, deliberate)

1. **No `NukeExplosion` / no MK5.** The task summary mentioned radius/fallout via the existing
   `NukeExplosion` API, but `BlockBombMulti` never used the nuclear explosion entity: its blast is
   `ExplosionLarge.explode -> world.createExplosion(null, x, y, z, explosionValue, true)` with a
   strength of 8.0F-16.0F, plus cluster/fire/poison/gas secondary effects. The port keeps that
   faithful (`Level.explode(..., TNT, fire=true)` at the block corner) and does not spawn an MK5
   explosion or a mushroom cloud; the "fallout" half of the original is `wasteNoSchrab`.
2. **Hardness 0.0F.** `ModBlocks.bomb_multi` never called `setHardness` (only `setResistance(200.0F)`),
   so unlike `nuke_*` (5.0F) the 1.7.10 hardness field stayed at the Java default 0.0F. The port
   keeps hardness 0.0F and resistance 200.0F. Like the nuke slice, the iron casing is mapped to
   pickaxe harvest + `requiresCorrectToolForDrops()` with a slice-local pickaxe tag, even though the
   original never called `setHarvestLevel`. `Material.iron` has no step sound, so 1.7.10 used the
   stone default; the port uses `SoundType.METAL` for consistency with the other bomb slices.
3. **Static model instead of the OBJ renderer.** The original used `RenderBombMulti` /
   `BombGeneric.obj` (`getRenderType() == -1`). The port uses a static 8/16-high `block_steel`
   model (the original block's declared texture) and keeps the original 8/16 outline and collision
   shape. The OBJ silhouette and the bomb's inventory model renderer are not reproduced. Facing is
   still stored, rotated by the blockstate and covered by the placement test.
4. **`ExplosionLarge` extras.** `spawnParticles` (aux smoke cloud), `spawnRubble` (`EntityRubble`)
   and `spawnShrapnels` (`EntityShrapnel`) are unported entity/particle systems in this port, so the
   blast keeps only the vanilla explosion (same substitution as the nuke stage-2 / missile slices).
5. **Sand-to-trinitite poison roll.** `wasteDestNoSchrab` turns sand into
   `waste_trinitite` / `waste_trinitite_red` with a 1-in-20 roll; neither block is registered in
   this port (the deco slice did not include them), so sand is left unchanged rather than
   registering blocks owned by another slice. Every other branch is ported (glass, stained glass,
   wooden/iron doors, leaves, grass, mycelium, clay, mossy cobblestone, coal ore, logs, planks,
   huge mushroom blocks). 1.20.1's per-wood doors and `BlockTags.LOGS` stand in for 1.7.10's
   single door/log blocks; the mushroom "metadata 10" cap check becomes "all six face properties
   true".
6. **Chlorine mist is a slice-local entity type.** `hbm:entity_mist` is already registered by the
   glyphid slice (`GlyphidAcidMistEntity`, acid/pheromone only), so the chlorine cloud is
   registered as `hbm:entity_chlorine_mist` with its own `ChlorineMistEntity` carrying the chlorine
   trait numbers (25/60 corrosion, 2F toxin every 20 ticks, 150 tick default lifetime).
   The gas mask `GAS_LUNG` protection check and filter/suit damage (`ArmorRegistry` /
   `ArmorUtil`, not ported) are skipped, so all living entities in the scan box are affected; the
   client particle tower is not reimplemented (the cloud is invisible, like the acid mist).
7. **Original mist quadrant quirk kept.** `EntityMist` scanned
   `boundingBox.offset(-width/2, 0, -width/2)`, which shifts the damaged region to the
   `[x-width, x] x [y, y+height] x [z-width, z]` quadrant of the cloud. The port keeps this
   verbatim (`ChlorineMistEntity.affectedArea`) and the test pins both the box and the
   asymmetric damage. The first tick counts as `ticksExisted = 1` (`tickCount` after `super.tick()`),
   so intensity starts at `1 - 1/150` rather than exactly 1.
8. **Drop handling / slot validation.** The 1.7.10 `breakBlock` item spray becomes
   `Containers.dropContents`, the self drop becomes a loot table, NBT uses `Items`/`Slot` instead of
   `items`/`slot`. `canPlaceItem` returns true so the GUI works (the original's `isItemValidForSlot =
   false` only blocked automation; no item-handler capability is exposed, so automation is still
   locked out). The client-side menu uses a 1-stack-limit `SimpleContainer` so slot-limit
   prediction matches the server.
9. **`onBlockDestroyedByPlayer(world, x, y, z, 1)`** in the redstone path is the no-op base
   `Block` implementation in 1.7.10 and has no port equivalent (no effect lost).
10. **Recipes / creative tab.** Creative-only; `COMBAT` instead of the absent `nukeTab`.
11. **Client rendering test coverage.** The game-test server has no client, so `BombMultiScreen`
    is compile-checked only; the indicator row table, slot layout and payload state behind it are
    asserted server-side (`payloadTypesAndBlastTableMatchOriginal`, `guiMenusMatchOriginalLayout`).

## Files

Java (`src/main/java/com/hbm/port/block/bomb/multi/`): `BombMultiLogic.java`, `BombMultiEffects.java`,
`ChlorineMistEntity.java`, `BombMultiBlock.java`, `BombMultiEntity.java`, `BombMultiMenu.java`,
`BombMultiScreen.java`, `BombMultiClient.java`, `BombMultiRegistration.java`,
`BombMultiGameTests.java`.

Resources: `assets/hbm/blockstates/bomb_multi.json`, `assets/hbm/models/block/bomb_multi.json`,
`assets/hbm/models/item/bomb_multi.json`, `assets/hbm/textures/gui/weapon/bomb_generic.png`,
`data/hbm/loot_tables/blocks/bomb_multi.json`, `data/hbm/tags/blocks/bombmulti_mineable.json`,
`data/hbm/damage_type/cloud.json`, `data/minecraft/tags/damage_type/bypasses_effects.json`; edited:
`data/minecraft/tags/blocks/mineable/pickaxe.json` (one appended value) and
`data/minecraft/tags/damage_type/bypasses_armor.json` (one appended value).

Script: `build_bombmulti_lang.py`. Merge fragments: `merge/bombmulti/lang_<code>.json` (10),
`NOTES.md`, `TEST_OUTPUT.txt`, `TEST_OUTPUT_full.txt`, `pickaxe_entries.json`.
