# Guns 7 — .75 bolt, accelerator and flamer families

Port slice for `XFactory75Bolt`, `XFactoryAccelerator` and `XFactoryFlamer` into
`com.hbm.port.weapon` on Minecraft 1.20.1 / Forge 47.4.29.

## Result

```
.\gradlew.bat build runGameTestServer --console=plain
```

```
========= 785 GAME TESTS COMPLETE ======================
All 785 required tests passed :)
BUILD SUCCESSFUL in 2m 7s
```

773 pre-existing tests plus 12 new `Guns7GameTests` tests. The full command output is in
`merge/guns7/TEST_OUTPUT.txt`.

## Registered items

### Guns (all `ItemGunStandard`)

| Item id | Quality | Durability | Draw / inspect | Damage | Fire / dry delay | Auto | Spread / hipfire | Reload | Jam | Magazine | Muzzle offset (fwd, height, side) | Receiver sound | Default ammo |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `gun_bolter` | SPECIAL | 3000 | 20 / 31 | 15 | 2 / 2 | yes | 0.005 / 0.025 | 40 | 55 | FullReload 30, B75/B75_INC/B75_EXP | 1, -0.15625, -0.25 | `hbm:weapon.fire.blackPowder` | B75 x 15 |
| `gun_tau` | A_SIDE | 6400 | 10 / 10 | 25 | 4 / 4 | yes | 0 / 0 | – | – | Belt, TAU_URANIUM | 1, -0.15625, -0.25 | none (orchestra loop unported) | TAU_URANIUM x 15 |
| `gun_coilgun` | SPECIAL | 400 | 5 / 39 | 35 | 5 / 5 | no | 0 / 0.025 | 20 | 33 | SingleReload 1, COIL_TUNGSTEN/COIL_FERROURANIUM | 0.75, -0.0625, -0.1875 | `hbm:weapon.coilgunShoot` | COIL_TUNGSTEN x 5 |
| `gun_n_i_4_n_i` | SPECIAL | 0 | 5 / 39 | 35 | 10 / 10 | no | 0 / 0.025 | – | – | Infinite, NI4NI_ARC | 0.75, -0.0625, -0.1875 | `hbm:weapon.coilgunShoot` | none (original had no `setDefaultAmmo`) |
| `gun_flamer` | A_SIDE | 20000 | 10 / 17 | 1 | 1 / 1 | yes | 0 / 0 | 90 | 17 | FullReload 300, four base fuels | 0.75, -0.0625, -0.25 | none (orchestra loop unported) | FLAME_DIESEL x 1 |
| `gun_flamer_topaz` | B_SIDE | 20000 | 10 / 17 | 1.5 | 1 / 1 | yes | 0 / 0 | 90 | 17 | FullReload 500, four Topaz fuels | 0.75, -0.0625, -0.25 | none (orchestra loop unported) | FLAME_DIESEL x 1 |
| `gun_flamer_daybreaker` | LEGENDARY | 20000 | 10 / 17 | 25 | 10 / 10 | yes | 0 / 0 | 90 | 17 | FullReload 50, four Daybreaker fuels | 0.75, -0.0625, -0.25 | `hbm:weapon.fire.blackPowder` | FLAME_DIESEL x 1 |

Original defaults used as constants because the `ServerConfig` wrappers are absent:
`GUN_BOLTER_DAMAGE = 15`, `GUN_TAU_CANNON_DAMAGE = 25`, `GUN_TAU_CANNON_CHARGE_DAMAGE = 5`,
`GUN_COILGUN_DAMAGE = 35`, `GUN_NI4NI_DAMAGE = 35`, `GUN_FLAMER_DAMAGE = 1`,
`GUN_TOPAZ_DAMAGE = 1.5`, `GUN_DAYBREAKER_DAMAGE = 25`.

### Ammo (separate item ids, original 64 stack size)

