# Turret stage 3 - AI chip, whitelist, radar commands, casings, gas/phosphorus and cargo

Slice root: `com.hbm.port.machine.turret` (port project `port-1.20.1`).

Original source of truth: `com.hbm.items.machine.ItemTurretBiometry` / `ItemTurretChip`,
`com.hbm.tileentity.turret.TileEntityTurretBaseNT` / `TileEntityTurretRadarCommandBase` /
`TileEntityTurretBaseArtillery`, `com.hbm.tileentity.machine.TileEntityMachineRadarNT`,
`com.hbm.handler.CasingEjector`, `com.hbm.particle.SpentCasing`, `CasingCreator`,
`com.hbm.items.weapon.ItemAmmoArty` / `ItemAmmoHIMARS`, `com.hbm.entity.projectile.EntityArtilleryShell` /
`EntityArtilleryRocket`, `com.hbm.entity.effect.EntityMist`, `ExplosionChaos.igniteAllBlocks`,
`com.hbm.crafting.ToolRecipes` / `WeaponRecipes` / `AssemblyMachineRecipes`, and the original GUI
textures/language files.

## What is ported

* The biometry AI chip item `turret_chip` (the only turret item registered in 1.7.10 `ModItems`),
  its NBT list, right-click recording, tooltip, sound, original texture and original recipe.
* The chip whitelist on `TurretEntity`: `getWhitelist` / `addName` / `removeName` /
  `receiveControl`, target filtering for players and custom-named living entities, the 12 block
  `hasPermission` check and the RoR functions `FUN:addwhitelist` / `FUN:removewhitelist`.
* The OpenComputers callback surface of `TileEntityTurretBaseNT` and `TileEntityTurretBaseArtillery`
  through the port's mod-owned `com.hbm.port.api.rtty.ComputerPeripheral` abstraction (no
  OpenComputers dependency), including `ntm_turret` (12 methods) and `ntm_artillery` (14 methods).
* `TurretMenu` / `TurretScreen` whitelist field, name list, four 18x18 buttons, the `stattrak`
  tally marks and the client/server whitelist control channel `hbm:turret`.
* Radar designation: `TileEntityTurretRadarCommandBase` (`TurretRadarCommandEntity`), the
  `RadarCommandReceiver` interface, `RadarEntity.getNearestEntry` / `commandLinkedTurrets`
  (slots 0..7 holding `radar_linker`), the `radar_linker` acceptance of a command receiver and
  the `RadarEntity` slot 0..7 / slot 0 battery rules.
* Artillery `sendCommandEntity` / `sendCommandPosition` / `enqueueTarget` through
  `RadarCommandReceiver`, the `targetQueue` and the original range gate.
* Casing data and ejects: `SpentCasing`, `CasingEjector`, `BulletConfig.casing`, the original
  casing tables of `XFactory50`, `XFactory556mm`, `XFactoryTurret`, `XFactory9mm`, `GunDGKFactory`
  and `ItemAmmoArty.SIXTEEN_INCH_CASE`, the per-turret ejector motions/angle ranges, the
  0 / 22 / 7 tick delays and the base `spawnCasing` / Jeremy and artillery `composeEffect`
  payloads. Payloads are sent to clients with `TurretNetwork` message 1 and rendered with vanilla
  crit/smoke stand-in particles.
* Gas shell impacts: chlorine, phosgene and mustard `EntityMist` clouds with the original areas,
  positions, Gaussian spread, lifetimes and pollution increments, plus the new port entity
  `hbm:entity_mustard_mist` for the mustard direct toxin / wither / confusion behavior.
* Phosphorus impacts: the original `standard` blast + 7.5 node density explosion, the lingering
  phosphorus `LingeringFireEntity` (6 x 2, 600 ticks), `ExplosionChaos.igniteAllBlocks` and the
  entity ignition radius (shells 12/15, HIMARS WP pods 20/30).
* Cargo shells: `CargoShellCraftingHandler` custom recipe `hbm:cargo_shell`, the `Empty` / cargo
  tooltip, the `getStuck` block stick behaviour, right-click cargo unload, the loaded-never-despawn
  / empty-1200-ground-tick rule and the support-block break unstick.
* Artillery chunk loading: `EntityArtilleryShell` / `EntityArtilleryRocket`
  `loadNeighboringChunks` / `clearChunkLoader` on `ServerLevel.setChunkForced`, released on move,
  removal and clear; the `EntityThrowableNT` stuck state and NBT keys.
* Recipes: the `turret_chip` and `turret_sentry` crafting recipes, the seven 16" shell crafting
  recipes, the `cargo_shell` custom recipe, and all ten `ass.turret*` / `ass.maxwell` / `ass.arty` /
  `ass.himars` assembly recipes unblocked by this slice.
* The ten locale fragments for `item.hbm.turret_chip` in `merge/turrets2/lang_<code>.json`.

## Items and registration

