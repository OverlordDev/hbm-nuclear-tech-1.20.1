# config1 — original configuration system (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.config`. Entry points: `ConfigRegistration.registerConfig()` /
`ConfigRegistration.register(IEventBus)` (both guarded), wired in this worktree by the
`@Mod.EventBusSubscriber` `FMLConstructModEvent` handler in the same class. `HbmPort.java` was
not edited.

Original sources read in full: `src/main/java/com/hbm/config/{GeneralConfig, CommonConfig,
MachineConfig, MachineDynConfig, MobConfig, RadiationConfig, VersatileConfig, BombConfig,
ToolConfig, WeaponConfig, ServerConfig, ClientConfig, PotionConfig, WorldConfig,
StructureConfig, RunningConfig}.java`, plus the call sites of the listed gates in the port
(`PollutionHandler`, `GlyphidConfig`/`GlyphidSpawnerBlockEntity`, `PlantsRegistration`,
`RtgPelletItem`/`RtgPellets`, `PrecAssRecipes`, `AssemblyRecipe`, `ExposureChamberRecipes`,
`LegacyEntity` (pile), `Chimney*`, `NukeConfig` consumers, `GasExposure`, turret CIWS,
`ToolAbilityConfig`, `AnvilSmithingRecipe`, `CrucibleEntity`).

## Design

- One SERVER config, `hbm.toml`, spec in `HbmConfig` (698 lines). SERVER follows the port's
  existing slice configs (`hbm-crates.toml`, `hbm-plants.toml`, `hbm-rad2.toml`); all wired
  values are server-side gameplay. Category names, option names, defaults and TOML comments
  are the original `loadFromConfig` ones. Dotted original names (e.g.
  `1.01_enableMyceliumSpread`) become nested TOML tables under night-config, which is how
  Forge writes dotted keys; the specs read/write them correctly (verified in the generated
  `run/world/serverconfig/hbm.toml`).
- Where a 1.7.10 field initializer disagrees with the `createConfig...` default, the config
  default is used (the runtime value in 1.7.10): debug-mode-style traps avoided for
  `pollutionMult` (field 3, config 1), `scoutThreshold` (5 -> 1), `largeHiveThreshold`
  (30 -> 20), `rampantScoutSpawnThresh` (14 -> 13), tool recursion (500 -> 1000, stone
  true -> false), MobConfig chance arrays (grunts -40 -> -45 modifier etc.),
  `structureMaxChunks` (12 field / 16 config — not in spec, see below).
- Effective-value accessors replicate the original load-time forcing at read time, in
  `HbmConfig`: 528 sub-flags read false while 528 is off (ReaSim/Bosnia/NetherBurn/
  Pressurized/Explosive/Gravity only, exactly the original forced list); LBSM reads false
  while 528 is on; rampant forces its sub-flags on, `scoutThreshold = 0.1`,
  `scoutSwarmSpawnChance = 1`, bombardier minimum-soot 1 -> 0 and `pollutionMult` 1 -> 3;
  `VersatileConfig.rtgDecay() = enable528 || doRTGsDecay`,
  `scaleRTGPower() = enable528 || scaleRTGPower`, long/short decay chances and
  `getSchrabOreChance()` formulas are ported verbatim. `true528()` / `trueExp()` /
  `trueRam()` follow the originals (`trueExp` drops the `PrecAssRecipes.modified` term: the
  port has no such flag).
- Every accessor falls back to the original default if the spec is not loaded yet
  (`ForgeConfigSpec` throws before load in some paths). Values captured at registration time
  therefore keep the defaults the replaced constants had; runtime reads after server start
  see the file values.
- `ConfigRegistration` also attaches a `ModConfigEvent` (loading/reloading, file
  `hbm.toml`) listener that calls `HbmConfig.syncToolAbilityConfig()`, copying the central
  tool values into the mutable `ToolAbilityConfig` fields the ability framework reads.
