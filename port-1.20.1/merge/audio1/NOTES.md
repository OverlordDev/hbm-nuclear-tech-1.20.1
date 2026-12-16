# Audio1 slice: missing machine/consumable playback

All sound events below were already registered by the sound slice (`com.hbm.port.sound.HbmSounds`,
362 catalog events); no new sound event, `.ogg`, lang key or recipe was added, so no count asserted
anywhere changes. This slice only adds the missing playback calls, using the already-registered
legacy keys. The 355/362-event registration and the 509 source references from `merge/sounds/NOTES.md`
are unchanged.

## How loops are ported

The original loops are client-only: `MainRegistry.proxy.getLoopedSound(...)` creates a looping
client sound instance (`AudioWrapperClient`) that the tile entity starts/stops from its client
branch, with `keepAlive` ticks. A dedicated server cannot run that instance.

`com.hbm.port.sound.LoopAudio` is the server-driven equivalent: each ported machine owns a
`LoopAudio` state (playing flag + next replay tick). While active it broadcasts the same event
from the server on the first active tick and then replays it every `intervalTicks`, where the
interval is the clip's measured duration in ticks divided by pitch (chemicalPlant 20.64 s,
pyroOperate 2.747 s, igeneratorOperate 8.0 s, turbofanOperate 6.43 s, boiler 8.604 s, motor
1.475 s, engine 2.991 s, electricHum 5.0 s, centrifugeOperate 10.0 s, fel 10.755 s), so successive
broadcasts abut instead of overlapping. Inactive ticks stop the loop (state cleared, no broadcast),
which is the server equivalent of the original `audio.stopSound()`.

Deviation, honestly stated: the vanilla server `playSound` packet has no separate attenuation
radius parameter, so the original `range` cannot be broadcast exactly. Each `LoopAudio.Spec`
records the original range for tests/documentation; volume and pitch are broadcast exactly, and
the client attenuates by vanilla volume. The original boiler/hephaestus client loops already in
the port (`machines5` renderer, volumes 0.25/0.75) are left untouched — see "already present".

`HbmSounds` gained a test-visible recorder (`startRecording`/`recorded`/`stopRecording`/`note`),
off by default: `play()` appends a `Played(key, x, y, z, volume, pitch)` record only while
recording is enabled. `Audio1GameTests` (batch `audio1`, 10 tests) uses it to capture server
broadcasts; no production behaviour changes when it is off. Vanilla stand-ins (`mob.zombie.woodbreak`,
`random.orb`) are recorded through `note()` with their original 1.7.10 names.

## Ported in this slice: server loops

Original `getLoopedSound` signatures are `(sound, x, y, z, volume, range, pitch, keepAlive)`.
"Steady" below is the volume/pitch after the original client tick's `updateVolume/updatePitch`
overrides, where they differ from the create call.

