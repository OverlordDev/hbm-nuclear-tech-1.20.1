# mobs2 — remaining mobs, Hunter Chopper/UFO, vehicles, hooks

Slice root `com.hbm.port.entity.mob2` (+ `client` subpackage). Originals read first:
`src/main/java/com/hbm/entity/mob/*`, `EntityMappings.java`, `ItemChopper`, `BossSpawnHandler`,
`HbmLivingProps.setDigamma/incrementDigamma`, `EntityEffectHandler`, `TileEntityRadiobox`,
the `markFBI` machine call sites, `render/entity/*`, `render/model/ModelMaskMan|ModelHunterChopper|ModelPigeon`,
and the original textures/OBJ/lang files. `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, originals and unrelated tests were not edited.

## Merge instructions

- New registration `Mob2Registration` self-registers from `@Mod.EventBusSubscriber`
  (`FMLConstructModEvent`) and also exposes guarded `Mob2Registration.register(IEventBus)`; merge can
  either keep the self-subscriber or call `Mob2Registration.register(modBus)` once (safe twice).
  `HbmPort` needs no change for isolated testing.
- Client registration `Mob2Client` is a client-only `Dist.CLIENT` mod-bus subscriber
  (`RegisterRenderers`, `RegisterLayerDefinitions`); no client class loads on the dedicated server.
- Append all 29 keys from each `merge/mobs2/lang_<code>.json` to the 10 runtime locale JSONs
  (`de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua zh_cn`). Keys: 18 `entity.hbm.*.name`
  (10 real original entity names + 8 fallbacks: undead soldier, mass, ghost, siege laser, boxcar,
  torpedo, duchessgambit, chopper mine), 10 `item.hbm.<egg>` spawn-egg names, `item.hbm.spawn_duck`.
- Copy all new files under `src/main/java/com/hbm/port/entity/mob2/`, `src/main/resources/assets/hbm/...`,
  `src/main/resources/data/hbm/...`. Shared edits: `KitRegistration` (spawn items), `BulletConfig`/
  `BulletMK4Entity` (EQUESTRIAN impact hook + comments), `Digamma`, `EntityRadiationHandler`,
  `RadioboxEntity`, `MobSpawn`/`DungeonSpawnerBlockEntity`, `RadiologyBlock`, `MissileAssemblyBlock`,
  `SoyuzBlock`, `ZirnoxBlock/PartBlock/Entity`, `LegacyReactorBlock`, `RbmkPanelBlock`,
  `RbmkRodBlock`, `RbmkAuxColumnBlock`, damage-type tag JSONs; test edits `KitsGameTests` and
  `MobGameTests` (blocked/absent assertions only, no numeric counts).
- Port-only new damage types `hbm:boxcar`, `hbm:boat`, `hbm:cmb`; `hbm:blender` already existed and
  was left untouched. Added `hbm:boxcar/boat/blender/cmb` to `bypasses_armor`, and
  `hbm:boxcar/boat/blender` to `bypasses_invulnerability/resistance/enchantments` so the original
  `setDamageIsAbsolute().setDamageBypassesArmor()` and creative-allowed behaviour hold.
- **Parallel overlap with fxentities1**: this slice registers ids `entity_ntm_siege_laser`,
  `entity_chopper_mine`, `entity_boxcar`, `entity_torpedo`, `entity_duchessgambit` and classes
  `EntitySiegeLaser`, `EntityChopperMine`, `EntityBoxcar`, `EntityTorpedo`, `EntityDuchessGambit`
  under `com.hbm.port.entity.mob2`. If fxentities1 ports the same original projectile/effect ids,
  merge must keep one registration and point `Mob2Vehicles`/chopper references at it; no fxentities1
  classes/files were present or touched here.

## Mob / entity table (exact original ids, sizes, tracking, attributes)

`addMob` entries track 80 blocks at interval 3 (5 chunks here); `addEntity` entries track 1000 at
interval 1 (62 chunks). Fire immunity and spawn egg colours are the original `EntityMappings`
values. Spawn eggs exist only for the 10 `addMob` entries (Forge convention; none for `addEntity`
entries, matching mobs1).

| id | class (mob2) | category | size | tracking | HP / speed / attack / armor / other | egg colours | behaviour & drops |
|---|---|---|---|---:|---|---|---|
| `entity_mob_mask_man` | `EntityMaskMan` | MONSTER | 2×5 | 80/3 | 1000 / .25 / 15 / follow 100 / knockback 1 | 818572/C7C1B7 | fire+mob magic 0, projectile/explosion ×.5, >50 damage becomes `50+(a-50)*.5`; 1/10 egg execution (xp 0); 2.5 explosion at y+4 crossing half HP; drops M65 mask with combo filter via `GasMaskFilters`, `coin_maskman`, skeleton skull, `bottled_cloud` when present; 100 XP; never despawns; no boss bar/advancements |
| `entity_fucc_a_ducc` | `EntityDuck` | CREATURE | .4×.7 | 80/3 | chicken defaults (4 / .25) | d0d0d0/FFBF00 | `entity.ducc` ambient/hurt/death, duck offspring, server-wide death message; zero-dose digamma |
| `entity_elder_one` | `EntityQuackos` | CREATURE | 7.5×17.5 | 80/3 | 4 / .25, IRadiationImmune | d0d0d0/FFBF00 | invulnerable, `setHealth` always max, server `discard` no-op, rideable at 0.1 lateral / height-0.125, below -30 teleports to y256 with gauss 30, megaquacc sounds, no leash/death, `despawn()` drops 3 `spawn_duck` |
| `entity_pigeon` | `EntityPigeon` | CREATURE | .5×1 | 80/3 | 20 / default | C8C9CD/858894 | synced flying/fat; take-off (target/fire/1-in-600), land 1/200, conditional swim/wander, bread eating, fly thrust/drag, fat bone-meal sweep 25 down + 1/10 thin; ≥2×HP hit bursts 10 feathers; drops feathers + raw/cooked chicken (3 if fat, cooked if burning); chicken step sound .15; no fall/triggers |
| `entity_ntm_fbi` | `EntityFBI` | MONSTER | .6×1.8 | 80/3 | 20 / .3 / default 2 / armor 20 / knockback .5 | 008000/404040 | fire immune; gun (heavy revolver/SPAS-12), 1/5 security set, non-overworld glass helmet+PaA set; potion-immune and fits M65 if head empty; FBI-owned indirect immunity; glass blocks oxygenSuffocation/thermal; 128 scan, partial path→nav move, 40-tick 2-block raid breaks wooden/iron doors, trapdoors, chests, 13 listed machines without drops; ignites items 1.5 radius; never despawns |
| `entity_ntm_fbi_drone` | `EntityFBIDrone` | MONSTER | .6×1.8 | 80/3 | 35 / default | 008000/404040 | UFO base, scan 100, target/wander height 7+rand(4), FRAG/HE/S7 grenade 60-tick cooldown when target within 5 horizontally and >3 below; peaceful despawn |
| `entity_ntm_radiation_blaze` | `EntityRADBeast` | MONSTER | .6×1.8 | 80/3 | 120 (leader 360) / default / 16 / armor 8 | 303030/008000 | fire immune, 30 XP, never despawns; wet drown 1/tick; geiger1-6 ambient, blaze hit, `step.iron` death; height-offset lift; melee 20t/16 and <30 ranged radiation 20t (16 rad + 100 chunk RAD); cancelled fall; leader holds `coin_radiation` 100% drop; loot polonium nuggets=looting + 1-3 depleted ZIRNOX rods (wet: 2 waste items) |
| `entity_plastic_bag` | `EntityPlasticBag` | WATER_CREATURE | .45×.45 | 80/3 | 20 / default | d0d0d0/808080 | squid drift/rotation (100 tick idle cut-off, 1/50 vec, 0.08 sink/0.98 damp), water box expanded -0.6, 1/10 Y45-63 spawn, ocean modifier weight 1 min1 max3; any hit removes it and drops `plastic_bag` when that absent item exists (pickup delay 10 regular item; buoyant entity omitted) |
| `entity_ntm_undead_soldier` | `EntityUndeadSoldier` | MONSTER | .6×1.8 | 80/3 | 20 / .25 / 5 / follow 40 | 749F30/6C5B44 | synced zombie/skeleton type; taurun armor + one of 5 guns on finalizeSpawn; UNDEAD; type sounds/steps; no drops/equipment; spawn check not peaceful/no collision/no liquid; final1 spawner now finalizes and spawns it |
| `entity_ntm_ghost` | `EntityGhost` | CREATURE | .6×1.8 | 1000/1 | 8 / .2 | none | float/wander/look-idle; invulnerable; `setHealth` always max; any player within 50 removes it; `renderDistanceWeight*10` has no 1.20.1 equivalent |
| `entity_mass` | `EntityMass` | MONSTER | 3×3 | 1000/1 | 20 / default | none | no-clip no-gravity 250 synced-style fragments; 50-block patrol box, 3×3×3 block break every 10 ticks at y+1.5, 150-block LOS target every 20, 0.25 chase, touching living gets 1000 absolute `blender` + woodbreak cue; player hit removes it; DT/DR 10000/5; massScream/assemblerStrike/crateBreak sounds; no drops |
| `entity_ntm_siege_laser` | `EntitySiegeLaser` | MISC | .25×.25 | 1000/1 | throwable, gravity 0, 60t life | none | synced color (fff), damage 2/explosive 0/break 0/incendiary false setters + NBT; laser damage source (indirect if owner), 3s fire, explosion no block damage, fire placement, breakChance no-drop |
| `entity_mob_hunter_chopper` | `EntityHunterChopper` | MONSTER | 8.25×3 | 80/3 | 750 / default | 000020/2D2D72 | see chopper notes; original 500 XP/fire immune; drops crash loot; spawn item wired |
| `entity_ntm_ufo` | `EntityUFO` | MONSTER | 15×4 | 1000/1 | base 20000 (vanilla max-health range clamps effective max to 1024) / default | none | 5-tick hurt cooldown, never despawns, 100×50×100 scan, secondaries, speed 5/2, 300t attack cycle, 30t beam (combine 1000 + fire 5 + 5 RAD), death -30..19/20 explosion+miniNuke+coin_ufo to players within 200 |
| `entity_chopper_mine` | `EntityChopperMine` | MISC | 12×12 | 1000/1 | non-living, fire immune | none | clips blocks, 0.05 gravity to -0.85, 0.9 X/Z drag, strength-5 no-block explosion on player/100 ticks/non-air cell, `misc.nullMine` every tick |
| `entity_boxcar` | `EntityBoxcar` | MISC | .25×.25 | 1000/1 | non-living, fire immune | none | gravity .03 clamp -1.5; non-air cell: trainImpact 100, 1000 `boxcar` damage in 4³, places `boxcar` block, removes |
| `entity_torpedo` | `EntityTorpedo` | MISC | .25×.25 | 1000/1 | non-living, fire immune | none | gravity .04 clamp -2.5; non-air cell: 20 strength standard `ExplosionVNT` |
| `entity_duchessgambit` | `EntityDuchessGambit` | MISC | .25×.25 | 1000/1 | non-living, fire immune | none | gravity .03 clamp -1.5; non-air cell: alarm.gambit 10000, 1000 `boat` damage 10×4×18, five strength-2 explosions at z±6/3/0, places `boat` block |

Exact original ids not registered here: see **Skipped** below.

## Items, spawn eggs, natural spawns, loot

- Spawn eggs: `mask_man_spawn_egg`, `duck_spawn_egg`, `elder_one_spawn_egg`, `pigeon_spawn_egg`,
  `fbi_spawn_egg`, `fbi_drone_spawn_egg`, `radiation_blaze_spawn_egg`,
  `plastic_bag_spawn_egg`, `undead_soldier_spawn_egg`, `hunter_chopper_spawn_egg` (Spawn Eggs tab).
- `spawn_duck` added as `ItemSpawnMob(DUCK)`, stack 16, original `Golden Egg` name/texture/model;
  `spawn_chopper` / `spawn_ufo` (existing kits1 ids) re-pointed from inert `Item` to
  `ItemSpawnMob(CHOPPER/UFO)` in `KitRegistration`; all use the shared original `ItemChopper`
  rules (face placement +0.5 X/Z, liquid right-click at block coords, name carry-over, survival
  consume; UFO +35 Y and scanCooldown 100).
- No recipes were added or changed. Assembly (548/545/478), anvil (159/19), press, CM, Bobmazon
  offers and all other asserted counts are unchanged. Bobmazon STANDARD 34/SPECIAL 55 (skipped
  0/0) still offer `spawn_chopper` (source 38) and `spawn_ufo` (source 40); their stacks now carry
  working spawn items, no Bobmazon source edit was needed.
- Natural spawns: `spawn_plastic_bag.json` (`#minecraft:is_ocean`, water creature, weight 1, 1-3)
  and `spawn_pigeon.json` (plains/sunflower_plains/snowy_plains, creature, weight 1, 5-10), plus
  `SpawnPlacements` predicates (plastic bag IN_WATER with Y45-63 and 1/10; pigeon ON_GROUND;
  maskman/FBI/radbeast/soldier/chopper/ufo peaceful checks; duck/quackos/ghost/mass no restriction).