- `MachineDynConfig` + `IConfigurableMachine` port the dynamic machine config (see below).
  `MachineDynConfig.initialize()` runs from `ConfigRegistration` and creates
  `<config>/hbmConfig/hbmMachines.json` with the original info comment and the crucible entry
  at its defaults (verified in the test run's `run/config/hbmConfig/hbmMachines.json`).

## Merge calls needed

In `HbmPort`'s constructor (merge-owned; not edited here), any one of:

```java
ConfigRegistration.registerConfig();
```

or `ConfigRegistration.register(modBus);` — both are guarded, and the self-registration above
makes even that optional in this worktree. No other call sites or event listeners are needed:
the config-load sync listener is attached by `register(IEventBus)` and by the
`@Mod.EventBusSubscriber` scan.

## Option table (spec; defaults are the original runtime defaults)

### 01_general (GeneralConfig)

| Option | Default | Wired path |
|---|---|---|
| `1.01_enableMyceliumSpread` | false | `BlockMush.randomTick`, OR-ed with the plants slice's own `hbm-plants.toml` value (both false by default) |
| `1.99_enableExpensiveMode` | false | `AssemblyRecipe.effectiveInputFluid*` (consumed by `AssemblyEntity`), `ExposureChamberRecipes.getRecipe`, `trueExp()` |

### 528 (GeneralConfig)

| Option | Default | Wired path |
|---|---|---|
| `enable528Mode` | false | `PrecAssRecipes.available` (legacy `ENABLE_528` stand-in kept as OR), `LegacyEntity.life()/lithiumLife()` (pile), RTG/decay forcing above |
| `X528_forceReasimBoilers` | true | effective accessor only (RBMK ReaSim dial path is not ported) |
| `X528_enableColtanDeposit` | true | spec only (coltan deposit worldgen not ported) |
| `X528_enableColtanSpawning` | false | `true528()` |
| `X528_enableBosniaSimulator` | true | effective accessor only (mine-spawn worldgen not ported) |
| `X528_enable528NetherBurn` | true | effective accessor only (`EntityEffectHandler` nether-burn not ported) |
| `X528_enable528PressurizedRecipes` | true | effective accessor only (chem-plant pressure buckets are baked into recipe JSON at pressure 0) |
| `X528_enable528ExplosiveEnergistics` | true | effective accessor only (AE2 compat hook not ported) |
| `X528_enable528MachineGravity` | true | effective accessor only (machine tilt not ported) |
| `X528_oreColtanFrequency` | 2 | `true528()` (`<= 2` term), `coltanRate()` |

### LESS BULLSHIT MODE (GeneralConfig)

| Option | Default | Wired path |
|---|---|---|
| `enableLessBullshitMode` | false | `enableLBSM()` (forced off in 528), `schrabOreChance()`, anvil tier |
| `LBSM_shortDecay` | true | `longDecayChance()`/`shortDecayChance()` (storage-drum tick itself is not ported) |
| `LBSM_recipeSimpleArmor` / `...Tool` / `...Alloy` / `...Chemistry` / `...Centrifuge` / `...Crafting` / `...Medicine` | true | spec + effective accessors only; the simplified recipe variants are data built at registration in 1.7.10 and were dropped when the port generated JSON at defaults (see Deviations) |
| `LBSM_recipeUnlockAnvil` | true | `AnvilSmithingRecipe` constructor (tier -> 1 when LBSM on) |
| `LBSM_safeCrates` / `LBSM_safeMEDrives` | true | spec only (hazard-transformer registration is not ported that way) |
| `LBSM_schrabOreRate` | 20 | `schrabOreChance()` |

### 09_machines (MachineConfig)

| Option | Default | Wired path |
|---|---|---|
| `9.00_scaleRTGPower` | false | `RtgPelletItem.power` (scaled power) |
| `9.01_doRTGsDecay` | true | `RtgPelletItem.update`/`heat`, `RtgEntity.heatMax()` |

### 12_mobs (MobConfig, glyphid half)

| Option | Default | Wired path |
|---|---|---|
| `12.G00_enableHives` | true | `GlyphidHiveFeature.shouldGenerate` |
| `12.G01_hiveSpawn` | 256 | `GlyphidHiveFeature.shouldGenerate` (`nextInt(hiveSpawn)`, non-positive guarded to 256) |
| `12.G02_scoutThreshold` | 1.0 | `GlyphidSpawnerBlockEntity.tick` |
| `12.G07_spawnMax` | 50.0 | spawner tick |
| `12.G08_targetingThreshold` | 1.0 | `EntityGlyphid.useExtendedTargeting` |
| `12.G10_scoutSwarmSpawn` | 3 | spawner tick (`nextInt(chance + 1)`, original quirk kept) |
| `12.G11_largeHiveChance` | 5 | `EntityGlyphidScout.largeHiveChance` |
| `12.G12_largeHiveThreshold` | 20 | spec only (no ported reader; the old `GlyphidConfig` constant 30 was the field initializer) |
| `12.G13_waypointDebug` | false | spec only (waypoint rendering not ported) |
| `12.GS01_baseSwarmSize` / `GS02_swarmScalingMult` / `GS03_sootStep` | 5 / 1.2 / 50 | `GlyphidSpawnerBlockEntity.createSwarm` |
| `12.GS04_swarmCooldown` | 120 (seconds) | spawner tick (`* 20` ticks, as the original load did) |
| `12.GC01..08_*Chance` | (grunts 50/-45/0, brawler 10/30/1, bombardier 20/-15/1, blaster -5/40/5, digger -15/25/5, behemoth -30/45/10, brenda -50/60/20, johnson -50/60/50) | `GlyphidSpawnerBlockEntity.chanceFor(int)`; the spawner table's own arrays keep the defaults for tests that read them |
| `12.R01_rampantMode` | false | forcing (below), `GlyphidSpawns`, chimneys, `trueRam()` |
| `12.R02_rampantScoutSpawn`, `R03_rampantExtendedTargeting`, `R04_rampantDig`, `R05_rampantGlyphidGuidance` | false | `GlyphidSpawns.rampantScoutPopulator`, `EntityGlyphid.useExtendedTargeting`/`canDig`; guidance has no ported reader inside glyphids (its original reader only stored the sleep target) |
| `12.R02.1_rampantScoutSpawnThresh` / `R02.2_...Chance` | 13.0 / 1400 | `GlyphidSpawns` |
| `12.R06_rampantSmokeStackOverride` | 0.4 | `ChimneyBrickEntity.getPollutionMod` (0.4), `ChimneyIndustrialEntity` (0.4 / 2) while rampant |
| `12.R07_scoutInitialSpawn` | false | spec only (unused upstream too: no reader in 1.7.10 either) |
| `12.R08_pollutionMult` | 1.0 | `PollutionHandler.incrementPollution` — the single choke point, so every emission path is scaled, decrements included (decrement calls increment with a negative amount in the original too) |

Rampant load-time forcing replicated at read time: sub-flags on, `scoutThreshold = 0.1`,
`scoutSwarmSpawnChance = 1`, bombardier min-soot 1 -> 0, `pollutionMult` 1 -> 3,
`sootFogThreshold *= pollutionMult` (accessor; fog rendering not ported).

### 13_radiation / 14_hazard / 16_pollution (RadiationConfig)

| Option | Default | Wired path |
|---|---|---|
| `RADIATION_00_enableContamination` | true | `EntityRadiation` get/set/increment |
| `RADIATION_01_enableChunkRads` | true | `RadiationData`, `RadiationEvents` |
| `AMBIENT_00_nether` | 0.1 | `EntityRadiationHandler` nether minimum |
| `FOG_00_threshold` / `FOG_01_threshold` | 100 / 20 | spec only (radiation fog not ported; `fogCh` keeps its `setDef` guard) |
| `RADWORLD_00_toggle` / `01_amount` / `02_minimum` / `03_regrow` | true / 10 / 20 / false | spec only (world-radiation block edits not ported) |
| `RADIATION_99_enablePRISM` | false | spec only (PRISM handler not ported) |
| `HAZ_00_disableAsbestos` / `HAZ_01_disableCoaldust` | false | `GasExposure.asbestosDisabled()/coalDisabled()` (constants kept, OR-ed) |
| `HAZ_02..06_disableHot/Explosive/Hydroactive/Blinding/Fibrosis` | false | spec only (no ported reader checks them) |
| `POL_00_enablePollution` | true | `PollutionHandler` readers/writers, `PollutionEvents` |
| `POL_01_enableLeadFromBlocks`, `POL_02_enableLeadPoisoning`, `POL_03_enableSootFog` | true | spec only (lead/fog effects not ported) |
| `POL_04_enablePoison` | true | `PollutionHandler.applyEntityEffects` |
| `POL_05_buffMobThreshold` | 15.0 | spec only (`decorateMob` soot-buff handler not ported) |
| `POL_06_sootFogThreshold` / `POL_07_sootFogDivisor` | 35.0 / 120.0 | spec only (fog not ported) |
| `POL_08_smokeStackSootMult` | 0.8 | spec only (no ported reader; chimneys use their own mods above) |

### 03_nukes / 06_explosions (BombConfig)

All 14 radii (`gadget 150, boy 120, man 175, mike 250, tsar 500, prototype 150, fleija 50,
missile 100, mirv 100, fatman 35, nuka 25, aSchrab 20, solinium 150, n2 200`) are in the spec.
Runtime-evaluated reads go through `HbmConfig`: `NukeBomb2Kind.radius()` (fleija/man-for-tsar/
prototype/solinium/n2, keeping the original tsar-reads-manRadius quirk), `NukeBomb2Block`
detonate radii, `NukeExplosion.falloutScale` (`6.03_falloutRange`), MK5 budgets
(`6.02_mk5BlastTime` in `NukeExplosion` tick + `FalloutRain`), `FalloutRain` delay
(`6.04_falloutDelay`), `NukeMK3Explosion.speed` (`6.01_blastSpeed`). Enum-captured radii keep
the `NukeConfig` constants: `NukeBombKind` (gadget/boy/man/mike) and `Missile4Type`
(missile/mirv/doomsday) capture values at class init, and `NukeConfig` documents this.
`6.00_limitExplosionLifespan` (0), `6.05_enableChunkLoading` (true) and
`6.06_explosionAlgorithm` (2) are spec-only (no ported reader branches on them).

### 11_tools (ToolConfig) and 07_missile_machines (WeaponConfig)

`11.00_recursionDepth` 1000, `11.01_recursionStone` false, `11.02_recursionNetherrack` false
and the ten `11.03..12` ability toggles (all true) are in the spec; the six abilities the port
reads (`hammer, vein, luck, silk, furnace, explosion`) plus the recursion values sync into
`ToolAbilityConfig` on config load. `shredder/centrifuge/crystallizer/mercury` have no ported
reader. `7.03_ciwsAccuracy` (50) is read by `TurretHowardEntity` and
`TurretHowardDamagedEntity` (the latter halved, as before).

## The gates in detail

- **pollutionMult**: `PollutionHandler.incrementPollution` now multiplies by
  `(float) HbmConfig.pollutionMult()` instead of the constant 1. Everything that emits
  (machines via `pollute`, fluid traits, chimneys, crucible) flows through that one method, as
  in the original. Default 1.0 (3.0 under rampant when configured 1) preserves current
  behaviour exactly.
- **enableMycelium**: `BlockMush.randomTick` accepts the central value OR the plants-slice
  value. Default both false. The merge may drop `hbm-plants.toml`'s define later; until then
  either file turning the option on enables spread.
- **Hives**: the placed feature no longer carries a `minecraft:rarity_filter`; the
  1-in-`hiveSpawn` roll moved into `GlyphidHiveFeature.shouldGenerate`, called by `place()`
  before `placeHive`. At the default 256 the odds are identical to the former JSON filter.
  `placeHive` itself stays ungated (direct port of the generation body; scouts and tests call
  it), matching the original split where the gate sat in `HbmWorldGen`.
  `HiveWorldgenGameTests` was updated for the 4-modifier placement (same test count).
- **RTG decay config**: `RtgPelletItem.power/update/heat` implement `VersatileConfig`
  semantics. Gold/lead heat becomes 100/200 with decay off (the original `ModItems`
  conditional, now evaluated at runtime instead of registration — same values at the default).
  `RtgEntity` clamps to `rtgDecay() ? 600 : 200` per tick; `HEAT_MAX` (600) remains the GUI
  scale constant. All RTG consumers (`RtgPellets.updateRtgs`, radiolysis, legacy DiFurnace,
  RTG furnace) already funnel through `power()/update()`, so they inherit the gates.
- **Expensive mode**: (a) `ass.pwrheatex` — `AssemblyRecipe.effectiveInputFluid()` returns the
  `fluid_input_ex` alternate when expensive mode is on; `AssemblyEntity` setup/consume now use
  the effective fluid. This is the one `inputFluidsEx` recipe in the port. (b) Exposure
  chamber — the sparkticle recipe switches ingredient to
  `item_expensive_degenerate_matter` (which exists since the exp splice) and the schrabidate
  recipe stops matching, exactly as the original registration branch. (c) `inputItemsEx`
  alternates (28+ assembly recipes) and the PrecAss chance/reclaim alternates stay dropped:
  the port's recipe data does not carry the alternate inputs/chances (they would need a
  data field on `AssemblyRecipe`/`PrecAssRecipe` populated from 1.7.10
  `AssemblyMachineRecipes`/`PrecAssRecipes`), so expensive mode cannot change those recipes
  yet. The flag itself, `trueExp()`, and the two expressible paths above are wired.
