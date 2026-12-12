# Rocket launchers and rockets (XFactoryRocket) - port notes

Port of the six rocket launchers of `com.hbm.items.weapon.sedna.factory.XFactoryRocket` and the
rounds they fire, on the existing Sedna framework of the 1.20.1 port.

## Source read

- `com/hbm/items/weapon/sedna/factory/XFactoryRocket.java` (damages, rocket configs, gun configs,
  lambdas).
- `com/hbm/items/weapon/sedna/factory/GunFactory.java` (`EnumAmmo.ROCKET_*`).
- `com/hbm/entity/projectile/EntityBulletBaseMK4.java` + `EntityThrowableNT.java` (flight, lock-on
  turn, impact dispatch); `EntityRocketBase` is the orbital satellite rocket and is not used by
  these guns.
- `com/hbm/items/ModItems.java` (ids/textures), `WeaponRecipes.java` (recipes), the original lang
  files, `Lego.standardExplode` / `tinyExplode`.
- The port's `BulletConfig`, `BulletMK4Entity`, `BeamBulletEntity`, `ItemGunBase`,
  `ItemGunStandard`, `Receiver`, `MagazineStandard`, `GrenadeExplosion`, `LingeringFireEntity`.

## Files

New, package `com.hbm.port.weapon`:

- `RocketEntity.java` - Forge `EntityType` `hbm:entity_rocket_mk4`, port of the MK4 rocket flight
  and of the six `XFactoryRocket` impact lambdas.
- `RocketGuidance.java` - port of `ItemGunStinger.getLockonTarget` and of the lock-on bookkeeping.
- `RocketsRegistration.java` - six launchers, six rocket ammo items, the rocket entity, the bullet
  configs and gun configs.
- `RocketsGameTests.java` - 12 game tests.

Modified:

- `EnumAmmo.java` - six `ROCKET_*` constants appended (43 -> 49) and the class doc.
- `BulletConfig.java` - `rocket`, `rocketMaxAccel`, `Guidance`, `ImpactEffect.ROCKET_*`,
  `BeamImpact.ROCKET_LASER`; all copied by `clone()`.
- `Receiver.java` - `lockon(range, angle)` / `lockonOptional(range, angle)` and accessors.
- `ItemGunBase.java` - `lockontarget` / `lockedon` NBT (original key names), lock-on gate in
  `canFire`, acquisition on the trigger pull, cleanup when unequipped.
- `ItemGunStandard.java` - rocket configs spawn `RocketEntity`.
- `BeamBulletEntity.java` - `ROCKET_LASER` impact (1 block explosion, `ufoBlast`, plasma particles).
- `Guns6Registration.java` - chains `RocketsRegistration.register(modBus)`; `HbmPort` untouched.
- `Guns2GameTests`..`Guns6GameTests` - the shared `EnumAmmo.values().length` assertion moved from
  43 to 49 (total only; no behaviour changed).

Assets:

- `textures/item/ammo_rocket_{he,heat,demo,inc,phosphorus,micro}.png` copied from the original
  `ammo_standard.rocket_*.png`.
- `models/item/ammo_rocket_*.json`; `models/item/gun_*.json` for the six launchers using the
  original fallback sprite `gun_darter` (the original had no 2D launcher sprite; the 3D renderer is
  not ported).
