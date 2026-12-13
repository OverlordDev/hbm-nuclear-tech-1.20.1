# Conventional explosives stage 1 — TNT, dynamite, C4, semtex, charges, mines, detonators

Slice root: `com.hbm.port.block.bomb` (port project `port-1.20.1`).
Original source of truth: `com.hbm.blocks.bomb.BlockTNTBase`/`BlockTNT`/`BlockDynamite`/`BlockC4`/
`BlockSemtex`, `BlockChargeBase` + the four `BlockCharge*`, `BlockPlasticExplosive`, `Landmine`,
`com.hbm.tileentity.bomb.TileEntityCharge`/`TileEntityLandmine`,
`com.hbm.entity.item.EntityTNTPrimedBase`, `ItemDetonator`, `ItemMultiDetonator`, and the
`ExplosionNT` / `ExplosionVNT` standard allocators/processors.

## What is ported

* Fifteen blocks with their original ids, textures and `ModBlocks` hardness/resistance:
  `tnt_ntm` (0/0), `dynamite` (0/0), `c4` (0/0), `semtex` (0/0), `block_c4` (2/2),
  `block_semtex` (2/2), the four `charge_*` (0/1) and the five `mine_*` (1/5).
  The TNT family uses `SoundType.GRASS`, the plastic blocks `METAL`, charges `STONE`,
  mines `STONE` (the 1.7.10 default step sound).
* The original trigger paths: redstone on placement and on neighbour change, a neighbouring fire,
  a burning arrow, flint and steel, the "ignite on break" arming bit (screwdriver), explosion
  chain-priming with the short pop fuse, and the support check of the charges and mines.
* The original drops: TNT/dynamite/C4/semtex/plastic drop themselves; charges and mines have no
  loot table (`getItemDropped() == null`); charges and mines are still obtainable from the creative
  tab, exactly like the original item forms.
* `EntityTNTPrimedBase` as `PrimedExplosiveEntity` (`entity_ntm_tnt_primed`), 0.98 hitbox, default
  fuse 80, gravity 0.04, drag 0.98, ground friction 0.7 / bounce -0.5, collision detonation flag,
  block dispatch through `BombBlock`.
* `TileEntityCharge` (`tileentity_explosive_charge`) and `TileEntityLandmine`
  (`tileentity_landmine`) block entities, including the timer cycle, the ping/explosion countdown,
  the arming gate and the `primed`/`waiting` fields.
* `detonator` (single linked position) and `detonator_multi` (remote, linked position arrays).

## Explosive table (verified by `blastRadiiAndBlockDestruction`, `fuseValuesAndTriggersMatchOriginal`)

| block | radius | fire | drops | entity damage | fuse |
|---|---|---|---|---|---|
| `tnt_ntm` | 10 | yes | vanilla TNT chance | vanilla explosion formula | 80 (see note) |
| `dynamite` | 8 | yes | vanilla TNT chance | vanilla explosion formula | 80 |
| `c4` | 15 | yes | vanilla TNT chance | vanilla explosion formula | 80 |
| `semtex` | 12 | yes | vanilla TNT chance | vanilla explosion formula | 80 |
| `block_c4` / `block_semtex` | 20 | no | none | standard `ExplosionVNT` | instant (redstone/detonator) |
| `charge_dynamite` | 4 (16 rays) | no | 1/4 | `ExplosionNT` formula | timer 100 … 6000 |
| `charge_miner` | 4 (16 rays) | no | all | none (`NOHURT`) | timer 100 … 6000 |
| `charge_c4` | 15 (32 rays) | no | none | `EntityProcessorStandard` | timer 100 … 6000 |
| `charge_semtex` | 10 (32 rays) | no | all + Fortune III | none | timer 100 … 6000 |