## Hooks wiring

- **Digamma duck zero-dose**: `Digamma.set` and `Digamma.increment` force every `EntityDuck` dose
  to 0; `EntityDuck` also uses `EntityDuck` class check in radiation handler.
- **Duck→Quackos**: `EntityRadiationHandler.handleRadiationEffect` transforms exact
  `EntityDuck.class` at ≥200 RAD into `EntityQuackos` at the duck position/rotation and discards
  the duck (original `EntityEffectHandler` branch).
- **markFBI / radMark**: `Mob2Hooks.markFBI(Player)` writes persisted long `fbiMark` =
  gameTime + 24,000; wired at all 8 original call-sites: `RadiolysisBlock.openMenu`,
  `MissileAssemblyBlock.use`, `SoyuzBlock.use`, `ZirnoxBlock.use`/`ZirnoxPartBlock.use`,
  `LegacyReactorBlock.use` (RESEARCH only), `RbmkPanelBlock.use` (CONSOLE only),
  `RbmkRodBlock.use`, `RbmkAuxColumnBlock.use` (rbmk_storage only). `Mob2Hooks.markRad` sets
  `radMark=true`; called for players within 100 blocks in `ZirnoxEntity.meltdown`.
  Note: the original periodic `BossSpawnHandler.rollTheDice` raid/elemental scheduler and
  `MobConfig` are not ported (no config system in this port); the marker hooks are wired/tested.