| id | state | stack | notes |
|---|---|---|---|
| `hbm:turret_chip` | registered | 1 | `ItemTurretChip extends ItemTurretBiometry`; description `item.hbm.turret_chip`; creative COMBAT tab; recipe `data/hbm/recipes/turret_chip.json` |
| `hbm:turret_biometry` | skipped | - | class ported (`ItemTurretBiometry`) but the original item is commented out / never registered in 1.7.10 `ModItems` and listed in `MainRegistry.ignoreMappings` |
| `hbm:turret_control` | skipped | - | original `ModItems.turret_control` commented out / never registered and in `ignoreMappings` |
| `hbm:turret_heavy_ammo`, `turret_light_ammo`, `turret_rocket_ammo`, `turret_cwis_ammo`, `turret_flamer_ammo`, `turret_cheapo_ammo`, `turret_spitfire_ammo`, `turret_tau_ammo` | skipped | - | legacy `turret_*_ammo` items exist only as lang keys in the original resources and were never registered |
| `hbm:battery_potatos` recipe | skipped | - | output item is not ported |

`TurretRegistration` registers `turret_chip` (creative list count 13 = 7 turret block items + 5
BMG50 items + chip), the `hbm:turret` menu type with the buffer constructor and the
`hbm:cargo_shell` recipe serializer. `HbmPort.java` was not edited: `HbmPort` already calls
`TurretRegistration.register(modBus)`.

`ItemTurretBiometry` NBT keys are the original `playercount` (int) and `player_<i>` (string).
Right click calls `addName` with the player's display name (duplicates ignored), sends
`"Added player data!"` only on the client, plays `item.techBleep`, swings the hand and returns
success with the stack. Tooltips list the stored names in gray.

## Whitelist, RoR and OpenComputers

* `TurretEntity.getWhitelist()` returns `null` without a chip in slot 0, otherwise the chip's
  name list (`new ArrayList<>()` for a fresh/empty chip). `addName` / `removeName` rewrite the
  chip NBT; `receiveControl` reads `del` (remove index) or `name` (add).
* `entityAcceptableTarget` excludes a player whose display name is in the whitelist and a living
  entity whose custom name string (or `""` when unnamed) is in the whitelist, before the four
  target flags. The original `targetMachines` shell/rocket checks and the `FakePlayer` rejection
  in `targetPlayers` are kept.
* `hasPermission` requires the block entity at its own position and player distance <= 12 blocks;
  `stillValid` delegates to it, so the server menu closes beyond 12 blocks.
* RoR `FUN:addwhitelist` / `FUN:removewhitelist` are no-ops without chip/whitelist.
* OC methods: `setActive`, `isActive`, `getEnergyInfo`, `getWhitelisted` (returns `{String[]}`,
  where the array is `null` for an empty chip exactly like the original), `addWhitelist`,
  `removeWhitelist`, `setTargeting`, `getTargeting`, `hasTarget`, `getAngle`, `isAligned`,
  `getPos`; artillery adds `getCurrentTarget` (first queue vector), `getTargetDistance` (from its
  block corner to the given absolute x/y/z) and `addCoords` (switches to `MODE_MANUAL`, rejects
  targets at or beyond the detector range). The artillery `methods()` list is 14 entries in the
  original order; `TurretArtyEntity` also keeps `FUN:setmode` and HIMARS `FUN:setmanual`.

## Menu, screen and network

* `TurretMenu(ForgeMenuType)` resolves the client block entity from the `BlockPos` extra data
  written by `TurretBaseBlock.use` / `NetworkHooks.openScreen` / `player.openMenu`. Server menus
  use `TurretMenu.server(id, inventory, turret)` and `turret.containerData()`.
* Container data count 14 (indices): 0/1 power low/high, 2 isOn, 3 targetPlayers, 4 targetAnimals,
  5 targetMobs, 6 targetMachines, 7 texture index, 8/9 max power low/high, 10 mode index,
  11 Fritz tank fill, 12 Fritz tank fluid type id, 13 `stattrak` (added by this slice).
* Buttons 0..4 toggle power/players/animals/mobs/machines, button 5 cycles the artillery mode
  (arty 0..2, HIMARS 0..1). `quickMoveStack` sends the chip item to slot 0 and everything else to
  slots 1..10. Slot geometry matches `ContainerTurretBase`: chip (98, 27), 3x3 ammo (80..116,
  63..99), battery (152, 99), inventory at y 140/158/176 and hotbar y 198.
* `TurretNetwork` channel `hbm:turret` protocol `"1"`; message 0 C2S `Control(BlockPos, name,
  del)` writes BlockPos + UTF name(64) + VarInt `del+1` (`del == -1` means add) and the server
  handler repeats the 12 block permission and block-entity check before `receiveControl`.
  Message 1 S2C carries the full `TurretCasings.Spawn` payload (all original aux-particle fields).
