# Pollution slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.pollution`.

## Files

New:

- `PollutionHandler.java` - grid API, spread/decay, plant damage, poison effect.
- `PollutionSavedData.java` - per-dimension `hbmpollution` saved data.
- `PollutionData.java` - the four floats of one 64 x 64 cell.
- `PollutionConfig.java` - the original config defaults used by the slice.
- `TileEntityMachinePolluting.java` - smoke tanks and the two `pollute` methods.
- `PollutionSources.java` - the exact machine-emission table.
- `PollutionDetectorItem.java` - the detector item and its readout.
- `PollutionRegistration.java` - item registration (self-registering on the mod bus).
- `PollutionEvents.java` - server-tick and living-tick hooks.
- `PollutionGameTests.java` - 10 game tests.

Edited port files (wiring only):

- `api/fluid/HbmFluids.java` - appended internal `SMOKE`, `SMOKE_LEADED`, `SMOKE_POISON`
  (ids 47, 48, 49; GASEOUS + NOCON, original colours).
- `api/fluid/trait/FluidTrait.java` - `FluidReleaseType { SPILL, BURN, VOID }` and the static
  `onRelease` dispatcher.
- `api/fluid/trait/FT_Polluting.java` - javadoc only; the maps were already present.
- `machine/diesel/DieselEntity.java` - now extends the pollution base; original 5-tick burn
  pollution call restored.
- `machine/firebox/FireboxEntity.java` - now extends the pollution base; original
  `SOOT_PER_SECOND * 3` call restored.
- `machine/flare/FlareEntity.java` - `FluidTrait.onRelease` on both vent and burn paths.
- `machine/woodburner/WoodBurnerEntity.java` - original solid-fuel soot call.
- `machine/ironfurnace/IronFurnaceEntity.java` - original soot call.
- `machine/steelfurnace/SteelFurnaceEntity.java` - original per-lane soot call.
- `machine/electricfurnace/ElectricFurnaceEntity.java` - original soot call.
- `machine/oil/RefineryEntity.java` - original successful-operation soot call.
- `machine/foundry/CrucibleEntity.java` - original per-pour-stack soot calls.

`HbmPort.java` is not edited. `PollutionRegistration` and `PollutionEvents` are
`@Mod.EventBusSubscriber` classes, so the slice wires itself; `PollutionRegistration.register`
still exists as the usual explicit entry point for the merge step and is idempotent.

## Exact values transferred

Baserates (`PollutionHandler`):

- `SOOT_PER_SECOND = 1 / 25 = 0.04`
- `HEAVY_METAL_PER_SECOND = 1 / 50 = 0.02`
- `POISON_PER_SECOND = 1 / 50 = 0.02`

Grid and API:

- Cell = 64 x 64 blocks (`x >> 6`, `z >> 6`), matching `ChunkCoordIntPair(x >> 6, z >> 6)`.
- `incrementPollution` / `pollute`: `clamp(value + amount * pollutionMult, 0, 10000)`.
  `pollutionMult` is the runtime default of `MobConfig.pollutionMult`, `1`
  (the field initializer `3` is replaced during config pre-init in 1.7.10 and is not used).
- `decrementPollution` = `incrementPollution(-amount)`.
- `setPollution` assigns raw, no clamp, like the original.
- `getPollution` / `getPollutionData` return 0/null when the cell does not exist or pollution
  is disabled.
- `getPollutionData` ignores Y; the Y coordinate is present only for signature parity.

Spread/decay, one pass every 60 server ticks:

- Soot > 10: neighbour share `soot * 0.05`, own value `* 0.8`; then `* 0.99` always.
- Heavy metal: `* 0.9995` always; never shares.
- Poison > 10: neighbour share `poison * 0.025`, own value `* 0.9`; else `* 0.995`.
- Fallout: carried unchanged; never shares, never decays.
- Shares go to the four horizontal neighbours only; an all-zero cell is not stored.

Machine table (`PollutionSources.SOURCES`, seven fixed rows):