- **Radiobox FBI exclusion**: `RadioboxEntity.tick` skips `Mob2Hooks.radioboxExempt(entity)`
  (FBI/FBI-drone) before enervation damage; `EntityUFOBase` implements `Enemy` so drones are
  otherwise affected like other monsters.
- **Final1 spawner**: `MobSpawn.finalizeSpawn` calls `Mob.finalizeSpawn(...SPAWNER)` after move/check
  and `DungeonSpawnerBlockEntity.spawnRing` calls it; `entity_ntm_undead_soldier` now resolves to
  the real soldier with taurum armor, gun and type. `MeteorSpawnerBlockEntity` keeps its existing
  crab lookups and `MobSpawn.spawn` now finalizes too (no-op for crabs).
- **EQUESTRIAN ammo**: `BulletMK4Entity` entity and block impact switches call
  `Mob2Vehicles.equestrianImpact(level, effect, hit)` for BOXCAR/TORPEDO/BOAT (spawns at hit
  +50 Y like original `mop.hitVec` lambdas) and keep BUILDING inert (`EntityBuilding` unported).
- **MaskMan coin**: `coin_maskman` already registered by missing2; MaskMan drops it + M65 mask with
  `GasMaskFilters.install(mask, comboFilter)`.
- **PartsAutoGameTests** had no blocked-list mention of these entities/items; no edit was needed.

