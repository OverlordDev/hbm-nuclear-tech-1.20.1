# Detonation consumables + defuser (`deton1`) — 1.7.10 -> 1.20.1

Scope: audit `merge/audit_gaps/REPORT.md` §E item 7 and §B rows 12/13/26/27;
originals read completely: `items/ModItems.java` (registrations),
`blocks/ModBlocks.java` (det blocks), `blocks/bomb/ExplosiveCharge.java`,
`blocks/bomb/DetCord.java`, `blocks/bomb/BlockDetonatable.java`,
`blocks/bomb/IDetConnectible.java`, `render/block/RenderDetCord.java`,
`explosion/ExplosionNT.java`, `items/tool/ItemDefuser.java` (+ `ItemTooling`,
`ItemCraftingDegradation`, `ItemModDefuser.castrateCreeper`),
`items/weapon/ItemGrenadeDynamite.java` (+ `ItemGenericGrenade`, `ItemGrenade`),
`entity/grenade/EntityGrenadeBouncyGeneric.java` (+ `EntityGrenadeBouncyBase`),
`items/food/ItemLemon.java`, `items/ItemCustomLore.java`,
`blocks/bomb/BlockTNTBase.java`, `blocks/bomb/BlockCrashedBomb.java`,
`blocks/bomb/Landmine.java`, `blocks/bomb/BlockChargeBase.java`,
`blocks/bomb/BlockPlasticExplosive.java`, crafting in
`main/CraftingManager.java`, `crafting/WeaponRecipes.java`,
`crafting/ToolRecipes.java`, `crafting/MineralRecipes.java`,
`crafting/PowderRecipes.java`, `crafting/ConsumableRecipes.java`, assembly in
`inventory/recipes/AssemblyMachineRecipes.java`, `inventory/OreDictManager.java`
(`ANY_PLASTICEXPLOSIVE`, `ANY_HIGHEXPLOSIVE`, `ANY_PLASTIC` groups),
`handler/BobmazonOfferFactory.java`, and the ten original `.lang` files.

Package: `com.hbm.port.item.deton` (new). `DetonRegistration.register(IEventBus)`
is guarded and self-registers from `FMLConstructModEvent` through a nested
`@Mod.EventBusSubscriber` bootstrap (`FMLJavaModLoadingContext.getModEventBus()`;
1.20.1 `FMLConstructModEvent` has no `getModBus()`), so this isolated worktree
needs no `HbmPort.java` edit; a merge-time explicit call is a no-op. Existing
lang JSONs, `MaterialGameTests.java`, originals and unrelated tests untouched.

Already ported and deliberately **not** re-registered: `ingot_c4`
(`com.hbm.port.item.chemblk.ChemBlkRegistration`), `stick_tnt` / `stick_semtex` /
`stick_c4` plain items (`com.hbm.port.item.plain3.Plain3Items`), `det_miner` /
`det_nuke` blocks (`block.bombs2`), `safety_fuse` / `ducttape` / `ball_dynamite` /
`ball_tnt` (`material.missing2`). No `flame_*` projectile/ammo items existed in
the port to duplicate: the port's `ammo_flame_*` entries are flamer-fuel ammo
(`ammo_standard` metas), unrelated items; the four `flame_*` lore items are new.

## Blocks and items

