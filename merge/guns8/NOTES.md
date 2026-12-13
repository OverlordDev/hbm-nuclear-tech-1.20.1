# Guns 8 – XFactoryTurret, XFactoryCatapult, XFactoryPA, XFactoryFolly

Ported from the pinned 1.7.10 source (`src/main/java/com/hbm`) into
`port-1.20.1/src/main/java/com/hbm/port/weapon`.

## Source mapping

| Original | Port |
| --- | --- |
| `XFactoryTurret` | `Guns8Registration` (turret damage constants, 240mm/dgk/sword-beam configs) and `Guns8Impacts` (shell blasts) |
| `XFactoryCatapult` | `Guns8Registration` (`FATMAN_CONFIG`, six mini-nuke configs, `cluster_submunition`), `Guns8Impacts` |
| `XFactoryPA` | `Guns8Registration` (`PA_MELEE_CONFIG`, `PA_RANGED_CONFIG`, seven damage constants), `ItemGunPA` |
| `XFactoryFolly` | `Guns8Registration` (`FOLLY_CONFIG`, two folly configs), `ItemGunFolly`, `Guns8Impacts`, `BeamBulletEntity` |

Registration is chained from `Guns7Registration.register` because this slice must not edit
`HbmPort.java`. `Guns8Registration` registers its own `DeferredRegister<Item>` and adds all items to
`CreativeModeTabs.COMBAT`.

## Items

| Item id | Original | Stack | Notes |
| --- | --- | --- | --- |
| `ammo_shell` | `Ammo240Shell.STOCK` | 64 | "240mm Shell" |
| `ammo_shell_explosive` | `Ammo240Shell.EXPLOSIVE` | 64 | "240mm HE Shell" |
| `ammo_shell_apfsds_t` | `Ammo240Shell.APFSDS_T` | 64 | "240mm APFSDS-T" |
| `ammo_shell_apfsds_du` | `Ammo240Shell.APFSDS_DU` | 64 | "240mm APFSDS-DU" |
| `ammo_shell_w9` | `Ammo240Shell.W9` | 64 | "240mm W9 Nuclear Shell" |
| `ammo_dgk` | `ModItems.ammo_dgk` | 4 | plain item, as in the original |
| `ammo_folly_sm` | `EnumAmmoSecret.FOLLY_SM` | 64 | textures/names from `ammo_secret` |
| `ammo_folly_nuke` | `EnumAmmoSecret.FOLLY_NUKE` | 64 | textures/names from `ammo_secret` |
| `ammo_nuke_standard` | `EnumAmmo.NUKE_STANDARD` | 64 | "Mini Nuke" |
| `ammo_nuke_demo` | `EnumAmmo.NUKE_DEMO` | 64 | "Mini Nuke, Demolition" |
| `ammo_nuke_high` | `EnumAmmo.NUKE_HIGH` | 64 | "Mini Nuke, High Yield" |
| `ammo_nuke_tots` | `EnumAmmo.NUKE_TOTS` | 64 | "Mini Nuke, Tiny Tots" |
| `ammo_nuke_hive` | `EnumAmmo.NUKE_HIVE` | 64 | "Rocket Hive" |
| `ammo_nuke_balefire` | `EnumAmmo.NUKE_BALEFIRE` | 64 | "Mini Nuke, Balefire Egg" |
| `gun_fatman` | `ModItems.gun_fatman` | 1 | `ItemGunStandard`, quality `A_SIDE` |
| `gun_folly` | `ModItems.gun_folly` | 1 | `ItemGunFolly`, quality `SECRET` |
| `gun_pa_melee` | `ModItems.gun_pa_melee` | 1 | `ItemGunPA`, quality `UTILITY` |
| `gun_pa_ranged` | `ModItems.gun_pa_ranged` | 1 | `ItemGunPA`, quality `UTILITY` |

`EnumAmmo` grew from 59 to 72 entries (5 shells + 2 secret + 6 mini-nukes). The Goalkeeper belt is
not an `EnumAmmo`: the original `ammo_dgk` was a plain item with stack size 4, so the port keeps it
as a separate `Item` instance and only binds it to `dgk_normal` inside its registry supplier (an
`Item` cannot be constructed during static init because the item registry is already frozen at mod
construction time).

## Gun configs

`gun_fatman`:

| Field | Value |
| --- | --- |
| durability | 300 |
| draw / inspect | 20 / 30 |
| reload changes type | true |
| hide crosshair | false |
| damage | 100 |
| fire delay / dry delay | 10 / 10 |
| reload begin/cycle/end | 57 / 57 / 0 |
| jam | 40 |
| hipfire spread | 0 |
| magazine | `MagazineSingleReload(0, 1)`, six mini-nuke configs |
| sound | `hbm:weapon.fire.fatman` 1.0 / 1.0 |
| muzzle offset | 1, -0.09375, -0.1875 |
| scoped offset | 1, -0.09375, -0.125 |
| default ammo | `NUKE_STANDARD` x1 (`setDefaultAmmoExpensive`) |

