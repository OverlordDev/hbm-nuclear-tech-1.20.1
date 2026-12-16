# Pollution2 slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.pollution` (plus wiring edits in diesel, firebox, rotary furnace and refinery).

This slice closes the edges left open by `merge/pollution/NOTES.md`: smoke tanks that were
exposed but never consumed, and the omitted entity effects (lead poisoning, hazmat gates, the
soot mob-spawn buff, soot fog, refinery on-fire). The chimneys themselves were already ported by
the utilmachines slice (`ChimneyEntity.transferFluid`, 0.25 / 0.1 modifiers, ash/soot capture);
what was missing was senders that actually feed them and every effect below.

## Files

New:

- `pollution/LeadMobEffect.java` - port of `HbmPotion.lead`.
- `pollution/LeadDamageSource.java` - port of `ModDamageSource.lead` (data-driven damage type).
- `data/hbm/damage_type/lead.json` - the `lead` damage type (scaling never, effects hurt).
- `pollution/PollutionFog.java` - soot-fog math/state (common, testable).
- `pollution/PollutionSyncNetwork.java` - `hbm:pollution_sync` channel (PermaSync pollution slice).
- `pollution/PollutionFogClient.java` - client fog/tint handlers (client only, explicit registration).
- `pollution/Pollution2Registration.java` - lead effect + channel registration, self-registering.
- `pollution/Pollution2GameTests.java` - 11 game tests, batch `pollution2`.
- `merge/pollution2/lang_<code>.json` x10 - `effect.hbm.lead` + `death.attack.lead` only.

Edited port files (wiring):

- `pollution/PollutionHandler.java` - lead half of `applyEntityEffects` with hazmat gates,
  `applyLeadFromBlock`, `decorateMob` (mob spawn buff), `pollutionAt` (sync values), buff UUIDs.
- `pollution/PollutionEvents.java` - entity-join buff hook, block-break lead hook, per-tick
  perma-sync sends.
- `pollution/PollutionSources.java` - `REFINERY_ON_FIRE_SOOT`, `ROTARY_FURNACE_SOOT` constants
  (the pinned 7-row `SOURCES` table is unchanged, like the pyro/coker precedent).
- `pollution/PollutionConfig.java` - stale "not ported" comments corrected.
- `machine/diesel/DieselEntity.java` - `getSendingTanks()` returns the three smoke tanks;
  `canConnect` also accepts the smoke types.
- `machine/firebox/FireboxEntity.java` - implements `IFluidStandardSender`; smoke sending tanks,
  empty `getAllTanks()`, horizontal smoke-only `canConnect` (all original `TileEntityFireboxBase`).
- `machine/workshop/RotaryFurnaceEntity.java` - now extends `TileEntityMachinePolluting`
  (`super(5, 50)` smoke buffer), pollutes while progressing, smoke tank joins sending tanks.
- `machine/oil/RefineryEntity.java` - `hasExploded`/`onFire` state, `explode()`,
  `tryExtinguish(ExtinguishType)`, on-fire tick branch, zero fluid speeds when exploded, NBT keys.
- `machine/diesel/DieselGameTests.java` - sending-tanks assertion 0 -> 3 (see Test count updates).
- `machine/oil/RefineryGameTests.java` - exploded/onFire assertion inverted (see below).

`HbmPort.java` is not edited. The slice self-registers through
`Pollution2Registration.onConstruct(FMLConstructModEvent)`; see Merge calls.

## Mechanic / formula table (exact original values)

### Smoke consumption (chimneys)

| Path | Formula | Original |
|---|---|---|
| Brick stack consumption | `(long)(mB * 0.25) / 100` SOOT (rampant: `rampantSmokeStackOverride`) | `TileEntityChimneyBrick.getPollutionMod` |
| Industrial stack consumption | `(long)(mB * 0.1) / 100` SOOT (rampant: override / 2), captures soot too | `TileEntityChimneyIndustrial` |
| Diesel sending tanks | `{smoke, smoke_leaded, smoke_poison}` (100 mB buffers) | `TileEntityMachineDiesel.getSendingTanks` |
| Firebox sending tanks | `{smoke, smoke_leaded, smoke_poison}`, `getAllTanks` empty, `canConnect`: horizontal + smoke only | `TileEntityFireboxBase` |
| Rotary furnace smoke | `pollute(SOOT, SOOT_PER_SECOND / 10)` = 0.004 per progressing tick with burn time left, 50 mB buffer; sending `{tanks[2], smoke}`, all tanks append `smoke` | `TileEntityMachineRotaryFurnace` |
| Already sending (verified, unchanged) | Combination oven `{tank, smoke x3}`, PyroOven `{tanks[1], smoke}`, GasTurbine `{tanks[3], smoke x3}`, Turbofan `{blood, smoke x3}`, CombustionEngine `getSmokeTanks()`, CustomMachine outputs + smoke tanks, HeaterOilburner burner `smoke` array | respective `getSendingTanks` |