Fuse note: 1.7.10 used `if (fuse-- <= 0)`, so `fuse = 80` detonates on the **81st** entity
update, not the 80th. The port keeps that exact post-decrement and the test checks 80 updates
without a blast and the 81st with it. Chain-primed explosives use the original
`popFuse <= 0 ? 0 : rand(popFuse) + popFuse / 2`, i.e. 10–29 ticks for the TNT family and 0 for
charges/plastic.

## Landmine table (verified by `landmineTableAndDamageMatchOriginal`)

| block | range | height | radius | damage | blocks | box (1/16) |
|---|---|---|---|---|---|---|
| `mine_ap` | 1.5 | 1 | 3 | 10 | none | 5,0,5 → 11,1,11 |
| `mine_he` | 2 | 5 | 4 | 35 | 16 rays, 1/4 drops | 4,0,4 → 12,2,12 |
| `mine_shrap` | 1.5 | 1 | 3 | 7.5 | none | 5,0,5 → 11,1,11 |
| `mine_naval` | 2.5 | 1 | 25 | 60 | 32 rays, water allocator | full cube |
| `mine_fat` | 2.5 | 1 | 10 | 100 × 1.5 range | 64 rays, 1/10 drops | 5,0,4 → 11,6,12 |

The naval mine keeps the original explosion centre at `x+5 / y+5 / z+5`. The fat mine keeps its
`XFactoryCatapult.incrementRad(..., 1.5F)` 5×5 chunk radiation diamond through
`Guns8Impacts.incrementRad`. While unarmed the trigger box is doubled; the worldgen
`waitingForPlayer` flag uses 25/25 and only rearms when a player enters it. The original "return on
the first living entity" quirk — which skips arming while a mob stands nearby — is preserved.

## Detonators

* `detonator`: stack size 1, no durability, no range limit. Sneak-right-click stores `x`, `y`, `z`
  integer NBT; right-click calls `BombBlock.explode` on the linked block and prints the original
  `bomb.*` return message. Only blocks that were `IBomb` in 1.7.10 are linkable: charges, plastic
  blocks and mines. The TNT family was only `IFuckingExplode` and is rejected with `bomb.nobomb`,
  exactly like the original.
* `detonator_multi`: the remote. Sneak-right-click appends to the original `xValues`, `yValues`,
  `zValues` int-array NBT keys, right-click triggers every linked block, sneak-right-click in the
  air clears the arrays.

## Registration / bootstrap

`ExplosivesRegistration.register(IEventBus)` registers blocks, block items, block entities, the
primed entity type and both detonators, and adds the 17 creative items to the vanilla COMBAT tab.
`HbmPort` is owned by the merge step and is **not edited**: `ExplosivesBootstrap` is a
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)` class that calls `register` from
`FMLConstructModEvent`; the guard makes a later explicit call from the merged `HbmPort` a no-op.

## Recipes

None. The original crafting recipes need items this port does not have: `stick_tnt`,
`stick_dynamite`, `stick_semtex`, `stick_c4`, `safety_fuse`, `ducttape`, `ingot_c4`/`ingot_semtex`,
smokeless-powder dust, the high-explosive ingot tag, basic/analog circuits and the nuke-demo ammo.
All fifteen blocks and both detonators are therefore creative-only (`COMBAT` tab), which is the
"otherwise creative-only" branch of requirement 5.

## Assets

* Textures copied from the original resources: `tnt_{side,top,bottom}`, `dynamite_*`, `c4_*`,
  `semtex_*`, `block_c4`/`block_c4_front`, `block_semtex`/`block_semtex_front`, the four
  `charge_*`, all five `mine_*`, and `item/detonator`, `item/detonator_multi`.
* Static blockstate/model JSON for every block; no 3D renderer, no animated model, no particle
  helper, no entity renderer. The charge is a 6/16 plate with six `facing` rotations; the mines are
  flat boxes matching the original bounds; `mine_naval` uses the full-cube model because the
  original had no custom bounds.
* `data/hbm/loot_tables/blocks/` for the six self-dropping blocks; charges/mines use
  `noLootTable()`.
* `data/hbm/tags/blocks/explosives_mineable.json` (slice-local, 11 metal-cased blocks) and one
  `#hbm:explosives_mineable` entry appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`.
  The four TNT-family blocks are intentionally not in the pickaxe tag (1.7.10 `Material.tnt` had
  no harvest tool); this is asserted by the registration test.