| Original call (file:line) | Event / vol / pitch / range | Condition | Port machine |
|---|---|---|---|
| `TileEntityMachinePUREX:158` `CHEMPLANT_LOOP, 1F, 15F, 0.75F, 15` | `block.chemicalPlant` 1 / 0.75 / 15 | client `didProcess` (tick :127-140, pitch pinned 0.75, vol `getVolume(1F)`) | `PurexEntity.tick` end, `didProcess`, interval 550 |
| `TileEntityMachinePyroOven:326` `"hbm:block.pyroOperate", 1.0F, 15F, 1.0F, 20` | `block.pyroOperate` 1 / 1 / 15 | client `isProgressing` (:159-185) | `PyroOvenEntity.tick`, `isProgressing`, interval 55 |
| `TileEntityMachineCombustionEngine:176` `"hbm:block.igeneratorOperate", 1.0F, 10F, 1.0F, 20` | `block.igeneratorOperate` 1 / 1 / 10 | client `wasOn` (:136-154) | `CombustionEngineEntity.tick`, `wasOn`, interval 160 |
| `TileEntityMachineTurbofan:438` `TURBOFAN_LOOP, 1.0F, 50F, 1.0F, 20` create; client overrides vol `getVolume(momentum/50F)`, pitch `momentum/200F + 0.5F + afterburner * 0.16F` (:352-353) | `block.turbofanOperate` dynamic / 50 | client `momentum > 0`; momentum 0..100 `++` while `wasOn` else `--` (:327-333) | `TurbofanEntity` (new server `momentum` field), interval `round(129/pitch)` |
| `TileEntityHeatBoiler:130` `BOILER_LOOP, 0.125F, 10F, 1.0F, 20` create, client steady vol `getVolume(1F)` (:115) | `block.boiler` steady 1 / 1 / 10 | client `isOn` (audioTime 20, :102-124) | `HeatBoilerEntity.tick`, `isOn`, interval 172 |
| `TileEntityHeatBoilerIndustrial:119` same create/steady | `block.boiler` steady 1 / 1 / 10 | client `isOn` (:91-111) | `IndustrialBoilerEntity.tick`, `isOn`, interval 172 |
| `TileEntityMachineChemicalPlant:165` `CHEMPLANT_LOOP, 1F, 15F, 1.0F, 20` | `block.chemicalPlant` 1 / 1 / 15 | client `didProcess` | `ChemicalPlantEntity.tick`, `didProcess`, interval 413 |
| `TileEntityMachineChemicalFactory:292` `CHEMPLANT_LOOP, 1F, 15F, 1.0F, 20` | `block.chemicalPlant` 1 / 1 / 15 | client any module `didProcess` | `ChemFactoryEntity.tick`, any `didProcess[i]`, interval 413 |
| `TileEntityMachineCrystallizer:159` `CHEMPLANT_LOOP, 1F, 15F, 0.75F, 15` | `block.chemicalPlant` 1 / 0.75 / 15 | client `isOn` (:131-133 pitch pinned 0.75) | `CrystallizerEntity.tick`, `isOn`, interval 550 |
| `TileEntityMachineDiesel:199` `ENGINE_LOOP, 1.0F, 10F, 1.0F, 10` | `block.engine` 1 / 1 / 10 | client `wasOn` | `DieselEntity.tick`, `wasOn`, interval 60 |
| `TileEntityMachineAssemblyMachine:193` `ELECTRIC_MOTOR_LOOP, 0.5F, 15F, 0.75F, 20` | `block.motor` 0.5 / 0.75 / 15 | client `didProcess` (pitch pinned 0.75) | `AssemblyEntity.tick`, `didProcess()`, interval 39 |
| `TileEntityMachineAssemblyFactory` `ELECTRIC_MOTOR_LOOP, 0.5F, 15F, 0.75F, 20` | `block.motor` 0.5 / 0.75 / 15 | client any module active | `AssemblyFactoryEntity.tick`, any module `didProcess()`, interval 39 |
| `TileEntityMachinePrecAss:245` `"hbm:block.motor", 0.5F, 15F, 0.75F, 20` | `block.motor` 0.5 / 0.75 / 15 | client `didProcess` | `PrecAssEntity.tick`, `didProcess`, interval 39 |
| `TileEntityMachineGasCent:270` `"hbm:block.centrifugeOperate", 1.0F, 10F, 1.0F, 20`; client pitch `(audioDuration - 10) / 100F + 0.5F`, vol `getVolume(1F)` (:254-255) | `block.centrifugeOperate` 1 / ramp / 10 | client `audioDuration > 10`, ramp `+2/-3` clamp 0..60 (:237-245) | `GasCentEntity` (new server `audioDuration`), interval `round(200/pitch)` |
| `TileEntityFEL:306` `"hbm:block.fel", 2.0F, 10F, 2.0F, 10` create; client vol `getVolume(2F)`, pitch `(audioDuration - 10) / 100F + 0.5F` (:218-219) | `block.fel` 2 / ramp / 10 | client `audioDuration > 10`; ramp condition `power > 1250 * 2^ordinal && isOn && mode != NULL && distance - 3 > 0` (:200) | `FelEntity` (new server `audioDuration`), interval `round(215/pitch)` |
| `TileEntityHeaterElectric:94` `ELECTRIC_HUM_LOOP, 0.25F, 7.5F, 1.0F, 20` create, client steady vol `getVolume(1F)` (:79) | `block.electricHum` steady 1 / 1 / 7.5 | client `isOn` (:70-88) | `HeaterEntity.Electric.tick`, `active`, interval 100 |

## Ported in this slice: one-shot plays

All at the original coordinates (`xCoord, yCoord, zCoord` unless noted), server-side only.

