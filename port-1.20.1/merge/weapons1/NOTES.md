# Weapons1 - Sedna firearms, ammunition and related items (`weapons1`) - 1.7.10 -> 1.20.1 / Forge 47.4.29

Package: `com.hbm.port.weapon.sedna2`.

Original sources: `com.hbm.items.weapon.sedna.factory.{GunFactory,XFactory10ga,XFactory12ga,XFactory22lr,XFactory357,XFactory35800,XFactory40mm,XFactory44,XFactory45,XFactory50,XFactory762mm,XFactoryTool,XFactoryFlamer,XFactoryDrill,XFactoryEnergy}`,
`com.hbm.items.weapon.sedna.impl.{ItemGunDrill,ItemGunChemthrower,ItemGunCounter,ItemGunChargeThrower}`,
`com.hbm.items.weapon.sedna.{GunConfig,Receiver,BulletConfig,EnumAmmo,EnumAmmoSecret}`,
the corresponding `mags/Magazine*` classes, `com.hbm.crafting.WeaponRecipes`,
`com.hbm.items.ModItems`, the ten original `assets/hbm/lang/*.lang` files and the original
models/textures. Original sources are in `wt-weapons1/src` and were not edited.

## Merge steps

1. Copy the new package `src/main/java/com/hbm/port/weapon/sedna2/` and the modified
   framework files listed below into the merged port.
2. No `HbmPort.java` edit is required. `Weapons1Registration` has a guarded
   `register(IEventBus)` method and its own `@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)`
   listener `onConstruct(FMLConstructModEvent)` which calls it once. If the merge prefers an
   explicit call, call `Weapons1Registration.register(modBus)` from the mod constructor; the
   `registered` guard keeps that idempotent.
3. Merge the ten language fragments `merge/weapons1/lang_<code>.json` into
   `src/main/resources/assets/hbm/lang/<code>.json` (65 new keys per locale; existing locale
   JSONs are not edited by this slice). The fragments contain only the new item keys.
4. Copy the new assets (`models/weapons/*.obj`, `textures/models/weapons/*.png`,
   `textures/item/*.png`, `models/item/*.json`) and the 16 recipe JSONs. No existing asset,
   recipe, blockstate, tag or datapack file was overwritten except the new recipe files.

Files added:

- `weapon/sedna2/Weapons1Registration.java` - 65 item registrations, creative-tab list, all
  new bullet configs, all 29 gun configs, guarded registration.
- `weapon/sedna2/ItemGunCounter.java` - `ItemGunBaseNT` subclass: display name is the
  `stattrack` score, `tickUp` increments it.
- `weapon/sedna2/ItemGunChargeThrower.java` - charge thrower: records the fired
  `CT_HOOK` projectile id in `lasthook`, clears it while reloading.
- `weapon/sedna2/ItemGunChemthrower.java` - 3000 mB `MagazineFluid`, `IFillableItem` helpers
  (50 mB transfer, type locked when non-empty), 3 mB + 1 wear per shot, can-fire at >= 3 mB.
- `weapon/sedna2/ItemGunDrill.java` - 4000 mB `MagazineLiquidEngine`, `IFillableItem` helpers,
  10 mB per use, 3x3x3 block break on block hit (single block while sneaking), 10 damage to
  living entities.
- `weapon/sedna2/MagazineFluid.java`, `weapon/sedna2/MagazineLiquidEngine.java`.
- `weapon/sedna2/Weapons1GameTests.java` - 10 GameTests, batch `weapons1`.

Framework files modified:

- `weapon/EnumAmmo.java` - 37 appended constants (31 missing original `EnumAmmo` + 6 original
  `EnumAmmoSecret`), total 73 -> 110; original ids/lang keys/textures/stack sizes preserved.
- `weapon/BulletConfig.java` - data fields `ammoId`, `airdrop`, `shredderSubmunition`,
  impact effects `G40_*`, `BMG50_HE`, `CT_*`, `EQUESTRIAN_*`, `FIREEXT_*`, `TINY_EXPLODE`,
  `BLACK` beam impact, damage classes `PLASMA`/`MICROWAVE`/`OTHER`, `setAmmoId`/`setAirdrop`/
  `setShredder` and clone support.
