# Gun framework + B92 — port notes

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-guns`
Port: `port-1.20.1` (Forge 47.4.29, MC 1.20.1, Java 17)
Original: `src\main\java\com\hbm` (1.7.10)

## What the original actually is

`GunB92` is **not** a Sedna weapon. It is a pre-Sedna `Item` that implements a bow-style
charge/release cycle and spawns `EntityB92Beam`, a copy of the vanilla arrow entity. The Sedna
framework (`ItemGunBaseNT`, `GunConfig`, `Receiver`, `BulletConfig`, magazines) is a separate,
newer system used by the other guns. The task therefore produced two things:

1. a compact port of the Sedna data model and state machine (`com.hbm.port.weapon`), and
2. the B92 implemented on that framework **without changing its original mechanics** — the beam
   count, charge timing, divergence and damage values are the legacy ones.

## Files

New (all in `port-1.20.1/src/main/java/com/hbm/port/weapon/`):

| file | role |
| --- | --- |
| `BulletConfig.java` | bullet stats + id registry (original `sedna.BulletConfig`) |
| `GunConfig.java` | receivers, durability, draw, press/release/decider lambdas |
| `Receiver.java` | damage, delays, spread, magazine, reload, fire sound |
| `IMagazine.java` / `MagazineEnergy.java` | magazine contract + 0..10 energy store on NBT key `energy` |
| `ItemGunBase.java` | original `ItemGunBaseNT`: NBT keys, `GunState`, decider, use/reload/fire path, tooltip |
| `ItemGunB92.java` | original `GunB92`: charge loop, draw/release, beams, tooltip, +3.5 attack damage |
| `GunB92CellItem.java` | original `GunB92Cell`: drains the gun into a 25 charge cell |
| `B92BeamEntity.java` | original `EntityB92Beam`: flight, hit, damage |
| `GunRegistration.java` | items, entity type, creative tab, bullet/gun configs |
| `GunHudOverlay.java` | client charge bar (replaces the missing weapon-model animation) |
| `GunGameTests.java` | 12 game tests |

Resources:

* `assets/hbm/textures/item/gun_b92.png` (from `textures/items/gun_b92.png`)
* `assets/hbm/textures/item/gun_b92_ammo.png` (from `textures/items/gun_b92_ammo_alt.png`)
* `assets/hbm/models/item/gun_b92.json`, `gun_b92_ammo.json`
* `assets/hbm/sounds/weapon/b92Reload.ogg`, `sparkShoot1..3.ogg`; `sounds.json` entries
  `weapon.b92reload` and `weapon.sparkshoot` (lower-cased: 1.20.1 resource locations reject the
  original `b92Reload` / `sparkShoot` capitals)

Modified: `com/hbm/port/material/tool/ToolRegistration.java` — one import and one call,
`GunRegistration.register(modBus)`. `HbmPort.java` is untouched, so this is the same chaining
pattern `MedicalRegistration` and `WeldedPlateRegistration` use. Creative tab: `COMBAT`
(1.20.1 has no HBM weapon tab).

`merge/guns/lang_<locale>.json` holds the 10 locale fragments. Existing lang files were not
edited, so the fragments still have to be merged for the names and the `gui.weapon.*` tooltip
labels to resolve in game.

## B92 values (all from the original)

| property | value | source |
| --- | --- | --- |
| item id / name key | `hbm:gun_b92` / `item.hbm.gun_b92` | `ModItems` |
| stack size | 1 | `GunB92` ctor |
| rarity | uncommon | `GunB92.getRarity` |
| enchantability | 1 | `GunB92.getItemEnchantability` |
| attack damage | +3.5 main hand | `GunB92.getItemAttributeModifiers` |
| damage per beam | 16 .. 28 | `GunB92.dmgMin` / `dmgMax` |
| charges (magazine) | 0 .. 10 | `getPower` / `if(getPower > 10)` |
| charge gain | +1 at charge-animation tick 15 | `onUpdate` |
| charge cycle | 30 ticks (`animation` 1..30, then 0) | `onUpdate` |
| minimum draw | 10 ticks | `onPlayerStoppedUsing` |
| beams per shot | one per stored charge | `for(i < getPower)` |
| per-beam divergence | `gaussian * min(i * 0.2, 1)` on each axis, i > 0 | `onPlayerStoppedUsing` |
| velocity | 4.5 blocks/tick (`3.0F * 1.5F`) | `EntityB92Beam` ctor + `setThrowableHeading` |
| inaccuracy | 1.0 (0.0075 gaussian per axis, pre-scale) | `setThrowableHeading` |
| gravity / lifetime / size | 0 / 100 ticks / 0.5 | `EntityB92Beam` |
| muzzle offset | side 0.16, height eye − 0.1 | `EntityB92Beam` ctor |
| fire sound | `hbm:weapon.sparkShoot`, 5.0 / 1.0 | `onPlayerStoppedUsing` |
| charge sound | `hbm:weapon.b92Reload`, 2.0 / 0.9 | `onUpdate` |
| cell id / name key | `hbm:gun_b92_ammo` / `item.hbm.gun_b92_ammo` | `ModItems` |
| cell stack size | 1 | `ModItems` |
| cell capacity | 25 | `GunB92Cell` |
| cell transfer | 1 per inventory tick from a gun with `power > 1` | `GunB92Cell.onUpdate` |
| cell full flag | damage value 1 at 25 | `stack.setItemDamage(1)` |

## Deviations and omissions

* **Nuclear blasts omitted.** The original beam calls
  `EntityNukeExplosionMK3.statFacFleija(world, x, y, z, 10)` plus a rainbow cloud on every impact,
  and the overload at eleven charges calls the same at radius 50. Those entity types and the
  nuclear explosion system are not in the port. The beam therefore applies its declared 16..28
  damage directly on an entity hit and discards on a block hit; the overcharge still resets the gun
  to zero charges, but without the blast. This is the largest behavioural deviation.
* **No keybind layer.** The original Sedna guns read `HbmKeybinds` (LMB/RMB/reload/aim). Since
  `HbmPort` must not be edited and no client input registry is in the port, the framework exposes
  a keybind-free `use()` path (right click fires, sneak + right click reloads) and the B92 uses its
  original bow-style `use`/`releaseUsing` path, which needs no keybind either. The generic path is
  semi-automatic only: without a client input layer there is no held-button state, so
  `refireOnHold` can never trigger. There is no aiming/scope rendering, no recoil camera kick, no
  inspect, no jam animation and no Sedna HUD component rendering.
* **No custom renderer or model.** `ModelB92`/`ItemRenderGunAnim` are replaced by the original
  16×16 item sprite and a client particle trail (`ELECTRIC_SPARK`) along the beam; the original
  blue plasma beam renderer is not ported.
* **HUD added.** The original B92 had no HUD; its charge was only visible through the weapon model
  rotation. Because that model animation is omitted, `GunHudOverlay` draws a charge bar and counter
  while the gun or cell is held. The tooltip also gained `Charge: n / 10` and `Damage: 16 - 28`
  lines and keeps all original flavour lines and `[LEGENDARY WEAPON]`. The `polaroidID` variants of
  the first line are collapsed to the default text.
* **Durability.** `GunB92` called `damageItem(1, player)` while having no max damage value, so the
  call was a no-op. The port keeps the gun at 0 durability and 0 wear; the framework supports
  wear/condition for future guns.
* **Cell semantics.** The original cell does **not** feed the gun: it drains the gun. Firing
  consumes the gun's `energy`, never the cell. The port keeps that direction. The cell's passive
  drain runs server-side only (the original ran on both sides); its NBT is synced by the inventory
  container.
* **Recipes skipped.** `gun_b92` needs `plate_dineutronium`, a `STAR` ingot, a bismoid circuit and
  `gun_lasrifle`; none of those exist in the port. `gun_b92_ammo` needs a `STAR` ingot and
  `powder_spark_mix`; neither exists. Both items are creative-only.
* **Weapon mods, casings, ricochet, lock-on, smoke nodes, animations, protective-item hooks** are
  not ported; the B92 uses none of them.
* **Sounds** were added to `sounds.json` under lower-case ids; the ogg files are the originals.

## Tests

`GunGameTests` (12 tests, `@GameTestHolder("hbm")`, `@PrefixGameTestTemplate(false)`,
`template = "empty"`):

1. `itemsAndEntityRegistered` — ids, translation keys, stack sizes, rarity, entity type/hitbox
2. `b92ConfigMatchesOriginal` — 16..28 damage, 4.5 velocity, 1.0 inaccuracy, 100 ticks, 0 gravity,
   0..10 magazine, charge constants, cell 25
3. `chargeLoopAddsOneChargePerCycle` — +1 at animation tick 15, one charge per 30 tick cycle
4. `overchargeResetsToZero` — the eleventh charge resets to 0
5. `firingConsumesChargeAndSpawnsBeams` — 3 charges → 3 beams, energy 0, animation restart,
   16..28 damage, first beam 4.5 blocks/tick
6. `shortDrawAndNoChargeDoNotFire` — a 9 tick draw and an empty gun do nothing
7. `genericFirePathUsesMagazineAndWear` — the framework receiver consumes exactly one charge
8. `beamHitsTargetForConfigDamage` — a 20 damage beam removes 20 health from a cow
9. `damageRollStaysInOriginalRange` — 500 rolls stay inside 16..28
10. `gunAndBeamNbtRoundTrip` — every gun key and the beam's bullet/damage/life through NBT
11. `cellTransfersChargeAndFlagsFull` — drain stops at one gun charge, full cell has damage 1
12. `reloadAndCooldownStateMachine` — reload fills to 10, reload end → drawing → idle, cooldown → idle

## Verification

From `port-1.20.1`, with `run/world` deleted:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (`merge/guns/TEST_OUTPUT.txt`):

```
========= 582 GAME TESTS COMPLETE ======================
All 582 required tests passed :)
====================================================
BUILD SUCCESSFUL in 1m 14s
```

570 pre-existing tests + 12 new ones. Nothing was committed.