- **528 mode**: `PrecAssRecipes.available` now also opens when the central flag is on (the
  legacy `ENABLE_528` boolean is kept as an OR for the existing orbus tests). Pile lifetimes
  follow `enable528` (75000/50000 vs 50000/30000). Assembly `setPools528` pools stay dropped:
  the ported assembly JSONs carry no 528 pool field (the recipes that had one in 1.7.10 are
  present unpooled), so the flag cannot gate them without regenerating that data with a
  `pool_528` field; documented here rather than faked. The annihilator milestone table stays
  empty for the same data reason (payouts are blueprint items the port has, but the milestone
  amounts/pools were never ported; see `AnnihilatorMilestones`).
- **Machine overrides (`MachineDynConfig`)**: framework ported with the exact file protocol
  (defaults -> file overlay -> full rewrite with the original info comment, per-machine
  try/catch). Dummy-instance collection is replaced by (name, reader, writer) entries over
  static fields, because port block entities have no no-arg constructor. Wired machine:
  **crucible** (`CrucibleEntity` implements `IConfigurableMachine`, original keys
  `I:recipeCapacity`, `I:wasteCapacity`, `I:processHeat`, `D:diffusion`, `I:heatCap` and
  defaults). The other original `IConfigurableMachine` machines are not wired because their
  ported equivalents have no mutable static fields: stirling/steam engine (`Engine` uses
  literals + construction-time tanks), towers, condensers, pumps, ashpit, converters, radars,
  chungus, rotary furnace and `ModuleBurnTime` (burn-time tables are per-item data in the
  port). Registering them later is one `MachineDynConfig.register(...)` call each. Note the
  crucible's static-field design means `hbmMachines.json` edits apply at startup only, as in
  the original.