| Port id | Class | Original values | Source |
|---|---|---|---|
| `det_cord` (block) | `DetCordBlock` | hardness 0.1 / resistance 0, Material.iron; vanilla explosion 1.5F fire on redstone; chain fuse 0; not detonator-linkable (no `IBomb`); self-drop loot | `ModBlocks:1725`, `DetCord`, `BlockDetonatable(0,0,0,false,false)` |
| `det_charge` (block) | `DetChargeBlock` | hardness 0.1 / resistance 0; `ExplosionNT` radius 15, resolution 64, entity damage on, drops 1/15, no fire; chain fuse 0; detonator-linkable; self-drop loot | `ModBlocks:1726`, `ExplosiveCharge:66-69`, `ExplosionNT` defaults |
| `ingot_semtex` | `NukeLoreItem` + food | `ItemLemon(4, 5, true)`: nutrition 4, saturationMod 5.0, desc tooltip; stack 64 | `ModItems:2145`, `ItemLemon:77-82` |
| `stick_dynamite` | `StickDynamiteItem` | `ItemGrenadeDynamite(3)`: fuse 60 ticks, stack 16, throw on right-click; explosion radius 5 smooth damage 15, entities only | `ModItems:3540`, `ItemGrenadeDynamite`, `ItemGenericGrenade` |
| `entity_grenade_bouncy_generic` | `DynamiteStickEntity` | 0.25 hitbox; spawn eye-0.1, 0.16 back-offset; heading 1.5 inaccuracy 1; gravity 0.03, air drag 0.99, water 0.8; bounce mod 0.5; timer 60 | `EntityMappings:139`, `EntityGrenadeBouncyBase/Generic` |
| `defuser` | `DefuserItem` | `ItemDefuser(ToolType.DEFUSER, 100)`: stack 1, durability 100, no repair, crafting remainder +1 wear, no tooltip | `ModItems:3589`, `ItemTooling`, `ItemCraftingDegradation` |
| `flame_pony`, `flame_conspiracy`, `flame_politics`, `flame_opinion` | `NukeLoreItem` (plain) | `ItemCustomLore`: stack 64, `.desc` tooltip split on `$` | `ModItems:3594-3597`, `ItemCustomLore` |

Block properties follow the bombs2 iron-block pattern (`strength(0.1, 0)`,
stone step sound — the 1.7.10 `Material.iron` default — plus
`requiresCorrectToolForDrops()`); `det_cord` additionally `noOcclusion()`
(original `isOpaqueCube() == false`). Both blocks implement `BombBlock`,
`ExplosiveBlock` and the ported `IDetConnectible` marker; `popFuse` is the
original 0 for both, explosion drops are suppressed (`dropFromExplosion` false),
and ordinary mining drops the block itself (loot tables), exactly like the
original `getItemDropped` default.

New tag: `data/forge/tags/items/ingots/plastic_explosive.json` =
`hbm:ingot_semtex` + `hbm:ingot_c4` (the original
`ANY_PLASTICEXPLOSIVE.ingot(ingot_semtex, ingot_c4)` frame, in that order).
`ANY_PLASTIC` and `ANY_HIGHEXPLOSIVE` assembly inputs reuse the port's existing
ingredient-array convention (`ingot_polymer`/`ingot_bakelite`,
`ball_tnt`/`ball_tatb`); no new tags for them.

Creative entries: COMBAT for both block items, `stick_dynamite` and `defuser`
(the original nuke/weapon tabs); INGREDIENTS for `ingot_semtex` and the four
`flame_*` items (original parts tab). `DetonRegistration.creativeItems()`
returns all 9 in registration order.

## Defuser wiring

