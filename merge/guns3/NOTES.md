# Guns 3 – 9mm family (XFactory9mm)

Port of `com.hbm.items.weapon.sedna.factory.XFactory9mm` (4 guns, 4 rounds) and its
`GunFactory.EnumAmmo` constants onto the existing Sedna port framework in
`port-1.20.1`, Minecraft 1.20.1 / Forge 47.4.29.

Everything below was transferred from the original source; no value was invented.

## Guns

All four use `ItemGunStandard` with the shared `BulletMK4Entity` projectile
(`hbm:entity_bullet_mk4`, already registered by `Guns2Registration`). Muzzle offsets
are `(forward, height, side)`; the original wrote the height as `-0.0625 * 2.5` =
`-0.15625`.

| item id | quality | dura | draw | inspect | damage | fire delay | dry delay | auto | spread | reload begin/cycle/end | jam | mag | offset | default ammo |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `gun_greasegun` | A_SIDE | 3000 | 20 | 31 | 3 | 4 | 40 | yes | 0.015 | 60/60/0 | 55 | 30 (full, index 0) | 1 / -0.15625 / -0.25 | P9_SP x30 |
| `gun_lag` | A_SIDE | 1700 | 7 | 31 | 25 | 4 | 10 | no | 0.005 | 53/53/0 | 44 | 17 (full, index 0) | 1 / -0.15625 / -0.25 | P9_JHP x17 |
| `gun_uzi` | A_SIDE | 3000 | 15 | 31 | 3 | 2 | 25 | yes | 0.005 | 55/55/0 | 50 | 30 (full, index 0) | 1 / -0.15625 / -0.25 | P9_SP x30 |
| `gun_uzi_akimbo` | B_SIDE | 3000 | 15 | 31 | 3 | 2 | 25 | yes | 0.005 | 55/55/0 | 50 | 30 (full, index 0) | 1 / -0.15625 / +0.375 | P9_SP x60 |
| `gun_uzi_akimbo` config 1 | – | 3000 | 15 | 31 | 3 | 2 | 25 | yes | 0.005 | 55/55/0 | 50 | 30 (full, index 1) | 1 / -0.15625 / -0.375 | – |

Both akimbo configs set `spreadHipfire(0F)` like the original. Fire sounds:
`hbm:weapon.fire.greaseGun` (grease gun), `hbm:weapon.fire.pistol` (long pistol),
`hbm:weapon.fire.uzi` (uzi and akimbo), volume 1.0, pitch 1.0.

`ServerConfig` `ConfigWrapper`s are not part of the port, so their original defaults are
class constants in `Guns3Registration`: `GREASEGUN_DAMAGE = 3F`,
`LONG_PISTOL_DAMAGE = 25F`, `UZI_DAMAGE = 3F`, `UZI_AKIMBO_LEFT_DAMAGE = 3F`,
`UZI_AKIMBO_RIGHT_DAMAGE = 3F`.

## Ammo

The original packed these into `ammo_standard` metadata. The port gives each one a
separate item id, the original texture (copied from
`textures/items/ammo_standard.p9_*.png` to `textures/item/ammo_p9_*.png`) and the
original stack size of 64.

| enum | item id | original texture | lang key | name |
|---|---|---|---|---|
| `P9_SP` | `ammo_p9_sp` | `ammo_standard.p9_sp` | `item.ammo_standard.p9_sp.name` | 9mm Round (Soft Point) |
| `P9_FMJ` | `ammo_p9_fmj` | `ammo_standard.p9_fmj` | `item.ammo_standard.p9_fmj.name` | 9mm Round (Full Metal Jacket) |
| `P9_JHP` | `ammo_p9_jhp` | `ammo_standard.p9_jhp` | `item.ammo_standard.p9_jhp.name` | 9mm Round (Jacketed Hollow Point) |
| `P9_AP` | `ammo_p9_ap` | `ammo_standard.p9_ap` | `item.ammo_standard.p9_ap.name` | 9mm Round (Armor Piercing) |

Bullet configs (`BulletConfig`), all with velocity 10, lifetime 30, gravity 0,
1 projectile, knockback 0.1, self-damage delay 2, no impact special:

| config | damageMult | headshot | penetrates | falloff by pen | threshold negation | armor piercing |
|---|---|---|---|---|---|---|
| `P9_SP` | 1.0 | 1.25 (default) | no | yes | 0 | 0 |
| `P9_FMJ` | 0.8 | 1.25 (default) | no | yes | 2 | 0.1 |
| `P9_JHP` | 1.5 | 1.5 | no | yes | 0 | -0.25 |
| `P9_AP` | 1.25 | 1.25 (default) | yes | no | 5 | 0.15 |

Ricochet stays at the Sedna default angle 5 degrees / 2 ricochets for all four, exactly
as in the original where `setRicochetAngle` / `setRicochetCount` were not called.

## Registration

- `Guns3Registration` (new) owns 4 ammo items + 4 guns, appends them to
  `CreativeModeTabs.COMBAT`, and exposes `creativeItems()` for the tests.
- `Guns3Registration.register(modBus)` is chained from `GunRegistration.register`,
  which `HbmPort` already calls. `HbmPort.java` was not edited.
- `EnumAmmo` gained `P9_SP, P9_FMJ, P9_JHP, P9_AP` appended at the end, so earlier
  ordinals do not move. `Guns2GameTests.guns2ItemsAndEntityRegistered` had to change
  its expected enum size from 26 to 30 (the shared enum now covers both slices); its
  creative-item count of 38 is unchanged because the 9mm items belong to
  `Guns3Registration`.