* `TurretScreen` keeps the original background textures, power bar, mode lamp/tooltips and adds
  the hidden whitelist field at (10, 65, 50, 14), the selected name and list text, and the four
  18x18 buttons at (7, 80), (43, 80), (7, 98), (43, 98); add sends the field text with delete -1,
  delete sends the selected index; clicking plays the vanilla button sound client-side.
  `stattrak` tally marks render at (77, 50). The client whitelist is read from the client-side
  `TurretEntity` (its inventory/chip NBT arrives through the existing per-tick `getUpdateTag`
  sync, so a change made through the server menu is visible after the next block-entity sync).

## Radar commands

* `RadarCommandReceiver` (`sendCommandEntity(Entity)`, `sendCommandPosition(int,int,int)`) is
  implemented by `TurretRadarCommandEntity` (Howard) and `TurretArtilleryEntity` (base of Arty
  and HIMARS; both enqueue via `enqueueTarget` with the `<= getDecetorRange()` gate and
  `sendCommandPosition` enqueues `(x+0.5, y, z+0.5)`).
* `TurretRadarCommandEntity.sendCommandEntity` uses the original checks in order: `target != null
  || !isOn`, dead/null target, `radarDesignatedTarget = true`, `entityAcceptableTarget`,
  `entityInLOS`; farther than `range * 4` only `turnTowards(ent)` and returns true, otherwise sets
  `target`. Its `tick` mirrors the original update order (dead target clear + stattrak, LOS clear,
  tPos, alignment, double dead check, search timer/power, firing, battery charging, render sync,
  casing tail) and `entityInLOS` exempts radar-designated targets from the 1.1x range cap.
* `RadarEntity.getNearestEntry` scans entries within `getRange()` (1000) whose entity is alive in
  the server level. `commandLinkedTurrets` called each tick sends that entity to the first alive
  `TurretRadarCommandEntity` whose saved position matches a `radar_linker` in slots 0..7
  (`RadarEntity` slot 0 additionally accepts a battery; slot 8 accepts a `radar_linker` for the
  radar screen; slot 9 a battery).
* `RadarLinkerItem.useOn` resolves a `SatellitePartBlock` core first and a `TurretPartBlock` core
  second, accepts `RadarScreenEntity` or `RadarCommandReceiver`, stores `posX/posY/posZ` server
  side and shows `X:`, `Y:`, `Z:` or the red `No position set!` tooltip.

## Casings

`SpentCasing` keeps the original fields used by the turrets (type STRAIGHT/BOTTLENECK/SHOTGUN,
colors, scale XYZ, bounce motion, max age and registry name); `CasingEjector` keeps the original
id counter/mapping and motion/offset/angle-range fields. `BulletConfig.casing` is copied by
`clone()`. `SpentCasing.setupSmoke` is a data no-op (the custom 1.7.10 casing particle renderer is
not ported).

Casing tables:

| config | casing name | type | colours |
|---|---|---|---|
| BMG50_SP / FMJ / JHP | `bmg50`, `bmg50fmj`, `bmg50jhp` | BOTTLENECK | brass |
| BMG50_AP / DU | `bmg50ap`, `bmg50du` | BOTTLENECK | `COLOR_CASE_44` |
| R556_* | `r556`, `r556fmj`, `r556jhp`, `r556ap` | BOTTLENECK | brass, AP 44 |
| SHELL_STOCK / EXPLOSIVE / APFSDS_T / APFSDS_DU / W9 | `240standard`, `240ext`, `240w`, `240u`, `240n` | BOTTLENECK | brass |
| P9_SP / FMJ / JHP / AP | `p9`, `p9fmj`, `p9jhp`, `p9ap` | STRAIGHT | brass, AP 44 |
| CASING_DGK (`GunDGKFactory.CASINGDGK`) | `DGK` | STRAIGHT | brass, max age 60 |
| 16" shell casings | per `Shell.itemId` (`ammo_arty`, ...) | STRAIGHT scale 15/15/10 max age 300 | NORMAL/CLASSIC/EXPLOSIVE/CARGO/CHLORINE `COLOR_CASE_16INCH`; PHOSPHORUS/MULTI `COLOR_CASE_16INCH_PHOS`; NUKE/MINI_NUKE/MULTI/PHOSGENE/MUSTARD `COLOR_CASE_16INCH_NUKE` |

Ejectors / delays:

* Chekhov `getEjector`: motion (-0.8, 0.8, 0), angle range (0.1, 0.1); spawn pos (-1.125, 0.125,
  0.25) rotated by pitch/yaw. Friendly: motion (-0.3, 0.6, 0), range (0.02, 0.05) (same spawn pos).
* Sentry: motion (0.2, 0.2, 0), range (0.01, 0.01); spawn pos (0, 0.25, -0.125) rotated. The
  static default motion (-0.3, 0.6, 0) is intentionally overwritten by `getEjector` exactly like
  the original. SentryDamaged uses the p9_fmj casing on the cosmetic half.