- `weapon/Receiver.java` - `dryfireAfterAuto`, `nowear`, reload pre/post durations, recoil
  gaussian storage, lock-on optional/required, offset accessors.
- `weapon/GunConfig.java` - `inspectCancel`, `crosshair`, `thermalSights`,
  `reloadSequential`, `reloadChangeType`, `scopeTexture`.
- `weapon/ItemGunBase.java` - custom `fireReceiver` path for magazine configs without a
  `BulletConfig` (chemthrower/drill lambdas), NOWEAR fire, dryfire-after-auto, reload-on-empty,
  wear/ammo rules, crop hook, projectile spawn hook.
- `weapon/ItemGunStandard.java` - beam/bullet/rocket projectile selection, offsets, owner.
- `weapon/MagazineStandard.java` - `acceptedConfigs()` accessor for exact tests.
- `weapon/BulletMK4Entity.java` - new impact effects, extinguisher extinguish, BLACK beam
  impact, CT_HOOK stuck-in-block tracking (`lasthook` is read from the entity).
- `weapon/BeamBulletEntity.java` - BLACK beam impact and shredder submunition spawning.
- `weapon/LingeringFireEntity.java` - `TYPE_BLACK`.
- `weapon/RefuelerEntity.java` - fills chemthrower/drill.
- `machine/turret/TurretAmmo.java`, `machine/turret/TurretRegistration.java` - the five
  existing BMG50 items become canonical `ItemAmmo` instances driven by `EnumAmmo.BMG50_*`.
- `client/items1/GunSpec.java`, `GunSpecs.java`, `ItemObjRenderer.java` - 29 new render specs
  (44 -> 73) and the `FIREEXT` alternate-texture branch.
- `machine/ammopress/AmmoPressRecipes.java` - complete 92-row original table, item/NBT-aware
  ingredients, fluid-tank NBT matching for the 6 fluid-dict rows.
- `block/crate/CrateLoot.java`, `world/loot/LootGenerator.java` - comments updated; code was
  already dynamic and now resolves the restored weapons/ammo/equine rounds/G26 flare rounds.

Tests modified: `Guns2GameTests` .. `Guns8GameTests` and `RocketsGameTests` (expected
registers/config counts), `ClientItems1GameTests` (44 -> 73 specs), `AmmoPressGameTests`
(13 -> 92 recipes and new exact rows), `Loot2GameTests` (73 -> 110 EnumAmmo, RED crate pool
13 resolved entries, lang fragment checks), `World1GameTests` (flare-gun loot layout now
resolves gun + G26 rounds), `Jungle2GameTests` (corrupted configs 1 -> 3, aberrator exists),
`RecipeUnblock1GameTests` (stamps `stamp_9`, `stamp_50`, `stamp_desh_9`, `stamp_desh_50`
are restored, removed from still-blocked absence list). `MaterialGameTests`,
`HbmPort.java`, existing locale JSONs and original sources were not edited.

## Exact gun configs (29 registered guns)

All stats, receiver fields, reload durations, spread, recoil, magazine type/capacity, sounds,
fire modes, wear and bullet configs are asserted against original values in
`weapons1GunConfigsExact` / `weapons1BulletConfigsExact`.

