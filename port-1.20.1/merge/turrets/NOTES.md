# Turret stage 1 — base + light conventional turrets

Slice root: `com.hbm.port.machine.turret` (port project `port-1.20.1`).
Original source of truth: `com.hbm.blocks.turret.*`, `com.hbm.tileentity.turret.*`,
`XFactoryTurret`/`XFactory50`/`XFactory556mm`/`XFactoryRocket`, `ContainerTurretBase`, `GUITurretBase`.

## What is ported

* `turret_chekhov`, `turret_friendly`, `turret_jeremy`, `turret_richard`, `turret_howard`,
  `turret_howard_damaged`, `turret_maxwell`: block ids, hardness 5, original resistances
  (10 / 10 / 600 / 600 / 60 / 600 / 60), the original `block_steel` / `block_rust` textures,
  pickaxe tag, half-block collision box, facing rotation on placement, self loot (except the
  damaged Howard, which drops nothing like the original `getItemDropped() == null`), inventory
  drop on break.
* The full `TileEntityTurretBaseNT` logic: 11 slots (0 chip, 1..9 ammo, 10 battery), rotation in
  radians, `turnTowards`/`turnTowardsAngle` with the 360° wrap-around handling and the
  `acceptableInaccuracy` snap, detector interval/range/grace, swivel limits, invisible-entity
  handling, opaque line-of-sight ray, the four target flags with the original filters
  (animals/villagers/golems, mobs, End dragons excluded, machines = descending missiles/minecarts,
  players with `FakePlayer` excluded), nearest-target seek, ammo lookup by slot order and the
  firing tick.
* Chekhov (10 damage, 2 tick cycle after a 20 tick spin-up), Friendly (5 damage, 5.56 mm, 5 tick
  cycle), Jeremy (50 damage, 240 mm shells, 40 tick cycle), Richard (30 damage, rockets, 100 tick
  reload → 17 rounds, 10 tick launch cycle, rocket lock-on target), Howard (2 damage, 100 round
  burst from one `ammo_dgk`, one hit roll every 2 ticks at the 50 % CIWS hit rate), Howard Damaged
  (2 damage, always on, no power, 16 block range, every 4 ticks at 25 %), Maxwell (0.25 base
  damage, `(10*black + red + 1) * 0.25`, demand = 10× consumption, upgrade scan every 20 ticks).
* One shared `TurretMenu` with the original slot coordinates, the five buttons (power + four target
  flags) through `clickMenuButton` ids 0..4, and a `TurretScreen` that uses the original GUI
  textures (`gui_turret_base/friendly/cannon/richard/howard/maxwell.png`) with the original button
  and power-bar coordinates.
* The five `.50 BMG` rounds the Chekhov loads, with the exact `XFactory50` values (see
  `TurretAmmo`); `ammo_bmg50_sp/fmj/jhp/ap/du`, stack size 64.

## Turret table (verified by `turretTableMatchesOriginal`)

| turret | HP | HE/t | range | grace | yaw°/t | pitch°/t | elev | depr | inacc | barrel | pivot | damage | ammo |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| turret_chekhov | 10 000 | 100 | 32 | 3 | 4.5 | 3 | 45 | 30 | 15 | 3.5 | 1.5 | 10 | .50 BMG sp/fmj/jhp/ap/du |
| turret_friendly | 10 000 | 100 | 32 | 3 | 4.5 | 3 | 45 | 30 | 15 | 3.5 | 1.5 | 5 | 5.56 mm sp/fmj/jhp/ap |
| turret_jeremy | 10 000 | 100 | 80 | 16 | 4.5 | 3 | 30 | 45 | 5 | 4.25 | 1.5 | 50 | 240 mm stock/he/ap/du/w9 |
| turret_richard | 10 000 | 100 | 64 | 8 | 4.5 | 3 | 25 | 25 | 5 | 1.25 | 1.5 | 30 | rocket_ml (5) |
| turret_howard | 50 000 | 500 | 250 | 3 | 12 | 8 | 90 | 50 | 5 | 3.25 | 2.25 | 2 | ammo_dgk |
| turret_howard_damaged | 50 000 | 500 | 16 | 5 | 3 | 2 | 90 | 50 | 5 | 3.25 | 2.25 | 2 | (none used) |
| turret_maxwell | 10 000 000 | 10 000 − 300·power | 64 + 3·effect | 5 | 9 | 6 | 40 | 35 | 2 | 2.125 | 2 | 0.25 | upgrades |