* Howard: static default range (0.01, 0.01) motion (0, 0, -0.1) overwritten by `getEjector` to
  range (0.02, 0.03) motion (0.4, 0, 0); spawn pos (-0.875, 0.2, -0.125) rotated. Every firing
  tick with `loaded > 0 && tPos != null`: two fire sounds and two `DGK` `spawnCasing` calls; on
  even `timer` it decrements `loaded` and rolls `ciwsAccuracy()` for base damage + rand(2).
  HowardDamaged (`Methusalem`): always on/no power, `timer % 4 == 0` with `tPos != null` plays
  `turret.howard_fire`, ejects one `DGK` casing and rolls `ciwsAccuracy() * 0.5`.
* Base `spawnBullet`: if `usesCasings()`: `casingDelay() == 0` spawns immediately, otherwise
  stores `casingDelay = casingDelay()` and the base tick tail counts down then spawns. This gives
  Chekhov/Friendly/Sentry immediate casing spawns, Jeremy delay 22 and Arty delay 7.
* Jeremy: spawn pos (-2, 0, 0) rotated; `composeEffect` payload (-0.2, -0.2, 0, variance 0.01,
  multPitch -5, multYaw 0, casing name, smoking true, smokeLife 100, lift 0.5, nodeLife 20);
  yaw/pitch are degrees (`degrees(rotationYaw)`, `-degrees(rotationPitch)`).
* Arty: tail in `tick` decrements `casingDelay` and spawns when it is 0; `spawnShell` arms 7;
  payload (-0.6, 0.3, 0, variance 0.01, multPitch rand*20-10, multYaw 0, casing name, smoking true,
  smokeLife 200, lift 1, nodeLife 20); spawn pos is the turret pivot.
* Base `spawnCasing` payload: kind 0, casing name, spawn position, yaw `rotationYaw` radians,
  pitch `-rotationPitch` radians, crouched false, ejector id, then zeroed compose fields.
  `composeEffect` sends kind 1 with its original argument order. The pending config is cleared
  after sending.
* On the client `TurretCasingClient.spawn` consumes the exact payload and emits vanilla
  `CRIT`/`SMOKE`/`POOF` particles using the original ejector motion and angle factors; the 1.7.10
  textured casing particle is not recreated. `TurretCasings.startRecording/recorded/stopRecording`
  is a deterministic test hook (same pattern as `HbmSounds`) capturing the full payload.

## Gas shells, pollution and mustard mist

`Turret2Impacts.gasShell(level, hitX, hitY, hitZ, direction, impact, blockPos)` computes
`centre = hit - direction`, performs the original 5 block non-destructive vanilla explosion and
adds the pollution at `blockPos` (scaled by `HbmConfig.pollutionMult()` inside
`PollutionHandler.incrementPollution`, capped by pollution config):

| impact | entities | area | position | pollution |
|---|---|---|---|---|
| CHLORINE | 1x `ChlorineMistEntity` (`hbm:entity_chlorine_mist`) duration 150 | 15 x 7.5 | `(x, y - 3, z)` | HEAVYMETAL 5 |
| PHOSGENE | 3x `EntityPhosgeneMist` duration 150 | 15 x 10 | first `(x, y - 5, z)`, others Gaussian +-15 in X/Z | HEAVYMETAL 10, POISON 15 |
| MUSTARD | 5x `MustardGasMistEntity` (`hbm:entity_mustard_mist`) duration 150 | 20 x 10 | first `(x, y - 5, z)`, others Gaussian +-25 in X/Z | HEAVYMETAL 15, POISON 30 |

`x, y, z` are the explosion centre (`hit - direction`). `MustardGasMistEntity` uses the original
quadrant scan box (`boundingBox.move(-width/2, 0, -width/2)`), lifetime `maxAge` and
`intensity = 1 - tickCount / maxAge`: every 10 game ticks it deals `4 * intensity` via the
`ChlorineMistEntity.cloud` damage source unless the target has `ArmorUtil.isProtectedFromToxin(...,
GAS_BLISTERING)` (retrying once when the hurt lands inside the i-frame window like
`attackEntityFromIgnoreIFrame`); unless a full gas mask (`hasAllProtection(GAS_BLISTERING)`,
filter damage 1) plus hazmat (`checkForHazmat`) is worn, it applies wither (duration
`(int)(100*intensity)`, amplifier 1) and confusion (same duration, amplifier 0). NBT keys
`width`, `height`, `maxAge` (default 150).

## Phosphorus