| Gun | Class | Quality | Default ammo | Default count | Durability | Receiver(s) |
|---|---|---|---|---:|---:|---|
| `gun_debug` | ItemGunStandard | DEBUG | null | 0 | 600 | 10 dmg / delay 14 / mag 12 (full); 5 dmg / delay 14 / mag 12 (full) |
| `gun_henry_counter` | ItemGunCounter | CORRUPTED | null | 0 | 30000 | 50 dmg / delay 20 / mag 14 (single), rebar |
| `gun_flaregun` | ItemGunStandard | A_SIDE | G26_FLARE | 3 | 100 | 15 dmg / delay 20 / mag 1 (single) |
| `gun_am180` | ItemGunStandard | A_SIDE | P22_SP | 35 | 4425 | 2 dmg / delay 1 / mag 177 (full) |
| `gun_liberator` | ItemGunStandard | A_SIDE | G12 | 12 | 200 | 16 dmg / delay 20 / mag 4 (single), 4-round burst |
| `gun_congolake` | ItemGunStandard | A_SIDE | G40_HE | 8 | 400 | 20 dmg / delay 24 / mag 4 (single) |
| `gun_spas12` | ItemGunStandard | A_SIDE | G12 | 16 | 600 | 32 dmg / delay 20 / mag 8 (single), reloadChangeType |
| `gun_star_f` | ItemGunStandard | A_SIDE | P22_SP | 15 | 375 | 12.5 dmg / delay 5 / mag 15 (full) |
| `gun_star_f_akimbo` | ItemGunStandard | B_SIDE | P22_SP | 30 | 375 | 12.5 dmg / delay 5 / mag 15 (full), 2 configs (side +/-0.25, mags 0/1) |
| `gun_mk108` | ItemGunStandard | A_SIDE | G40_HE | 50 | 5000 | 25 dmg / delay 10 / mag 30 (full) |
| `gun_chemthrower` | ItemGunChemthrower | A_SIDE | null | 0 | 90000 | 0 dmg / delay 1 / fluid 3000 mB, 3 mB per shot |
| `gun_amat` | ItemGunStandard | A_SIDE | BMG50_SP | 7 | 350 | 30 dmg / delay 25 / mag 7 (full), scope_amat |
| `gun_amat_subtlety` | ItemGunStandard | LEGENDARY | BMG50_JHP | 7 | 1000 | 50 dmg / delay 25 / mag 7 (full), scope_amat |
| `gun_amat_penance` | ItemGunStandard | LEGENDARY | BMG50_JHP | 7 | 5000 | 45 dmg / delay 25 / mag 7 (full), scope_penance |
| `gun_m2` | ItemGunStandard | A_SIDE | BMG50_FMJ | 25 | 3000 | 7.5 dmg / delay 2 / belt, 6 BMG50 rounds |
| `gun_autoshotgun` | ItemGunStandard | A_SIDE | G12 | 20 | 2000 | 48 dmg / delay 10 / mag 20 (full) |
| `gun_autoshotgun_shredder` | ItemGunStandard | B_SIDE | G12 | 20 | 2000 | 50 dmg / delay 10 / belt (7 shredder configs) |
| `gun_autoshotgun_sexy` | ItemGunStandard | LEGENDARY | G12_MAGNUM | 50 | 5000 | 64 dmg / delay 4 / mag 100 (full), equestrian BJ first |
| `gun_autoshotgun_heretic` | ItemGunStandard | DEBUG | G10 | 50 | 0 | 100 dmg / delay 3 / mag 250 (full), nowear |
| `gun_minigun_lacunae` | ItemGunStandard | LEGENDARY | ENERGY_LACUNAE | 15 | 50000 | 12 dmg / delay 1 / mag 200 (full), 3 capacitor configs |
| `gun_minigun_hell` | ItemGunStandard | CORRUPTED | null | 0 | 500000 | 25 dmg / delay 2 / belt, corrupted hell pellet |
| `gun_hangman` | ItemGunStandard | LEGENDARY | M44_FMJ | 16 | 600 | 25 dmg / delay 10 / mag 8 (full) |
| `gun_aberrator` | ItemGunStandard | SECRET | null | 0 | 2000 | 100 dmg / delay 13 / mag 5 (full), beam, nowear |
| `gun_aberrator_eott` | ItemGunStandard | SECRET | null | 0 | 2000 | 100 dmg / delay 13 / mag 5 (full), 2 configs (side +/-0.1875) |
| `gun_double_barrel` | ItemGunStandard | SPECIAL | G10 | 6 | 1000 | 30 dmg / delay 10 / mag 2 (full), 2-round burst, reloadOnEmpty |
| `gun_double_barrel_sacred_dragon` | ItemGunStandard | B_SIDE | G10_DU | 6 | 6000 | 45 dmg / delay 10 / mag 2 (full), 2-round burst, ammo spread 1.35 |
| `gun_fireext` | ItemGunStandard | UTILITY | null | 0 | 5000 | 0 dmg / delay 1 / mag 300 (full), reloadChangeType, 3 tank configs |
| `gun_charge_thrower` | ItemGunChargeThrower | UTILITY | CT_MORTAR | 3 | 3000 | 10 dmg / delay 4 / mag 1 (full), 3 CT configs, lasthook |
| `gun_drill` | ItemGunDrill | UTILITY | null | 0 | 3000 | 10 dmg / delay 20 / engine 4000 mB, 10 mB per use |