| Enum / item id | Original metadata name | Texture source |
|---|---|---|
| `B75` / `ammo_b75` | `.75 Bolt` | `ammo_standard.b75.png` |
| `B75_INC` / `ammo_b75_inc` | `.75 Bolt (Incendiary)` | `ammo_standard.b75_inc.png` |
| `B75_EXP` / `ammo_b75_exp` | `.75 Bolt (Explosive)` | `ammo_standard.b75_exp.png` |
| `FLAME_DIESEL` / `ammo_flame_diesel` | `Flamer Fuel, Diesel` | `ammo_standard.flame_diesel.png` |
| `FLAME_GAS` / `ammo_flame_gas` | `Flamer Fuel, Gas` | `ammo_standard.flame_gas.png` |
| `FLAME_NAPALM` / `ammo_flame_napalm` | `Flamer Fuel, Napalm` | `ammo_standard.flame_napalm.png` |
| `FLAME_BALEFIRE` / `ammo_flame_balefire` | `Flamer Fuel, Balefire` | `ammo_standard.flame_balefire.png` |
| `TAU_URANIUM` / `ammo_tau_uranium` | `Depleted Uranium-235 Box` | `ammo_standard.tau_uranium.png` |
| `COIL_TUNGSTEN` / `ammo_coil_tungsten` | `Coilgun Tungsten Ball` | `ammo_standard.coil_tungsten.png` |
| `COIL_FERROURANIUM` / `ammo_coil_ferrouranium` | `Coilgun Ferrouranium Ball` | `ammo_standard.coil_ferrouranium.png` |

`EnumAmmo` grew from 49 to 59; the shared enumeration-count assertions in
`Guns2GameTests`, `Guns3GameTests`, `Guns4GameTests`, `Guns5GameTests`, `Guns6GameTests`
and `RocketsGameTests` were updated 49 to 59. No other existing test, lang JSON,
`HbmPort.java`, `MaterialGameTests.java` or original source was changed.

### Bullet configs (22)

| Config | Ammo | Damage x | Class | Life | Vel | Gravity | Spread | Proj. | Self delay | KB | Penetrate | Spectral | Threshold / AP | Impact |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `B75` | B75 | 1 | PHYSICAL | 30 | 10 | 0 | 0 | 1 | 2 | 0.1 | no | no | 0 / 0 | tiny explosion 2 |
| `B75_INC` | B75_INC | 0.8 | PHYSICAL | 30 | 10 | 0 | 0 | 1 | 2 | 0.1 | no | no | 0 / 0.1 | phosphorus |
| `B75_EXP` | B75_EXP | 1.5 | PHYSICAL | 30 | 10 | 0 | 0 | 1 | 2 | 0.1 | no | no | 0 / -0.25 | standard explosion 5 |
| `TAU_URANIUM` | TAU_URANIUM | 1 | SUBATOMIC | 5 | 10 | 0 | 0 | 1 | 2 | 0.1 | yes | no | 0 / 0 | beam, standard |
| `TAU_URANIUM_CHARGE` | TAU_URANIUM | 1 | SUBATOMIC | 5 | 10 | 0 | 0 | 1 | 2 | 0.1 | yes | yes | 0 / 0 | beam, standard |
| `COIL_TUNGSTEN` | COIL_TUNGSTEN | 1 | PHYSICAL | 50 | 7.5 | 0 | 0 | 1 | 2 | 0.1 | yes | yes | 0 / 0 | breaks hardness < 1.25 |
| `COIL_FERROURANIUM` | COIL_FERROURANIUM | 1 | PHYSICAL | 50 | 7.5 | 0 | 0 | 1 | 2 | 0.1 | yes | yes | 0 / 0 | breaks hardness < 2.5 |
| `NI4NI_ARC` | – | 1 | PHYSICAL | 5 | 10 | 0 | 0 | 1 | 2 | 0.1 | no | no | 10 / 0.2 | beam, standard |
| `FLAME_DIESEL` | FLAME_DIESEL | 1 | FIRE | 100 | 1 | 0.02 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | ignite 100, diesel linger 2x1x100 |
| `FLAME_GAS` | FLAME_GAS | 1 | FIRE | 10 | 1 | 0 | 0.05 | 1 | 20 | 0 | no | no | 0 / 0 | ignite 100, block ignition only |
| `FLAME_NAPALM` | FLAME_NAPALM | 1 | FIRE | 200 | 1 | 0.02 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | ignite 100, diesel linger 2.5x1x200 |
| `FLAME_BALEFIRE` | FLAME_BALEFIRE | 1 | FIRE | 200 | 1 | 0.02 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | ignite 200, balefire linger 3x1x300 |
| `FLAME_NOGRAV` | FLAME_DIESEL | 1 | FIRE | 100 | 1 | 0 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | clone of diesel, gravity 0 |
| `FLAME_NOGRAV_BF` | FLAME_BALEFIRE | 1 | FIRE | 100 | 1 | 0 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | clone of balefire, gravity 0, life 100 |
| `FLAME_TOPAZ_DIESEL` | FLAME_DIESEL | 1 | FIRE | 60 | 1 | 0 | 0.05 | 2 | 20 | 0 | no | no | 0 / 0 | diesel clone |
| `FLAME_TOPAZ_GAS` | FLAME_GAS | 1 | FIRE | 10 | 1 | 0 | 0.05 | 2 | 20 | 0 | no | no | 0 / 0 | gas clone |
| `FLAME_TOPAZ_NAPALM` | FLAME_NAPALM | 1 | FIRE | 60 | 1 | 0 | 0.05 | 2 | 20 | 0 | no | no | 0 / 0 | napalm clone |
| `FLAME_TOPAZ_BALEFIRE` | FLAME_BALEFIRE | 1 | FIRE | 60 | 1 | 0 | 0.05 | 2 | 20 | 0 | no | no | 0 / 0 | balefire clone |
| `FLAME_DAYBREAKER_DIESEL` | FLAME_DIESEL | 1 | FIRE | 200 | 2 | 0.035 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | explosion 5 + 6x2x200 diesel |
| `FLAME_DAYBREAKER_GAS` | FLAME_GAS | 1 | FIRE | 200 | 2 | 0.035 | 0.05 | 1 | 20 | 0 | no | no | 0 / 0 | explosion 5 |
| `FLAME_DAYBREAKER_NAPALM` | FLAME_NAPALM | 1 | FIRE | 200 | 2 | 0.035 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | explosion 7.5 + 6x2x300 diesel |
| `FLAME_DAYBREAKER_BALEFIRE` | FLAME_BALEFIRE | 1 | FIRE | 200 | 2 | 0.035 | 0 | 1 | 20 | 0 | no | no | 0 / 0 | explosion 5 + 7.5x2.5x400 balefire |