| Original call (file:line) | Event / vol / pitch | Port site |
|---|---|---|
| `TileEntityMachinePyroOven:105` upgrade slots 4-5 inserted | `item.upgradePlug` 1 / 1 at +0.5/+0.5/+0.5 | `PyroOvenEntity.setItem` |
| `TileEntityMachineCrystallizer:369` upgrade slots 5-6 inserted | `item.upgradePlug` 1 / 1 at +0.5/+0.5/+0.5 | `CrystallizerEntity.setItem` |
| `TileEntityMachineCyclotron:296` upgrade slots 14-15 inserted | `item.upgradePlug` 1.5 / 1 at +0.5/+1.5/+0.5 | `CyclotronEntity.setItem` (slots 10-11); the plug-item interaction sound in `CyclotronBlock:102` was already present |
| `TileEntityMachineMiningLaser:335` after block break, only with screm upgrade (`doesScream` :511-518) | `block.screm` 2000 / 1 at target +0.5 | `MiningLaserEntity.breakBlock` + new `doesScream()` (`hasUpgrade("upgrade_screm")`); inert until that item is registered (see still-missing) |
| `TileEntityHeatBoiler:230` / `...Industrial:216` `ops > 0 && rand.nextInt(400) == 0` | `block.boilerGroan` 0.5 / 1 at +0.5/+2/+0.5 | `tryConvert` in both port boilers |
| `TileEntityMachineTurbofan:243` `afterburner > 90 && rand.nextInt(30) == 0` | `block.damage` 3 / 0.95+rand·0.2 at +0.5/+1.5/+0.5 | `TurbofanEntity.tick`; `afterburner = 100` with `flame_pony` in slot 2 ported too (:184-185, item is registered) |
| `TileEntityMachineTurbofan:306` blade kill of a living entity | `mob.zombie.woodbreak` 2 / 0.95+rand·0.2 at victim | `TurbofanEntity.applyExhaust` (vanilla `ZOMBIE_BREAK_WOODEN_DOOR` stand-in, recorded as `mob.zombie.woodbreak`) |
| `TileEntityTurretChekhov:82` per shot | `turret.chekhov_fire` 2 / 1 | `TurretChekhovEntity.updateFiringTick` |
| `TileEntityTurretSentry:181` per shot | `turret.sentry_fire` 2 / 1 | `TurretSentryEntity.updateFiringTick` |
| `TileEntityTurretSentry:240` fresh target acquired | `turret.sentry_lockon` 2 / 1.5 at target | `TurretSentryEntity.seekNewTarget` override |
| `TileEntityTurretSentryDamaged:70/81` bullet half / eject half of the 10-tick cycle | `turret.sentry_fire` 2 / 1.0 resp. 0.75 | `TurretSentryDamagedEntity.updateFiringTick` |
| `TileEntityTurretRichard:139` per rocket | `turret.richard_fire` (`NTMSounds.TURRET_ROCKET`) 2 / 1 | `TurretRichardEntity.updateFiringTick` |
| `TileEntityTurretJeremy:97` per shell | `turret.jeremy_fire` (`TURRET_CANNON`) 4 / 1 | `TurretJeremyEntity.updateFiringTick` |
| `TileEntityTurretJeremy:79` `reload == 1` after decrement | `turret.jeremy_reload` (`TURRET_CANNON_RELOAD`) 2 / 1 | `TurretJeremyEntity.tick` |
| `TileEntityTurretArty:366` per shell | `turret.jeremy_fire` (`TURRET_CANNON`) 25 / 1 | `TurretArtyEntity.updateFiringTick` |
| `TileEntityTurretHIMARS:308` per rocket | `weapon.rocketFlame` (`NTMSounds.GUN_ROCKET_FLAME`) 25 / 1 | `TurretHimarsEntity.updateFiringTick` |
| `TileEntityTurretHoward:121` burst of 100 loaded | `turret.howard_reload` (`TURRET_CIWS_RELOAD`) 4 / 1 | `TurretHowardEntity.tick` |
| `TileEntityTurretHoward:139-140` per firing tick (two barrel sounds) | `turret.howard_fire` 4 / 0.9+rand·0.3 and 4 / 1.0+rand·0.3 | `TurretHowardEntity.updateFiringTick` (paired with the port's every-second-tick `loaded--`; the original plays on every firing tick — inherited port simplification) |
| `TileEntityTurretHowardDamaged:77` per 4-tick cycle | `turret.howard_fire` 4 / 0.7+rand·0.3 | `TurretHowardDamagedEntity.updateFiringTick` |
| `TileEntityTurretFritz:96` per flamer round | `weapon.flamethrowerShoot` 2 / 1+rand·0.5 | `TurretFritzEntity.updateFiringTick` |
| `TileEntityTurretTauon:133` per beam hit | `weapon.tauShoot` 4 / 0.9+rand·0.3 | `TurretTauonEntity.updateFiringTick` |
| `TileEntityTurretMaxwell:261/263` target dies: screm upgrade ? `block.screm` 20/1 at target : vanilla woodbreak 2 / 0.95+rand·0.2 at target | as listed | `TurretMaxwellEntity.updateFiringTick` death check (screm branch inert: no screm upgrade item in port, `screm` flag stays false) |
| `ItemSyringe:42/61/81/101` metal self-use; `:254/271/289/307` metal hit-use at target | `item.syringe` 1 / 1 | `MetalSyringeItem.use` (at player) / `hurtEnemy` (at target) |
| `ItemSyringe:177/324` taint self/hit | `item.syringe` 1 / 1 | `TaintSyringeItem.use` / `hurtEnemy` |
| `ItemSimpleConsumable:155/162/167` antidote/poison/awesome via `giveSoundAndDecrement(source, ...)` (:61-65) | `item.syringe` 1 / 1 at source | `SimpleSyringeItem.apply` (once per self/hit use) |
| `ItemSimpleConsumable:115/128` iv_empty / iv_xp_empty donation | `item.syringe` 1 / 1 | `IvItem` `DONATE_BLOOD` / `DRAIN_XP` (only on the successful branch, like the original) |
| `ItemSimpleConsumable:121` iv_blood | `item.radaway` 1 / 1 | `IvItem.BLOOD` |
| `ItemSimpleConsumable:134` iv_xp | `random.orb` 1 / 1 (vanilla `EXPERIENCE_ORB_PICKUP`) | `IvItem.XP` (recorded as `random.orb`) |
| `ItemFilter:69` (`NTMSounds.FILTER_SCREW`, `NTMSounds:144`) filter installed | `item.gasmaskScrew` 1 / 1 at player | `MaskFilterItem.use` after a successful install only. Sneak-removal has no sound in the original (`ArmorGasMask:194-209`) and none was added |
| Fluid valve/switch pitch envelope already ported (`FluidValve:60/63`, `FluidSwitch:58/64`: open/on 1.0, close/off 0.85, `block.reactorStart` 1.0) | — | now routed through `LoopAudio.valvePitch` in `FluidValveBlock`/`FluidSwitchBlock` (values unchanged); counter valve always 1.0 (`TileEntityFluidCounterValve:95`) already present |

## Already present in the port before this slice (verified, not duplicated)

- Press operate: `PressEntity:101` (`block.pressOperate` 1.5/1 at full travel) matches
  `TileEntityMachinePress:100`. The `epresschamber` note predates the press slice.
- RadAway items: `RadAwayItem:36` `item.radaway` 1/1 (`ItemSimpleConsumable:87`).
- Centrifuge loop: client `CentrifugeAudio` + `CentrifugeClient` (pitch ramp
  `(audioDuration - 10) / 100F + 0.5F`, volume 1) matches `TileEntityMachineCentrifuge:291` and
  its client ramp. Note the pre-existing registration split: the client loop uses
  `CentrifugeRegistration.CENTRIFUGE_LOOP` (`hbm:block.centrifuge_operate`), while the catalog
  event for legacy key `block.centrifugeOperate` is a separate registration — both registered,
  neither added by this slice.
- `machines5` boiler/hephaestus attenuation: client loop in `MachineRenderer.animate`
  (boiler 0.25, hephaestusRunning 0.75 at y+5) matches the tower/refinery and hephaestus
  originals. No server loop was added there (would double-play on a real client).
- Gas turbine client loop (`powergen2` `MachineScreen.RunningSound`, `block.turbinegasRunning`),
  machines3 motor/engine client loop (`machines3` `MachineRenderer`), broadcaster and door
  client loops, soyuz/lambda pad plays: all pre-existing.
- Base vent hiss for polluting machines: port `TileEntityMachinePolluting.vent()` plays the
  `FIRE_EXTINGUISH` stand-in at 0.1/1.5 with the original 1-in-3 chance on smoke-overflow vent
  (`TileEntityMachinePolluting:64-68`, original `random.fizz`). The pyro oven overrides `vent()`
  in both original (`TileEntityMachinePyroOven:321`) and port (flag only) — no hiss there by
  design, only the tower effect flag.
- Fluid valve/switch/counter `block.reactorStart` plays (above).

## Skipped, with reasons

- Combustion-engine door animation: client-only TESR state (`doorAngle`/`playersUsing`
  swing in `TileEntityMachineCombustionEngine:124-134`); the port entity has no door state and
  no TESR for this machine. It has no audio component; left for a renderer slice.
- Feldspar/fusion variable loops (`FEL` is ported above; `FusionTorus` fusion-reactor loop with
  `getVolume(speed)`/pitch `speed`, `FusionMHDT`/`FusionKlystron` turbine/FEL loops,
  `LargeTurbine`/`IndustrialTurbine` speed-driven loops, `BatteryREDD` fensuHum): pitch/volume
  are continuous functions of unbounded speed state that the port entities do not carry;
  a server replay at those formulas needs that state ported first. Deferred, not silent.
- `TileEntityMachineAutosaw`/`Thresher` engine loops (random pitch at loop creation) and
  `TileEntityMachineIntake` motor loop: the port's machines3 client renderer already loops
  `block.motor`/`block.engine` for its intake/diesel family; autosawicf has no client loop
  driver in the port and its creation-time random pitch has no server equivalent. Deferred.
- Upgrade-insert `item.upgradePlug` clicks on machines outside this slice's scope
  (arc welder, soldering station, oil drill, sawmill/stirling/strand-caster blocks, foundry
  casting): several are already present in the port (pile, radiobox, conveyor press, machines3
  screwdriver path, muffler). The remaining ones are one-line-per-machine clicks in other
  slices' `setItem` methods; left as documented remaining gaps rather than scattered edits.
- Turret open/close inventory sounds (`TileEntityTurretBaseNT:848/853`, `block.openC/closeC`):
  client-GUI triggers with no server-side open/close event in the port menu flow. Events are
  registered; playback skipped (would need a client menu hook).
- Ammo press and coker: the originals have **no** sound calls at all
  (`TileEntityMachineAmmoPress`, `TileEntityMachineCoker` — animation/flag only). Nothing to port.
- Cyclotron itself has no operating loop in the original (only the upgrade-plug sounds,
  already present, plus the new upgrade-slot click above).

## Still missing (verified by test)

- `upgrade_screm` item is not registered (`hbm:upgrade_screm` = AIR), so the mining-laser
  screm branch and the Maxwell screm branch stay inert until an item slice registers it.
  `flame_pony` **is** registered, and the turbofan `afterburner = 100` branch is now ported.

## Registration / merge wiring

No new registration is needed: every event above already exists in `HbmSounds` (362 events).
`LoopAudio` and the `HbmSounds` recorder are plain classes with no DeferredRegister, so there
is nothing to wire into `HbmPort` at merge. `Audio1GameTests` is discovered by the standard
`@GameTestHolder` scan. No change to `HbmPort.java`, existing lang files, or asserted counts.

## Tests

`Audio1GameTests` (batch `audio1`, 10 tests): registry completeness for all 30 referenced
events; loop spec + turbofan/valve formula edges; loop start/stop/no-duplicate via the recorder;
boiler, combustion-engine and turbofan loop triggers on placed machines; fluid-valve pitch
envelope through `FluidValveBlock.use`; metal/simple/taint syringe sounds (exactly once each);
damaged-sentry 0.75/1.0 eject/fire pitches; mask filter-screw sound + install; still-missing
absence (`upgrade_screm`) and already-present registrations (centrifuge loop event, press).
Client playback itself cannot be auditioned in the dedicated-server GameTest; the recorder
captures the server broadcasts a client would hear. See `TEST_OUTPUT.txt`.