`DefuserItem extends SpecialToolItem(SpecialToolType.DEFUSER, 100)` and the
registration supplier calls `SpecialToolType.DEFUSER.register(item)` (the
original `ToolType.register` in `ItemTooling`'s constructor), so both dispatch
paths work: (1) right-click `useOn` → `ISpecialToolable.onToolUse(...DEFUSER)`
with exactly one durability point on success, and (2) blocks querying
`SpecialToolType.getType(heldStack)` (e.g. pile detector channel). Verified by
real `useOn` right-clicks in tests on these existing hooks:

- `ChargeBlock` (`charge_c4`): started charge is disarmed (block stays, timer
  path unchanged); unstarted charge is dismantled into its item. 1 damage each.
- `BlockFissureBomb`: destroyed with drops (fissure bomb item). 1 damage.
- `BlockCrashedBomb` type 0: salvages 1 `egg_balefire_shard`. 1 damage.
- `ExplosiveTntBlock` (`tnt_ntm`): see the edit below. 1 damage.

Existing-file edit (wiring completion): `ExplosiveTntBlock.onToolUse` gained the
original `BlockTNTBase.onScrew` DEFUSER branch (destroy without drops, pop one
block item; client returns true like the original) and its stale "port has no
defuser item" javadoc was replaced. `BlockPlasticExplosive` has no defuser
action in the original either — correctly untouched.

Entity interactions (original `ItemDefuser.itemInteractionForEntity`, no tool
wear): creeper castration — swell direction -1 immediately (both sides, as the
original), server-side swell-goal removal via reflection on the protected
`goalSelector` (named field first, then any `GoalSelector`-typed field),
`item.pinBreak` sound, one `safety_fuse` dropped, 1 mob-attack damage,
weakness (duration 0, amplifier 200, verbatim), persistent `hfr_defused` tag;
returns false on the client / when no swell goal exists. Dying
`EntityGlyphidNuclear` (`deathTicks > 0`): radius-5 smooth entity damage 20 at
node distance 1 with **no block destruction** (the original sets no block
processor), one `ammo_nuke_demo` dropped at +1.5 Y, entity discarded; a living
glyphid answers success with no effects, exactly as the original.

Primed explosives: the original `ItemDefuser` has **no** direct primed-TNT
interaction — primed charges are only reachable through the blocks' DEFUSER
screw actions above, which are now wired. Nothing else was invented.

## Recipes added

Crafting (29 files in `data/hbm/recipes/`, exact original patterns):
`det_cord` x4, `det_charge`, `det_nuke` (neutron reflector / det_charge /
man_core / controller circuit), `det_miner_12` (steel-plate + plastic-explosive
variant of the existing iron recipe), `flame_pony`, `flame_politics`,
`flame_opinion`, `flame_war` (planks tag for the 1.7.10 planks item),
`defuser` (plastic-ingot alternatives + steel plate), `ingot_semtex` x3
shapeless (slime ball + vanilla TNT + niter), `stick_dynamite` x4,
`stick_tnt` x4, `stick_semtex` x4, `stick_c4` x4, `tnt_ntm` / `dynamite` /
`semtex` / `c4` blocks from 8 sticks + safety fuse, `charge_dynamite` /
`charge_semtex` / `charge_c4` shapeless (3 sticks + ducttape), `charge_miner`,
`ammo_arty_phosphorus_multi` and `ammo_arty_mini_nuke_multi` (the two
`WeaponRecipes` rows consuming `det_cord`; port metas 5→7 and 3→6 mapped via
`Turret2Ammo` shell ids), `solid_fuel_presto_triplet_bf` shapeless (the
`ingot_c4` row chemblk deferred), and the 1↔9 compression pairs
`block_semtex` / `ingot_semtex_from_block` / `block_c4` / `ingot_c4_from_block`
(`MineralRecipes.add1To9Pair`, following the `block_steel` file pattern).

Assembly (4 files in `data/hbm/recipes/assembly/`, exact original
duration/power/counts, no pools):
`explosive_lenses` (`ass.explosivelenses2`: 400/100, aluminium plate 8,
plastic-explosive ingot 4, neutron reflector 2, ball_tatb 16, rubber ingot 2),
`ammo_himars_standard_he` (`ass.himarssmallhe`: 100/100, steel plate 24, plastic
24, rocket fuel 48, plastic-explosive 18, high-explosive 48, basic circuit 6),
`mp_warhead_10_taint` (`ass.mpw10taint`: 100/100, seg_10 1, steel plate 12,
det_cord 2, powder_magic 12, fluid input WATZ 1000 — the original
`Fluids.WATZ.getDict(1000)` container expressed in the port's fluid-input
field), `mp_warhead_10_cloud` (`ass.mpw10cloud`: 100/100, powder_magic 16).

Assembly count updates (computed from the sorted recipe ids with a script that
first reproduced the current 523/520/453 exactly): all **523 → 527**,
`available(POOL_PLATES)` **520 → 524**, `plate_copper` menu index
**453 → 457** (all four new ids sort before `plate_copper`; first cycled recipe
and copper's predecessor unchanged). Edited: `AssemblyGameTests`,
`AssemblyDataGameTests`, `PipesGameTests`, `PartsAutoGameTests` (task-listed)
and `AssemblyFluidGameTests` (same exact-count assertion, not in the task list
but required for honesty).

Bobmazon: `BobmazonOffers` gained the original special offer
`ingot_semtex` x16, STEEL, cost 1, rating 0, sourceIndex 14 (between
dineutronium 12 and u235 15) and lost `Skipped(14, "ingot_semtex", ...)`.
`BobmazonGameTests` updated: SPECIAL table row, special pageCount 5 → 6,
`get(13)/(17)` → `get(14)/(18)`, hidden purchase index 14 → 15, page clamp
5 → 6, count table 18+37 → 19+36 (original total still 55), caps 113 → 114,
steel offers 14 → 15.

`NukeCustomNuke` probe in `NukeBomb2GameTests`: the lazy table now resolves
`det_cord` (TNT 1.5), `det_charge` (TNT 15) and `ingot_semtex` (TNT 8) from the
original `TileEntityNukeCustom` entries; the stale "claims an unported item"
probe now asserts those three exact values and keeps the `yellow_barrel`
absence probe.

## Skipped (inputs/outputs still missing — nothing invented)

- `flame_conspiracy` crafting: input is `Fluids.KEROSENE.getDict(1000)`, a
  fluid-dict container item with no vanilla-crafting equivalent in the port
  (same blocker chemblk documented for `ingot_c4` shapeless). The item itself
  is registered, so `flame_war` crafting works.
- `ingot_c4` shapeless crafting: `Fluids.UNSATURATEDS.getDict(1000)` fluid-dict
  input (already documented by chemblk; `chem.c4` remains its source).
- `ass.explosivelenses1` (`early_explosive_lenses`): input `BIGMT.plate()`
  does not exist in the port (no bigmt plate item/tag).
- `ass.minenaval`: input `STEEL.pipe()` — autogen pipe items not ported (audit
  §B row 1).
- `detonator_deadman` shapeless: output item not ported.
- `stick_dynamite_fishing` shapeless: output item not ported (its grenade
  variant is not registered either).
- `obj_tester` crafting: input `polaroid` not ported.
- Remaining `ammo_arty` crafting rows (metas 0–5, 8): not detonation-blocked;
  they belong to the turret2 slice that owns the flattened shell items.

## Assets and lang

Textures copied byte-identically (SHA-256 verified at copy time):
`blocks/det_cord.png`, `blocks/det_charge.png` → `textures/block/`;
`items/{ingot_semtex,stick_dynamite,defuser,flame_pony,flame_conspiracy,
flame_politics,flame_opinion}.png` → `textures/item/`. Static cube models for
both blocks (all faces the original single texture), generated item models for
the seven items, self-drop loot tables for both blocks.

Lang fragments `merge/deton1/lang_<code>.json` (10 locales, 14 keys each: 2
block names, 5 item names + desc keys for ingot_semtex and the four flame
items — 14 total), extracted from the original `.lang` files as UTF-8.
Locales missing a key fall back to the en_US original value (de_de 5, fr_fr 8,
it_it 1, ja_jp 1, pl_pl 1, others 0 — the originals' own gaps). Merge step:
fold the fragments into `assets/hbm/lang/<code>.json` and optionally call
`DetonRegistration.register(modBus)` from `HbmPort` (guard makes it harmless
next to the bootstrap). The bouncy-grenade entity has no original translation
and no fragment key, matching the original.

## Tests (8 new, batch `deton1`, template `empty`)

`DetonGameTests`: `detonationBlocksAndItemsKeepOriginalValues` (ids, classes,
0.1/0 hardness-resistance, loot, food 4/5.0, stack sizes, fuse constants,
DEFUSER type resolution, creative list, models/textures, plastic-explosive tag,
`IDetConnectible` query, entity registration/dimensions),
`defuserToolValuesAndCraftingRemainder` (container-item wear +1, no repair),
`defuserDisarmsAndDismantlesCharge` (real `useOn` on started/unstarted
`charge_c4`, damage 1 then 2, item drop),
`defuserDismantlesFissureCrashedAndTnt` (real `useOn` on three more hooks),
`detCordAndDetChargeExplodeLikeOriginal` (redstone trigger, charge blast,
zero-fuse chain priming, detonator eligibility; the cord cell may contain
explosion fire, which the test accepts before clearing it),
`semtexStickFlameItemsAndCraftingRecipes` (29 crafting rows + ingredient spot
checks; stick throw consumes one, wall bounce reflects at mod 0.5, 60-tick
fuse, entity-only damage with planks intact),
`assemblyRecipesKeepOriginalValues` (4 recipes exact + 2 still-absent +
527/524 counts), `defuserEntityInteractionsMatchOriginal` (creeper
castration: swell -1, tag, fuse drop, -1 health, no tool wear; dying glyphid:
removed, ammo drop, victim hurt, planks intact; living glyphid: success, no
effects). Entity-query positions use the ticking test-structure column:
far-site chunks loaded with `getChunkAt` are not entity-accessible, so drops
there are invisible to `getEntitiesOfClass`/`getAllEntities` (verified
empirically during development).

## Verification

Each run: deleted `run/world`, then
`.\gradlew.bat build runGameTestServer --console=plain` in `port-1.20.1`.

- Run 1: 2190 tests, 2 failures (both new: uppercase `weapon.gBounce`
  `ResourceLocation` in the entity sound; creeper drop assertions).
- Run 2: 5 failures (the same 2, plus the stick-test off-by-one and two
  `legacy3` tests that passed in run 1 — timing flake, not in the known-flake
  list; re-run per protocol).
- Runs 3–7: only the creeper drop assertion failed (root-caused to entity
  section visibility at far sites; drop spawns made explicit `ItemEntity`s).
- Run 8 (structure-column test positions): **All 2190 required tests passed**,
  BUILD SUCCESSFUL in 7m 22s (2182 pre-existing + 8 new).
- Final run (after adding the 7 extra crafting recipes):
  **All 2190 required tests passed**, BUILD SUCCESSFUL in 9m 34s.
  `merge/deton1/TEST_OUTPUT.txt` holds that final log. No tests were weakened;
  known-flake names from the task did not appear. No commit was created.

## Deviations

- `det_cord` renders as a static cube with the original texture instead of the
  `RenderDetCord` OBJ cord renderer (core + arms toward `IDetConnectible`
  neighbours); the marker interface and query are ported, arms are not drawn.
- `det_charge` explosion sound/particles use the port's generic explosion
  effect instead of `ExplosionCreator.composeEffectStandard` (same
  approximation as the conventional explosives slice); radius, resolution,
  drop chance and entity damage are the original `ExplosionNT` defaults.
- `ingot_semtex` wolf-food flag (`ItemLemon(..., true)`) has no 1.20.1
  equivalent; nutrition/saturation exact.
- Stick entity: thrower stored as UUID (port grenade pattern) instead of the
  original name string; no dispenser behaviour registered (fishing variant
  unported); no renderer (invisible, like the ported universal grenade);
  tracking range 15 chunks stands in for the original range-250 registration.
- Glyphid defuse branch: `ConfettiUtil.gib` skeleton/giblet particles omitted
  (generic explosion effect instead); the original piercing DT/DR
  (`setupPiercing(10, 0.2)`) has no port equivalent — the smooth-damage values
  (radius 5, damage 20, node 1) are exact via `BombExplosion.hurtSmooth`.
- `flame_*` lore tooltip drops `ItemCustomLore`'s polaroid-P11 variant branch
  (no `.desc.P11` keys exist for these items; the port has no polaroid system).
- Block `requiresCorrectToolForDrops()` follows the bombs2 iron-block pattern
  for identical `ModBlocks` declarations.

## Files

New Java (`src/main/java/com/hbm/port/item/deton/`, 1276 lines):
`DetonRegistration.java` 154, `DefuserItem.java` 117, `DynamiteStickEntity.java`
165, `StickDynamiteItem.java` 52, `DetExplosiveBlock.java` 57,
`DetCordBlock.java` 39, `DetChargeBlock.java` 36, `IDetConnectible.java` 26,
`DetonGameTests.java` 630.

New resources: 9 item models, 2 block models, 2 blockstates, 9 textures
(byte-identical), 2 loot tables, 1 forge tag, 29 crafting recipes, 4 assembly
recipes. Lang: 10 fragments à 14 keys in `merge/deton1/` (not yet folded into
the main lang files).

Edited existing files (46 insertions, 32 deletions over 9 files):
`ExplosiveTntBlock.java` (DEFUSER branch), `BobmazonOffers.java` +
`BobmazonGameTests.java` (semtex offer), `NukeBomb2GameTests.java` (custom-nuke
probe), and the assembly-count updates in `AssemblyGameTests.java`,
`AssemblyDataGameTests.java`, `AssemblyFluidGameTests.java`, `PipesGameTests.java`,
`PartsAutoGameTests.java`.
