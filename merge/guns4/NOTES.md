# Guns 4 — 5.56mm family (XFactory556mm)

Slice ported from `com/hbm/items/weapon/sedna/factory/XFactory556mm.java` onto the existing
Sedna port (`com.hbm.port.weapon`). All numbers are the original defaults; no value was invented.

## Files

### New
- `port-1.20.1/src/main/java/com/hbm/port/weapon/Guns4Registration.java`
- `port-1.20.1/src/main/java/com/hbm/port/weapon/Guns4GameTests.java`
- `port-1.20.1/src/main/resources/assets/hbm/models/item/gun_g3.json`
- `port-1.20.1/src/main/resources/assets/hbm/models/item/gun_g3_zebra.json`
- `port-1.20.1/src/main/resources/assets/hbm/models/item/gun_stg77.json`
- `port-1.20.1/src/main/resources/assets/hbm/models/item/ammo_r556_{sp,fmj,jhp,ap}.json`
- `port-1.20.1/src/main/resources/assets/hbm/textures/item/ammo_r556_{sp,fmj,jhp,ap}.png`
- `port-1.20.1/src/main/resources/assets/hbm/sounds/weapon/fire/assault.ogg`
- `port-1.20.1/src/main/resources/assets/hbm/sounds/weapon/fire/silenced.ogg`
- `merge/guns4/lang_<code>.json` for all 10 locales
- `merge/guns4/TEST_OUTPUT.txt`, `merge/guns4/build_full.log`, this file

### Modified
- `EnumAmmo.java` — appended `R556_SP`, `R556_FMJ`, `R556_JHP`, `R556_AP` after the 9mm constants so
  earlier ordinals stay stable.
- `BulletConfig.java` — added `clone()` (the original `BulletConfig.clone()` / `forceReRegister`
  semantics), used for the four incendiary variants.
- `Guns3Registration.java` — `register(IEventBus)` now chains `Guns4Registration.register(modBus)`,
  so `HbmPort.java` stays untouched. Chaining here (instead of `GunRegistration`) also keeps the
  `BulletConfig` registry ids of the B92/black-powder/9mm slices unshifted.
- `sounds.json` — added `weapon.fire.assault` and `weapon.fire.silenced` (the original
  `NTMSounds.GUN_ASSAULT_FIRE` / `GUN_RIFLE_SILENCER` values).
- `Guns2GameTests.java`, `Guns3GameTests.java` — the two shared `EnumAmmo.values().length`
  assertions changed from `30` to `34` because the enum grew; nothing else in those tests changed.

Not touched: `HbmPort.java`, `MaterialGameTests.java`, existing lang JSONs, all original sources.

## Guns

| item | original | quality | dura | draw | inspect | dmg | delay/dry | auto | hipfire | reload (begin/cycle/end) | jam | mag | offset (fwd/h/side) | sound | default ammo |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `gun_g3` | `ModItems.gun_g3` | A_SIDE | 3000 | 10 | 33 | 5.0 | 2 / 15 | yes | 0.025 | 50 / 50 / 0 | 47 | 30 (idx 0) | 1 / -0.15625 / -0.25 | `hbm:weapon.fire.assault` 1.0/1.0 | `R556_SP` ×30 |
| `gun_g3_zebra` | `gun_g3_zebra` | B_SIDE | 6000 | 10 | 33 | 7.5 | 2 / 15 | yes | 0.01 | 50 / 50 / 0 | 47 | 30 (idx 0) | 1 / -0.15625 / -0.25 | `hbm:weapon.fire.silenced` 1.0/1.0 | `R556_JHP` ×30 |
| `gun_stg77` | `gun_stg77` | A_SIDE | 3000 | 10 | 125 | 10.0 | 2 / 15 | yes | 0.025 | 46 / 46 / 0 | 0 | 30 (idx 0) | 1 / -0.15625 / -0.25 | `hbm:weapon.fire.assault` 1.0/1.0 | `R556_FMJ` ×30 |

G3 and StG 77 accept `R556_SP/FMJ/JHP/AP`; the Zebra accepts the four incendiary configs (same ammo
items, distinct bullet configs) exactly like the original `addConfigs(r556_inc_*)`.

Configured damage constants: `ASSAULT_RIFLE_DAMAGE = 5F` (`GUN_ASSAULT_RIFLE_DAMAGE` default; the
original `gun_g3` receiver used the same `5F` literal), `ZEBRA_DAMAGE = 7.5F`, `STG77_DAMAGE = 10F`.

## Ammo

| enum | item id | original lang entry | texture |
|---|---|---|---|
| `R556_SP` | `ammo_r556_sp` | 5.56mm Round (Soft Point) | `ammo_standard.r556_sp.png` → `ammo_r556_sp.png` |
| `R556_FMJ` | `ammo_r556_fmj` | 5.56mm Round (Full Metal Jacket) | `ammo_standard.r556_fmj.png` → `ammo_r556_fmj.png` |
| `R556_JHP` | `ammo_r556_jhp` | 5.56mm Round (Jacketed Hollow Point) | `ammo_standard.r556_jhp.png` → `ammo_r556_jhp.png` |
| `R556_AP` | `ammo_r556_ap` | 5.56mm Round (Armor Piercing) | `ammo_standard.r556_ap.png` → `ammo_r556_ap.png` |