* `Turret2Impacts.phosphorus(explosionX/Y/Z, hitX/Y/Z, size, rangeMod, igniteRadius, fireRadius,
  excluded)` runs `standard` (the exact `EntityProcessorCross(7.5)` density/knockback/damage
  formula; the blast center is `hit - motion` for shells and rockets), adds the
  `LingeringFireEntity` with area 6 x 2, type `TYPE_PHOSPHORUS`, duration 600 at the hit, calls
  `igniteAllBlocks(level, (int) hitX, (int) hitY, (int) hitZ, igniteRadius)`, and
  `setSecondsOnFire(5)` on every entity in the `fireRadius` box except the excluded projectile.
  Shell impact uses igniteRadius 12 / fireRadius 15; HIMARS WP rocket uses 20 / 30. The 6-arg
  wrapper uses igniteRadius 15 as in the prior stage (kept for existing callers).
* `Turret2Impacts.igniteAllBlocks` copies `ExplosionChaos.igniteAllBlocks`: offsets `-r..r-1` in
  all axes, sphere condition `xx^2 + yy^2 + zz^2 < r*r/2`, and sets fire at `pos.above()` when the
  scanned block is non-air and above is air or `Blocks.SNOW`.

## Cargo shells

* `CargoShellRecipe` (`hbm:cargo_shell`, `SimpleCraftingRecipeSerializer`) matches exactly two
  non-empty items in a 3x3 grid where both stacks have no crafting remainder and exactly one is an
  NBT-free `ammo_arty_cargo`; it produces a single cargo shell whose `cargo` compound holds one
  copy of the other item. `CargoShellItem.appendHoverText` shows the cargo item name (yellow) or
  red `Empty` without cargo.
* `ArtilleryShellEntity` restores the `EntityThrowableNT` stuck state (`xTile/yTile/zTile` shorts,
  `inTile` as int registry id, `shake` byte, `inGround` byte, `ticksInGround`, `ticksInAir`,
  `cargo` and the existing type/target/whistle fields). A CARGO shell crossing a block calls
  `getStuck(block, side)` and zeroes motion. While stuck, it ticks `ticksInGround` if the supporting
  block is unchanged; if it broke it unsticks and resets both counters to 0. `groundDespawn()` is
  0 with cargo (never despawns while loaded) and 1200 without cargo; empty cargo shells despawn at
  exactly 1200 ground ticks. Right click adds `cargo.copy()` to the player's inventory and removes
  the shell (`broadcastChanges` when the player has a menu).
* In-air `MAX_AGE` auto-discard was removed from both shells and rockets (the original had no
  in-air lifetime; the constant remains for source compatibility).

## Artillery chunk loading

`EntityArtilleryShell` and `EntityArtilleryRocket` track a single forced chunk with
`ServerLevel.setChunkForced` because 1.20.1 has no ForgeChunkManager entity tickets. The
ArtilleryShell tick calls `loadNeighboringChunks(floor(x/16), floor(z/16))`; both classes move
the ticket when the chunk changes and release it in `clearChunkLoader`, and on `remove(...)`
(which also covers `discard`). `killAndClear` discards.

## Recipes and assembly

New recipe files under `src/main/resources/data/hbm/recipes/`:

* `turret_chip.json` - shaped `"WWW","CPC","WWW"` (W `wire_fine_gold` x6, C `circuit_advanced` x2,
  P `ingot_polymer` OR `ingot_bakelite` x1) -> `turret_chip`.
* `turret_sentry.json` - shaped `"PPL"," MD"," SC"` (P `forge:plates/steel` x2, L
  `gunmetal_mechanism`, M `motor`, D `crt_display`, S `steel_scaffold`, C `circuit_basic`) ->
  `turret_sentry`.
* `cargo_shell.json` - `hbm:cargo_shell` custom recipe.
* Seven `ammo_arty*.json`: normal (`"CIC","CSC","CCC"`; cordite x7, iron block, shell_copper),
  classic (`" D ","DSD"," D "`; ball_dynamite x4 + ammo_arty), HE (`"TTT","TST","TTT"`; ball_tnt
  x8 + ammo_arty), phosphorus (`"D","S","D"`; ingot_phosphorus x2 + ammo_arty), mini nuke
  (`" P ","NSN"," P "`; nugget_pu239 x2, neutron_reflector x2 + ammo_arty), nuke (shapeless
  ammo_arty_he + boy_bullet + boy_target + boy_shielding + circuit_controller + ducttape) and
  cargo (`" I "," S ","CCC"`; sphere_steel, shell_copper + cordite x3). The two older
  `*_multi` recipes were already present from earlier slices and are unchanged.
* Ten assembly recipes (`assembly/turret_*.json`), all unpooled, power 100:

| recipe | output | duration | inputs in order (count) |
|---|---|---|---|
| `assembly/turret_chekhov` | `turret_chekhov` | 200 | battery_pack_battery_lead (1), steel ingot (16), motor (3), circuit_advanced (1), steel pipe (3), gunmetal mechanism (3), crate_iron (1), crt_display (1) |
| `assembly/turret_friendly` | `turret_friendly` | 200 | battery_pack_battery_lead (1), steel ingot (16), motor (3), circuit_basic (1), steel pipe (3), gunmetal mechanism (1), crate_iron (1), crt_display (1) |
| `assembly/turret_jeremy` | `turret_jeremy` | 200 | battery_pack_battery_lead (1), steel ingot (16), motor (2), circuit_advanced (1), motor_desh (1), steel shell (3), weaponsteel mechanism (3), crate_steel (1), crt_display (1) |
| `assembly/turret_tauon` | `turret_tauon` | 200 | battery_pack_capacitor_niobium (1), steel ingot (16), polymer OR bakelite (4), motor (2), circuit_advanced (1), motor_desh (1), copper ingot (32), saturnite mechanism (3), crt_display (1) |
| `assembly/turret_richard` | `turret_richard` | 200 | battery_pack_battery_lead (1), steel ingot (16), motor (2), circuit_advanced (1), polymer OR bakelite (2), steel shell (8), weaponsteel mechanism (3), crate_steel (1), crt_display (1) |
| `assembly/turret_howard` | `turret_howard` | 200 | battery_pack_battery_lead (1), steel ingot (24), motor (2), motor_desh (2), circuit_advanced (3), steel pipe (10), weaponsteel mechanism (3), crate_steel (1), crt_display (1) |
| `assembly/turret_maxwell` | `turret_maxwell` | 200 | battery_pack_capacitor_niobium (1), steel ingot (24), motor (2), circuit_advanced (2), steel pipe (4), saturnite mechanism (3), magnetron (16), tcalloy OR cdalloy ingot (8), crt_display (1) |
| `assembly/turret_fritz` | `turret_fritz` | 200 | battery_pack_battery_lead (1), steel ingot (16), motor (3), circuit_advanced (1), steel pipe (8), gunmetal mechanism (3), barrel_steel (1) |
| `assembly/turret_arty` | `turret_arty` | 1200 | battery_pack_battery_lithium (1), steel ingot (64 + 64), motor_desh (5), circuit_advanced (3), steel pipe (12), weaponsteel mechanism (16), machine_radar (1), crt_display (1) |
| `assembly/turret_himars` | `turret_himars` | 1200 | battery_pack_battery_lithium (1), steel ingot (64 + 64), polymer OR bakelite (64), motor_desh (5), circuit_advanced (8), saturnite mechanism (8), machine_radar (1), crt_display (1) |

Skipped assembly recipes:

* `ass.ammo_himars_standard_tb` / `ass.ammo_himars_single_tb`: the original inputs use fluid
  containers/fluids `KEROSENE_REFORM` and `PEROXIDE`; the port has no vanilla ingredient equivalent
  for those fluid-filled containers and the prior notes keep fluid-container assembly inputs
  skipped.
* The original `ItemAmmoArty.setPools(528)` blueprint pools are omitted for these new recipes,
  matching every other ported assembly recipe (the pool config is off by default).
* `battery_potatos` recipe: output item unported.

## Assets and language

* `assets/hbm/textures/item/turret_chip.png` is byte-identical to the original 1.7.10 texture
  (SHA-256 `2BFF58E989D9AA8C1869F1643796A812A03D8EF04ADCCADCBDBFE05BA25D2996`).
* `assets/hbm/models/item/turret_chip.json` is the standard `minecraft:item/generated` model with
  `layer0: hbm:item/turret_chip`.
