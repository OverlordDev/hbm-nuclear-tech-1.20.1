# Guns5 — 7.62mm family (`XFactory762mm`) port notes

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-guns5`
Project: `port-1.20.1` (Minecraft 1.20.1 / Forge 47.4.29, Java 17)
Original source: `src/main/java/com/hbm/items/weapon/sedna/factory/XFactory762mm.java`,
`GunFactory.EnumAmmo`, `WeaponRecipes`, `AmmoPressRecipes`, `lang/en_US.lang`.

## What was ported

The 7.62mm-chambered guns of `XFactory762mm` and all six `R762_*` ammunition entries:

| Item id | Original field | Quality | Durability | Draw | Inspect | Damage | Fire delay | Dry delay | Auto | Spread | Reload (begin/cycle/end) | Jam | Magazine | Muzzle offset (fwd/height/side) | Sound | Default ammo |
|---|---|---|---|---|---|---:|---:|---|---:|---|---:|---|---|---|---|---|
| `gun_carbine` | `gun_carbine` | A_SIDE | 3000 | 10 | 31 | 15 | 5 | 15 | no | 0.0 | 30 / 0 / 15 | 60 | `MagazineFullReload` 14 | 1 / -0.15625 / -0.25 | `hbm:weapon.fire.blackPowder` 1.0/1.0 | `R762_SP` ×14 |
| `gun_minigun` | `gun_minigun` | A_SIDE | 50000 | 20 | 20 | 6 | 1 | 15 | yes | 0.01 | 0 / 0 / 0 | 0 | `MagazineBelt` | 1 / -0.15625 / -0.25 | `hbm:weapon.calShoot` 1.0/1.0 | `R762_FMJ` ×30 |
| `gun_minigun_dual` config 0 | left receiver | DEBUG | 50000 | 20 | 20 | 6 | 1 | 15 | yes | 0.01 | 0 / 0 / 0 | 0 | `MagazineBelt` | 1 / -0.15625 / +0.25 | `hbm:weapon.calShoot` 1.0/1.0 | `R762_SP` ×50 |
| `gun_minigun_dual` config 1 | right receiver | DEBUG | 50000 | 20 | 20 | 6 | 1 | 15 | yes | 0.01 | 0 / 0 / 0 | 0 | `MagazineBelt` | 1 / -0.15625 / -0.25 | `hbm:weapon.calShoot` 1.0/1.0 | — |
| `gun_mas36` | `gun_mas36` ("South Star") | LEGENDARY | 5000 | 20 | 31 | 30 | 25 | 25 | no | 0.0 | 43 / 43 / 0 | 43 | `MagazineFullReload` 7 | 1 / -0.09375 / -0.25 | `hbm:weapon.fire.rifleHeavy` 1.0/1.0 | `R762_AP` ×14 |

Ammunition (all stack to 64, one item id per original metadata entry):

| Enum | Item id | Original texture | Damage mult | Wear | Penetrates | Falloff by pen | Headshot | Ricochet angle/count | Threshold negation | Armor piercing | Impact |
|---|---|---|---:|---:|---|---|---:|---|---:|---:|---|
| `R762_SP` | `ammo_r762_sp` | `ammo_standard.r762_sp.png` | 1.0 | 1 | no | yes | 1.25 | 5 / 2 | 0 | 0 | — |
| `R762_FMJ` | `ammo_r762_fmj` | `ammo_standard.r762_fmj.png` | 0.8 | 1 | no | yes | 1.25 | 5 / 2 | 5 | 0.1 | — |
| `R762_JHP` | `ammo_r762_jhp` | `ammo_standard.r762_jhp.png` | 1.5 | 1 | no | yes | 1.5 | 5 / 2 | 0 | -0.25 | — |
| `R762_AP` | `ammo_r762_ap` | `ammo_standard.r762_ap.png` | 1.25 | 1 | yes | no | 1.25 | 5 / 2 | 12.5 | 0.15 | — |
| `R762_DU` | `ammo_r762_du` | `ammo_standard.r762_du.png` | 1.5 | 1 | yes | no | 1.25 | 5 / 2 | 15 | 0.25 | — |
| `R762_HE` | `ammo_r762_he` | `ammo_standard.r762_he.png` | 1.75 | 3 | no | yes | 1.25 | 5 / 2 | 0 | 0 | `LAMBDA_TINY_EXPLODE` (radius 1.5) |

All six are accepted by every gun's magazine, in the original order
`sp, fmj, jhp, ap, du, he`.

## Registration

- `Guns5Registration` (new) owns the six ammo items, four guns, bullet configs, gun configs and
  the right-barrel decider. `EnumAmmo` got six appended constants (`R762_SP` … `R762_HE`) so no
  existing ordinal moved.
- `Guns4Registration.register(IEventBus)` now ends with `Guns5Registration.register(modBus)`.
  `HbmPort.java` was not edited (it already calls `Guns4Registration.register`).
- Creative tab: `CreativeModeTabs.COMBAT`, ammo first, then guns (10 items).
- `ItemAmmo` is reused unchanged; the six items are plain `ammo_<id>` ids with `item.hbm.ammo_<id>`
  description ids and the original `item.ammo_standard.<id>.name` lang keys in the merge fragments.

## Framework additions

- `MagazineBelt` (new, package `com.hbm.port.weapon`): port of the original belt magazine. It has
  capacity 0, never reloads, counts matching rounds across the player's 36 main inventory slots,
  consumes them directly on fire, and caches the original `magtype` NBT key. This is what the
  minigun and both dual-minigun configs use.
- `BulletConfig.ImpactEffect.TINY_EXPLODE`: appended enum value for
  `XFactory762mm.LAMBDA_TINY_EXPLODE`. `BulletMK4Entity` now takes a radius and uses 1.5 for this
  effect (2.0 stays for the 12 gauge explosive shell).

## Deviations (documented, no invented values)

1. **`gun_minigun_lacunae` and `gun_minigun_hell` are not registered.** Both live in
   `XFactory762mm` but neither fires 7.62mm ammunition: `lacunae` is a capacitor laser minigun
   (`EnumAmmo.CAPACITOR*` + beam projectile, outside this slice's ammo and projectile scope) and
   `hell` fires `nugget_lead` pellets. Their damage wrappers
   (`GUN_LACUNAE_DAMAGE = 12F`, `GUN_MINIGUN_HELL_DAMAGE = 25F`) and the bayonet wrappers
   (`GUN_CARBINE_BAYONET_DAMAGE = 15F`, `GUN_SOUTH_STAR_BAYONET_DAMAGE = 15F`) are therefore not
   used; the ported wrappers are plain constants holding the original defaults because the port
   has no `ServerConfig`/`ConfigWrapper`.
2. **No 3D/animation/recoil/keybind layer.** As in Guns2/3/4, animation buses, recoil lambdas,
   crosshairs, smoke nodes, scopes, weapon mods (including the carbine/MAS 36 bayonet mods),
   keybind input, casing particles and name mutators are not ported. `reloadSequential(true)` and
   the crosshair enum values have no port counterpart and are not stored. Guns use the original
   fallback sprite `gun_darter`.
3. **Dual minigun right barrel.** Both configs are registered with the original offsets and the
   original `LAMBDA_SECOND_MINIGUN` behaviour (`getSecondary` + mode 0). Because the secondary
   keybind is not ported, only config 0 is reachable through `use()`; config 1 waits for the
   original `mouse2_1` NBT flag.
4. **Casings.** The original casing types (`SMALL`, `SMALL_STEEL`, brass/44 colours) and the spent
   casing particles are not represented; the port has no casing system. No gameplay value depends
   on them.
5. **Armor model.** `armorThresholdNegation` and `armorPiercingPercent` are stored exactly but have
   no effect, because 1.7.10's damage-resistance handler does not exist in the port (same as all
   earlier gun slices). Penetration, damage falloff, headshot and ricochet are live.
6. **Tiny explosion.** `Lego.tinyExplode` used `ExplosionVNT` with entity processors and no terrain
   damage. The port triggers a vanilla `Level.explode(..., 1.5F, NONE)` at the hit point, which
   keeps the 1.5 block radius and no block damage but uses vanilla entity damage/knockback.
7. **Recipes.** None. The original gun recipes need the weapon-part chain (`DESH.lightBarrel()`,
   `GUNMETAL.mechanism()`, `WEAPONSTEEL`, `WOOD.grip()`, `ModItems.motor_desh`, …) and the 7.62mm
   rounds are made in the ammo press (`AmmoPressRecipes`), neither of which is in the port. All ten
   items are creative-only.
8. **Existing test edit.** The three earlier slice tests asserted `EnumAmmo.values().length == 34`;
   with the six appended 7.62mm constants that expectation is now 40. Only that number and its
   message were changed in `Guns2GameTests`, `Guns3GameTests` and `Guns4GameTests`. No other
   existing test was touched. `MaterialGameTests.java`, `HbmPort.java`, existing lang JSONs and all
   original sources are untouched.
9. **Lang.** Per instruction, the new keys are only in `merge/guns5/lang_<code>.json`; the existing
   `src/main/resources/assets/hbm/lang/*.json` were not edited. Each locale fragment contains all
   20 keys; `fr_fr`, `it_it` and `pl_pl` (and the missing `ja_jp`/`pt_br`/`ru_ru`/`uk_ua`/`zh_cn`
   entries) fall back to the original en_US value, as required.

## Assets

- Textures copied byte-for-byte from `src/main/resources/assets/hbm/textures/items/ammo_standard.r762_*.png`
  to `port-1.20.1/src/main/resources/assets/hbm/textures/item/ammo_r762_*.png`.
- Item models added: six `ammo_r762_*.json` (generated, own texture) and four gun models
  (`gun_carbine`, `gun_minigun`, `gun_minigun_dual`, `gun_mas36`) pointing at `hbm:item/gun_darter`.

## Tests

Command (from `port-1.20.1`, `run` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `BUILD SUCCESSFUL`, 620/620 game tests passed (611 pre-existing + 9 new). Exact lines:

```
[16:58:18] [Server thread/INFO] [minecraft/GameTestServer]: 620 tests are now running!
[16:58:48] [Server thread/INFO] [minecraft/GameTestServer]: ========= 620 GAME TESTS COMPLETE ======================
[16:58:48] [Server thread/INFO] [minecraft/GameTestServer]: All 620 required tests passed :)
```

`merge/guns5/TEST_OUTPUT.txt` holds the filtered tail of that run (the progress-bar lines are
removed); `merge/guns5/full_test_run.log` holds the full UTF-8 log.

New tests in `Guns5GameTests`:

- `guns5ItemsRegistered` — 40 ammo enum entries, 10 creative items, ids, description ids, stack
  sizes, `ItemAmmo` types, gun qualities.
- `guns5GunConfigsMatchOriginal` — every value of the table above, including belt vs full-reload
  semantics, accepted rounds, empty-magazine defaults and muzzle offsets.
- `guns5BulletConfigsMatchOriginal` — all six bullet configs and their registry membership.
- `guns5TriggerPullConsumesOneRoundAndSpawnsProjectile` — one round consumed, one `BulletMK4Entity`
  spawned at the original speed for every gun/config (belt guns feed from the inventory).
- `guns5AutoAndSemiRespectOriginalDelays` — miniguns/dual miniguns refire on hold with the 1 tick
  delay; carbine and MAS 36 do not refire after release.
- `guns5BeltReadsAndConsumesFromInventory` — belt counts, type switch between AP and FMJ stacks,
  empty-inventory stop, no reload.
- `guns5EmptyGunsDoNotFire` — empty magazine/inventory produces no projectile; dry-fire states use
  the original 15/25 tick delays.
- `guns5NbtRoundTrip` — gun state, wear, mode, magazine type/amount and bullet config NBT.
- `guns5BulletHitsTargetForDamage` — real cow impact for 30 × 1.5 = 45 damage with `R762_JHP`.

## Files

New:
- `src/main/java/com/hbm/port/weapon/Guns5Registration.java`
- `src/main/java/com/hbm/port/weapon/Guns5GameTests.java`
- `src/main/java/com/hbm/port/weapon/MagazineBelt.java`
- `src/main/resources/assets/hbm/models/item/ammo_r762_{sp,fmj,jhp,ap,du,he}.json`
- `src/main/resources/assets/hbm/models/item/gun_{carbine,minigun,minigun_dual,mas36}.json`
- `src/main/resources/assets/hbm/textures/item/ammo_r762_{sp,fmj,jhp,ap,du,he}.png`
- `merge/guns5/lang_{en_us,de_de,fr_fr,it_it,ja_jp,pl_pl,pt_br,ru_ru,uk_ua,zh_cn}.json`
- `merge/guns5/TEST_OUTPUT.txt`, `merge/guns5/full_test_run.log`, `merge/guns5/NOTES.md`

Modified:
- `src/main/java/com/hbm/port/weapon/EnumAmmo.java` (six appended constants, javadoc)
- `src/main/java/com/hbm/port/weapon/BulletConfig.java` (`TINY_EXPLODE`)
- `src/main/java/com/hbm/port/weapon/BulletMK4Entity.java` (radius-aware explosion)
- `src/main/java/com/hbm/port/weapon/Guns4Registration.java` (registers the 7.62mm slice)
- `src/main/java/com/hbm/port/weapon/Guns2GameTests.java`, `Guns3GameTests.java`,
  `Guns4GameTests.java` (ammo enum count 34 → 40 only)

Nothing was committed.