All configs keep the Sedna defaults otherwise: headshot 1.25, ricochet angle 5 degrees, two
ricochets, `damageFalloffByPen = true` except the Tau/coil rounds (false), and
`impactsEntities = true`. Every flamer fuel keeps the original `ammoReloadCount = 500`, so
one fuel item fills the whole 300/500/50 round tank; all other rounds are 1.

## Framework changes

- `EnumAmmo` — ten appended entries, 49 to 59; ids `ammo_<id>`, lang key helper unchanged.
- `BulletConfig` — added `FlamerType` (`NONE/DIESEL/GAS/NAPALM/BALEFIRE`),
  `breakThreshold`, `ammoReloadCount`, the `B75_TINY`, `B75_STANDARD`, `DAYBREAKER_*`
  impact effects, setters and clone coverage.
- `BulletMK4Entity`:
  - .75 tiny/standard explosions (the 2-block tiny explosion ignores the shooter for the
    first three ticks, as the original lambda did),
  - Daybreaker explosion + lingering-fire combinations,
  - flamer entity ignition (100 ticks, balefire 200) and block impact handling: ignite the
    facing flammable block or spawn the original lingering fire (diesel 2x1x100,
    napalm 2.5x1x200, balefire 3x1x300; gas only ignites),
  - coilgun `breakInPath` block destruction below the config threshold,
  - vanilla flame/soul-flame trail for flamer rounds.
- `MagazineStandard` — loads one ammo item per reload step and adds the config's original
  `ammoReloadCount` rounds (500 for flamer fuels, 1 otherwise).
- `LingeringFireEntity` — added `TYPE_BALEFIRE = 1` and its 100-tick burn.
- `MagazineInfinite` — port of `MagazineInfinite`, capacity/amount 9999, no consumption.
- `Guns6Registration.register` now chains `Guns7Registration.register`; `HbmPort` untouched.
- Asset additions: ten ammo textures and item models, seven `gun_*` item models using the
  original `gun_darter` fallback sprite, and the missing `weapon.coilgunShoot` sound asset +
  `sounds.json` entry used by the coilgun and N-I-4-N-I.

## Deviations / omissions

- 3D animations, animation buses, recoil, crosshairs/scopes, smoke nodes, weapon mods and
  keybinds are not ported, per the task. The receiver-level values above are exact.
- The Tau cannon secondary spin-up/charge shot is a secondary-keybind path and is not
  reachable; `TAU_URANIUM_CHARGE`, `TAU_CHARGE_MAG` and
  `GUN_TAU_CANNON_CHARGE_DAMAGE = 5` are nevertheless registered as original data.