* `merge/turrets2/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
  uk_ua and zh_cn contains only `item.hbm.turret_chip`, extracted UTF-8 from the original locale
  files with the en_US value as fallback when a locale has no key (fr_fr/it_it/pl_pl use the
  en_US fallback because the original locale lacks the key). Existing lang JSONs in the project
  were not modified; the merge step appends this single key per locale.

## Existing test count updates (every numeric change)

Adding ten unpooled assembly recipes increases `AssemblyRecipes.all(level)` from 547 to 557 and
`AssemblyRecipes.available(level, POOL_PLATES)` from 544 to 554. `assembly/plate_copper` keeps
index 477 because all ten new recipe ids (`hbm:assembly/turret_*`) sort after the plate recipes.
Adding `turret_chip` increases `TurretRegistration.creativeItems()` from 12 to 13. Every changed
assertion is listed below (no unrelated test was changed):

| file | change |
|---|---|
| `ClientGui2GameTests.java` | `turretFritzTankSyncsToMenuData`: container data count 13 -> 14 and `TurretMenu.DATA_COUNT` 13 -> 14 (plus the separate recipe-count 547 -> 557 assertion below) |
| `DetonGameTests.java` | 547 -> 557 and 544 -> 554 (condition and message) |
| `ExpGameTests.java` | 547 -> 557 and 544 -> 554 (condition and message) |
| `PartsAutoGameTests.java` | 547 -> 557 and 544 -> 554 (conditions and messages); `stillBlockedRecipesStayAbsent`: removed `"turret_chekhov"` from the still-blocked list because `assembly/turret_chekhov` (and the other nine turret-family assemblies) are now ported (presence is asserted positively in test 2) |
| `PipesGameTests.java` | 547 -> 557 and 544 -> 554 (conditions and messages) |
| `Recipes2bGameTests.java` | 547 -> 557 and 544 -> 554 (condition and message; copper index 477 unchanged) |
| `AssemblyDataGameTests.java` | 547 -> 557 (three conditions/messages: initial count, plate pool 544 -> 554, final count 547 -> 557) |
| `AssemblyFluidGameTests.java` | 547 -> 557 and 544 -> 554 (condition and message) |
| `AssemblyGameTests.java` | `menu.availableCount()` 544 -> 554; 547 -> 557 (the stale comment `Expected 538...` text was left untouched) |
| `TurretGameTests.java` | `TurretRegistration.creativeItems().size()` 12 -> 13 and its message |

Counted edits: ten `547 -> 557`, eight `544 -> 554`, one `12 -> 13` and one ContainerData count `13 -> 14`
(two expressions in `ClientGui2GameTests.turretFritzTankSyncsToMenuData`); the unchanged `477` copper
index assertions are verified by both the existing tests and the new test.

## New tests (`Turrets2GameTests`, batch `turrets2`, 13 tests)

1. `chipItemRegistrationAssetsAndRecipes` - `turret_chip` id/class/description/stack size/creative
   list (13), skipped legacy items absent, model JSON + PNG magic, `turret_chip` polymer and
   bakelite recipes, `turret_sentry`, all seven ammo_arty recipes, `ammo_arty_nuke` shapeless,
   `cargo_shell` custom recipe matching/result/NBT/remainder/two-shell/tagged rejection and the
   Empty/cargo tooltip.
2. `assemblyTurretRecipesAndNewCounts` - 557 total, 554 plate-pool available, copper index 477,
   all ten recipes' duration/power/pool/group/input counts/output, representative tag and
   ANY-group inputs and the skipped TB HIMARS recipes.
3. `chipWhitelistBiometryAndTargetFilter` - null/empty whitelist, chip NBT `playercount`/
   `player_0`, tooltip, duplicate add/delete via `receiveControl`, right-click name add/
   `item.techBleep`, RoR add/remove, OC component/method list and callbacks including active and
   targeting, whitelist exclusion for player and custom-named zombie, FakePlayer rejection, chip
   removal restoring null and RoR no-ops.
4. `chipMenuButtonsQuickMoveAndSyncRoundTrip` - `TurretMenu.server` pos/whitelist/stattrak/data
   count 14/index 13, five menu toggles, shift-click chip -> slot 0 / dirt -> slot 1 not
   overwriting chip, update-tag round trip of chip NBT/stattrak and `TurretNetwork.Control`
   packet round trip/add/delete.
5. `radarDesignatesHowardAndLinkerTargetsReceivers` - Howard `sendCommandEntity` accept/refuse,
   radar slot 0..7 linker acceptance/battery slot 0, `RadarEntity.commandLinkedTurrets`
   designating the nearest entry on Howard, `RadarLinkerItem.useOn` on Howard saving the core pos
   and rejecting a plain air position.
6. `artilleryRadarCommandsEnqueueTargets` - artillery entity/position enqueue coordinates,
   `ntm_artillery` 14-method surface, `getCurrentTarget`/`getTargetDistance`/`addCoords` range
   gate and manual mode switch, Howard `sendCommandPosition` gated by the `isOn` field.
7. `casingEjectsFollowOriginalPayloadsAndTiming` - Chekhov ejector/payload, Friendly ejector,
   damaged sentry cosmetic half casing + no bullet, Howard two DGK casings per firing tick and
   even-tick burst decrement, Jeremy delay 22 + composeEffect payload, Arty `spawnShell` delay 7
   + composeEffect payload including degree yaw/pitch, casing table colours/max age.
8. `gasShellsSpawnOriginalMistsAndPollution` - chlorine/phosgene/mustard mist counts, first
   exact positions, areas, 150 duration, pollution deltas scaled by config, mustard cow
   wither/confusion effects, chlorine shell impact spawning the mist at the hit block.
9. `phosphorusImpactLingersIgnitesAndBurns` - lingering phosphorus fire area/type/duration at
   the hit, cow set on fire, `igniteAllBlocks` sets fire only above non-air blocks with air above
   and never replaces a non-air block.
10. `cargoShellSticksUnloadsAndDespawns` - stick block/side/motion/cargo, air tick count, NBT
    round trip of stuck/cargo keys, no despawn loaded at 1200 ticks, right-click unload/discard,
    empty shell despawn exactly at 1200 ground ticks, broken support unstick/reset.
11. `artilleryAndRocketLoadTheirChunk` - an artillery shell forces its current chunk, moves the
    ticket when crossing into another chunk and releases it on removal; an artillery rocket forces
    and clears its own ticket through `loadNeighboringChunks` / `clearChunkLoader`.
12. `batterySlotChargesAllTurretFamilies` - Chekhov battery potato discharge 100 (power 100,
    battery 900) and charge-order check after firing-pass drain, artillery and HIMARS slot 10
    charge to 100 with battery 900.
13. `skippedAbsencesRemainAbsent` - `turret_chip` present, `turret_biometry`/`turret_control`
    absent, TB HIMARS and `battery_potatos` recipes absent.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**2562 game tests complete; 13/13 new `turrets2` tests passed and 2561 of 2562 tests passed in
total.** The single remaining failure is the pre-existing unrelated
`Loot2GameTests.assetsModelsAndLangFragments` failure introduced by the starting HEAD commit
`bce121872` ("Integrate loot2 registration language and docs"): that commit merged all 56 loot2
keys into `src/main/resources/assets/hbm/lang/*.json` while the old test still asserts that the
`merge/loot2/lang_<code>.json` keys are absent from `assets/hbm/lang/en_us.json`. Neither that
test, the existing lang JSONs, nor the merge/loot2 files were touched, per the task constraints.
See `TEST_OUTPUT.txt` for the exact log excerpt, the first-run failures that were fixed in this
slice, and the pre-existing failure analysis.

The first full run failed 5 tests: 4 were in scope and are fixed (our two new-test expectation
bugs in `chipWhitelistBiometryAndTargetFilter` and `gasShellsSpawnOriginalMistsAndPollution`, the
old `ClientGui2GameTests` ContainerData count 13 -> 14, and the old `PartsAutoGameTests`
still-blocked list containing `turret_chekhov`); the fifth is the pre-existing loot2 lang test
above. The final run passes all 13 new tests and every test touched or added by this slice.

## Deviations (documented, deliberate)

1. **AI chip item.** Only `turret_chip` is a real item because the original never registered
   `turret_biometry` or `turret_control`; the three legacy ammo names exist only as lang keys in
   1.7.10. `ItemTurretBiometry` is still the shared NBT implementation so the unregistered class
   behavior and `turret_chip` are identical.
2. **OpenComputers.** No OpenComputers dependency exists in the workspace; the exact component
   names, method lists, argument rules and return arrays are exposed through the port's
   `ComputerPeripheral` interface (`com.hbm.port.api.rtty`) so a merge-time OC driver can wrap
   them without touching machine logic.
3. **Radar network.** `RadarEntity` slots 0..7 link turret receivers via `radar_linker` and slots
   0/8/9 preserve the port's existing linker-screen/battery rules; the original Forge chunk
   tickets of shells/rockets become `ServerLevel.setChunkForced` because `ForgeChunkManager` has
   no entity-ticket API in 1.20.1.
4. **Casing particles.** The original `SpentCasing` textured particle renderer is not recreated;
   the full original aux payload is transmitted and replayed as vanilla crit/smoke/poof particles
   with the original ejector motion, angle factors and per-casing registry data. Casing data
   (`type`, colours, scale, bounce motion, max age) and all timing/payloads are exact.
5. **Mustard mist entity.** 1.7.10 `EntityMist` is one entity type with a fluid type; the port
   already uses `hbm:entity_mist` / `entity_chlorine_mist` / `entity_phosgene_mist` for other
   slices, so the mustard branch is registered as `hbm:entity_mustard_mist` with the same scan
   box, 150 tick lifetime, intensity and toxin rules. The client particle tower is not recreated.
6. **Chunk loading.** The original ForgeChunkManager entity tickets are replaced with
   `ServerLevel.setChunkForced` on the shell/rocket's current chunk, released on move/remove;
   `ArtilleryShellEntity.MAX_AGE` and `ArtilleryRocketEntity.MAX_AGE` are kept only for source
   compatibility and do not auto-discard in air (the original had no in-air lifetime).
7. **Shell NBT.** `inTile` is stored as the int registry id of the stuck block (the original
   stored a byte block id) because 1.20.1 block ids exceed a byte; `inGround` is a byte 0/1 and
   `xTile/yTile/zTile` are shorts as in `EntityThrowableNT`.
8. **Recipe fluid inputs.** The TB HIMARS pod assemblies need fluid-container ingredients for
   kerosene reformate/peroxide which have no vanilla item equivalent in the port; skipped and
   documented above. The `setPools(528)` blueprint pools are omitted like every prior ported
   recipe.
9. **Screen widget.** The original `GUITurretBase` drew the whitelist name as custom text and
   used custom text-field handling; the port uses a vanilla `EditBox` at the same position/size
   and the same add/delete button rectangles and network messages. All server-side whitelist and
   menu logic is exact.
10. **Client whitelist visibility.** The screen reads the client-side `TurretEntity` inventory/chip
    NBT synced by the existing per-tick block-entity update tag; there is no extra whitelist
    packet beyond the original control channel.