- No new entity type: 9mm bullets are `BulletMK4Entity`, like every other Sedna gun in
  this port.
- `sounds.json` gained `weapon.fire.greasegun` and `weapon.fire.uzi`; the two ogg files
  were copied from the original mod. The port lower-cases sound ids before creating the
  `SoundEvent`, which is why the grease gun key is lower-case while the file keeps its
  original `greaseGun.ogg` name.

## Recipes

None ported; the whole slice is creative-only.

- Guns: the original crafting recipes need the gun-part item system
  (`STEEL.lightBarrel/lightReceiver/bolt/grip`, `DESH.lightBarrel/lightReceiver`,
  `GUNMETAL.mechanism`, `ANY_PLASTIC.stock/grip`, `WEAPONSTEEL.mechanism`,
  `ANY_RESISTANTALLOY.*`, and `gun_uzi` for the akimbo). None of these items or the
  ore-dictionary aliases exist in the port, so the recipes cannot be expressed.
- 9mm rounds: `WeaponRecipes` has no crafting-table recipe for them at all. The only
  original recipes are `AmmoPressRecipes` entries for the ammo press (a machine that is
  not ported), using lead/steel/copper/tungsten-steel, smokeless powder and small
  casings – also not ported.

This is the same policy as `Guns2Registration`: no recipe is invented from substitute
ingredients.

## Lang

`merge/guns3/lang_<code>.json` for `en_us, de_de, fr_fr, it_it, ja_jp, pl_pl, pt_br,
ru_ru, uk_ua, zh_cn`. Each file contains 16 keys: `item.hbm.gun_*` and
`item.gun_*.name` for the four guns, `item.hbm.ammo_p9_*` and
`item.ammo_standard.p9_*.name` for the four rounds. Values come from the matching
`src/main/resources/assets/hbm/lang/<code>.lang`; missing translations fall back to
en_US per key. Full original coverage: en_US, de_DE, ja_JP, pt_BR, ru_RU, uk_UA,
zh_CN. Partial: it_IT (only `item.gun_uzi.name`), pl_PL (only `item.gun_uzi.name`).
None: fr_FR.

These fragments are not merged into the existing lang JSONs (instruction), and the
weapon-mod variant names `item.gun_greasegun_m3.name` / `item.gun_uzi_richter.name`
are not included because the weapon-mod system is not ported.

## Deviations from the original

- No 3D models, animation buses, recoil, crosshairs, smoke nodes, muzzle flash, casing
  particles or keybinds. Guns use the original fallback sprite `hbm:item/gun_darter`
  that `ItemGunBaseNT` set for every gun before the 3D renderer replaced it.
- `XFactory9mm.LAMBDA_FIRE_LAG` (the inspect-timed 1000 damage self-shot easter egg)
  is not ported: there is no inspect action without the keybind/animation layer. The
  long pistol uses the standard fire path.
- Weapon mods and their name mutators (`gun_greasegun_m3`, `gun_uzi_richter`) are not
  ported, so those lang keys are omitted.
- The akimbo left config had no decider in the original (it was fired by the right
  config's `LAMBDA_SECOND_UZI` through the secondary-fire keybind). The port falls
  back to the standard decider for config 0; the secondary-fire keybind does not
  exist, so in practice only the right-click path on config 0 is reachable, exactly
  like the akimbo maresleg of the previous slice.
- `MagazineFullReload` is `MagazineStandard.full`; ammo bags, casing bags and the
  trenchmaster no-consume chance remain unported, one ammo item is one round.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `602 tests are now running!`, `All 602 required tests passed :)`,
`BUILD SUCCESSFUL in 1m 32s` (593 pre-existing tests + 9 new `Guns3GameTests`).
The tail is in `TEST_OUTPUT.txt` (progress bars elided); the raw UTF-16 log is
`gradle_full.log`.

New tests: item/ammo registration and stack sizes; the full config table (per gun and
per akimbo config); the 9mm bullet table; one-round trigger pulls spawning exactly one
correct projectile; auto refire vs. semi no-refire with the original delays; the
`use()` delay path; empty magazine (direct and dry-fire paths); NBT round-trip for both
akimbo magazines and a bullet; projectile impact damage (uzi 3 x JHP 1.5 = 4.5).

## Files

Added (port):

- `src/main/java/com/hbm/port/weapon/Guns3Registration.java`
- `src/main/java/com/hbm/port/weapon/Guns3GameTests.java`
- `src/main/resources/assets/hbm/models/item/ammo_p9_{sp,fmj,jhp,ap}.json`
- `src/main/resources/assets/hbm/models/item/gun_{greasegun,lag,uzi,uzi_akimbo}.json`
- `src/main/resources/assets/hbm/textures/item/ammo_p9_{sp,fmj,jhp,ap}.png`
- `src/main/resources/assets/hbm/sounds/weapon/fire/{greaseGun,uzi}.ogg`

Modified (port):

- `src/main/java/com/hbm/port/weapon/EnumAmmo.java` (4 constants + javadoc)
- `src/main/java/com/hbm/port/weapon/GunRegistration.java` (chain call)
- `src/main/java/com/hbm/port/weapon/Guns2GameTests.java` (enum size 26 -> 30)
- `src/main/resources/assets/hbm/sounds.json` (two sound events)

Generated (merge):

- `merge/guns3/lang_*.json` (10 locales)
- `merge/guns3/TEST_OUTPUT.txt`
- `merge/guns3/gradle_full.log`
- `merge/guns3/NOTES.md`
