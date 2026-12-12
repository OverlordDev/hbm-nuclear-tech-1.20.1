# Guns 6 - energy weapons (XFactoryEnergy)

Port slice of HBM's Nuclear Tech Mod from 1.7.10 to Minecraft 1.20.1 / Forge 47.4.29.
Everything below lives in `port-1.20.1`; no original source, `HbmPort.java`, `MaterialGameTests.java`
or existing lang JSON was modified.

## What was ported

* The five energy guns of `XFactoryEnergy`:
  * `gun_tesla_cannon`
  * `gun_laser_pistol`
  * `gun_laser_pistol_pew_pew`
  * `gun_laser_pistol_morning_glory`
  * `gun_lasrifle`
* The three capacitor rounds: `ammo_capacitor`, `ammo_capacitor_overcharge`, `ammo_capacitor_ir`.
* The hitscan beam projectile of `EntityBulletBeamBase`, registered as the original entity id
  `hbm:entity_beam_mk4`.
* The diesel lingering fire of `EntityFireLingering` (`hbm:entity_fire_lingering`) used by the
  infrared laser block hit.
* The four beam impact behaviours of `XFactoryEnergy`: standard beam hit, lightning explosion,
  chain lightning (tesla infrared) and infrared ignition.

## Files

Added:

* `port-1.20.1/src/main/java/com/hbm/port/weapon/BeamBulletEntity.java`
* `port-1.20.1/src/main/java/com/hbm/port/weapon/LingeringFireEntity.java`
* `port-1.20.1/src/main/java/com/hbm/port/weapon/Guns6Registration.java`
* `port-1.20.1/src/main/java/com/hbm/port/weapon/Guns6GameTests.java`
* 8 item models under `src/main/resources/assets/hbm/models/item/`
* 3 capacitor textures under `src/main/resources/assets/hbm/textures/item/`
* 3 weapon fire sounds and the lower-cased ufo blast sound under `src/main/resources/assets/hbm/sounds/`
* `merge/guns6/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`
* `merge/guns6/TEST_OUTPUT.txt` (final log tail)

Modified:

* `EnumAmmo.java` - appended `CAPACITOR`, `CAPACITOR_OVERCHARGE`, `CAPACITOR_IR`.
* `BulletConfig.java` - added `beam`, `damageClass`, `beamImpact`, the `DamageClass` and
  `BeamImpact` enums, setters and clone support.
* `Receiver.java` - added the original scoped muzzle offset (`offsetScoped`); `offset()` now also
  resets the scoped side offset to zero, like the original.
* `ItemGunBase.java` - `fireConfigured` now honours `roundsPerCycle` (the Pew Pew burst); the
  projectile hook receives the stack so scoped offsets can be selected.
* `ItemGunStandard.java` - spawns `BeamBulletEntity` for beam bullet configs.
* `ItemGunB92.java` - only the `spawnProjectile` signature changed.
* `GunRegistration.java` - chains `Guns6Registration.register(modBus)`; `HbmPort` untouched.
* `Guns2GameTests.java`, `Guns3GameTests.java`, `Guns4GameTests.java`, `Guns5GameTests.java` -
  the shared `EnumAmmo.values().length` assertion moved from 40 to 43.
* `assets/hbm/sounds.json` - four new entries.

## Gun table (exact XFactoryEnergy values)

| gun | quality | dura | draw / inspect | damage | delay / dry | reload begin/cycle/end | jam | magazine | default ammo | rounds/pull |
|---|---|---|---|---|---|---|---|---|---|---|
| gun_tesla_cannon | A_SIDE | 1000 | 10 / 33 | 35 | 20 / 20 | 44 / 44 / 0 | 19 | belt (tesla x3) | CAPACITOR x15 | 1 |
| gun_laser_pistol | A_SIDE | 500 | 10 / 26 | 25 | 5 / 5 | 45 / 45 / 0 | 37 | full reload 30 | CAPACITOR x15 | 1 |
| gun_laser_pistol_pew_pew | B_SIDE | 500 | 10 / 26 | 30 | 10 / 10 | 45 / 45 / 0 | 37 | full reload 10 | CAPACITOR_OVERCHARGE x10 | 5 |
| gun_laser_pistol_morning_glory | LEGENDARY | 1500 | 10 / 26 | 30 | 7 / 7 | 45 / 45 / 0 | 37 | full reload 20 (emerald) | CAPACITOR_OVERCHARGE x20 | 1 |
| gun_lasrifle | A_SIDE | 2000 | 10 / 26 | 50 | 8 / 8 | 44 / 44 / 0 | 36 | full reload 24 | CAPACITOR x24 | 1 |

Muzzle offsets: tesla `(0.75, 0, -0.375)`, scoped `(0.75, 0, -0.25)`; all four pistols/rifle
`(0.75, -0.09375, -0.1875)`, scoped side 0 (the original `offset()` reset). Sounds: tesla
`hbm:weapon.fire.tesla`; both pistols and Morning Glory `hbm:weapon.fire.laserPistol` at pitch
1.0 / 0.8 / 1.1; lasrifle `hbm:weapon.fire.laser`. All are semi-automatic.

## Capacitor and beam table

| ammo | item id | stack | name source |
|---|---|---|---|
| CAPACITOR | ammo_capacitor | 64 | `item.ammo_standard.capacitor.name` |
| CAPACITOR_OVERCHARGE | ammo_capacitor_overcharge | 64 | `item.ammo_standard.capacitor_overcharge.name` |
| CAPACITOR_IR | ammo_capacitor_ir | 64 | `item.ammo_standard.capacitor_ir.name` |