Fire cycles: Chekhov `timer > 20 && timer % 2 == 0`, Friendly same with `% 5`, Jeremy `% 40`,
Richard one rocket per 10 ticks while loaded, Howard one hit roll per 2 ticks of a 100 count burst,
Howard Damaged every 4 ticks, Maxwell every aligned tick.

## Registration / bootstrap

`TurretRegistration.register(IEventBus)` is called from `TurretModEvents` (`@Mod.EventBusSubscriber`,
mod bus, `FMLConstructModEvent`) because `HbmPort` must not be touched. `TurretClientSetup` registers
the screen on the client. Blocks, block entities, the menu and the five ammo items are all
`DeferredRegister` entries.

## Deviations (documented, deliberate)

1. **Base geometry.** The original `TurretBaseNT` is a `BlockDummyable` with a 2×2 footprint and
   three invisible proxies; `getHorizontalOffset()` returned a corner-dependent (0/1) pivot. The
   port uses one block per turret (no proxies) with the pivot at the block centre
   (`x+0.5`, `y+heightOffset`, `z+0.5`). Placement facing, half-height collision, hardness,
   resistance, loot and NBT are kept.
2. **No 3D models/animations.** Static block model (`turret_steel` / `turret_rust`) built from the
   original block textures; no barrel/head animation, no muzzle flash, no casings, no smoke.
3. **No sounds.** `turret.chekhov_fire`, `turret.cannon*`, `turret.howard_*`, `turret.rocket` and the
   open/close sounds are not played.
4. **No radar link.** `TileEntityTurretRadarCommandBase` (Howard) forwarded radar-designated targets
   and ignored the range while locked; the port has no radar network, so Howard uses the normal
   detector. Everything else of Howard is unchanged.
5. **No turret AI chip.** `turret_chip`/`ItemTurretBiometry` are not ported: `getWhitelist()` is
   always null, the chip slot is inert and the whitelist field/list of the GUI is omitted (the
   `turret.none` fragment is still shipped).
6. **No battery charging.** `Library.chargeTEFromItems` needs `IBatteryItem`; slot 10 exists and is
   accessible, but does not charge. External `PowerNet` receivers work through `IEnergyReceiver`.
7. **No OpenComputers / ROR hooks** (`setActive`, `setTargeting`, whitelist, angles) — the port has
   neither mod.
8. **No redstone.** The original turret base has no redstone input; none is added.
9. **Damage types.** 1.7.10 `ModDamageSource.shrapnel` (Howard, Howard Damaged) maps to
   `damageSources().generic()`; `ModDamageSource.microwave` (Maxwell) maps to
   `damageSources().magic()`, which also bypasses armor. `attackEntityFromIgnoreIFrame` is ported as
   "retry after clearing the i-frame window" because 1.20.1 hides `lastHurt`.
10. **Maxwell upgrades.** The port has speed/effect/power/overdrive upgrades; `afterburn`, `5g` and
    `screm` are not ported, so those levels stay 0/false and the 5G astolfization branch is
    unreachable. The beam render flag and the giblets particle packet are cosmetic and omitted.
11. **GUI sync.** `ContainerData` carries power, the four flags, the texture index and max power.
    Like the rest of the port, the client menu is built on a `SimpleContainer`, so item stacks are
    not mirrored client-side; button presses and the power bar work.
12. **No recipes.** The original turrets are assembly-machine recipes that need unported items
    (battery packs, motors, advanced circuits, `GUNMETAL`/`WEAPONSTEEL` mechanisms, CRTs, crates,
    magnetrons). All seven blocks and the five ammo items are creative-only (COMBAT tab).