- The N-I-4-N-I coin throw, passive coin charging and custom tooltip/livery belong to the
  unported `ItemGunNI4NI`/`EntityCoin`/secondary-input layer. The gun is registered as
  `ItemGunStandard` with a `MagazineInfinite`; its primary arc beam is exact.
- Flamer/Topaz/Daybreaker protective modules (`FLAMER_PROTECTION_MODULE`,
  `EXPLOSIVE_PROTECTION_MODULE`) need the unported `IProtectiveItem` hook.
- Casings, spent-casing particles, `setCasing` and `setRenderRotations` are not represented
  because the port has no casing items or 3D renderer. The `setReloadCount(500)` ammo
  conversion is ported; the data is otherwise identical.
- Original `HbmLivingProps` fire/balefire/phosphorus counters have no 1.20.1 equivalent.
  They are mapped onto vanilla burn ticks: flamer fire 100 / balefire 200 on direct hits,
  lingering diesel 60, balefire 100, phosphorus 300, and `B75_INC` uses the existing
  `ImpactEffect.PHOSPHORUS` (15 s fire). This follows the mapping already used by the 5.56mm
  incendiary and 12 gauge phosphorus rounds. Armor threshold negation/armor piercing remain
  stored data because the 1.7.10 damage-resistance handler is not ported.
- Orchestra loop audio (`weapon.fire.tauLoop`, `weapon.fire.flameLoop`) is not ported, so the
  Tau and the base/Topaz flamers have no firing sound; the Daybreaker keeps its configured
  black-powder shot and the coilgun/N-I-4-N-I use the original coilgun sound.
- `gun_chemthrower` belongs to the same `XFactoryFlamer.init()` but is a fluid-magazine
  `ItemGunChemthrower`, not a flamethrower; it is outside this slice.
- No recipes. The original gun recipes need the weapon-part chain, the flamer fuels come
  from the ammo press and the accelerator rounds from the ammo press/soldering station;
  none of those systems is in the port. All 17 items are creative-only.
- The guns have no original 2D item textures (they were 3D-rendered), so the item models use
  the `hbm:item/gun_darter` fallback, as the earlier slices do.

## Lang fragments

`merge/guns7/lang_<code>.json` for `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`,
`pt_br`, `ru_ru`, `uk_ua`, `zh_cn`. Each fragment contains both the original key form
(`item.gun_*.name`, `item.ammo_standard.*.name`) and the 1.20.1 item description key
(`item.hbm.gun_*`, `item.hbm.ammo_*`). Values are the original locale strings; keys absent
from a locale (`fr_FR` has none of these entries, `it_IT`/`pl_PL` only some gun names) fall
back to `en_US`, as requested. Files are UTF-8 without BOM.

## New / changed files

New:
- `port-1.20.1/src/main/java/com/hbm/port/weapon/Guns7Registration.java`
- `port-1.20.1/src/main/java/com/hbm/port/weapon/Guns7GameTests.java`
- `port-1.20.1/src/main/java/com/hbm/port/weapon/MagazineInfinite.java`
- 10 `assets/hbm/textures/item/ammo_*.png`
- 10 `assets/hbm/models/item/ammo_*.json`
- 7 `assets/hbm/models/item/gun_*.json`
- `assets/hbm/sounds/weapon/coilgunShoot.ogg`
- `merge/guns7/lang_*.json`, `merge/guns7/TEST_OUTPUT.txt`, `merge/guns7/NOTES.md`

Changed:
- `EnumAmmo.java`, `BulletConfig.java`, `BulletMK4Entity.java`, `LingeringFireEntity.java`,
  `MagazineStandard.java`, `Guns6Registration.java`, `assets/hbm/sounds.json`
- shared enum-count assertions in `Guns2..6GameTests.java` and `RocketsGameTests.java`
  (49 to 59 only)

## Tests

`Guns7GameTests` (12 tests):
`guns7ItemsRegistered`, `guns7ConfigsMatchOriginal`, `guns7BulletConfigsMatchOriginal`,
`guns7FiringConsumesAmmoAndSpawnsProjectiles`, `guns7AutoAndSemiAutoBehaviour`,
`guns7EmptyGunsDoNotFire`, `guns7FlamerReloadUsesOneFuelItem`,
`guns7FlamerBlockImpactLeavesLingeringFire`, `guns7FlamerEntityImpactIgnites`,
`guns7DaybreakerAndBolterExplode`, `guns7CoilgunBreaksBlocksInPath`, `guns7NbtRoundTrip`.