- `merge/rockets/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
  uk_ua, zh_cn; original values, en_US only where the locale has no entry.

## Launchers

| id | quality | dura | draw/inspect | damage | fire delay | reload | jam | magazine | default ammo | sound | lock-on |
|---|---|---|---|---|---|---|---|---|---|---|---|
| gun_panzerschreck | A_SIDE | 300 | 7/40 | 25 | 5 | 50 | 40 | single 1, RPZB | ROCKET_HE x3 | rpgShoot 1.0/1.0 | - |
| gun_stinger | SPECIAL | 300 | 7/40 | 35 | 5 | 50 | 40 | single 1, RPZB | ROCKET_HEAT x3 | rpgShoot 1.0/1.0 | required, 150/10 |
| gun_quadro | A_SIDE | 400 | 7/40 | 40 | 10 | 55 | 40 | full 4, QD | ROCKET_HE x4 | rpgShoot 1.0/1.0 | crosshair steering |
| gun_fliegerfaust | SPECIAL | 225 | 7/40 | 15 | 4 | 85 | 60 | full 9, FF | ROCKET_MICRO x9 | rocketFlame 1.0/1.0 | - |
| gun_missile_launcher | A_SIDE | 500 | 20/40 | 50 | 5 | 48 | 33 | single 1, ML | ROCKET_HEAT x5 | rpgShoot 1.0/1.0 | optional, 150/20 |
| gun_missile_launcher_laser | CORRUPTED | 50000 | 20/40 | 75 | 20 | 48 | 33 | full 20, laser | none | rpgShoot 1.0/2.0 | optional, 150/20 |

All six use the original muzzle offset `offset(1, -0.0625 * 1.5, -0.1875)`; the fliegerfaust adds
the original scoped offset `(1, -0.0625 * 1.5, -0.125)`. The quadro, missile launcher and laser
launcher keep `hideCrosshair(false)`.

## Rocket configs

| config | ammo | velocity | accel | life | damage x | impact |
|---|---|---|---|---|---|---|
| ROCKET_TEMPLATE[0] HE | ammo_rocket_he | 0 | +0.4 to 7 | 300 | 1.0 | 5 block explosion |
| ROCKET_TEMPLATE[1] HEAT | ammo_rocket_heat | 0 | +0.4 to 7 | 300 | 0.5 | 3.5 explosion + 3x direct |
| ROCKET_TEMPLATE[2] DEMO | ammo_rocket_demo | 0 | +0.4 to 7 | 300 | 0.75 | 5 explosion + block allocator |
| ROCKET_TEMPLATE[3] INC | ammo_rocket_inc | 0 | +0.4 to 7 | 300 | 0.75 | 3 explosion + 300 tick diesel fire |
| ROCKET_TEMPLATE[4] PHOSPHORUS | ammo_rocket_phosphorus | 0 | +0.4 to 7 | 300 | 0.75 | 3 explosion + 600 tick WP fire |
| ROCKET_FF MICRO | ammo_rocket_micro | 7 | none | 300 | 1.0 | 1.5 tiny explosion |
| ROCKET_RPZB[i] | template ammo | 0 | +0.4 to 7 | 300 | template | template |
| ROCKET_QD[i] | template ammo | 0 | +0.4 to 4 | 400 | template | template, crosshair steering |
| ROCKET_ML[i] | template ammo | 0 | +0.4 to 7 | 300 | template | template |
| LASER | redstone item | 10 (beam) | - | 5 | 1.0 | 1 block explosion |

Common: gravity 0, air drag 1, self-damage delay 10, spread 0, wear 1, knockback 0.1, headshot
1.25, ricochet angle 5 / count 2, one projectile, impacts entities, no penetration, no black powder.

## Deviations

- No aim/secondary keybinds (as requested). Lock-on is acquired on the trigger pull instead of by
  holding the aim/secondary key; the Stinger still refuses to fire without a lock, the missile
  launcher treats it as optional, exactly like `setupLockonFire` vs `LAMBDA_MISSILE_LAUNCHER_PRIMARY_PRESS`.
  The 60 tick Stinger lock progress and `item.techBleep` are not ported.
- The quadro rocket's crosshair steering is always active; in 1.7.10 it only steered while the aim
  key was held. The steering itself (`rayTrace(player, 200, 1)` with `mopOnMiss = true`, 100 block
  leash, 3 block minimum, speed preserved) is the original one, including steering to the 200 block
  look point when the ray hits no block.
- The fliegerfaust's secondary "fire all nine" action is not ported (keybind layer absent). A
  normal trigger pull still fires one of the nine, with the original 4 tick auto delay.
- `ServerConfig` wrappers are absent, so the class constants hold the original defaults.
- HEAT uses the ported `EntityProcessorCrossSmooth` explosion and then an explosion-source hurt with
  the 20 tick hurt immunity cleared, matching `attackEntityFromNT(..., true, true, ...)`; the 1.7.10
  damage-class/armor-piercing/threshold/knockback parameters have no ported DR handler.
- DEMO uses the ported `GrenadeExplosion.destroyBlocks` (BlockAllocatorStandard +
  BlockProcessorStandard) and the standard CrossSmooth explosion; the weapon explosion SFX is the
  ported vanilla explosion sound/particles.
- The laser's `plasmablast` particle packet is approximated with vanilla soul-fire particles; the
  `corrupted` red-brick shaft is not ported because the port has no red brick block. The 1 block
  CrossSmooth explosion, `hbm:entity.ufoBlast` 5.0 / 0.6+rand*0.2 sound and the penetration flag are
  kept.
- The NCR rocket arrays (`rocket_ncrpa`, `rocket_ncrpa_steer`) are not ported; no gun in this
  family uses them and the NCR power armor ranged weapon is unported.
- No 3D models/animations, recoil, crosshairs/scopes, smoke nodes, weapon mods or keybinds. The six
  launchers use the original `gun_darter` fallback sprite.
- Recipes: none. The original launcher recipes need the unported weapon-part chain
  (`DESH.heavyBarrel()`, `WEAPONSTEEL.mechanism()`, `ANY_PLASTIC.grip()`, ...) plus advanced
  circuits; the rocket rounds come from the unported ammo press. All 12 items are creative-only.
- The rocket entity is a dedicated Forge `EntityType` instead of reusing the MK4 bullet entity;
  the flight/guidance/impact values are the MK4 values.
- Existing `EnumAmmo` total-count assertions in Guns2..Guns6 needed 43 -> 49 because the six
  rockets are appended to the original enum. That is the only edit to existing tests.

## Tests

12 new tests in `RocketsGameTests`: registration, launcher config table, rocket config table,
rocket consumption and spawning, acceleration/lifetime, all six impact lambdas, lock-on guidance,
crosshair guidance, trigger-pull lock-on acquisition, laser beam impact and NBT round-trips.

Command:

```
.\gradlew.bat build runGameTestServer --console=plain
```

`run/world` was deleted before the run.

## Result

653 tests total: 641 pre-existing + 12 new; all passed.

```
[19:12:01] [Server thread/INFO] [minecraft/GameTestServer]: ========= 653 GAME TESTS COMPLETE ======================
[19:12:01] [Server thread/INFO] [minecraft/GameTestServer]: All 653 required tests passed :)
[19:12:01] [Server thread/INFO] [minecraft/GameTestServer]: ====================================================
...
BUILD SUCCESSFUL in 3m 52s
```

The full captured tail is in `TEST_OUTPUT.txt`.