* No new `sounds.json` entries. `PrimedExplosiveEntity` plays `TNT_PRIMED` and the bomb helper plays
  the generic explosion sound/emitter, the cheapest approximation of the original effects.

## Language

`merge/explosives/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua and zh_cn, built from the original `.lang` files with Python UTF-8 (24 keys each: 15 blocks,
2 detonators, the 6 `bomb.*` return codes and the entity name). Missing keys fall back to en_US
only; all original locales already had the 23 block/item/bomb keys. The entity has no original
translation, so it uses the documented en_US fallback "Primed Explosive". The same files are
written to `port-1.20.1/merge/explosives` (repo convention) and `<worktree>/merge/explosives`
(path from the task).

## Tests

`ExplosivesGameTests` (9 tests, template `empty`):

1. `explosivesAreRegistered` — ids, block items, hardness/resistance, loot tables, entity and block
   entity ids, 17 creative items, pickaxe tag membership/exclusion, detonator stack size.
2. `fuseValuesAndTriggersMatchOriginal` — 80-fuse post-decrement, pop fuse 10–29, redstone prime,
   neighbouring-fire prime, timer cycle.
3. `blastRadiiAndBlockDestruction` — all five 1.7.10 radius constants, fire flags, a stone block two
   blocks away destroyed and a block 40 blocks away surviving for every TNT-family block.
4. `dropModesMatchOriginal` — Semtex drops all six planks, C4 and the plastic block drop none.
5. `chargeTimerAndSupportExplode` — timer 2 → fires on the second tick, a charge without support is
   removed.
6. `detonatorLinksAndTriggers` — `x/y/z` link NBT, linked charge detonation, item NBT round-trip,
   multi-detonator array add/clear.
7. `landmineTriggersOnlyWhenPrimed` — a mob blocks arming, arming after it leaves, explosion on the
   armed trigger, waiting flag gate.
8. `landmineTableAndDamageMatchOriginal` — range/height/radius/damage/rays/offset/bounds table and
   the exact smooth `35 × (1 − distance/8)` damage on an iron golem.
9. `nbtRoundTrips` — primed entity `Fuse`/`Tile`, charge `timer`/`started`, landmine
   `primed`/`waiting`.

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**1046 game tests, all passed (1037 existing + 9 new)** — see `TEST_OUTPUT.txt` (the exact
`All 1046 required tests passed :)` and `BUILD SUCCESSFUL` tail).

## Deviations (documented, deliberate)

1. **No nuclear bombs.** `NukeBoy`, `NukeMan`, `NukeGadget`, `NukeFleija`, `NukeCustom`, `NukeTsar`,
   `NukeMike`, `NukeN2`, `NukePrototype`, `NukeSolinium`, `Balefire`, `BlockFissureBomb`,
   `BombThermo`, `BombFloat`/EMP and `BlockCrashedBomb` are not part of this slice and are neither
   registered nor tested here. `BlockFireworks` is also skipped.
2. **No `det_cord` / `det_charge` / `det_miner`.** Those are conventional charges too, but the
   task's stage-1 block list did not include them; their texture set is left unused.
3. **Explosion effects.** The generic sound/emitter replace `ExplosionEffectStandard` /
   `ExplosionSmallCreator` / `ExplosionEffectWeapon`. Charge ping/start sounds, the
   `fstbmbPing`/`fstbmbStart` feedback, the muke particle, the naval foam/rubble and the
   `SatelliteDetector` events are omitted.
4. **Shrapnel mine.** The original spawned a 45-pellet shrapnel shower and 5 shrapnels after its
   7.5-damage blast. The port keeps the blast and damage but not the pellets, so the shrapnel
   mine's secondary damage is weaker than the original. Documented rather than faked.
5. **Entity damage model.** `getBlockDensity` is approximated by a line-of-sight test from the
   explosion centre plus the six nodes, the same approximation already used by the ported grenade
   explosion. Enchantment protection knockback reduction, 1.7.10 `EntityDamageUtil` DT/DR piercing
   (`pierceDT` 5/15/5/0/5) and the custom damage classes are not modelled; the port has no DT/DR
   stat system.
6. **Defuser.** There is no `defuser` item in the port yet. The `ISpecialToolable` DEFUSER actions
   are implemented for charges (disarm/dismantle) and mines (dismantle and drop), so a future
   defuser item works without touching this slice. The screwdriver arm/disarm toggle on the TNT
   family is reachable with the existing `screwdriver`.
7. **Timer NBT.** 1.7.10 `TileEntityCharge` had no NBT at all and reset its countdown on reload;
   the port stores `timer`/`started`, which only makes a running charge survive a reload. The
   countdown semantics are unchanged.
8. **Entity NBT types.** `EntityTNTPrimedBase` stored the block ID in the integer `Tile` key and a
   byte `Fuse`; the port keeps the key names but uses a registry-name string and an int because
   1.20.1 has no numeric block IDs. Default/chain fuses are unchanged.
9. **Plastic orientation.** The original `BlockPlasticExplosive` could face all six directions and
   showed its front texture on the side opposite the stored orientation. The port uses the four
   horizontal facings from the player's look direction and the vanilla `orientable` front on the
   facing side. Blast, hardness, drops and trigger are unchanged.
10. **Landmine model/support.** `mine_naval` is rendered as a full cube (the original had no custom
    bounds); the other four use the exact original boxes. Support accepts any `#minecraft:fences`
    block, a superset of the original `BlockFence` check. Worldgen mines are not generated, but the
    `waitingForPlayer` code path is ported and testable through NBT.