Exact receiver/core checks include draw/inspect durations, crosshair, hide-crosshair,
inspect-cancel, reloadChangeType, reloadSequential, thermalSights, scopeTexture and every
receiver field (damage, delay/dry, rounds, auto/autoAfterDry, dryfire/dryfireAfterAuto,
nowear, reload pre/begin/cycle/end/post, jam, sound/volume/pitch, spreads, offsets, recoil,
magazine index/type/capacity/incremental/accepted bullet configs). `gun_debug` has two
receivers (standard and second debug shot); `gun_star_f_akimbo`, `gun_aberrator_eott` have two
configs with separate magazine indices; `gun_m2`, `gun_autoshotgun_shredder`, `gun_minigun_hell`
use `MagazineBelt`; `gun_chemthrower` uses `MagazineFluid`; `gun_drill` uses
`MagazineLiquidEngine`.

## Registered items (65)

36 ammunition items + 29 guns, all in the COMBAT creative tab:

- 32 standard/secret EnumAmmo items (canonical `ItemAmmo`, stack 64, ids `ammo_<id>`):
  `p22_sp`, `p22_fmj`, `p22_jhp`, `p22_ap`; `bmg50_he`, `bmg50_sm`; `g26_flare`,
  `g26_flare_supply`, `g26_flare_weapon`; `g40_heat`, `g40_demo`, `g40_inc`,
  `g40_phosphorus`; `g10`, `g10_shrapnel`, `g10_du`, `g10_slug`, `g10_explosive`;
  `p45_sp`, `p45_fmj`, `p45_jhp`, `p45_ap`, `p45_du`; `ct_hook`, `ct_mortar`,
  `ct_mortar_charge`; secret `m44_equestrian`, `g12_equestrian`, `bmg50_equestrian`,
  `p35_800`, `bmg50_black`, `p35_800_bl` (textures `ammo_secret.<id>.png`).
- 4 plain stack-64 fuel/tank items: `ammo_debug`, `ammo_fireext`, `ammo_fireext_foam`,
  `ammo_fireext_sand` (original flattened AmmoFireExt water/foam/sand tanks).
- 29 guns listed above.

The five existing BMG50 items (`ammo_bmg50_sp/fmj/jhp/ap/du`) are now the canonical
`ItemAmmo` items for `EnumAmmo.BMG50_*` (owned by `TurretRegistration`), and `ammo_g40_he`
remains owned by `Loot2Registration`; no duplicate registrations. `ammo_debug` was not part
of the original `EnumAmmo` enum and stays a plain item.

## Bullet configs and behaviour

- New configs reproduce original damage multipliers, life, velocity, spread, gravity,
  projectile counts, impact effects, beam/beam-impact, armor negation/piercing, penetration,
  headshot, wear, corrupted/spectral, self-damage delay and casing/ammo reload counts:
  debug, P22, G10, G12 equestrian + shredder beam/submunition, G26 flare, G40 HE/HEAT/DEMO/INC/
  PHOSPHORUS, P45, BMG50 HE/SM/BLACK/EQUESTRIAN, P35-800/BL, M44 equestrian, rebar, Lacunae
  energy rounds, Hell pellet, fire-extinguisher water/foam/sand, CT hook/mortar/mortar charge.
- Shredder beam configs spawn the matching G12 submunition on impact; the G12 submunitions
  carry the original 90-degree ricochet/shorter life/0.5 velocity values.