`gun_folly`:

| Field | Value |
| --- | --- |
| durability | 0 |
| draw / inspect | 40 / 0 |
| damage | 1000 |
| fire delay / dry delay | 26 / 26 |
| dry fire | false |
| reload begin/cycle/end | 160 / 160 / 0 |
| jam | 0 |
| magazine | `MagazineSingleReload(0, 1)`, `folly_sm` + `folly_nuke` |
| sound | `hbm:weapon.fire.loudestNoiseOnEarth` 100.0 / 1.0 |
| muzzle offset | 0.75, -0.0625, -0.1875 |
| scoped offset | 0.75, -0.0625, -0.125 |
| can fire | aiming + `SPINUP` + `animTimer >= 100` + round loaded |
| default ammo | none, as original |

`gun_pa_melee`: draw 10, one empty receiver. `gun_pa_ranged`: draw 0, one empty receiver.

## Bullet configs

| Config | Ammo | Mult | Life | Vel | Spread | Grav | Projectiles | Special |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `dgk_normal` | `ammo_dgk` | 1 | 30 | 10 | 0 | 0 | 1 | default |
| `shell_normal` | `ammo_shell` | 1 | 30 | 10 | 0 | 0 | 1 | standard 10 entity blast, no block damage |
| `shell_explosive` | `ammo_shell_explosive` | 1.5 | 30 | 10 | 0 | 0 | 1 | 10 block blast with allocator |
| `shell_ap` | `ammo_shell_apfsds_t` | 2 | 30 | 10 | 0 | 0 | 1 | penetrates |
| `shell_du` | `ammo_shell_apfsds_du` | 2.5 | 30 | 10 | 0 | 0 | 1 | penetrates, no falloff by pen |
| `shell_w9` | `ammo_shell_w9` | 2.5 | 30 | 10 | 0 | 0 | 1 | nuke standard impact |
| `bullet_config_swordbeam` | none | 1 | 60 | 1.5 | 0 | 0 | 1 | data only (keybind round) |
| `nuke_standard` | `ammo_nuke_standard` | 1 | 300 | 3 | 0 | 0.025 | 1 | 10 block blast, rad x1, mushroom |
| `nuke_demo` | `ammo_nuke_demo` | 1 | 300 | 3 | 0 | 0.025 | 1 | 15 block fire blast, rad x1.5 |
| `nuke_high` | `ammo_nuke_high` | 1 | 300 | 3 | 0 | 0.025 | 1 | `EntityNukeExplosionMK5` radius 35 |
| `nuke_tots` | `ammo_nuke_tots` | 0.35 | 300 | 3 | 0.1 | 0.025 | 8 | 5 block blast, rad x0.25 |
| `nuke_hive` | `ammo_nuke_hive` | 0.25 | 300 | 1 | 0.15 | 0.025 | 12 | 5 block blast, no rad |
| `nuke_balefire` | `ammo_nuke_balefire` | 2.5 | 300 | 3 | 0 | 0.025 | 1 | 10 block balefire blast |
| `cluster_submunition` | none | 1 | 1200 | 10 | 0 | 0.025 | 1 | 7.5 block blast (data only) |
| `folly_sm` | `ammo_folly_sm` | 1 | 100 | 2 | 0 | 0.015 | 1 | subatomic spectral penetrating beam, 3x3x3 carve |
| `folly_nuke` | `ammo_folly_nuke` | 1 | 600 | 4 | 0 | 0.015 | 1 | 100 radius MK5 + torex |

`folly_sm` keeps `setDoesPenetrate(true)`, `setSpectral(true)`, `setRenderRotations(false)` is
render-only and omitted. `folly_nuke` keeps the original 600 tick life; `setChunkloading()` is not
ported.

## Turret factory

`XFactoryTurret` registers **no items or guns**. It is the data source for the 13 turret blocks and
their tile entities (`com.hbm.blocks.turret`, `com.hbm.tileentity.turret`), which are outside this
slice and are not in the port. What is ported:

- the eleven base-damage values: Chekhov 10, Friendly 5, Fritz 1, Howard 2, Methusalem 2,
  Jeremy 50, Maxwell 0.25, Richard 30, Brown 5, Edwin 5, Tauon 30;
- `dgk_normal` (the Goalkeeper belt round, `TileEntityTurretHoward` adds its id);
- `shell_normal`, `shell_explosive`, `shell_ap`, `shell_du`, `shell_w9`
  (`TileEntityTurretJeremy` adds all five ids in that order);
- `bullet_config_swordbeam`, used by the unported `HbmKeybindsServer` sword beam.

No turret item/entity is registered because the original factory introduces none; the turret blocks
are a separate block/tile-entity subsystem. A minimal turret entity would be new content, and the
instruction was to transfer configs exactly rather than invent one.

## Deliberate deviations