13. Casing ejects (`usesCasings`/`casingDelay`) and the client rotation interpolation are omitted
    with the renderer; `turnProgress` is kept but unused.
14. The `turret_howard_damaged` block has no GUI, no menu provider and no loot table, matching the
    original `provideContainer`/`provideGUI`/`getItemDropped` nulls.
15. Breaking a turret drops its eleven slots in creative mode too; `BlockDummyable.breakBlock`
    skipped the inventory dump for creative players.
16. The original turrets sat in the dedicated NTM weapon tab; the port registers the seven block
    items and five ammo items in the vanilla COMBAT tab.

## Assets

* `assets/hbm/blockstates/turret_*.json` (7), `models/block/turret_steel.json`,
  `models/block/turret_rust.json`, `models/item/turret_*.json` (7).
* `assets/hbm/textures/gui/weapon/gui_turret_{base,friendly,cannon,richard,howard,maxwell}.png`
  copied from the original resources.
* `data/hbm/loot_tables/blocks/turret_*.json` (6, damaged excluded).
* `data/hbm/tags/blocks/turret_mineable.json` (slice-local pickaxe tag) plus the single
  `#hbm:turret_mineable` reference in `data/minecraft/tags/blocks/mineable/pickaxe.json`.

## Language

`merge/turrets/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua,
zh_cn, built from the original `.lang` files with Python UTF-8 (25 keys each: seven block names,
six container names, seven GUI fragments and five .50 BMG ammo names). `fr_FR` has none of the
modern turret keys in the original, so its fragment is the en_US fallback; `it_it`/`pl_pl` use the
fallback only for the .50 BMG ammo names. The same files are written to both
`port-1.20.1/merge/turrets` (repo convention) and `<worktree>/merge/turrets` (path from the task).

## Tests

`TurretGameTests` (14 tests, template `blast_layout` unless noted):

1. `registersSevenTurrets` — ids, hardness/resistance, pickaxe tag, facing default, block items,
   block entity ids, 12 creative items, menu.
2. `collisionAndPlacementRotation` — placement rotation, half collision, full outline.
3. `turretTableMatchesOriginal` — the table above plus ammo tables/order and constants.
4. `defaultTargetingAcceptsMobsButNotPlayers` — default flags, mobs/players/animals, `FakePlayer`.
5. `seeksNearestTargetOutsideGrace` — grace rejection, nearest pick, discarded target.
6. `wallBlocksLineOfSight` — stone wall blocks the ray.
7. `chekhovFiresConsumesAmmoAndSpawnsBullets` — real tick loop, projectile config and damage 10,
   one round consumed, energy drain.
8. `friendlyFiresFiveFiveSixEveryFiveTicks`.
9. `jeremyFiresShellEveryFortyTicks` — stock shell, damage 50, reload timer.
10. `richardReloadsSeventeenRocketsAndLocksOn` — 17 rounds, one rocket, lock-on id, ammo.
11. `howardLoadsABurstAndDamagesItsTarget` — 100 rounds from one item, burst damage.
12. `damagedHowardIsAlwaysOnAndTargetsAnyLiving` — always on, no power, creative exclusion, no GUI.
13. `maxwellDrainsPowerAndScalesWithUpgrades` — 10× drain, 0.25 damage, upgrade scaling.
14. `nbtRoundTripKeepsState` — base keys, inventory, Richard `loaded`.

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**1019 game tests, all passed (1005 existing + 14 new)** — see `TEST_OUTPUT.txt`.

## Not in this stage

	urret_arty (Greg), 	urret_himars (Henry), 	urret_tauon, 	urret_fritz and the two sentries
(	urret_sentry Brown, 	urret_sentry_damaged Edwin) are out of scope for turret stage 1 and are
not registered, modelled or tested here. Their shared machinery (artillery modes, HIMARS rockets,
the tauon beam, the flamethrower turret, the sentry block/entity pair) is untouched.