- **LBSM**: master flag, decay chances, schrab rate and the anvil-tier constructor override
  are wired. The simplified-recipe variants (armor/tool/alloy/chemistry/centrifuge/crafting/
  medicine) were registration-time recipe-table choices in 1.7.10; the port generated its
  JSON/code tables at the defaults, so toggling LBSM at runtime cannot add/remove those
  recipes without regenerating data. The flags are in the spec with effective accessors.

## Not in the spec (no ported code path consults them)

- `WorldConfig` ore/structure/meteor frequencies and `StructureConfig` spawn weights/chunk
  ranges: port worldgen is datapack JSON with fixed chances; there is no Java reader to wire.
  Adding them to the TOML without readers would be dead config.
- `ClientConfig` (`RunningConfig` JSON): client HUD/rendering options; the client side is
  largely unported and Forge SERVER config cannot carry client values.
- `PotionConfig` numeric IDs: 1.20.1 potion effects are registry objects; the ID options are
  meaningless. `8.S0_potionSickness` (OFF/NORMAL/TERRARIA) has no ported reader
  (`VersatileConfig.applyPotionSickness` callers exist but potion-sickness itself is not
  ported as an effect).
- `WeaponConfig` drop toggles (`10.00_dropCell` etc.) and `linearAnimations`: no ported
  reader (dropped-item handlers / client animations not ported).