Stack size 64, own item id (`item.hbm.ammo_r556_*`), legacy `item.ammo_standard.r556_*.name` key
kept in the lang fragments. `ItemAmmo` is reused unchanged.

## Bullet configs

| config | ammo | dmgMult | threshold negation | armor piercing | headshot | penetrates | falloff by pen | impact |
|---|---|---|---|---|---|---|---|---|
| `R556_SP` | `R556_SP` | 1.0 | 0 | 0 | 1.25 | no | yes | — |
| `R556_FMJ` | `R556_FMJ` | 0.8 | 4 | 0.1 | 1.25 | no | yes | — |
| `R556_JHP` | `R556_JHP` | 1.5 | 0 | -0.25 | 1.5 | no | yes | — |
| `R556_AP` | `R556_AP` | 1.25 | 10 | 0.15 | 1.25 | yes | no | — |
| `R556_INC_SP` | `R556_SP` | 1.0 | 0 | 0 | 1.25 | no | yes | PHOSPHORUS |
| `R556_INC_FMJ` | `R556_FMJ` | 0.8 | 4 | 0.1 | 1.25 | no | yes | PHOSPHORUS |
| `R556_INC_JHP` | `R556_JHP` | 1.5 | 0 | -0.25 | 1.5 | no | yes | PHOSPHORUS |
| `R556_INC_AP` | `R556_AP` | 1.25 | 10 | 0.15 | 1.25 | yes | no | PHOSPHORUS |

All eight keep the Sedna defaults the original did not override: velocity 10, lifetime 30,
gravity 0, one projectile, wear 1, knockback 0.1, ricochet angle 5°, two ricochets, no black powder.

## Deviations / not ported

1. **Recipes: creative-only.** The original gun recipes need Sedna parts that do not exist in the
   port (`WEAPONSTEEL`/`BIGMT` light barrel, light receiver, mechanism, wood/rubber grip and stock,
   hard plastic, and the `weapon_mod_special` scope for the StG 77). The 5.56 rounds are only made in
   the ammo press, which is not ported either. No recipe JSON was added.
2. **Presentation.** No 3D models/animation buses, recoil, crosshairs, smoke nodes, scope texture,
   weapon mods/name mutators (`gun_g3_a3`, `gun_g3_infiltrator`), casing particles or keybinds, in
   line with the earlier slices.
3. **Gun sprite.** The original 1.7.10 item assets contain no `gun_g3*`/`gun_stg77` sprite;
   `ItemGunBaseNT` set `hbm:gun_darter` for every gun, so all three item models use
   `hbm:item/gun_darter`. The four ammo textures do exist and were copied.
4. **Incendiary effect.** The original `INCENDIARY` lambda set `HbmLivingProps.phosphorus = 300`.
   The port has no phosphorus stat; it maps this to `ImpactEffect.PHOSPHORUS`, the same mapping the
   existing 12-gauge phosphorus shell uses (sets the target on fire for 15 s = 300 ticks).
5. **Sounds.** `NTMSounds` values are kept verbatim. `assault.ogg`/`silenced.ogg` existed in the
   original assets but not in the port, so they were copied and registered in `sounds.json`.
6. **Bullet config ids.** `Guns4Registration` is chained from `Guns3Registration.register` rather than
   `GunRegistration.register` so the ids of the previously ported configs do not shift.
7. **Lang.** Fragments were written to `merge/guns4/lang_<code>.json` (14 keys per locale: the
   `item.hbm.*` 1.20.1 key and the original `item.gun_*.name` / `item.ammo_standard.*.name` key).
   Missing translations fall back to en_US per key (`fr_fr`, `it_it`, `pl_pl` have no 5.56mm/G3
   entries in the original files).

## Tests

`Guns4GameTests` (9 tests):
- `guns4ItemsRegistered`
- `guns4GunConfigsMatchOriginal`
- `guns4BulletConfigsMatchOriginal`
- `guns4TriggerPullConsumesOneRoundAndSpawnsProjectile`
- `guns4AutoRefiresAndReleasedTriggerDoesNot`
- `guns4UsePathHonoursOriginalDelays`
- `guns4EmptyMagazineDoesNotFire`
- `guns4NbtRoundTrip`
- `guns4BulletHitsTargetForDamage`

Verification (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
...
========= 611 GAME TESTS COMPLETE ======================
All 611 required tests passed :)
...
BUILD SUCCESSFUL in 1m 25s
```

611 = the previous 602 plus the 9 new tests. Tail saved in `TEST_OUTPUT.txt`.
