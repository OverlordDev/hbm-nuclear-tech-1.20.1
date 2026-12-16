# fxentities1 slice notes

Worktree slice: `port-1.20.1` (do not commit). Adds the missing special missile profiles /
items / entities and the effect and projectile entities of the original `com.hbm.entity` and
`com.hbm.entity.projectile` packages, with their original behaviour, call-site wiring, renderers,
copied assets, recipes, lang fragments and the `fxentities1` GameTest batch (14 tests).

## Merge instructions

- `FxEntityRegistration` self-registers on the mod bus through
  `@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)`:
  - `FMLConstructModEvent` -> guarded `register(FMLJavaModLoadingContext.get().getModEventBus())`
    registers the entity and item `DeferredRegister`s and the Combat-tab listener;
  - `FMLCommonSetupEvent` -> `bindTypes()` calls `MissileEntity.bindType(...)` for the nine
    dedicated `entity_missile_*` ids (the registry objects are not present during CONSTRUCT, so
    binding happens in common setup).
  Merge call (if adding it to `HbmPort`): `FxEntityRegistration.register(modBus);`. The call is
  idempotent (`registered` guard); if the call is added, the `onConstruct`/`FMLConstructModEvent`
  hook may instead be removed. `HbmPort.java` was not edited in this slice.
- `FxEvents` self-registers on the Forge bus (`@Mod.EventBusSubscriber(bus = FORGE)`) for
  `TickEvent.LevelTickEvent` (END) to run the original `ItemSingularity.onEntityItemUpdate` drop
  effects for grounded singularity item entities. It also exposes public
  `processSingularities(ServerLevel)` / `applySingularity(ServerLevel, ItemEntity, String)`.
- `FxRenderers` (`com.hbm.port.client.tesr.FxRenderers`) self-registers on the client mod bus
  (`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD, value = Dist.CLIENT)`,
  `EntityRenderersEvent.RegisterRenderers`). It registers renderers for all 38 new entity ids
  (the two item-like entities use `ItemEntityRenderer`) and the existing
  `MissileRegistration.MISSILE_ENTITY`. No `HbmPort.java` edit is needed.
- Append all 42 keys from each `merge/fxentities1/lang_<code>.json` to
  `port-1.20.1/src/main/resources/assets/hbm/lang/<code>.json` for the ten locales
  (`de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua zh_cn`). The fragments contain new keys
  only (zero overlap with the existing files at this revision). All ten fragments carry the
  `en_us` strings (translated in-game text can be refined later without touching code).
- The restored recipes (`data/hbm/recipes/arc_welder/missile_anti_ballistic.json`,
  `missile_emp_strong.json`, `data/hbm/recipes/assembly/ass_stealthmissile.json`,
  `ass_shuttlemissile.json`), item tags (`data/hbm/tags/items/any_highexplosive.json`,
  `any_plastic_explosive.json`) and damage types/tags (`data/hbm/damage_type/{blackhole,building,exhaust}.json`
  plus `data/minecraft/tags/damage_type/{bypasses_armor,bypasses_effects}.json`) are already in
  `src/main/resources/data` like the earlier recipe-restoring slices.
- New item model JSONs (`missile_anti_ballistic`, `missile_emp_strong`, `missile_stealth`,
  `missile_shuttle`) and the rewritten `builtin/entity` models for `missile_taint`, `missile_micro`,
  `missile_bhole`, `missile_schrabidium`, `missile_emp` are in `models/item/`;
  `OtherRenderers.Missile.SPECS` gained the matching nine item specs.
- Copied original assets live under `assets/hbm/models/...` and `assets/hbm/textures/...`; every
  copied file is byte-identical to the original (item textures retain the port's `textures/item/`
  folder instead of the original `textures/items/`). `assets/hbm/models/block/powergen2/stirling.obj`,
  the pre-existing `stirling*.png`/`sawmill.png` and `block_graphite.png` are existing port assets
  reused by the renderers, not copies from the original.
- No existing lang JSON, `HbmPort.java`, `MaterialGameTests.java` or original `src/` file was edited.

## Special missile profiles (`com.hbm.port.missile.MissileSpecialType`, appended after `Missile4Type`)