No other polluting machine was found unsent: every `TileEntityMachinePolluting` subclass in the
original either sends its smoke tanks (above) or, like the pyro oven, only the SOOT tank
(`{tanks[1], smoke}` - ported that way already). Boilers and RBMK have no pollution call in the
original (nothing to wire); the flare already routes through `FluidTrait.onRelease`.

### Ambient lead poisoning (`EntityEffectHandler.handlePollution`, every 60 entity ticks at eye)

| Heavy metal | Effect |
|---|---|
| `> 25` and `< 50` | lead I, 100 t |
| `>= 50` and `< 75` | lead III (amplifier 2), 100 t |
| `>= 75` | lead III (amplifier 2), 100 t (original repeats amplifier 2) |

Gates: `enablePollution && enableLeadPoisoning && !hasProtection(helmet, PARTICLE_FINE)`.
Effect (`HbmPotion.lead`): harmful, color `0x767682`; `performEffect` deals `amplifier + 1`
absolute armor-bypassing lead damage; `isReady` = duration `% 60 == 0`.

### Block-break lead (`ModEventHandler.onBlockBreak`, server player only)

| Heavy metal at block | Effect |
|---|---|
| `< 5` | none |
| `>= 5`, `< 10` | lead I, 100 t |
| `>= 10`, `< 25` | lead II, 100 t |
| `>= 25` | lead III, 100 t |

Gates: `enablePollution && enableLeadFromBlocks && !hasProtection(helmet, PARTICLE_FINE)`.

### Poison half (now hazmat-gated like the original)

Unchanged thresholds (`> 10` poison I, `>= 25` poison II, `>= 50` wither III, 100 t), gate now
the original `enablePoison && !hasProtection(helmet, GAS_BLISTERING)`. The port's existing
`ArmorUtil.hasAllProtection` (mask base hazards + fitted filter minus mask blacklist, plus
`HbmArmorItem` full-set hazard classes) is the port of `ArmorRegistry.hasProtection(entity, 3, ...)`
(helmet slot). Consequences verified by test: a filtered gas mask blocks lead but not blistering
poison (its blacklist), a filtered hazmat hood blocks both, a bare hazmat helmet (SAND only)
blocks neither.

### Mob spawn buff (`PollutionHandler.decorateMob`)

Hostile mobs (`IMob`; port: `Enemy`) except glyphids, spawning in a cell with
`soot > buffMobThreshold` (config default 15.0): max-health modifier
`25462f6c-2cb2-4ca8-9b47-3a011cc61207` amount 1.0 operation 1, attack-damage modifier
`8f442d7c-d03f-49f6-a040-249ae742eed9` amount 1.5 operation 1, then `heal(maxHealth)`.
Port: operation 1 = `MULTIPLY_BASE` (health x2, attack x2.5); UUIDs and names unchanged.
Hooked at `EntityJoinLevelEvent` instead of the 1.7.10 `LivingSpawnEvent`; the full heal only
runs when a modifier was newly applied, so chunk reloads do not re-top-up (documented
deviation). The rampant scout populator was already ported (`GlyphidSpawns`).

### Soot fog (`ModEventHandlerRenderer` + `PermaSyncHandler`)

- Sync: every player tick the server sends the four floats of the player's cell
  (`PollutionHandler.pollutionAt`, enum order SOOT/POISON/HEAVYMETAL/FALLOUT) - the pollution
  slice of the original per-tick perma-sync packet.
- Smoothing (`worldTick`, client tick START): `renderSoot` moves toward synced soot by 0.05,
  snapping when within one step; frozen while `enableSootFog` is off (original behavior).
- Density (`thickenFog`): `excess = renderSoot - sootFogThreshold` (default 35, rampant-adjusted
  in `HbmConfig`), if `excess > 0`: far plane `far / (1 + excess * 5 / sootFogDivisor)`
  (default divisor 120), near plane 0, event cancelled. Ported on `ViewportEvent.RenderFog`
  against the event's own far plane (the original recomputed render-distance chunks * 16).