## Counts and test changes

- No numeric count assertions changed. Added 12 GameTests (`Mob2GameTests`, batch `mobs2`):
  `registrationIdsSizesAttributesAndEggs`, `assetsTexturesModelsAndLangFragments`,
  `maskmanResistancesEggAndDrops`, `fbiBreaksBlocksBurnsItemsAndDroneGrenades`,
  `radBeastLeadershipRadiationAndLoot`, `duckDigammaQuackosTransformationAndDespawn`,
  `pigeonBagGhostAndUndeadSoldier`, `chopperUfoSpawnItemsAndCombat`,
  `siegeLaserAndVehicleImpacts`, `hooksMarkFbiRadioExclusionAndSpawnerLookups`,
  `countsAndSkippedBoundaries`, `clientRenderersAndSoundPins`.
- Existing test edits (assertions only, no weakening of counts): `KitsGameTests` now expects
  `spawn_chopper`/`spawn_ufo` to be `ItemSpawnMob` and `entity_mob_hunter_chopper`/`entity_ntm_ufo`
  present; `MobGameTests.hunterChopperRemainsUnported` now asserts chopper present and both spawn
  items present.
- Final verification after `Remove-Item -Recurse -Force run\world`:
  `.\gradlew.bat build runGameTestServer --console=plain` → **BUILD SUCCESSFUL, 2648 GAME TESTS
  COMPLETE, All 2648 required tests passed**. Earlier attempts surfaced only unrelated timing
  flakes (`gasshellsspawnoriginalmistsandpollution`, `exposurechamberspeedupgrade`,
  `dronerequesterdispatchendtoend`) plus two mobs2 test bugs fixed before the final run.
  See `TEST_OUTPUT.txt`.