1. **Turret blocks/tile entities** are not ported, so placement, targeting, GUIs and turret fire
   behaviour are absent. Their damage and bullet data are available above for the future slice.
2. **Casings** (`CASINNG240MM` and its four registered clones) are not ported; the port has no
   casing item or particle renderer.
3. **Explosions**: `ExplosionVNT` is represented by `GrenadeExplosion`. The `BlockMutatorFire`
   pass is reproduced for `nuke_demo`; the balefire mutator places vanilla fire and one
   `LingeringFireEntity` (type balefire, 10x2, 300 ticks) because the original balefire block is not
   ported.
4. **Mushroom cloud**: the `muke` particle entity is replaced by the vanilla explosion emitter plus
   `NukeTorex`. The satellite burst report (`SatelliteDetector.reportEvent`) is not ported.
5. **Folly beam**: the original `LAMBDA_SM_UPDATE` ran for 50 ticks and carved a 3x3x3 tunnel every
   two blocks while emitting plasma. The port performs the tunnel carve, entity damage and 150 RAD
   contamination once, when the beam spawns; the repeated plasma trail is replaced by the port's
   generic beam particles. `HbmLivingProps.setRadEnv` is not ported, so only the entity radiation is
   applied.
6. **Folly aiming**: the original toggled aim with the tertiary keybind and only fired while
   `getLastAnim == SPINUP && getAnimTimer >= 100`. The keybind layer is not ported, so the first
   right click starts the 100 tick spin-up and the next right click fires. `SPINUP` was appended to
   `ItemGunBase.GunAnimation` so the original `canFire` lambda can be transferred verbatim. After
   firing, the rule is restored through the receiver's after-fire hook.
7. **Power armor controllers** are inert: `IPAWeaponsProvider`, `IPAMelee`, `IPARanged`,
   `ArmorRPAMelee`, `ArmorNCRPAMelee` and `ArmorNCRPARanged` are not in this slice. Their exact
   damage constants (15/35/2.5 for RPA, 15/35/2.5 for NCRPA, 25 ranged) are kept for the armor slice.
   `ItemGunPA.addInformation` was empty in the original, so the port suppresses the quality tooltip.
8. **No 3D renderers/animations, recoil, crosshairs, scopes, smoke nodes, weapon mods or keybinds.**
   All four guns use the original `gun_darter` fallback sprite. Recoil lambdas (Fatman no-op, Folly
   25/-1.5) are not applied.
9. **`reloadChangeType(true)`** on the Fatman is stored exactly but the port reload path does not
   cycle magazine types; the original behaviour lived in the unported reload HUD/keybind flow.
10. **No recipes**: the Fatman recipe needs `BIGMT` weapon parts and hardplastic grips, none of
    which exist in the port; the Folly is a pedestal secret. All 18 items are creative-only.
11. **Sounds**: `weapon/fire/fatman.ogg`, `weapon/fire/loudestNoiseOnEarth.ogg` and
    `weapon/mukeExplosion.ogg` were copied from the original resources and three entries were added
    to `sounds.json` (`weapon.fire.fatman`, `weapon.fire.loudestnoiseonearth`,
    `weapon.mukeexplosion`).
12. **Shared enum tests**: the seven existing `EnumAmmo.values().length` assertions were updated
    from 59 to 72; no other existing test was changed.

## Language files

`merge/guns8/lang_<code>.json` for all ten port locales (`en_us`, `de_de`, `fr_fr`, `it_it`,
`ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`). Each fragment contains the original
`.name` keys and the 1.20.1 `item.hbm.<id>` keys, using the original locale value and falling back
to `en_US` only where that locale lacks the entry (fr_FR 17, it_IT 10, pl_PL 10 missing entries;
all other locales complete).

## Tests

`Guns8GameTests` adds nine game tests:

1. `guns8ItemsRegistered` – 72 ammo entries, 18 items, ids/names/stacks, classes/qualities, 16
   bullet configs.
2. `guns8ConfigsMatchOriginal` – gun-level values, receiver timings, sounds, offsets, magazines,
   default ammo and every configured damage constant.
3. `guns8BulletConfigsMatchOriginal` – the full 16-config table.
4. `guns8FiringConsumesAmmoAndSpawnsProjectiles` – Fatman and Folly fire the right projectile and
   consume one round.
5. `guns8FollySpinUpGate` – no fire before 100 ticks, fire afterwards, reset to `CYCLE`.
6. `guns8FollyBeamCarvesAndContaminates` – 3x3x3 tunnel, 150 RAD, beam data.
7. `guns8ShellImpacts` – standard shell leaves blocks, explosive shell detonates, tiny tot leaves
   0.25 radiation.
8. `guns8EmptyGunsDoNotFire` – empty Fatman/Folly and inert PA controller.
9. `guns8NbtRoundTrip` – Fatman magazine/state, Folly spin-up and bullet NBT.

The build command was `.\gradlew.bat build runGameTestServer --console=plain` after deleting
`run/world`; the result is in `TEST_OUTPUT.txt`.