- Fire-extinguisher bullets extinguish entities; foam/sand liquid-layer placement and the
  custom phosphorus/black living NBT are approximated (see Reductions below).
- Real firing paths implemented and tested: AM180 auto-refire, shredder belt draw from
  inventory, fire-extinguisher tank-type selection, SPAS-12 single-round reload cycles,
  double-barrel two-round burst/reload-on-empty, minigun hell lead-nugget belt, aberrator
  beam + NOWEAR, chemthrower 3 mB/1 wear and below-threshold dry fire, drill fluid filling,
  3x3/sneak block breaking and `use()` fire path.
- Charge thrower tracks `CT_HOOK` projectile id in `lasthook` and clears it while reloading;
  Henry Counter tracks `stattrack` score as display name; extracted fluids work through
  `RefuelerEntity`.

## Crafting recipes (16 JSONs)

Wired to original `WeaponRecipes.java` shapes and ingredients:

- New guns: `gun_fireext`, `gun_drill`, `gun_star_f_akimbo`, `gun_autoshotgun_shredder`,
  `gun_double_barrel_sacred_dragon`.
- New ammunition: `ammo_ct_mortar_charge`, `ammo_m44_equestrian`, `ammo_g12_equestrian`,
  `ammo_bmg50_equestrian`, `ammo_fireext` (water-filled `fluid_tank_full` partial NBT, rejects
  other fluids), `ammo_fireext_foam`, `ammo_fireext_sand`.
- Existing items whose original recipes were still missing and are now satisfiable:
  `gun_b92`, `gun_b92_ammo`, `gun_pa_melee`, `gun_pa_ranged`.

Blocked gun recipes (not invented; 24 of the 29 new guns): `gun_debug`, `gun_henry_counter`,
`gun_flaregun`, `gun_am180`, `gun_liberator`, `gun_congolake`, `gun_spas12`, `gun_star_f`,
`gun_mk108`, `gun_chemthrower`, `gun_amat`, `gun_amat_subtlety`, `gun_amat_penance`,
`gun_m2`, `gun_autoshotgun`, `gun_autoshotgun_sexy`, `gun_autoshotgun_heretic`,
`gun_minigun_lacunae`, `gun_minigun_hell`, `gun_hangman`, `gun_aberrator`,
`gun_aberrator_eott`, `gun_double_barrel`, `gun_charge_thrower`. Their original recipes
depend on the unported weapon-part chain (`weapon_mod_*`/barrels/receivers/mechanisms/grips/
stocks/shells/scope parts) or another unported dependency; `gun_debug`/`gun_henry_counter`
and several variants also have no satisfiable original recipe.

## Ammo press and assembly

- `AmmoPressRecipes` now contains all 92 original rows, including every previously skipped
  row. The 6 fluid-dict rows are `ammo_flame_diesel`, `ammo_flame_gas`,
  `ammo_flame_balefire`, `ammo_g40_inc` and both `ammo_rocket_inc` rows. Fluid ingredients
  match a filled tank with the original `Fluid` NBT id.
- `AmmoPressGameTests` updated from 13 to 92 rows and exact new expectations.
- Assembly recipes verified unchanged at 547 total / 544 plates (tested in `weapons1`).

## Lang fragments and assets

- `merge/weapons1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br,
  ru_ru, uk_ua, zh_cn`: 65 new item keys each, values from original locale `.lang` files
  (original `en_US` fallback where a locale lacks a key). Three keys absent even from original
  en_US received documented English fallbacks: `item.hbm.gun_debug` = "Debug Gun",
  `item.hbm.ammo_debug` = "Debug Ammo", `item.hbm.gun_henry_counter` = "Henry Counter".
  Existing `assets/hbm/lang/*.json` files were not edited.