## Deviations / substitutions

- **MaskMan**: no ported NPC bullet configs (`MASKMAN_ORB/BOLT/ROCKET/TRACER/METEOR`); minigun uses
  ported `BulletMK4Entity` 7.62 FMJ (5 damage), splash fires 5 7.62 FMJ tracers, missile is a
  ported bullet with original arc/damage, orb direct-damages every player in 50 blocks with the
  original 15-20 laser roll; achievements and boss bar omitted.
- **FBI**: partial path-finder util becomes direct navigation; break goal uses block-collider
  raycast/block hit sounds and `destroyBlockProgress`; ranged goal kept empty (as original);
  non-overworld PaA slot falls back from `paa_plate` to `hazmat_paa_plate` if absent.
- **FBI Drone**: ported display entity follows original scan/approach/course logic; its
  `EntityUFOBase.getX/Y/Z` waypoint accessors are renamed `waypointX/Y/Z` because 1.20.1
  `Entity.getX()` is final; `getCanSpawnHere` peaceful check; no special drop.
- **RADBeast**: ranged radiation engine runs on each tick instead of the legacy `EntityMob`
  virtual attack hook; entity is a simple box model (original ModelBlaze + ModelM65Blaze overlay
  pass not rendered; `ModelM65Blaze.png` copied for source parity); beam `BeamPronter` omitted.
- **Duck / Quackos**: Quackos `discard()` is final in 1.20.1, so server-side removal is blocked via
  `remove(RemovalReason)` (unload/dimension changes still allowed) and `despawn()` calls
  `super.remove(DISCARDED)` directly; bf particle packets omitted.
- **Pigeon**: bone-meal sweep uses vanilla `BoneMealItem.growCrop` + level event 2005 because
  `ItemFertilizer` is not ported; sweat packet omitted; `getAge` wander gate uses `tickCount`.
- **PlasticBag**: buoyant item entity is not ported → regular `ItemEntity` with pickup delay 10;
  `plastic_bag` item absent (ItemPlasticBag with inventory GUI is outside slice) so the drop is
  skipped while absent; `isInWater` is an equivalent water-fluid AABB scan.
- **UndeadSoldier**: `finalizeSpawn` replaces `onSpawnWithEgg`; equipment/drop suppression done in
  `dropEquipment`/`dropCustomDeathLoot`.
- **Mass**: no-clip travel is custom (`move(MoverType.SELF, delta)` + 0.9 damping); contact damage
  runs each tick against intersecting living entities (1000 `blender`, DR pierce 1000/2) plus
  woodbreak sound instead of the legacy `collideWithEntity` hook; fragment list uses a local
  `Random` seeded from level; sweat particle packet omitted; no pedestal metadata-1 spawn trigger
  (port pedestal has no metadata; branch unreachable in original anyway).
- **Ghost**: `renderDistanceWeight *= 10` has no 1.20.1 equivalent.
- **HunterChopper**: bullets/port mines use ported `BulletMK4Entity` (3+rand(5) damage, speed 3)
  and `EntityChopperMine`; `weapon.osiprShoot` is absent from both original and port sound catalogs
  and stays silent; bf/firework/exhaust particle packets, death boss bar and legacy pitch clamp
  are omitted (yaw steering, waypoint flight, 0.91 drag, counters, crash explosions/drops exact).
  Box model `HunterChopperModel` was generated from all 48 original `ModelHunterChopper` boxes/
  rotations; gun pivot parts remain unused as in the original renderer.