11. **Charge sound/particle and renderer.** No `RenderExplosiveCharge`/`RenderLandmine` block
    renderers; static models only. Charges have no collision (the original collision box was null).
12. **Drop path.** Explosion drops are produced with `Block.dropResources` and a fake iron pickaxe
    so blocks that require a tool still drop; the original used `dropBlockAsItemWithChance` and
    ignored harvest level. Explosive blocks are excluded from the drop pass because the original
    `BlockDetonatable.canDropFromExplosion` returned false; `dropFromExplosion` is overridden false
    for the vanilla path too.
13. **Creative tab.** The original `nukeTab` does not exist in the port; all 17 items are in the
    vanilla COMBAT tab.
14. **Charge item drops.** The original `BlockChargeBase` dropped nothing from `getItemDropped`
    but the defuser `dismantle` dropped the block item. The port keeps both: no loot table, and the
    DEFUSER action pops the item.
15. **Charges/plastic follow-up pop.** A charge or plastic block destroyed by an explosion spawns
    its zero-fuse primed entity and is also detonated by the original `breakBlock` path, producing
    the original immediate blast plus the next-tick pop. This is intentionally kept (it is the
    1.7.10 behaviour), not a bug.
16. **Detonator link set.** The 1.7.10 `IBomb` set is used as the linkable set: charges, plastic
    explosives and mines. The TNT family implemented only `IFuckingExplode`, so `BombBlock` has a
    `detonatorTriggerable()` flag that is false for it; a linked TNT reports `bomb.nobomb`.
17. **Burning projectile.** 1.7.10 only reacted to a burning `EntityArrow`; the port's
    `onProjectileHit` primes the TNT family for any burning projectile. The practical behaviour
    (a flaming arrow ignites it) is the same.

## Not in this stage

`det_cord`, `det_charge`, `det_nuke`, `det_miner`, `BlockFireworks`, the laser detonator, the
dead-man detonators and every nuclear bomb block listed above. The port's `BigExplosion`/nuke
machinery is untouched.