- Byte-identical assets copied from the original pack: 17 weapon OBJs (`aberrator`, `am180`,
  `amat`, `charge_thrower`, `chemthrower`, `congolake`, `drill`, `fireext`, `flaregun`,
  `hangman`, `liberator`, `m2_browning`, `mk108`, `sexy`, `shredder`, `spas-12`, `star_f`),
  their 33 weapon textures (including dynamic hook/mortar/g3 attachment textures), 26
  standard ammo textures, 6 secret ammo textures, `ammo_debug.png`, `ammo_fireext*.png`,
  `gun_fireext.png`, and 65 generated item model JSONs (guns use `builtin/entity`, ammo/
  items use `item/generated` with the original layers).
- 29 new render specs in `GunSpecs` (total 73), including `FIREEXT` alternate textures.

## Audit corrections and skipped/blocked items

- The real number of registered missing guns is 29 (78 original registered `gun_*` minus the
  49 already present); lang-only keys (`gun_am180_silenced`, `gun_cryocannon`,
  `gun_cryolator_ammo`, `gun_detonator`, `gun_g3_a3`, `gun_g3_infiltrator`,
  `gun_greasegun_m3`, `gun_heavy_revolver_scoped`, `gun_maresleg_short`,
  `gun_star_f_silenced`, `gun_uzi_richter`, `clip_*`, `assembly_*`, `primer_*`, legacy
  `casing_*`) are not registered items and were not invented; the real flattened casing
  metas and `assembly_nuke` already existed.
- `gun_b92`, `gun_b92_ammo`, `gun_pa_melee`, `gun_pa_ranged` recipes were missing from the
  port despite the items existing and their ingredients resolving; restored here.
- Previous ammo-press notes said 3 fluid rows; the original table actually has 6. All 6 are
  ported and tested.
- Still-blocked content with reasons: `weapon_mod_test`, `weapon_mod_generic`,
  `weapon_mod_special`, `weapon_mod_caliber` (deferred weapon-mod system); `ntm_dirt` block
  (unported block, RED crate entry); 24 blocked gun recipes above; `LOOT_METEOR` remains a
  no-op (MKU loot handler unported).

## Reductions / honest gaps

- `weapon_mod_*` items and all weapon-mod branches (including drill electric engine, scopes
  and attachment meshes) are deferred/omitted.
- EntityChemical spray and its cloud are not ported; chemthrower consumes 3 mB + 1 wear with
  the original can-fire threshold. EntityC130 airdrop, EntityBoxcar, EntityTorpedo,
  EntityDuchessGambit and EntityBuilding impacts are carried as data (`airdrop`/impact
  effects) without spawning those entities. Foam/sand layer placement and `IRepairable`
  behavior are unported. Black/phosphorus living-target NBT effects are approximated with
  vanilla fire/lingering-fire markers. CT_HOOK sticks in a block and records `lasthook`;
  grapple pull physics is not ported.
- Recoil gaussian parameters are stored and asserted exactly; visual camera recoil is not
  applied. Dynamic scope overlay/attachment meshes are omitted from static render specs.
- The existing `Guns2Registration` LILMAC/PROTEGE/MARESLEG_BROKEN magazines were not modified
  to accept the newly ported equestrian rounds (doing so would require changing the earlier
  Guns2 tests); that integration gap is documented rather than hidden.
- `CrateLoot` RED still skips `ntm_dirt` (13 of 14 entries resolve); all weapon/ammo entries
  and the flare-gun loot layout now resolve.

## Tests and final verification

Dedicated batch `weapons1` (10 GameTests): registration/ids/creative 65 + EnumAmmo 110;
EnumAmmo values/stack/item classes; exact 29 gun configs/receivers/magazines; exact bullet
configs; render specs 73 + asset hashes + 65 item models + 10 language fragments; ammo press
92 rows / assembly counts / matcher/consume; 16 crafting recipes + 24 blocked gun recipes +
wrong-tank rejection; real firing/reload/auto/belt behaviour; special guns (counter, charge
thrower, chemthrower, drill); blocked content + audit corrections.

Final command (from `port-1.20.1`, after deleting `run\world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Full output: `merge/weapons1/TEST_OUTPUT.txt`. Final run (after deleting `run\world`):
**2571/2571 required tests passed**. An earlier run hit the unrelated config-sync timing flake
`toolsyncandlbsmanvilfollowconfig`; the full rerun passed all tests.