- Tint (`tintFog`): `interp = min(excess / divisor, 1)`, channel
  `channel * (1 - interp) + 0.15 * interp`, on `ViewportEvent.ComputeFogColor`, skipped inside
  water like the original. The biome-blend half of `tintFog` (`getFogBlendColor`, radiation fog
  blend) is not ported - no such system exists port-side (see Deviations).

### Refinery on-fire (`TileEntityMachineRefinery`)

- `explode()`: `hasExploded = onFire = true` once (the `IOverpressurable` callback).
- While exploded: no refining, `getProviderSpeed`/`getReceiverSpeed` = 0, `isDamaged()` true.
- On-fire tick: every tank with fill > 0 loses 10 mB; if any tank had fuel, entities in
  `(x-1.5, y, z-1.5)-(x+2.5, y+8, z+2.5)` are set on fire 5 s, one flame particle spawns at
  `(x + rand, y + 1.5 + rand * 3, z + rand)` with gaussian drift, and every 20 ticks
  `SOOT_PER_SECOND * 70` (2.8) SOOT is emitted directly.
- `tryExtinguish`: FOAM/CO2 clear `onFire`; WATER explodes (5F) only if some tank holds fuel,
  otherwise nothing changes. Nested `ExtinguishType {WATER, FOAM, SAND, CO2}` mirrors
  `IRepairable.EnumExtinguishType` (the port's `ISpecialRepairable` has no extinguish contract).
- NBT: main keys `exploded`/`onFire` (original `readFromNBT`/`writeToNBT`), persistent-item keys
  `hasExploded`/`onFire` now carry the real values.

### Config gates

All read through the existing `HbmConfig` accessors ported by config1: `POL_00_enablePollution`,
`POL_01_enableLeadFromBlocks`, `POL_02_enableLeadPoisoning`, `POL_03_enableSootFog`,
`POL_04_enablePoison`, `POL_05_buffMobThreshold`, `POL_06_sootFogThreshold` (rampant-adjusted),
`POL_07_sootFogDivisor`, `12.R08_pollutionMult`, `12.R01/R06` rampant chimney overrides.
`POL_08_smokeStackSootMult` (0.8) is read nowhere in the original either (config definition
only) and stays spec-only - the chimney modifiers are the hardcoded 0.25/0.1 above.

## Wired blocks / effects

- Senders newly feeding smokestacks through real ducts: diesel generator, heater firebox
  (and its oven subclass by inheritance), rotary furnace.
- Effects newly applied: lead (ambient + block-break), poison now hazmat-gated, mob spawn buff,
  soot fog density + tint, refinery fire state + soot emission.
- Events: `EntityJoinLevelEvent` (buff), `BlockEvent.BreakEvent` (block lead),
  `TickEvent.PlayerTickEvent` END (perma-sync), living tick (existing, now both halves),
  client tick + `RenderFog` + `ComputeFogColor` (fog).

## Merge calls needed

In the `HbmPort` constructor (merge step), optionally:

```java
Pollution2Registration.register(modBus);
```

The call is guarded and the class also self-registers from `FMLConstructModEvent`, so it is
safe to add or omit; adding it documents the explicit wiring like the other slices. No other
`HbmPort` change is needed: `PollutionEvents` is already an `@EventBusSubscriber`,
`PollutionRegistration` (detector) is untouched, and the lead effect/channel live entirely in
`Pollution2Registration`. The 20 new lang keys (2 per locale) merge from
`merge/pollution2/lang_<code>.json` into `assets/hbm/lang/<code>.json`. No new textures,
models or recipes are introduced (`fr_fr` had neither original string and falls back to the
English values, as in the original lang file).

## Test count updates

- `DieselGameTests.entityKeepsOriginalTankPowerAndPorts`: sending tanks 0 -> 3, asserting the
  three entries are exactly `getSmokeTanks()` in order (the original diesel value). Message
  updated accordingly. This is the only numeric assertion change caused by sender wiring.
- `RefineryGameTests` (saves/loads test): the "exploded/onFire keys must be absent" assertion is
  inverted - both keys now exist with value false before any explosion, exactly the original
  `writeToNBT` behavior. The round-trip assertions after it are unchanged.
- `PollutionSources.SOURCES` stays at 7 rows (the old pollution test pins it); the two new
  emissions are named constants, following the pyro-oven/coker precedent.
- No recipe counts changed (no recipes added): the base-commit counts in the task brief are
  unaffected.

## Tests

`Pollution2GameTests`, batch `pollution2`, 11 tests:

1. `dieselSmokeReachesBrickChimneyThroughDuct` - sending order/types, port filtering, 50 mB
   through a real duct consumed, 0.12 SOOT at the brick stack (0.25 modifier, long truncation).
2. `fireboxSmokeReachesIndustrialStackAndCapturesSoot` - empty all-tanks, horizontal smoke-only
   port, 50 mB consumed, 0.05 SOOT (0.1 modifier), ashTick = sootTick = 50.
3. `rotaryFurnaceSmokeBufferMatchesOriginal` - 50 mB SMOKE buffer, tank table order, 3 x 1 mB
   buffering, full-tank overflow 1.0, `smoke0` NBT key.
4. `leadPoisoningThresholdsMatchOriginal` - registration id/category/color, 60-tick duration
   gate, 25 none / 26 lead I / 60 lead III, effect tick deals amplifier + 1.
5. `hazmatProtectionGatesPoisonAndLead` - bare player both effects; filtered gas mask blocks
   lead only (blacklist); bare hazmat helmet blocks neither; filtered hood blocks both.
6. `leadFromBlocksThresholdsMatchOriginal` - 4 none, 5 lead I, 10 lead II, 25 lead III,
   filtered hood blocks.
7. `mobSpawnBuffMatchesOriginal` - at-threshold none; above: health x2, attack x2.5, full heal;
   pig and glyphid excluded.
8. `sootFogMathMatchesOriginal` - 0.05 smoothing step and snap, excess, far-plane and tint
   formulas, tint saturation at 0.15.
9. `refineryOnFireBurnsFuelAndPollutes` - explode flags/speeds, 10 mB/tick/tank drain, 2.8 soot
   per gated tick and none off-gate, nearby entity ignited, foam extinguish, water-on-empty no-op.
10. `pollutionConfigTogglesGateTheEffects` - pollution/poison/lead/block-lead toggles via the
    spec values (restored in `finally`).
11. `overpressureTriggerStillBlocked` - a refinery with full output tanks does not explode by
    itself (the overpressure trigger system is not ported; `explode()` is the entry point).

Final verification (after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 2359 required tests passed :)` and `BUILD SUCCESSFUL in 14m 58s`. The 2359 is the
2348 pre-existing tests plus the 11 new pollution2 tests. Two earlier runs failed only on three
of the new tests (rotary overflow expectation arithmetic, refinery ignition of the un-added mock
player, and the block-lead `ServerPlayer` check against `makeMockPlayer()`'s plain-`Player`
mock); all three were fixed in the tests/handler as documented in the code, no pre-existing test
was weakened. Full output: `merge/pollution2/TEST_OUTPUT.txt`.

## Deviations / still blocked

- Overpressure trigger: nothing port-side calls `RefineryEntity.explode()` yet (no
  `IOverpressurable`/pressure system), so a refinery cannot catch fire in gameplay until that
  system lands. The state, tick branch and extinguish rules are ported and tested.
- Mob buff hook is `EntityJoinLevelEvent`, not spawn: a mob loaded from disk in polluted soot
  also gets buffed once (modifier-presence guard prevents stacking), and the full heal runs only
  on first application.
- Block-lead server gate is `!level.isClientSide` instead of `instanceof ServerPlayer`: same
  server-side meaning (the original `EntityPlayerMP` check), and it keeps the rule testable with
  `makeMockPlayer()`'s plain-`Player` mock.
- Fog: the biome-blend half of `tintFog` (radiation fog color blend) is not ported; the far
  plane derives from the `RenderFog` event value rather than recomputing render distance.
- Glyphid guidance target (`PollutionHandler.rampantTargetSetter`, sleep-in-bed coords) still
  has no consumer: the glyphid waypoint-expansion system that reads it is not ported, so no
  dead state was added. The rampant scout populator itself was already ported by the glyphid slice.
- Schrabidium/euphemium helmets carry the full hazard package in the original
  `ArmorRegistry`, but those items are not registered port-side yet, so that protection path
  stays inert through `ArmorUtil.hasAllProtection` (fail-closed, like other lookups).
- Lead effect icon texture: the original used the shared `textures/gui/potions.png` sheet;
  1.20.1 effect icons are per-effect data, and no icon was added (the effect renders with the
  vanilla fallback). No new textures were introduced by this slice.