`MissileProfiles` keeps indices 0..17 unchanged and appends the 10 rows at 18..27.
`MissileEntity` dispatches the new `MissileType.Effect` values; `MissileEntity.bindType(type, profile)`
/ `typeFor(profile)` map the dedicated original entity ids and back. `new MissileEntity(profileCtor)`
spawns the bound dedicated type when one is bound (all except ANTI_BALLISTIC, which launches
`entity_missile_anti` through the pads' ABM branch).

| Profile (index) | Item | Dedicated entity id | Tier / form / fuel | Effect | Radius / res / fire / count | Launchable | Debris / rare drop |
|---|---|---|---|---|---|---|---|
| `ANTI_BALLISTIC` (18) | `missile_anti_ballistic` | `entity_missile_anti` (`AbmMissileEntity`) | T1 / ABM / SOLID | `ABM` | 0 / 0 / no / 0 | yes | none / none |
| `EMP` (19) | `missile_emp` | `entity_missile_emp` | T0 / MICRO / SOLID | `EMP_WAVE` | 50 / 0 / no / 0 | yes | micro debris / `emp_bomb` |
| `EMP_STRONG` (20) | `missile_emp_strong` | `entity_missile_emp_strong` | T2 / STRONG / KEROSENE_PEROXIDE | `EMP_LOGIC` | 0 / 0 / no / 0 | yes | steel/titanium/thruster / `warhead_generic_medium` |
| `TAINT` (21) | `missile_taint` | `entity_missile_taint` | T0 / MICRO / SOLID | `TAINT` | 5 / 0 / yes / 100 | yes | micro debris / `powder_spark_mix` |
| `MICRONUCLEAR` (22) | `missile_micro` | `entity_missile_micronuclear` | T0 / MICRO / SOLID | `MICRO_NUKE` | `fatmanRadius()` (35) / 0 / no / 0 | yes | micro debris / `ammo_nuke_high` |
| `BLACKHOLE` (23) | `missile_bhole` | `entity_missile_blackhole` | T0 / MICRO / SOLID | `BLACKHOLE` | 1.5 / 0 / yes / 0 | yes | micro debris / `singularity_bhole` |
| `SCHRABIDIUM` (24) | `missile_schrabidium` | `entity_missile_schrabidium` | T0 / MICRO / SOLID | `SCHRABIDIUM` | `aSchrabRadius()` (20) / 0 / no / 0 | yes | micro debris / none |
| `STEALTH` (25) | `missile_stealth` | `entity_missile_stealth` | T1 / STRONG / KEROSENE_PEROXIDE | `STANDARD` | 20 / 24 / no / 0 | yes | `bolt_steel` x4 / `ash_misc` |
| `SHUTTLE` (26) | `missile_shuttle` | `entity_missile_shuttle` | T3 / OTHER / KEROSENE_PEROXIDE | `SHUTTLE` | 20 / 64 / no / 0 | yes | steel/thruster/canister/glass / `missile_generic` |
| `DOOMSDAY_RUSTED` (27) | `missile_doomsday_rusted` (existing inert item) | `entity_missile_doomsday_rusted` | T4 / ATLAS / JETFUEL_LOXY | `NUKE` | `missileRadius()` (100) / 0 / no / 0 | no (fired by rusted pad) | none / none |

- `MissileEntity` effect dispatch: EMP -> `FxEffects.empBlast` (50 block energy wipe) +
  `Bombs2Registration.spawnEmpWave`; EMP_STRONG -> `EmpLogicEntity`; TAINT -> `FxEffects.taintMissile`
  (5F explosion + 100 taint placements in an 11^3 cube); MICRONUCLEAR -> `FxEffects.micronuke`
  (MK5 at `fatmanRadius`, muke sound, aux packet); BLACKHOLE -> 1.5F vanilla explosion +
  `BlackHoleEntity(1.5)`; SCHRABIDIUM -> `FxEffects.schrabidiumMissile` (MK3 FLEIJA at
  `aSchrabRadius` + Fleija `NukeCloud`); STEALTH -> existing standard 20F/resolution 24 path;
  SHUTTLE -> `FxEffects.shuttleMissile` (20F VNT, `BlockAllocatorStandard(64)`, standard entity
  processor, `weapon.robin_explosion`).
- ABM: `AbmMissileEntity` implements baseSpeed 1.5, 1.5/tick upward for 40 activation ticks,
  target search for the nearest non-stealth `MissileEntity` within 1,000 blocks, lead pursuit,
  15F intercept blast inside 10 blocks, 20F block impact blast, 600 tick stray lifetime, NBT
  `veloc`/`activationTimer`.
- The 5 kits1 micro missile items (`missile_taint`, `missile_micro`, `missile_bhole`,
  `missile_schrabidium`, `missile_emp`) were inert items in `KitRegistration`; they are now real
  `MissileItem(MissileSpecialType.*)` items in place. `KitRegistration.ids()` stays 57.
- The 4 missing items are registered in `FxEntityRegistration` (not `KitRegistration`) and added to
  the Combat creative tab.

## New effect / projectile entities (`com.hbm.port.entity.fx`)

| Entity id | Class | Ported behaviour |
|---|---|---|
| `entity_missile_anti` | `AbmMissileEntity` | ABM interceptor (see above) |
| `entity_tom_the_moonstone` | `TomEntity` | 1x4 fire-immune payload falling 0.5/tick, `alarm.chime` volume 10,000 every 100 ticks, 600 blast + 500 tick cloud on block or y<10 |
| `entity_tom_bust` | `TomBlastEntity` | Spiral crater driver: forces its chunk, builds `ExplosionTom`, speed 1 then +1 per tick, runs `speed` column updates, 10,000 volume thunder/explosion, `NukeEffects.dealDamage` in 2x destructionRange, marks `TomSaveData.impact/fire` when done; NBT `age`, `destructionRange`, `speed`, `did`, `exp_*` |
| `entity_moonstone_blast` | `CloudTomEntity` | Sky cloud marker: age/scale counters, default maxAge 500, NBT `age`/`maxAge` |
| `entity_orbital_laser` | `OrbitalLaserEntity` | 5 tick marker; `explode()` = 5F VNT with standard allocator/processor, 1,000 smooth laser damage (`DamageClass.LASER`, piercing 50/0.5), weapon SFX 15/3.5/1.25 |
| `entity_black_hole` | `BlackHoleEntity` | Synced float size (default 0.5), `breaksBlocks` radial dig spawning `EntityRubble`, range `size*15` pull/rotate/damage-1000 loop, antimatter/flame_pony self-destruct branch, NBT `size`/`breaksBlocks` |
| `entity_vortex` | `VortexEntity` | Black hole shrinking by `shrinkRate` (0.0025 default) per tick, dies at <=0 |
| `entity_raging_vortex` | `RagingVortexEntity` | Sinusoidal size pulse with timer loop, 1% chance per tick of a 10F explosion, NBT `vortexTimer` |
| `entity_digamma_quasar` | `QuasarEntity` | Black hole entity with the quasar presentation |
| `entity_digamma_spear` | `SpearEntity` | 2x10 lance falling 0.2/tick while air below, per-tick 7.5F digamma blast at a gaussian +-25 offset (circuit variant inside 20), grounded >100 ticks -> 10 DIGAMMA2 to every loaded living entity, `weapon.dFlash` at volume 25,000, discard; NBT `ticksInGround` |
| `entity_chlorine_fx` | `ChlorineFxEntity` | 700..800 tick drifting poison cloud, `FxEffects.poisonCloud` 1/50 per tick, 4 subdivisions, rain sink, solid collision |
| `entity_pink_cloud_fx` | `PinkCloudFxEntity` | 900..1200 tick pink cloud, `FxEffects.pcCloud` 1/50, `radiorec` -> `broadcaster_pc` with the same facing |
| `entity_cloud_fx` | `CloudFxEntity` | 900..1200 tick taint cloud, `FxEffects.taintCloud` 1/50 |
| `entity_agent_orange` | `OrangeFxEntity` | 900..1200 tick agent orange: `poisonCloud` 1/50, falls, on non-air dies and applies the 3x3x3 solinium rule (grass -> coarse dirt), load discards (original `writeToNBTOptional == false`) |
| `entity_nuclear_fog` | `FogFxEntity` | Stationary fog cloud, minimum 400 tick lifetime, 0.96 motion damping |
| `entity_zeta` | `BombletZetaEntity` | Falling bomblet with type: 0 = 4F weapon VNT, 1 = 4F fireball VNT (15/5/1.75 SFX), 2 = 15x7.5 chlorine mist, 4 = MK5 at `fatmanRadius*1.5` + muke sound/aux; gravity 0.05, 0.99 drag, NBT `type` |
| `entity_chopper_mine` | `ChopperMineEntity` | 12x12 drifting mine, gravity floor -0.85, 0.9 drag, `misc.nullMine`, 100 tick fuse, 5F explosion on player touch/block hit/fuse, NBT `timer` |
| `entity_burning_foeq` | `BurningFoeqEntity` | Falling satellite gravity to -4; on hit 25 vanilla 10F gaussian explosions + 35 block waste conversion |
| `entity_emp_logic` | `EmpLogicEntity` | `entity_emp_logic` (original `EntityEMP`): first tick collects every `IEnergyHandler` / Forge-energy block entity in a sphere of 100, then zeroes them every tick for 10*60*20 ticks |
| `entity_zirnox_debris` | `ZirnoxDebrisEntity` | Six debris types with original sizes/lifetimes/pickup items, 2.5 cube radiation amp 7 (ELEMENT) / 4 (GRAPHITE) for 60 s, CONCRETE/EXCHANGER upward ceiling ray erasing the 3x3x3 shell, lifetime + id%50 expiry unless perma scrap, NBT `debtype` |
| `entity_falling_building` | `FallingBuildingEntity` | Fire-immune falling chunk, gravity 0.03 capped -1.5, landing `entity.oldExplosion` 10,000, 1,000 building damage in an 8 cube, 250 brick `EntityRubble` |
| `entity_falling_block_nt` | `FallingBlockNtEntity` | Falling block with source removal on first tick, replaceable/spawn survival check, landing block + `tileNBT` merge into an `EntityBlock` (excluding x/y/z/id), anvil/falling-block hurt rules capped at 40 and anvil damage meta (5% destroy), drop on failed land/timeout; synced `BlockState` plus legacy NBT `Tile`, `TileID`, `Data`, `Time`, `DropItem`, `HurtEntities`, `FallHurtAmount`, `FallHurtMax`, `TileEntityData`, `BlockState` |
| `entity_coin` | `CoinEntity` | 1x1 throwable trinket, gravity 0.02, air drag 1.0, water drag 0.8, dies on block impact |
| `entity_waste_pearl` | `WastePearlEntity` | Throwable pearl whose impact fills a 7x7x7 cube: 1/3 replaceable + fallout `canSurvive` -> `fallout`, otherwise air -> random `gas_radon` / `gas_radon_dense` |
| `entity_item_waste` | `ItemWasteEntity` | `ItemEntity` subclass, never hurtable and immune to damage |
| `entity_item_buoyant` | `ItemBuoyantEntity` | `ItemEntity` subclass pushed +0.045/tick in source water (level <8) |
| `entity_disperser` | `DisperserCanisterEntity` | Throwable canister with synced fluid/item ids; impact spawns the ported fluid mist (`ChlorineMistEntity`) area 10x5 with duration `temperature >= 100 ? 20 : 80`; NBT `fluid`/`item` |
| `entity_stray_cog` | `CogEntity` | Original `EntityCog` physics (1x1, gravity 0.03, 0.99 drag, 3F bounce explosion + breaks <50 resistance blocks, 1,000 rubble damage kills with woodbreak sound), meta 0 -> `gear_large`, else `gear_large_steel`, NBT `rot`/`meta`/`inGround` |
| `entity_stray_saw` | `SawbladeEntity` | Original `EntitySawblade` physics; airborne orientations 6..11 lower by 6 per tick, pickup = `sawblade` |

Shared helpers: `FxEffects` (EMP, taint, micronuke, schrabidium, shuttle, digamma blast, weapon and
fireball VNT factories, gas/pc/taint area effects, solinium, waste, poison/taint/pc clouds),
`FxDamage` (data-driven `blackhole`, `building`, `exhaust` plus existing `cloud`, `pc`, `rubble`),
`ExplosionTom` (spiral column crater machine with original bowl/peak/rim gaussian formulas,
tektite/ore_tektite_osmiridium/lava/water-ice-snow-burnable clearing, `exp_*` NBT) and
`TomSaveData` (world SavedData under the original `impactData` key; `dust`, `fire`, `impact`).

## Call-site wiring

| Original call-site | Port change |
|---|---|
| `EntityMissileBaseNT` special warheads | `MissileEntity.onMissileImpact()` new effect branches (EMP_WAVE, EMP_LOGIC, TAINT, MICRO_NUKE, BLACKHOLE, SCHRABIDIUM, SHUTTLE, ABM) |
| `TileEntityLaunchPad` / `TileEntityLaunchPadLarge` ABM branch | `LaunchPadEntity` / `LaunchPadLargeEntity`: `instantiateAbm()`, `finalizeAbmLaunch(...)`, `launchToCoordinate`/`launchToEntity` ABM branches, `consumeLaunchCost` refactor (+1 / +2 y offset, 75,000 HE, zero fuel cap for solid missiles) |
| `TileEntityLaunchPadRusted` launch/release | `LaunchPadRustedEntity.launch()` spawns `MissileEntity` with `DOOMSDAY_RUSTED` (designator target), plays `weapon.missileTakeOff`, consumes the launch code, returns `Result.LAUNCHED`; `release()` returns `missile_doomsday_rusted` in the released slot |
| `ItemMissile` kits micro missiles | `KitRegistration` five micro items now `new MissileItem(MissileSpecialType.*)` |
| `EntityMissileEMP` wave | `Bombs2Registration.spawnEmpWave(level, x, y, z)` reuses the ported 50-tick `entity_emp_blast` wave entity |
| `SatelliteHorizons.theHorizons` | Spawns `TomEntity` at `(x+0.5, 600, z+0.5)` after loading the target chunk and broadcasts the original message |
| `SatellitePrecisionLaser.deathBlast` | Spawns `OrbitalLaserEntity`, calls `explode()` immediately and adds the 5 tick marker |
| `TileEntityStirling` overspeed | `Engine.stirling()`: 60+ tick `block.warnOverspeed` warning and 301+ tick cog loss with 5F explosion, `CogEntity` at `x+0.5+facing.stepX, y+1, z+0.5+facing.stepZ`, orientation `facing.ordinal()`, meta 0/1/2 by engine kind, velocity `(turn.x, 1+(heat-maxHeat)*0.0001, turn.z)` |
| `TileEntitySawmill` overspeed | `SawmillEntity`: 60+ tick `block.warnOverspeed` warning and 301+ tick blade loss with 5F explosion, `SawbladeEntity` at the facing offset with orientation `facing.ordinal()` and velocity `(turn.x, 1+(heat-100)*0.0001, turn.z)` |
| `TileEntityGeysir.chlorine` | `GeysirEntity.chlorine()` spawns three `OrangeFxEntity` clouds at `(x+0.5, y+1.5, z+0.5)` with gaussian horizontal motion and `timer*0.3` lift |
| `ItemSingularity` / `Item.onUpdate` | `FxEvents` Forge-bus level tick hook runs `processSingularities(server)`; PROTO -> 5F smooth 250 damage weapon VNT (no block allocator), STANDARD -> `VortexEntity(1.5)`, BHOLE -> `BlackHoleEntity(1.5)`, SPARK -> `RagingVortexEntity(3.5)`, grounded items consumed |
| `ContaminationUtil` DIGAMMA2 | `Digamma` made public with public `increment`/`contaminate` and new public `contaminate2`; Spear overload uses it |
| `BlockTaint` falling block | **Not** rewired to `FallingBlockNtEntity` (existing `Rad2GameTests` pins vanilla `FallingBlockEntity`); `FallingBlockNtEntity` is ported standalone |

## Existing coherent boundary / reuse decisions

- **Nuke clouds**: the original `entity_cloud_fleija`, `entity_cloud_solinium` and
  `entity_cloud_rainbow` ids are already ported as `NukeCloud` in `NukeBomb2Registration`; the
  Schrabidium missile and Spear/Tom cloud call-sites reuse them. No duplicate registration.
- **`entity_emp_blast`**: already ported as bombs2 `BombEffect` WAVE; reused through the new
  `Bombs2Registration.spawnEmpWave` helper (EMP_WAVE missile and EMP tests).
- **Soyuz / Lambda / Capsule**: already implemented by the Soyuz slice under `rocket_soyuz`,
  `rocket_lambda`, `entity_soyuz_capsule` (`Flight` in `com.hbm.port.missile.Flight`). The
  original ids `entity_soyuz` / `entity_lambda_rocket` are not duplicated; this is a covered
  boundary, documented and pinned by the `fxentities1` registry test.
- **`BlockTaint`**: left on vanilla `FallingBlockEntity` as above.

## Deviations / blocked items

- **Taint / schrabidium missile recipes stay blocked**: original arc-welder/assembly recipes
  depend on unported fluids or `cell_anti_schrabidium`; only the four expressible recipes
  (`missile_anti_ballistic`, `missile_emp_strong`, `ass_stealthmissile`, `ass_shuttlemissile`) were
  restored.
- **`ass_shuttlemissile` canister ingredient**: 1.20.1 ingredients cannot test fluid NBT; the
  recipe uses `hbm:canister_full` count 24 and ignores the fluid component (verified by test).
- **New item tags**: the restored recipes use `hbm:any_highexplosive` (`ball_tnt`, `ball_tatb`)
  and `hbm:any_plastic_explosive` (`ingot_semtex`, `ingot_c4`) in place of the original
  ore-dictionary names.
- **Disperser mist**: only the existing bombs2 `ChlorineMistEntity` cloud is ported; the original
  per-fluid disperser gas/mist variants and the `disperser_canister` inventory item are not
  ported, so `DisperserCanisterEntity.explode()` always spawns the ported mist with the original
  10x5 area and the original temperature-based duration rule.
- **`mutation` potion**: not registered in the port, so `CloudFxEntity`/taint cloud applies the
  original suit damage and `hbm:cloud` damage but not the mutation effect.
- **Client particles / contrails / shaders**: original custom particle systems, `EntityTomBlast`
  shock "bf" packets, `CloudTomEntity.lastLightningBolt`, `pinkcloud`/`fog` client packets and
  immediate-mode GL effects are not reproduced; the port uses server particles where the port's
  explosion SFX already did and simplified client renderers. `FxRenderers` maps the original OBJ
  models/textures to entity render types via the port's `TesrObjMesh`; black hole discs/jets are
  simplified additive rings.
- **`WeaponConfig.dropSing`**: the original switch was not ported as config; the default `true`
  behaviour (dropped singularity triggers) is kept.
- **Digamma blast**: implemented through `ExplosionVNT` + `BlockAllocatorStandard` with the original
  NOHURT/NOPARTICLE/NODROP/NOSOUND and ash/pribris/fire conversion rules (corner-ray VNT
  approximation of the original `ExplosionNT` attribute list).
- **EMP logic**: scans the port's `IEnergyHandler` interface (original energymk2 handler) or Forge
  energy capability instead of the original `IEnergyTile`; behaviour (100 radius, 10*60*20 ticks,
  zero power each tick) kept.
- **TomSaveData**: stored in the 1.20.1 `DimensionDataStorage` under the original `impactData` key.
- **`FallingBlockNtEntity`**: uses `Blocks.MOVING_PISTON` (1.20.1 piston moving block) and synced
  `BlockState` for exact block fidelity while keeping the legacy `Tile`/`TileID`/`Data`/`Time`
  NBT keys.
- **Renderers**: `getTextureLocation` fallbacks use existing port textures (`sat_foeq_burning.png`,
  `BlackHole.png`) so no missing-texture paths are referenced.

## Numeric test updates (existing tests)

- Assembly recipe counts: all **558 -> 560** (`ass_stealthmissile`, `ass_shuttlemissile`),
  plate-pool available **555 -> 557**, `plate_copper` index **478 -> 480** (both new ids sort
  before `plate_copper`). Updated in `ClientGui2GameTests`, `DetonGameTests`, `ExpGameTests`,
  `PartsAutoGameTests`, `PipesGameTests`, `Recipes2bGameTests`, `AssemblyDataGameTests` (both
  assertions), `AssemblyFluidGameTests`, `AssemblyGameTests` (menu index/count, recipe count,
  selector button), `Turrets2GameTests.assemblyTurretRecipesAndNewCounts` (the base file still
  asserted the older stale value 557/554/477) and `KitsGameTests.cookingRecipesCrateLootAndAssembly`
  (the base file still asserted the stale kits1 value 548/545/478 while other tests asserted
  558/555/478); all are now unified at 560/557/480.
- `KitsGameTests.languageFragmentsAndByteIdenticalAssets`: the kits1 lang fragments were already
  merged into `assets/hbm/lang` at this revision (HEAD touched all ten locale files with the 61
  keys), so the old "reject any key already present" check failed deterministically; it now
  verifies each fragment key exists in the merged locale with the same value (the same fix the
  loot2 slice applied to `Loot2GameTests`). All 10 locales × 61 keys match the merged files.
- Arc welder loaded recipes: **30 -> 32** in `ArcWelderGameTests` and `Recipes2bGameTests`;
  `missile_anti_ballistic` and `missile_emp_strong` removed from their absent/skipped lists.
- `KitsGameTests.stillBlockedItemsAndPreciseReasons`: removed the four now-registered missiles
  (`missile_emp_strong`, `missile_anti_ballistic`, `missile_stealth`, `missile_shuttle`) from the
  absent list.
- `Loot2GameTests.stillBlockedItemsAndReasonsStayDocumented`: removed `missile_emp_strong` and
  `missile_anti_ballistic` from the absent list.
- `Missile3GameTests` rusted pad test: launch now expects `Result.LAUNCHED`, verifies the spawned
  `entity_missile_doomsday_rusted` `MissileEntity` with designator target `(400, -400)`, consumed
  launch code/loaded flag, and that `release()` returns `missile_doomsday_rusted` in the released
  slot.
- `SatelliteFxGameTests.horizonsIsOneShotAndUntrackable`: now asserts the fire command spawns the
  `TomEntity` at `(10.5, 600, 20.5)` and discards it so it cannot crater the shared test world.
- `Powergen2GameTests` / `SawmillGameTests` keep their existing assertions and pass with the new
  cog/sawblade ejection behaviour (their overspeed tests reach tick 301 and the ejected entities
  are harmless).

## New GameTest batch `fxentities1` (`FxGameTests`, 14 tests)

1. `registrationIdsItemsAndAssets` — 38 entity ids, 9 real missile items + `builtin/entity` item
   models, existing `entity_missile` kept, byte-identical copied assets (models/textures incl. all
   four 8-frame cloud strips), 10 lang fragments (42 keys each, same key set, zero overlap with
   existing locale files, en_us spot values), guarded `FxEntityRegistration.register(IEventBus)`,
   `FxRenderers` class bytes (self-registration + every entity field referenced).
2. `missileProfilesItemsAndRecipes` — 28 profiles with indices 0..17 unchanged and 10 special rows
   at 18..27, all table values, caps/stealth/fallout/radius, rare drops, debris, dedicated type
   bindings and fallback, dedicated constructor profile selection, `KitRegistration.ids()` 57,
   32 arc welder recipes (anti-ballistic/emp-strong values + absent burst/nuclear), assembly
   560/557/480 and the exact restored recipe values/tags, canister NBT-ignoring match, item tags.
3. `specialMissileWarheadsDispatch` — EMP (energy wipe + `entity_emp_blast` wave), EMP_STRONG
   (`entity_emp_logic`), TAINT (explosion + taint placements), MICRONUCLEAR (MK5 strength/length),
   BLACKHOLE (entity size/type), SCHRABIDIUM (MK3 FLEIJA + Fleija cloud, discarded unticked),
   STEALTH (standard 20F damage), SHUTTLE (20F VNT + robin sound, damage).
4. `abmInterceptionAndPadWiring` — pad ABM instantiate/launch coordinate/entity, large pad +2
   offset and cost, ABM constants/flight/NBT, stealth ignored in target selection, 15F intercept
   detonation, 20F block-impact detonation.
5. `tomPayloadBlastAndSaveData` — Tom constants/fall/chime payload spawn (floor at y=250 in the
   loaded spawn chunk (0,1), cleared afterwards, so the spawned blast/cloud entities are tracked
   and addressable immediately), TomBlast first tick + NBT keys/round trip, `TomSaveData`
   `impactData` storage/round trip, CloudTom age/scale/expiry/NBT, ExplosionTom constructor +
   spiral counter NBT round trip + radius 3 crater with tektite in the remote slot area.
6. `blackHoleFamilySpearLaserAndDigamma` — black hole pull/kill/NBT, vortex shrink/expiry/NBT,
   raging vortex pulse/timer NBT, quasar type/size, spear grounded counter 99 -> 100 + NBT,
   `Digamma.contaminate2(10)` lethal dose and `Digamma.contaminate(2)` max-health halving (the
   spear's level-wide overload sweep itself is not triggered in the shared test world),
   `digammaBlast` ash conversion, orbital laser 1,000 damage + 5 tick expiry (tickCount advanced
   like `ServerLevel.tickNonPassenger`).
7. `cloudFxEntitiesAndAreaEffects` — Chlorine/Cloud/Fog lifetime ranges + expiry, ModFxEntity NBT,
   OrangeFx reload-dead + grass/solinium conversion, PinkCloud radiorec -> broadcaster_pc facing,
   poisonCloud five effects/durations and pcCloud/taintCloud 5 damage (on cows; vanilla undead
   are immune to Poison).
8. `zirnoxDebrisBombletsMineFoeqAndWaste` — Zirnox debris table/dimensions/pickup/NBT, radiation
   amp 7/4 for 1200 ticks, concrete ceiling ray, Bomblet type NBT + chlorine mist 15x7.5 + fireball
   blocks + type 4 MK5, chopper mine fuse/block hit/NBT, FOEQ gravity/impact, waste conversion
   table, coin flight/impact.
9. `wastePearlItemsStrayAndDisperser` — WastePearl 7^3 fallout/radon mix, ItemWaste immunity,
   ItemBuoyant water lift vs air, cog meta/pickup/NBT, sawblade orientation lowering/pickup/NBT,
   stray cog kills zombie with rubble damage, disperser cold/hot mist duration + area + NBT.
10. `fallingBuildingAndFallingBlockNt` — building landing 1,000 damage + 250 rubble, falling block
    state/replacement/landing/timeout drop, fall damage 12 health, legacy NBT keys/round trip,
    TileID fallback.
11. `empLogicAndDamageTypes` — `EmpLogicEntity` allocation/shock/zeroing of a test energy receiver,
    six damage sources/keys/tags and the three new damage type JSONs + vanilla bypass tags.
12. `callSiteWiringGeysirSawmillEngine` — geysir three OrangeFx at +1.5 with 30 lift, sawmill
    301 tick blade ejection with exact position/orientation/motion (heat 400 arrives as 399 after
    the per-tick `tryPullHeat` decay), basic and steel Stirling 301 tick cog ejection with exact
    meta/orientation/motion (reflective `tick()`/`hasCog` access for the package-private engine
    class).
13. `singularityEventsAndSatelliteCallSites` — `processSingularities` consumes grounded
    standard/bhole/spark items and spawns Vortex/BlackHole/RagingVortex sizes 1.5/1.5/3.5,
    PROTO 250 damage without touching stone, Horizons single Tom spawn at y=600 in the loaded
    spawn region, precision laser `deathBlast` spawns the orbital laser and records `lastShot`.
14. `registriesBlocksAndSoundCatalog` — restored recipes loaded, digamma/Tom blocks, sound catalog
    keys exercised by the new code, `entity_emp_blast` and nuke cloud ids kept, no duplicate
    `entity_soyuz`/`entity_lambda_rocket`, Soyuz slice boundary ids `rocket_soyuz`/`rocket_lambda`/
    `entity_soyuz_capsule`, required pickup/recipe items, wired block entity types, ABM/Tom ids,
    `TomSaveData.KEY`.

## Files (new; line counts)

Java (40 new files):
`client/tesr/FxRenderers.java` 662; `missile/MissileSpecialType.java` 149;
`missile/AbmMissileEntity.java` 166; `entity/fx/`: `FxGameTests.java` 2259, `FxEffects.java` 341,
`FallingBlockNtEntity.java` 227, `StrayProjectileEntity.java` 212, `FxEntityRegistration.java` 208,
`ZirnoxDebrisEntity.java` 189, `BlackHoleEntity.java` 178, `ExplosionTom.java` 156,
`TomBlastEntity.java` 132, `ModFxEntity.java` 122, `ChopperMineEntity.java` 107,
`BombletZetaEntity.java` 105, `EmpLogicEntity.java` 105, `DisperserCanisterEntity.java` 96,
`SpearEntity.java` 95, `FxEvents.java` 87, `OrangeFxEntity.java` 87, `FallingBuildingEntity.java` 81,
`CloudTomEntity.java` 79, `PinkCloudFxEntity.java` 77, `BurningFoeqEntity.java` 69,
`TomEntity.java` 69, `WastePearlEntity.java` 69, `CogEntity.java` 67, `OrbitalLaserEntity.java` 61,
`ChlorineFxEntity.java` 58, `CloudFxEntity.java` 58, `CoinEntity.java` 55, `RagingVortexEntity.java` 49,
`VortexEntity.java` 45, `SawbladeEntity.java` 42, `FogFxEntity.java` 37, `TomSaveData.java` 37,
`FxDamage.java` 36, `ItemBuoyantEntity.java` 35, `ItemWasteEntity.java` 30, `QuasarEntity.java` 15.

Resources/data (81 copied/new assets + 9 data files + 9 new/rewritten item JSONs):
18 new OBJ models (`models/missile_abm.obj`, `missile_stealth.obj`, `missileShuttle.obj`, `Ring.obj`,
`bombletTheta.obj`, `sat_foeq_burning.obj`, `sat_foeq_fire.obj`, `weapons/tom_main.obj`,
`weapons/lance.obj`, `weapons/building.obj`, `trinkets/chip.obj`, `zirnox/deb_*.obj` x5,
`projectiles/deb_*.obj` x2) + 4 new item JSONs (`missile_anti_ballistic`, `missile_emp_strong`,
`missile_stealth`, `missile_shuttle`); 63 textures (models/entity/particle/item incl. 32 cloud strip
frames, 4 missile item textures, `disperser_canister.png`); 9 data JSONs (3 damage types, 2 arc
welder recipes, 2 assembly recipes, 2 item tags); 5 rewritten `builtin/entity` item models
(`missile_taint`, `missile_micro`, `missile_bhole`, `missile_schrabidium`, `missile_emp`).
10 lang fragments `merge/fxentities1/lang_<code>.json` (42 keys each).

Modified production files: `MissileType.java`, `MissileProfile.java`, `MissileProfiles.java`,
`MissileEntity.java`, `LaunchPadEntity.java`, `LaunchPadLargeEntity.java`,
`LaunchPadRustedEntity.java`, `KitRegistration.java`, `Bombs2Registration.java`,
`SatelliteHorizons.java`, `SatellitePrecisionLaser.java`, `Engine.java`, `SawmillEntity.java`,
`GeysirEntity.java`, `Digamma.java`, `OtherRenderers.java`, 5 `models/item/missile_*.json`,
2 vanilla damage type tag JSONs. Modified existing tests (15 files): the 11 assembly/arc count
files (`ClientGui2GameTests`, `DetonGameTests`, `ExpGameTests`, `KitsGameTests`,
`PartsAutoGameTests`, `PipesGameTests`, `Recipes2bGameTests`, `AssemblyDataGameTests`,
`AssemblyFluidGameTests`, `AssemblyGameTests`, `Turrets2GameTests`), `ArcWelderGameTests`,
`Loot2GameTests`, `Missile3GameTests`, `SatelliteFxGameTests`.

## Verification

Command (in `port-1.20.1`, after deleting `run/world`):

`.\gradlew.bat build runGameTestServer --console=plain`

Final result (run/world deleted before the run, single game server):

- 2628 game tests complete; 14 added by this slice (`fxentities1:1`); **0 failed**;
  `All 2628 required tests passed :)`; `BUILD SUCCESSFUL in 10m 51s`; exit code 0.
- The preceding clean single-server run completed all 2628 tests with one failure: the documented
  unrelated flake `parasitemaggotisarthropodandhunts` (mob movement, listed as a known flake in
  earlier slice notes bedrock1/clientgui2/combat2/dummyable1). It was re-run once per the task
  instructions and the final run passed all 2628 tests.
- Exact log lines and verification history are saved in `merge/fxentities1/TEST_OUTPUT.txt`.