- **UFO**: `WORM_LASER`/`UFO_ROCKET` NPC configs absent → `laserAttack` applies one 35-60 laser
  hit + `weapon.ballsLaser`, `rocketAttack` launches a ported `BulletMK4Entity` (50 damage, speed
  1, spread .02, gravity .1); medium nuke uses `Turret2Impacts.miniNuke`; beam/explosion particle
  packets and boss bar omitted; death sequence tracks `ufoDeathTick` -30..20 because 1.20.1
  `deathTime` starts at 0; max-health base 20000 is preserved on the attribute (1.20.1
  RangedAttribute sanitizes effective max to 1024, same class of vanilla clamp as 1.7.10).
- **SiegeLaser** renderer draws the original dart triangles through a lightning buffer (client
  blending not visually verified). **ChopperMine** cube model is the original one 8³ box; scale
  1.5/flip 180 replicates `RenderChopperMine`.
- **Vehicles**: client bf/shock particle packets omitted; Boxcar/Duchess explosions use
  `Level.explode(..., MOB/TNT)` semantics; Torpedo uses the ported `ExplosionVNT.makeStandard()`;
  OBJ renderers use the port's generic OBJ loader (`Mob2ObjMesh`) with the original transforms
  and byte-identical OBJ/PNG files; `EntityBuilding` stays unported and its bullet impact inert.
- **Renderers** (all client-only, never loaded on dedicated server, not visually verified):
  `RenderMaskMan`/`RenderMass`/`RenderPlasticBag`/`RenderUFO`/`RenderDrone`/`RenderBoxcar`/
  `RenderTorpedo`/`RenderDuchessGambit` use the original OBJ assets; `RenderFBI`,`RenderGhost`,
  `RenderUndeadSoldier` use vanilla humanoid layers (original `ModelFBI`/`ModelBiped`/`ModelSkeletonNT`
  equivalents; ghost uses translucent render type; soldier swaps zombie/skeleton layer by type);
  `RenderDuck`/`RenderQuackos` reuse vanilla chicken renderer with duck.png and ×25 scale for
  Quackos; `RenderPigeon` ports `ModelPigeon` boxes/animations; `RenderRADBeast` is a simplified box
  model; `RenderHunterChopper` uses the 48-part box model; `RenderSiegeLaser` approximate emissive
  dart; `RenderChopperMine` ports the single box.

## Skipped / not ported (precise reasons)

- `EntitySiegeCraft`, `EntitySiegeTunneler`, `SiegeTier`: exist under original `entity/mob/siege`
  but are **never registered in `EntityMappings`**, have no ids/eggs, and no caller constructs them
  (only a commented line in `ItemWandD`); porting them would invent entity ids. `EntitySiegeLaser`
  (registered `entity_ntm_siege_laser`) is ported.
- `EntityMeteor` (`entity_meteor`): depends on unported `com.hbm.world.feature.Meteorite` crater
  generator, `WorldConfig` meteor strike/tail flags, `ExplosionLarge.spawnRubble/Particles` and
  radar interface; not self-contained.
- `EntityBomber` (`entity_bomber`): ported later together with the airstrike designator (`bomb_caller*`,
  `item/tools6`). The original chunk loader ticket is a short region ticket, the poison clouds (agent orange and
  cloud payloads) are coloured dust particles and the engine loop sound is not played.
- `EntityC130` (`entity_c130`): depends on unported `EntityPlaneBase`, `EntityParachuteCrate` +
  `ItemPoolsC130` loot pools, flare airdrop hooks; skipped.
- `EntityDummy` (`entity_ntm_test_dummy`): dev/test dummy outside this task list; skipped.
- `EntityBuilding`: not in task list; its EQUESTRIAN bullet round remains inert.
- Missing drop items `bottled_cloud` (armor-mod `ItemModCloud`) and `plastic_bag`
  (`ItemPlasticBag` inventory GUI) are not registered by the port; drops are resolved by id at
  runtime and skipped while absent (documented above). No substitute item was invented.