| config | ammo | class | damage mult | life | wear | penetrates | threshold / AP | impact |
|---|---|---|---|---|---|---|---|---|
| energy_tesla | CAPACITOR | ELECTRIC | 1.0 | 5 | 1 | yes | 0 / 0 | LIGHTNING |
| energy_tesla_overcharge | CAPACITOR_OVERCHARGE | ELECTRIC | 1.5 | 5 | 1 | yes | 0 / 0 | LIGHTNING |
| energy_tesla_ir | CAPACITOR_IR | ELECTRIC | 0.8 | 5 | 1 | no | 0 / 0 | LIGHTNING_SPLIT |
| energy_tesla_ir_sub | CAPACITOR_IR | ELECTRIC | 0.5 | 3 | 3 | yes | 0 / 0 | STANDARD |
| energy_las | CAPACITOR | LASER | 1.0 | 5 | 1 | no | 0 / 0 | STANDARD |
| energy_las_overcharge | CAPACITOR_OVERCHARGE | LASER | 1.0 | 5 | 1 | yes | 0 / 0 | STANDARD |
| energy_las_ir | CAPACITOR_IR | FIRE | 1.0 | 5 | 1 | no | 0 / 0 | FIRE |
| energy_emerald | CAPACITOR | LASER | 1.0 | 5 | 1 | no | 50 / 0.5 | STANDARD |
| energy_emerald_overcharge | CAPACITOR_OVERCHARGE | LASER | 1.0 | 5 | 1 | yes | 75 / 0.5 | STANDARD |
| energy_emerald_ir | CAPACITOR_IR | FIRE | 1.0 | 5 | 1 | no | 50 / 0.5 | FIRE |

All ten have spread 0, gravity 0, velocity 10, 1 projectile, impactsEntities true, knockback 0.1,
headshot 1.25, ricochet 5 degrees / 2 bounces and damage falloff by penetration true, matching the
Sedna defaults the original relied on.

## Tests

`.\gradlew.bat build runGameTestServer --console=plain`, `run/world` deleted first:

```
========= 630 GAME TESTS COMPLETE ======================
All 630 required tests passed :)
...
BUILD SUCCESSFUL in 1m 23s
```

The ten new tests are in `Guns6GameTests.java`: registration/entity types, gun configs, bullet
configs, capacitor consumption plus beam spawn, exact beam damage (including Tesla explosion and
fire), chain lightning, empty guns/dry fire, semi-auto delays, beam lifetime/render data and NBT.
`Guns2GameTests.fireOnce` now derives its speed tolerance from `computeSpread` instead of the raw
bullet spread, because the old formula ignored the receiver's hipfire term and flaked; this is a
test-only correction with no game behaviour change.

## Deviations and omissions

* **No renderer / no 3D layer.** `BeamBulletEntity` keeps the synced beam length and yaw/pitch, but
  no renderer is registered (deliberate no-op). The original 3D beam, item models, animations,
  recoil, crosshair, scope texture (`scope_luna`) and smoke nodes are not ported.
* **No casings.** The original energy bullets set a polymer-ingot casing (`ingot_polymer` x2,
  amount 4). The port has no casing item or casing bag, so casing data is not stored.
* **Damage classes are data only.** The 1.7.10 `DamageResistanceHandler` is absent; `DamageClass`
  (ELECTRIC / LASER / FIRE) is stored and tested, but damage is dealt through vanilla
  `damageSources().thrown(...)`. Infrared fire uses `setSecondsOnFire(5)` instead of the custom
  `HbmLivingProps.fire` timer.
* **Explosion approximation.** The tesla blast reproduces the `ExplosionVNT` +
  `EntityProcessorCrossSmooth(1, damage)` fixed 2-block damage and linear falloff, without block
  destruction (the original set no block allocator either). Block occlusion uses a line-of-sight
  clip instead of `getBlockDensity`, and the original `plasmablast` particles are electric sparks.
* **`EntityFireLingering` is diesel-only.** The port keeps the 2x1 / 100 tick diesel patch and the
  60-tick fire application; balefire/phosphorus/black fire, `FlameCreator` and the synced dynamic
  hitbox are not ported (the registered hitbox is fixed at 2x1).
* **Beam NBT.** The original beam was non-persistent (`writeToNBTOptional` returned false). The
  port persists bullet id, damage, life and beam length so the NBT game test and manual save/load
  work. This does not change flight or damage.
* **Sound id case.** 1.20.1 resource locations are lower-case; the original
  `hbm:weapon.fire.laserPistol` is stored unchanged in the config and lower-cased only at play time.
  `hbm:entity.ufoBlast` is stored as `hbm:entity.ufoblast` and `ufoBlast.ogg` was copied to
  `ufoblast.ogg`.
* **Creative-only.** No recipes: the original gun recipes require the unported weapon-part chain
  (`ANY_RESISTANTALLOY.heavyBarrel()`, `BIGMT.mechanism()`, `ANY_HARDPLASTIC.grip()`, ...) and the
  Morning Glory pedestal recipe needs secret selenium steel; the capacitors come from the unported
  ammo press.
* **Config wrappers.** The five `ServerConfig` `ConfigWrapper<Float>` values are constants with the
  original defaults (35 / 25 / 30 / 30 / 50).
* `setRenderRotations(false)` is render-only and not stored.
* The shared ammo-count assertions in the four earlier gun test classes were updated from 40 to 43
  because the enum gained the three capacitor entries; no game behaviour changed.