- `ServerConfig` (`hbmServer.json`): crate entries already live in `hbm-crates.toml`
  (`CRATE_OPEN_HELD`, `CRATE_KEEP_CONTENTS`, wired); mine-damage and similar values have no
  ported readers. `GeneralConfig.enableVirus` already lives in `hbm-rad2.toml` (wired in
  `CrystalVirus`). Remaining `GeneralConfig` flags (debug mode, dungeons, mines, guns,
  crosshairs, skyboxes, guide book, ...) have no ported readers; they were not copied into
  the spec to avoid dead options. `enable528PressurizedRecipes` etc. are in the spec with
  effective accessors ready for their (unported) readers.

## Deviations and behaviour changes

1. Defaults preserve current port behaviour everywhere except where the port's constant was
   the 1.7.10 *field initializer* rather than the config default and the value is actually
   consulted: none of the wired paths change at defaults. (`GlyphidConfig.LARGE_HIVE_THRESHOLD`
   30 is still there but unread; the spec default is the config-correct 20.)
2. Hive rarity: JSON `rarity_filter 256` replaced by the in-feature roll (same odds at
   default). `HiveWorldgenGameTests` updated (4 placement modifiers; same test count).
3. Mycelium has two live sources (central `hbm.toml` OR slice `hbm-plants.toml`) until the
   merge removes the slice-local define.
