# Turret stage 2 — artillery, energy, flamethrower and sentry turrets

Slice root: `com.hbm.port.machine.turret` (port project `port-1.20.1`).
Original source of truth: `com.hbm.blocks.turret.*`, `com.hbm.tileentity.turret.*`,
`com.hbm.items.weapon.ItemAmmoArty` / `ItemAmmoHIMARS`, `com.hbm.entity.projectile.EntityArtilleryShell` /
`EntityArtilleryRocket`, `XFactoryTurret` / `XFactory9mm` / `XFactoryAccelerator` / `XFactoryFlamer`,
`ContainerTurretBase`, `GUITurret{Arty,HIMARS,Tauon,Fritz,Sentry}`.

## What is ported

* `turret_arty`, `turret_himars`, `turret_tauon`, `turret_fritz`, `turret_sentry`,
  `turret_sentry_damaged`: block ids, hardness 5, original resistances (600 / 600 / 60 / 10 / 5 / 5),
  the original `block_steel` / `block_rust` textures, pickaxe tag, half-block collision box, facing
  rotation on placement, self loot (except the damaged sentry, which drops nothing like the original
  `getItemDropped() == null`) and the inventory drop on break (again except the damaged sentry).
* The full artillery base (`TileEntityTurretBaseArtillery`): the manual `targetQueue`, the
  `doLOSCheck` switch, the alternate "above the terrain surface" line-of-sight rule, the mode branch
  of `updateEntity` including its double dead-target check, and the mode-dependent search interval.
* Arty "Greg": three modes, the ballistic `alignTurret` with the nine block barrel compensation and
  the `upperLower` high/low arc selection, v0 50/20, the 300/40 tick cycles, twelve shell types as
  real `ArtilleryShellEntity` projectiles with the int-cast impact coordinates and the whistle flag.
* HIMARS "Henry": the crane loading cycle (0.0125 per aligned tick, pod pulled at `crane >= 1`), the
  fixed 45 degree launch pitch, the 40 tick launch cycle, the six-rocket / one-rocket pod sizes and
  guided `ArtilleryRocketEntity` rounds with the original ballistic-arc steering and predictive
  targeting.
* Tauon: `tau_uranium` ammunition, a five tick beam cycle, `30 * (1 + rand / 3)` damage.
* Fritz: the 16,000 mB diesel tank, the `FT_Flammable` / `FT_Liquid` gate, 2 mB per shot, the
  `min(heat / 500_000, 20) * 1` damage, the diesel-from-ammo conversion and the no-gravity flamer
  rounds (balefire variant from a balefire tank).
* Sentry "Brown": the four 9mm rounds, the ten tick cycle, 5 HE/tick. Sentry "Edwin": always on, no
  power, any living target except creative players, `p9_fmj` on every second ten tick cycle.
* One shared `TurretMenu`/`TurretScreen`; the new turrets reuse it with their original GUI textures
  (`gui_turret_arty/himars/tau/fritz/sentry.png`, copied from the original resources) at texture
  indices 7..11. The two artillery turrets also get the original mode lamp hotspot at (151, 16):
  clicking it sends the original button id 5 and cycles the mode, and hovering it shows the original
  `turret.arty.*` mode/range string, split on `$` into the original lines. The damaged sentry has no
  GUI and no menu provider, like the original block that never overrode `onBlockActivated`.

## Turret table (verified by `turretTableMatchesOriginal`)

| turret | HP | HE/t | range | grace | yaw°/t | pitch°/t | elev | depr | inacc | barrel | pivot | damage | thermal |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| turret_arty | 100 000 | 100 | 3 000 (250 in cannon) | 250 (32) | 1 | 0.5 | 90 | 30 | 0 | 9 | 3 | 0 | yes |
| turret_himars | 1 000 000 | 100 | 5 000 | 250 | 1 | 0.5 | 30 | 30 | 5 | 0.5 | 5 | 0 | yes |
| turret_tauon | 100 000 | 1 000 | 128 | 3 | 9 | 6 | 35 | 35 | 5 | 1.9375 | 1.5 | 30 | yes |
| turret_fritz | 10 000 | 100 | 48 | 2 | 4.5 | 3 | 45 | 30 | 15 | 2.25 | 1.5 | 1 | yes |
| turret_sentry | 1 000 | 5 | 24 | 2 | 4.5 | 3 | 20 | 20 | 15 | 1.25 | 1.5 | 5 | no |
| turret_sentry_damaged | 1 000 | 5 (unused) | 24 | 2 | 3 | 2 | 20 | 20 | 15 | 1.25 | 1.5 | 5 | no |

Detector intervals: arty 200 (20 in cannon mode), every other turret 10.

Fire cycles / behaviour: arty `timer % 300` in artillery mode and `timer % 40` otherwise (manual mode
included); HIMARS one rocket per 40 ticks while `ammo > 0` and `crane <= 0`; Tauon `timer % 5`;
Fritz every aligned tick while the tank can fire; sentry `timer % 10`; damaged sentry a bullet on
every second `timer % 10` cycle (the original alternated with a cosmetic ejection half).

