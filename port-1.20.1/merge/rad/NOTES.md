# Radiation stage 1

Port of the original per-chunk radiation system, entity dose, radiation sickness, hazmat
resistance and the two handheld meters. Package: `com.hbm.port.radiation`.

## Files

Java (all new unless noted):

- `RadiationConfig.java` - compile-time defaults from `com.hbm.config.RadiationConfig`.
- `RadiationData.java` - per-level `SavedData` chunk radiation and diffusion.
- `EntityRadiation.java` - entity radiation capability (`0..2500`, transient `radEnv`/`radBuf`).
- `RadiationContamination.java` - `calculateRadiationMod`, `contaminate`, immunity, geiger/dosimeter readouts.
- `EntityRadiationHandler.java` - 20-tick buffers, sickness thresholds, ambient chunk exposure.
- `RadiationDamageSource.java` - `hbm:radiation` damage type lookup.
- `RadiationMobEffect.java` - per-tick `(amplifier + 1) * 0.05` radiation effect.
- `GeigerCounterItem.java`, `DosimeterItem.java` - the two original meters.
- `RadiationRegistration.java` - mod bus registration (`register(IEventBus)`).
- `RadiationEvents.java` - Forge bus: server tick, living tick, capability attach.
- `IRadiationImmune.java` - original immunity marker.
- `RadiationGameTests.java` - 13 game tests.
- `material/hazmat/HazmatProtection.java` (edited) - added `getRadiationResistance(Player)`.
- `material/hazmat/HazmatRegistration.java` (edited) - chains `RadiationRegistration.register`.

Resources:

- `data/hbm/damage_type/radiation.json` - original `death.attack.radiation` message id.
- `data/minecraft/tags/damage_type/bypasses_armor.json` - keeps
  `ModDamageSource.radiation.setDamageBypassesArmor()` behaviour (1.20 armour bypass is tag-driven).
- `assets/hbm/models/item/{geiger_counter,dosimeter}.json` and
  `assets/hbm/textures/item/{geiger_counter,dosimeter}.png` - original icons.
- `merge/rad/lang_<code>.json` - 10 locale fragments (original values, port keys).
- `merge/rad/TEST_OUTPUT.txt` - tail of the successful run.

`HbmPort.java`, all existing lang JSONs, `MaterialGameTests.java` and the original 1.7.10 sources
were not touched.

## Ported behaviour

### Chunks (`ChunkRadiationHandlerSimple`)

- One `Map<ChunkPos, Float>` per level, `get` clamps to `0..100000`.
- `set`/`increment`/`decrement` use the original clamp rules; `decrement` floors at zero.
- Diffusion is a literal copy of `updateSystem`: snapshot, clear, then for every non-zero chunk
  add `share * value` to the nine surrounding keys; shares `0.6` (self), `0.075` (orthogonal),
  `0.025` (diagonal). An addition into a key already present in the snapshot becomes
  `value * 0.99F - 0.05F`, clamped `0..100000`; a fresh key receives the raw share.
- Runs every 20 server ticks at `ServerTickEvent.Phase.END`, for every `ServerLevel`
  (`ChunkRadiationManager.eggTimer` cadence).
- Saved with the level. Each list entry uses the original per-chunk key
  `hfr_simple_radiation` plus `x`/`z`.
- The nether ambient minimum `RadiationConfig.hellRad = 0.1` is applied before exposure.

### Entities (`HbmLivingProps` + `EntityEffectHandler` + `ContaminationUtil`)

- Capability on every `LivingEntity`, serialized by Forge under `hbm:radiation`; the payload
  keeps the original `hfr_radiation` key. `radEnv`/`radBuf` are not saved, matching the original
  `HbmLivingProps` save set.
- `get/set/increment` cap at `2500` and floor at `0`.
- Every 20 ticks: `radBuf = radEnv; radEnv = 0`.
- Then sickness effects, then ambient exposure - the original order in `EntityEffectHandler.onUpdate`.
- Ambient exposure: `rad = chunk radiation`; nether minimum; `contaminate(CREATIVE, rad / 20F)`.
  `contaminate` adds the raw amount to `radEnv` before all checks, then blocks creative players,
  players younger than 200 ticks and immune entities, then adds `amount * 10^-resistance`
  (`RAD_BYPASS` would add the raw amount; no current source uses it).
- The `hbm:radiation` damage type is in `minecraft:bypasses_armor`, matching the original
  `setDamageBypassesArmor()`.
- Thresholds/rolls copied exactly: `>=1000` 1000 damage and reset to 0; `>=800`, `>=600`, `>=400`,
  `>=200` use the original 1/300, 1/500, 1/700 rolls, durations and amplifiers.
- Vanilla 1.20 effects: confusion (nausea), movement slowdown, weakness, poison, wither.
- Immunity: `IRadiationImmune`, plus the original vanilla list that still exists in 1.20:
  zombie, skeleton, mooshroom, ocelot. The unported nuclear creeper/quackos are absent; the
  mutation-potion exemption has no equivalent.