4. `PollutionConfig.POLLUTION_MULTIPLIER` / `ENABLE_*` constants and the `GlyphidConfig`,
   `RadiationConfig`, `NukeConfig` constants remain as documented defaults; runtime reads go
   through `HbmConfig`. Enum-captured nuke radii (`NukeBombKind`, `Missile4Type`) keep the
   constants (registration-time capture, documented in `NukeConfig`).
5. `Bedrock1GameTests` contained two stale counts that already failed at base commit
   `d3477e904` independent of this slice (verified against the other suites asserting the
   same tables and the recipe JSON counts): combination 46 -> **47** (16 + sodalite + 30
   bedrock roasts; `UtilMachinesGameTests` and `Recipes2bGameTests` already expect 47) and
   crystallizer manager entries 226 -> **227** (4 + quartz_sand + 222 bedrock;
   `OreProcGameTests` already expects 227 and the JSON count is 227). Both assertions stay
   exact counts, only corrected. No other asserted count changes: assembly 547/544, chemplant
   82, anvil, plasma-forge, PUREX, Bobmazon etc. are untouched by this slice and their tests
   pass unchanged.
6. PrecAss expensive chances and assembly `inputItemsEx` remain dropped (data not carried);
   assembly 528 pools remain dropped (no `pool_528` data). Both need a recipe-data slice,
   now unblocked on the config side.
7. `MachineDynConfig.initialize()` rewrites `hbmMachines.json` at every startup (original
   behaviour), including in the GameTest run directory.

## Tests

New batch `config1` in `ConfigGameTests` (12 tests): registration+defaults;
pollution multiplier (incl. decrement); pollution enable toggle; hive gating (+hiveSpawn
guard); mycelium spread on/off; RTG decay/scale/528 forcing incl. `RtgEntity.heatMax()`;
expensive assembly fluid + exposure-chamber branch; 528 prec-assembler visibility + pile
lifetimes + `true528()`; rampant forcing incl. chimney mods; `hbmMachines.json` crucible
override + missing-key retention + rewrite; tool-config sync + LBSM anvil tier/schrab rate;
nuke fallout scale + fleija radius. Every test restores each spec value it touches (and the
legacy `PrecAssRecipes.ENABLE_528`, crucible statics and `ToolAbilityConfig` fields) in a
finally block.

Updated existing tests: `HiveWorldgenGameTests` (placement shape, see above) and the two
`Bedrock1GameTests` counts (see Deviations 5). No other existing test was edited.

## Lang

`merge/config1/lang_<code>.json` (10 locales) carries only the nine `config.hbm.*`
translation keys actually attached via `ForgeConfigSpec.Builder.translation(...)` to the
headline options (mycelium, expensive, 528, RTG scale/decay, hives, hive spawn, rampant,
pollution multiplier). No new items/blocks/textures. The merge copies these keys into the
corresponding `assets/hbm/lang/<code>.json` files.

## Files

New: `config/HbmConfig.java` (698), `config/ConfigRegistration.java` (73),
`config/MachineDynConfig.java` (158), `config/IConfigurableMachine.java` (36),
`config/ConfigGameTests.java` (530), this NOTES + `TEST_OUTPUT.txt` + 10 lang fragments.

Modified (wiring only): `PollutionHandler`, `PollutionEvents`, `PollutionConfig` (doc),
`RadiationData`, `EntityRadiation`, `RadiationEvents`, `EntityRadiationHandler`,
`BlockMush`, `PlantsRegistration` (accessor), `GlyphidHiveFeature`,
`placed_feature/glyphid_hive.json`, `RtgPelletItem`, `RtgPellets`,
`SlopperRadiolysisRegistration`, `RtgEntity`, `PrecAssRecipes`, `AssemblyRecipe`,
`AssemblyEntity`, `ExposureChamberRecipes`, `LegacyEntity`, `Channel`,
`ChimneyBrickEntity`, `ChimneyIndustrialEntity`, `GlyphidSpawnerBlockEntity`,
`GlyphidSpawns`, `EntityGlyphid`, `EntityGlyphidScout`, `GlyphidConfig` (doc),
`GasExposure`, `BlockOutgas`, `TurretHowardEntity`, `TurretHowardDamagedEntity`,
`TurretEntity` (doc), `NukeExplosion`, `FalloutRain`, `NukeBomb2Kind`, `NukeBomb2Block`,
`NukeMK3Explosion`, `NukeConfig` (doc), `AnvilSmithingRecipe`, `CrucibleEntity`,
`HiveWorldgenGameTests`, `Bedrock1GameTests` (counts).