## Artillery flight and impact (verified by `artilleryFiresArcingShellAtOriginalVelocity`)

* Muzzle: `turretPos + vec`, where `vec` is the nine block barrel rotated by `zRot(-pitch)` and
  `yRot(-(yaw + pi/2))`; the shell is placed there with `setThrowableHeading(vec, v0, 0)`.
* v0 is 50 in artillery and manual mode, 20 in cannon mode; inaccuracy 0, so the heading is exact.
* Impact coordinates: `setTarget((int) tPos.x, (int) tPos.y, (int) tPos.z)` — the original int cast,
  so the target is truncated towards zero, not floored.
* Flight: air drag 1.0 and gravity `9.81 * 0.05 = 0.4905` per tick, applied after the position update
  exactly like `EntityThrowableNT.onUpdate`. `ArtilleryShellEntity.stepMotion` is that step and the
  test pins it.
* Impact: `EntityProcessorCross(7.5).withRangeMod(rangeMod)` is reproduced verbatim in
  `Turret2Impacts.crossDamage` / `standard` — the doubled, range-modified diameter, the seven node
  density test and `(int)((k^2 + k)/2 * 8 * size + 1)`.

Shell table: normal 10/3, classic 15/5, HE 15/3 (breaks blocks), phosphorus 10/3, mini nuke 20 block
blast + 55 kill radius + radiation, full nuke `BombConfig.missileRadius` 100, cluster mini nuke 5x,
cluster phosphorus 10x, cargo, chlorine/phosgene/mustard 5 block non-destructive blasts.

Pod table: standard 6x 20/3, HE 6x 20/3 (breaks), WP 6x 20/3, TB 6x 20/10 + mushroom 20, single
1x 50/5, single TB 1x 50/12 + mushroom 35, mini nuke 6x, lava 6x 20/3.

## Registration

`Turret2Registration.register(IEventBus)` is called at the end of `TurretRegistration.register`, which
`HbmPort` already invokes, so `HbmPort.java` is untouched. Blocks, block entities, entity types
(`entity_artillery_shell`, `entity_artillery_rocket`), block items, six block items and twenty ammo
items are `DeferredRegister` entries; the creative tab entries go to the COMBAT tab like stage 1.

## Assets

* `assets/hbm/blockstates/turret_{arty,himars,tauon,fritz,sentry,sentry_damaged}.json`,
  `models/item/` counterparts; the five steel turrets reuse `block/turret_steel`, the damaged sentry
  reuses `block/turret_rust` (no new 3D model, same static simplification as stage 1).
* `assets/hbm/models/item/ammo_arty*.json` (12) and `ammo_himars_*.json` (8); the HIMARS pods reuse
  the existing `hbm:item/ammo_rocket_he` sprite, the twelve 16" shell sprites were copied from the
  original resources into `assets/hbm/textures/item/`.
* `assets/hbm/textures/gui/weapon/gui_turret_{arty,himars,tau,fritz,sentry}.png` copied from the
  original resources.
* `data/hbm/loot_tables/blocks/turret_{arty,himars,tauon,fritz,sentry}.json` (5; the damaged sentry
  intentionally has none, like the original null drop).
* `data/hbm/tags/blocks/turret2_mineable.json` — the slice-local pickaxe tag, referenced by a single
  new `#hbm:turret2_mineable` line in `data/minecraft/tags/blocks/mineable/pickaxe.json` (the stage 1
  `#hbm:turret_mineable` entry is untouched).

## Language