| id | pollutant | amount | interval | original |
|---|---|---|---|---|
| `heater_firebox` | SOOT | 0.12 | 20 t | `TileEntityFireboxBase`: `SOOT_PER_SECOND * 3` |
| `machine_wood_burner` | SOOT | 0.04 | 20 t | `TileEntityMachineWoodBurner` solid path |
| `machine_furnace_iron` | SOOT | 0.04 | 20 t | `TileEntityFurnaceIron` |
| `machine_furnace_steel` | SOOT | 0.08 | 20 t | `TileEntityFurnaceSteel`, per active lane |
| `machine_electric_furnace` | SOOT | 0.04 | 20 t | `TileEntityMachineElectricFurnace` |
| `machine_refinery` | SOOT | 0.20 | 20 t | `TileEntityMachineRefinery.refine`, successful operation |
| `machine_crucible` | SOOT | 0.002 | 1 t | `TileEntityCrucible`, per non-empty pour stack |

Fluid-based sources:

- Diesel: every 5 world ticks, `pollute(type, BURN, 5F)`. With `P_FUEL` this is
  `0.001 * 5 = 0.005` soot and `0.00005 * 5 = 0.00025` poison per call before buffering.
- Gas flare: vent uses `FluidTrait.onRelease(..., SPILL, eject * 5)`, burn uses
  `FluidTrait.onRelease(..., BURN, eject * 5)`, exactly the original multiplier.

Smoke buffer base:

- Three tanks of the machine's original buffer size (`DieselEntity` 100 mB, `FireboxEntity`
  50 mB).
- `ceil(amount * 100)` mB into the matching tank; only `(fill - max) / 100` goes to the world
  grid. This is the original `FluidTank` overflow arithmetic, adapted to the port's clamped
  `HbmFluidTank.setFill`.
- NBT keys `smoke0`, `smoke1`, `smoke2`, same as the original.
- Vent sound: the original NTM hiss is replaced by `SoundEvents.FIRE_EXTINGUISH` at
  `0.1 / 1.5`.

Machine wiring details:

- Firebox/HeaterOven use the buffered base exactly as the original
  `TileEntityFireboxBase` did.
- Diesel uses the buffered base; `getSendingTanks()` remains empty so the existing diesel game
  test's "single receiving tank" contract stays valid. The tanks are available through
  `getSmokeTanks()`.
- Iron furnace, steel furnace, electric furnace, wood burner, refinery and crucible call
  `PollutionHandler.pollute` directly, because the original called `incrementPollution`
  directly (no smoke buffer).
- Steel furnace calls once per active lane, inside the original `canSmelt(i)` branch.
- Crucible calls once per non-empty waste stack and once per non-empty recipe stack, every tick,
  after the pour, matching the original placement outside the `didPour` check.

## Saved data

- One `SavedData` per dimension, name `hbmpollution` -> `data/hbmpollution.dat`, the same file
  stem as 1.7.10.
- NBT layout: `entries` list; each compound has `chunkX`, `chunkZ`, `soot`, `poison`,
  `heavymetal`, `fallout` (lower-case enum names via `Locale.US`).
- Created on demand with `computeIfAbsent`, marked dirty on every write/spread/clear.

## Effects

Implemented:

- Poison at the entity's eye position every 60 entity ticks, original thresholds:
  `> 10` -> Poison I 100 t; `>= 25` -> Poison II 100 t; `>= 50` -> Wither III 100 t.
- Plant damage (`handleWorldDestruction`), original threshold poison >= 15, five attempts per
  cell per server tick:
  - grass block or dirt -> coarse dirt (1.7.10 `dirt:1`);
  - short/tall grass, leaves, or any `BushBlock` -> air.
- The 1.20.1 `MOTION_BLOCKING` heightmap is used in place of `World.getHeightValue`; dirt has no
  metadata in 1.20.1, so plain dirt is the `dirt:0` equivalent.

Not implemented (documented deviations):

- Lead poisoning: `HbmPotion.lead` does not exist in the port.
- Hazmat armor checks: the port has no `ArmorRegistry` / `HazardClass` API.
- Soot mob buff on spawn: the original attribute-modifier and glyphid spawn logic is unported.
- Smog/fog: no client fog hook; `SOOT_FOG_THRESHOLD = 35` is carried in `PollutionConfig`.
- Refinery on-fire path: `SOOT_PER_SECOND * 70` belongs to the unported `onFire`/explosion state.
- Chimneys and fluid-tank spill paths: no chimney consumer is ported, and the ported barrel /
  machine tank do not implement the original spill/overpressure release code.