- Original `BossSpawnHandler.rollTheDice` config-driven raid/maskman/elemental scheduler and
  `MobConfig`/`HbmPlayerProps` timers are not ported (no ported config/player-props owner);
  `markFBI`/`radMark` persisted markers and hooks are ported and tested.

## File inventory / line counts

New Java under `src/main/java/com/hbm/port/entity/mob2` — **33 files, 5,611 lines**:

| File | Lines | File | Lines |
|---|---:|---|---:|
| `client/HunterChopperModel.java` | 128 | `EntityPigeon.java` | 326 |
| `client/Mob2Client.java` | 55 | `EntityPlasticBag.java` | 178 |
| `client/Mob2Models.java` | 163 | `EntityQuackos.java` | 117 |
| `client/Mob2ObjMesh.java` | 98 | `EntityRADBeast.java` | 213 |
| `client/Mob2Renderers.java` | 365 | `EntitySiegeLaser.java` | 150 |
| `client/RenderHunterChopper.java` | 43 | `EntityTorpedo.java` | 40 |
| `client/RenderMaskMan.java` | 86 | `EntityUFO.java` | 300 |
| `client/RenderMass.java` | 55 | `EntityUFOBase.java` | 179 |
| `EntityBoxcar.java` | 52 | `EntityUndeadSoldier.java` | 154 |
| `EntityChopperMine.java` | 93 | `ItemSpawnMob.java` | 104 |
| `EntityDuchessGambit.java` | 57 | `Mob2Bullets.java` | 12 |
| `EntityDuck.java` | 48 | `Mob2GameTests.java` | 840 |
| `EntityFBI.java` | 295 | `Mob2Hooks.java` | 97 |
| `EntityFBIDrone.java` | 68 | `Mob2Registration.java` | 222 |
| `EntityGhost.java` | 54 | `Mob2Vehicles.java` | 36 |
| `EntityHunterChopper.java` | 344 | `EntityMaskMan.java` | 326 |
| `EntityMass.java` | 313 | | |

Modified existing files (24 total, +115/-29: 20 Java files plus the 4 damage-type tag JSONs):
`block/final1/DungeonSpawnerBlockEntity.java`,
`block/final1/MobSpawn.java`, `block/rad2/Digamma.java`, `block/radio/RadioboxEntity.java`,
`block/soyuz/SoyuzBlock.java`, `entity/mob/MobGameTests.java`,
`item/kits/KitRegistration.java`, `item/kits/KitsGameTests.java`,
`machine/rbmk/RbmkAuxColumnBlock.java`, `machine/rbmk/RbmkPanelBlock.java`,
`machine/rbmk/RbmkRodBlock.java`, `machine/reactorlegacy/LegacyReactorBlock.java`,
`machine/slopperradiolysis/RadiolysisBlock.java`, `machine/zirnox/ZirnoxBlock.java`,
`machine/zirnox/ZirnoxEntity.java`, `machine/zirnox/ZirnoxPartBlock.java`,
`missile/assembly/MissileAssemblyBlock.java`, `radiation/EntityRadiationHandler.java`,
`weapon/BulletConfig.java`, `weapon/BulletMK4Entity.java`, and shared tags
`data/minecraft/tags/damage_type/bypasses_{armor,enchantments,invulnerability,resistance}.json`.

New resources: **18 textures** (12 entity, 5 models — `boxcar.png`, `duchessgambit.png`,
`weapons/torpedo.png`, `ModelM65Blaze.png`, `chopperBomb.png` — and `item/spawn_duck.png`),
**8 OBJ models** (`mobs/maskman.obj`, `mobs/mass.obj`, `mobs/plasticbag.obj`, `mobs/ufo.obj`,
`mobs/quadcopter.obj`, `boxcar.obj`, `duchessgambit.obj`, `weapons/torpedo.obj`),
**1 item model** `models/item/spawn_duck.json`, **3 damage types** (`boxcar`, `boat`, `cmb`),
**2 biome modifiers** (`spawn_plastic_bag`, `spawn_pigeon`), **10 lang fragments** in
`merge/mobs2/` (29 keys each), `merge/mobs2/NOTES.md`, `merge/mobs2/TEST_OUTPUT.txt`.