`merge/turret2/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua and
zh_cn, built with Python UTF-8 (`port-1.20.1/build_turret2_lang.py`) from the original `.lang` files:
36 keys each — six block names, five container names, twenty ammunition names and the five
artillery/HIMARS mode strings. A key the original locale does not define falls back to the en_US
value; nothing is invented. `fr_FR` has none of the modern turret keys, so its block, container and
ammo names are the en_US fallback; the other locales fall back only for the keys they lack.

## Tests

`Turret2GameTests` (14 tests, template `empty`):

1. `registersSixTurrets` — ids, hardness/resistance, pickaxe tag, facing default, block items,
   block entity ids, both projectile entity types, 26 creative items, all twenty ammo ids,
   description ids and stack sizes (64 shells / 1 pod).
2. `collisionAndPlacementRotation` — placement rotation and the half block collision box.
3. `turretTableMatchesOriginal` — the table above, the intervals, the mode/cycle constants, the
   ammunition tables (empty for arty/HIMARS, Tauon `tau_uranium`, Fritz null, sentry 4), the shell
   and pod explosion arguments and the cluster parameters.
4. `artilleryFiresArcingShellAtOriginalVelocity` — one classic shell, v0 50, int-cast target
   `(1, 100, 1)`, whistle flag, one shell consumed, the nine block muzzle and the 0.4905 gravity step
   with unchanged horizontal velocity.
5. `artilleryCannonModeUsesTwentyVelocityAndShortCycle` — 250/32/20 range-grace-interval, LOS check,
   v0 20 and no whistle.
6. `himarsLoadsSixRocketsAndFiresTheSalvo` — the crane cycle loads a sixfold pod, consumes one pod,
   then six launches at speed 25 and an empty pod.
7. `himarsSinglePodLoadsOneRocket` — a single pod holds one rocket.
8. `sentryFiresNineMillimetreEveryTenTicks` — no shot on tick 8, one `p9_fmj` round of 4 damage on
   tick 10 (5 base x 0.8), one round consumed.
9. `damagedSentryIsAlwaysOnAndFiresEveryTwentyTicks` — always on, no power, living targets except
   creative players, cosmetic half skipped, then one `p9_fmj` round of 4 damage.
10. `turretsWithoutAmmoDoNotFire` — arty, HIMARS, sentry and Fritz all stay silent without ammunition.
11. `fritzBurnsTwoMillibucketsPerShot` — diesel at 0.4 damage, 998 mB left, the balefire tank fires
    the balefire round.
12. `tauonBeamsItsTargetEveryFiveTicks` — a 30..40 damage beam and one ammo item consumed.
13. `nbtRoundTripKeepsState` — arty mode, HIMARS mode/type/ammo, the Fritz `diesel` tank.
14. `artilleryModeButtonCyclesTheThreeModes` — the menu reports the mode, button id 5 cycles
    0→1→2→0 on the arty and 0→1→0 on the HIMARS.

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**1051 game tests, all passed (1037 existing + 14 new)** — see `TEST_OUTPUT.txt`.

## Deviations (documented, deliberate)

1. **Base geometry.** `turret_arty`/`turret_himars` were 3x3 `BlockDummyable` multiblocks and
   `turret_tauon`/`turret_fritz` were 2x2 ones; the port keeps the stage 1 single block per turret
   with the pivot at the block centre. The two sentries were single blocks in the original already.
   Placement facing, collision box, hardness, resistance, loot and NBT are unchanged.
2. **No 3D models or animations.** The static `turret_steel` / `turret_rust` block models stand in for
   the original turret models; the barrel recoil, crane animation, sentry muzzle flash, beam, casing
   ejects, smoke and muzzle particles are not ported. The `crane`, `barrelPos`, `beam` and `shotSide`
   state that drives those animations is partly kept where it drives behaviour (the HIMARS crane still
   gates the launch, the damaged sentry alternation still halves its rate).
3. **No sounds.** `turret.cannon`, `turret.sentry_fire`, `turret.sentry_lockon`,
   `turret.mortarWhistle`, `weapon.tauShoot`, `weapon.flamethrowerShoot`, `weapon.mukeExplosion` and
   the open/close sounds are not played. The shell's whistle distance logic is still evaluated so the
   cluster split condition and the NBT flag behave like the original. The standard shell explosion had
   its own `setSFX` commented out in the original and stays silent here too; the gas shells keep their
   vanilla `createExplosion`.
4. **No chunk loading.** `EntityArtilleryShell`/`EntityArtilleryRocket` requested Forge chunk loader
   tickets; the port does not force chunks for projectiles. A 12,000 tick guard replaces the
   "despawn when the ticket is gone" behaviour.
5. **Gas shells.** `EntityMist` and the pollution handler call are not ported, so chlorine, phosgene
   and mustard keep their exact 5 block non-destructive blast and drop the mist clouds.
6. **Phosphorus and thermobaric.** The blast, ignition of surrounding blocks, the lingering
   phosphorus fire and the thermobaric mushroom are ported; `ExplosionLarge.spawnShrapnels` and the
   phosphorus potion effect (`HbmPotion` is not ported) are not.
7. **Block debris.** `BlockMutatorDebris(block_slag)` has no ported slag block, so block destruction
   uses the standard allocator without debris, like `Guns8Impacts`.
8. **Cargo shells.** The original let the shell stick to the block and be emptied by right clicking.
   The port drops the payload as an `ItemEntity` at the impact point instead. No filler item exists
   in the port, so cargo shells only carry something when given the original `cargo` NBT.
9. **Lava rockets.** `volcanic_lava_block` is not ported; the lava pod uses the standard slag-free
   block destruction of the other HE pods.
10. **Tauon damage type.** `BulletConfig.getDamage(..., DamageClass.SUBATOMIC)` had no vanilla flags;
    the port uses `damageSources().generic()`, which keeps armor in the loop like the original.
11. **No OpenComputers / ROR hooks** (`addCoords`, `setmanual`, `setmode`, the artillery component) and
    no radar command receiver — the port has neither mod nor a radar network. The artillery target
    queue is still present and used by manual mode and by the tests.
12. **No turret AI chip / battery charging / casing ejects** — inherited from stage 1.
13. **Ammunition items are one registry entry per original damage value** (`ammo_arty`,
    `ammo_arty_classic`, …) because the port registers one item per variant instead of using
    `ItemStack` subtypes. The unlocalized names, the stack sizes (64 / 1) and the table order match.
14. **No recipes.** The original turret recipes need unported assembly-machine inputs, so all six
    blocks and the twenty ammo items are creative-only (COMBAT tab).
15. **Fritz GUI.** The original `GUITurretFritz` had a fluid gauge; the shared port menu shows the
    same 3x3 ammo grid and power bar without the tank gauge. The tank still works through slot 9.