- Custom machines, rotary furnace, pyro oven, coker, combustion engine, oil burner, turbofan and
  gas turbine are not ported in this worktree.
- Boilers and RBMK: the original has no pollution call in either; nothing to wire.

## Detector

- Item id `hbm:pollution_detector`, stack size 1, tools/utilities creative tab.
- Every 10 world ticks it reads the holder's 64 x 64 cell, truncates soot/poison/heavy metal to
  two decimals with the original `(int)(value * 100) / 100F`, and shows one action-bar line:
  `Soot: X  Poison: Y  Heavy Metal: Z`.
- The original sent three separate overlay packets; the action bar is the cheap 1.20.1
  equivalent. No HUD class was added.
- No recipe: the original recipe uses `filter_coal` and `circuit_vacuum_tube`. The vacuum tube
  exists, but `filter_coal` is only declared in `MissingItems2Registration`, which is not wired
  into `HbmPort`; a recipe would reference an unregistered item. The detector is creative-only
  until that slice is merged.
- No language files were edited. The item overrides `getName` with a literal
  "Pollution Detector" and the readout uses literal labels, so no missing translation keys are
  shown.

## Registration and hooks

- `PollutionRegistration` (mod bus) registers the detector through `RegisterEvent` and adds it
  to `CreativeModeTabs.TOOLS_AND_UTILITIES`.
- `PollutionEvents` (Forge bus) runs the destruction pass every server tick and the spread pass
  every 60 ticks for every `ServerLevel`; living entities get the 60-tick poison check.
- `PollutionSavedData` needs no registry entry.

## Tests

`PollutionGameTests` has 10 tests in their own `pollution` batch (isolating the global saved
data from the default batches):

1. `pollutionApiMatchesOriginal` - baserates, enum order, 64-block grid, pollute/get,
   clamp/decrement/set.
2. `spreadAndDecayMatchOriginal` - one exact pass (20/20/20 -> 15.84/18/19.99 plus four
   neighbours 1.0/0.5), then the 10-unit threshold decay (9.9/9.95/9.995, no new cell).
3. `savedDataRoundTripKeepsOriginalKeys` - `entries` list, `chunkX`/`chunkZ`, lower-case float
   keys, load round trip.
4. `smokeBufferUsesOriginalConversion` - 0.12 -> 12 mB, 1.0 -> 50 mB + 0.5 world pollution,
   `smoke0/1/2` NBT round trip.
5. `portedMachineEmitsOriginalAmount` - iron furnace `0.04` into the grid cell.
6. `detectorReadsAndRoundsLikeOriginal` - truncated 1.23 / 0.5 / 12.34 and the readout text.
7. `detectorIsRegistered` - id, stack size, description id.
8. `poisonEffectMatchesOriginalThresholds` - Poison I/II and Wither III.
9. `worldDamageConvertsTheOriginalBlocks` - grass/dirt -> coarse dirt, grass/leaves -> air,
   stone untouched.
10. `pollutionSourceCountTableMatchesOriginal` - seven rows and the diesel/flare multipliers.

Each test clears the global grid before and after its body so later batches see a clean world.

## Final verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 966 required tests passed :)` and `BUILD SUCCESSFUL in 2m 41s`.
The 966 is the 956 pre-existing tests plus the 10 new pollution tests. The full tail is in
`merge/pollution/TEST_OUTPUT.txt`.

## Deviations summary

- `pollutionMult` is a constant `1` (the 1.7.10 runtime config default), not a config file value.
- Smoke tanks are exposed but not sent through the port's fluid network (no chimney consumer);
  Diesel keeps `getSendingTanks() == 0` to preserve its existing contract test.
- Vent sound, heightmap and plant-tag checks are the noted 1.20.1 approximations.
- Lead poisoning, hazmat checks, mob spawn buff, fog, refinery on-fire and the unported machines
  listed above are not in this slice.
- The detector is creative-only and shows one action-bar line instead of three overlay lines.