- `RadiationMobEffect` (`hbm:radiation`) applies `(amplifier + 1) * 0.05F` per tick through the
  same CREATIVE contamination path as `HbmPotion.radiation`.

### Hazmat

- `HazmatProtection.getRadiationResistance(Player)` sums the four worn pieces via
  `HazmatRegistration.getRadiationResistance(ItemStack)`.
- `calculateRadiationMod = 10^-resistance`. Full yellow hazmat totals 0.6, red 1.0, grey 2.0,
  PaA 1.7; the gas mask adds its original 0.07.
- Example used by the tests: resistance 0.6 gives `10^-0.6 = 0.251188643`, so 1000 RAD/s adds
  `50 * 0.251188643 = 12.559432` RAD per tick.

### Items

- `geiger_counter` and `dosimeter`, stack size 1, original ids, icons and chat readouts.
- Geiger readout uses the original rounding/colour thresholds for chunk RAD/s, buffered
  environmental RAD/s, player RAD and resistance percentage.
- Dosimeter caps the displayed environmental value at 3.6 RAD/s with the original `>` marker.
- The looping HBM geiger sounds are omitted (sound events are outside this slice).

## Tests

`RadiationGameTests` (all driven directly, no waiting on the server ticker):

1. `itemsAndEffectRegistered`
2. `chunkSetGetAndCap`
3. `chunkDiffusionMatchesOriginal`
4. `chunkDiffusionDecaysExistingNeighbour`
5. `chunkDataNbtRoundTrip`
6. `entityRadiationCapAndNbt`
7. `entityCapabilitySurvivesEntityNbt`
8. `radEnvBuffersEveryTwentyTicks`
9. `ambientExposureWithoutHazmat`
10. `ambientExposureWithFullHazmat`
11. `creativeAndGraceImmunity`
12. `radiationImmunity`
13. `thousandRadiationKillsAndResets`
14. `mobEffectContaminatesPerTick`

Result: 444 existing tests + 14 new = 458.

```
All 458 required tests passed :)
BUILD SUCCESSFUL in 2m 11s
```

Exact tail: `merge/rad/TEST_OUTPUT.txt`. Command, run from `port-1.20.1` after deleting
`run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

## Omitted

- Entity transformations (nuclear creeper, quackos, cow to mooshroom, villager to zombie, duck).
- Radiation particles, sounds, vomit/sweat effects and the vomit hunger penalty.
- Radiation fog, world destruction (waste earth/leaves), crater-biome radiation and wetness
  multiplier, radiation HUD/overlay, achievements.
- Pollution, asbestos, black lung, digamma, anthrax, contagion, oil, all contamination types
  other than radiation.
- Radaway/radx/mutation/lead/other HBM potions, potion brewing and the custom potion icon sheet.
- Armour cladding, the Pu-238 UUID bonus, radx resistance, and the original small iron/gold/
  steel/titanium/cobalt armour coefficients: only the ported hazmat pieces carry resistance.
- The `cyano.lootable.entities.EntityLootableBody` compatibility check for an external mod.

## Deviations

- **Chunk storage:** the original wrote `hfr_simple_radiation` into each chunk's NBT and removed
  the live map entry on chunk unload. The port stores the identical per-chunk floats in a level
  `SavedData` (compound list, same key name per entry), because 1.20.1 has no supported arbitrary
  chunk-NBT hook without a mixin. Consequence: a chunk's value is not frozen while unloaded; it
  remains in the level map and keeps diffusing. World load/unload and save/load are handled by
  the level `SavedData` itself.
- **No loaded-chunk gate:** the original `setRadiation` refused positions whose chunk was not
  loaded and marked the chunk modified. The `SavedData` variant has no chunk to mark, so the gate
  was dropped; this also makes direct test setup deterministic.
- **`setRadiation` clamps:** the original setter assigned raw values and only `increment` clamped.
  The port clamps both to the documented `0..2500` range; every in-scope original caller used 0
  or 2500.
- **Config:** no Forge config file exists in this slice, so the original defaults are constants
  in `RadiationConfig`. `FOG_RADIATION`, `FOG_CHANCE` and the world-destruction values are kept
  for documentation but unused.
- **Capability wrapper:** Forge writes the payload under `hbm:radiation`; inside it the float key
  is the original `hfr_radiation`. The 1.7.10 wrapper key `HbmLivingProps` is therefore not
  reproduced literally.
- **Immunity list:** vanilla classes that exist in 1.20 are mapped directly; the unported mod
  entities cannot be referenced.
- **Language:** `fr_FR` has no `geiger.*`, `item.dosimeter.name` or `potion.hbm_radiation`
  entries in the original file, so those eight values in `lang_fr_fr.json` fall back to the
  original en_US strings. All other locales use their own original values.
- **Mob effect:** the effect is registered and functional, but there is no brewing recipe or
  custom effect icon in this slice; it is currently reachable through commands/NBT only.
- **Creative tab:** the two meters go to Tools & Utilities rather than the original consumables
  tab, which does not exist in the port.
