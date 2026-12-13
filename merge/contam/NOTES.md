# Contamination — timed effects, decay, radiation interaction, decon clear

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-contam` (not committed).
Project: `port-1.20.1` (Forge 47.4.29, Java 17), package
`com.hbm.port.radiation.contamination`.
Original: `src/main/java/com/hbm` (1.7.10 NTM).

## What the original contamination actually is

The task summary described contamination as a scalar int. The 1.7.10 sources do not contain such a
field (checked `HbmLivingProps`, upstream `master` and every local branch for
`setContamination`/`getContamination` and `int contamination`; none exist). The original
contamination is a **per-entity list of timed `ContaminationEffect`s** in
`HbmLivingProps`:

```java
private List<ContaminationEffect> contamination = new ArrayList();
public static List<ContaminationEffect> getCont(EntityLivingBase entity)
public static void addCont(EntityLivingBase entity, ContaminationEffect cont)
```

`EntityEffectHandler.handleContamination` walks the list every server tick, calls
`ContaminationUtil.contaminate(entity, RADIATION,
con.ignoreArmor ? RAD_BYPASS : CREATIVE, con.getRad())`, then `con.time--` and removes the effect
at `time <= 0`. The port keeps exactly that shape; the transfer is of the original process, not of
a scalar that never existed.

## Values (all original)

| Quantity | Value | Origin |
|---|---|---|
| Effect producer | `new ContaminationEffect(1F, 200, false)` | `BlockFallout.onBlockClicked` (the **only** producer in the original) |
| Rad applied on a tick | `maxRad * (time / maxTime)` | `ContaminationEffect.getRad` |
| First tick of the fallout effect | `1 * 200/200 = 1.0` RAD | same |
| Last tick of the fallout effect | `1 * 1/200 = 0.005` RAD | same |
| Duration decay | one `time--` per server tick | `handleContamination` |
| Removal | after applying the tick that takes `time` to 0 | `handleContamination` |
| Total of one fallout effect | `sum(t = 1..200) t/200 = 100.5` RAD | closed form of the original loop |
| Rads cap | `0..2500` (`EntityRadiation.MAX_RADIATION`) | `HbmLivingProps.incrementRadiation` |
| List size cap | none | original has none |
| Armour scaling | `10^-resistance` | `ContaminationUtil.calculateRadiationMod` |
| Full yellow hazmat | `10^-0.6 = 0.25118864` | `HazmatRegistry`, `HazmatProtection` |
| Full grey hazmat | `10^-2.0 = 0.01` | same |
| Full PaA | `10^-1.7 = 0.01995262` | same |
| Full red hazmat | `10^-1.0 = 0.1` | same |
| `ignoreArmor` effect | multiplier `1.0` (`RAD_BYPASS`) | `ContaminationUtil.contaminate` |
| Creative / first 200 ticks | no dose, duration still ticks, `radEnv` still rises | original checks in `contaminate` |
| Decon shower | `-0.5` RAD/tick, remove radiation effect, clear the whole list, box `(x-0.5,y,z-0.5)..(x+1.5,y+2,z+1.5)` | `TileEntityDecon.updateEntity` |
| Radaway | `-(amplifier+1)` RAD/tick; does **not** touch contamination | `HbmPotion.radaway` |
| Radiation → contamination | no path; radiation never creates effects | original has no such call |

Radiation sickness thresholds reached by the added dose are the already-ported original ones:
200 (nausea/weakness), 400, 600, 800 (stronger potion rolls) and 1000 (1000 damage, dose reset).
`Contamination.tick` runs before `handleRadiationEffect`, so a dose that crosses 1000 on a
contamination tick is lethal on that same tick, as in `EntityEffectHandler.onUpdate`.

## NBT

Per effect, the original keys are preserved inside the numbered `cont_<i>` compound:

```
hfr_cont_count = n
cont_0 { maxRad: float, maxTime: int, time: int, ignoreArmor: boolean }
cont_1 { ... }
```

The capability's compound is stored by Forge under the capability id `hbm:contamination` instead
of inside a single `HbmLivingProps` parent compound. The inner keys and layout are the original
ones; the same deviation already exists for `hfr_radiation` in the radiation slice.

## Integration points

* `EntityRadiationHandler.tick` calls `Contamination.tick(entity)` after the 20-tick
  radEnv→radBuf rotation and before `handleRadiationEffect`, preserving the original order.
* `DeconEntity.tick` now calls `Contamination.clearContamination(entity)` in addition to the
  existing `-0.5` RAD and effect removal.
* `RadiationRegistration.register` chains `ContaminationRegistration.register(modBus)`
  (HbmPort is untouched). `ContaminationRegistration` adds only the
  `RegisterCapabilitiesEvent` listener; `ContaminationEvents` (Forge bus) attaches the capability
  to every `LivingEntity`.
* No HUD, command or dosimeter change: the original geiger/dosimeter display only entity rads and
  the radBuf environment, and that is already ported. There is no contamination-list display in the
  original, so the port exposes `Contamination.getContamination` (live list),
  `setContamination`, `addContamination`, `clearContamination` and the effect getters instead.
* No lang keys and no `merge/contam/lang_*.json` fragments: no UI text was added.
* No network sync: the original `ExtPropPacket` serialized the list to the client, but the port has
  no client consumer for it (no HUD). The server-side list is authoritative.

## Sources: ported, skipped, not applicable

| Original source | Status |
|---|---|
| `BlockFallout.onBlockClicked` → `ContaminationEffect(1F, 200, false)` | **skipped**: the fallout dust block is not in the port (only the `hbm:fallout` item exists, with no behavior in the original). No substitute block was invented. |
| `TileEntityDecon` clearing the list | **ported** into `DeconEntity`. |
| Radaway lowering rads | **already ported**; test documents that it leaves the contamination list intact. |
| Radiation hazards (`HazardTypeRadiation`, `RadBlock`, `Corium`, `ToxicBlock`, RBMK debris, FEL, explosions, …) | those call `ContaminationUtil.contaminate` directly and add **dose**, not contamination effects. The ported equivalents already do the same through `RadiationContamination.contaminate`. |
| Explosions (`ExplosionHurtUtil`, MK5, crashed bomb) | rads only in the original; the ported explosion slices use the radiation API. No effect list is created by explosions in the original. |
| Item contamination | does not exist in the original; nothing invented. |
| `HbmLivingProps.saveNBTData/loadNBTData` for the list | **ported** as the capability, with the load-bug fix below. |
| `ExtPropPacket.serialize/deserialize` for the list | not ported; no client consumer (documented above). |

## Deviations

1. **NBT load bug fixed.** `ContaminationEffect.load` in the original reads `maxTime`, `time` and
   `ignoreArmor` from the **parent** props compound (`nbt.getInteger("maxTime")`), while `save`
   writes them into the per-effect `cont_<i>` compound. Every reload therefore produced
   `maxTime = 0`, `time = 0` and a `0/0` `getRad()`. Requirement 1 asks for working NBT
   persistence, so the port reads all four keys from the `cont_<i>` compound. This is the only
   behavioural change to a value path; the per-effect saved layout is the original one.
2. **Effects with `maxTime <= 0` are skipped on load** instead of producing `NaN` rads. This can
   only happen with a hand-written/corrupt tag; normal saves always have a positive `maxTime`.
3. **Capability nesting.** `hbm:contamination` is a separate capability from `hbm:radiation`
   (which stores `hfr_radiation`); the original had one `HbmLivingProps` compound. Inner keys are
   unchanged. This follows the established radiation-slice pattern and keeps the existing 913
   tests untouched.
4. **`setContamination` is new API.** The original only exposed get/add/clear. The setter is used
   by the tests and is a straight replacement of the live list; no game logic depends on it.
5. **`getContamination` returns an immutable empty list for an entity without the capability**
   (non-living entities, or an entity constructed outside Forge's attach event). All living
   entities receive the capability through `AttachCapabilitiesEvent`, so normal play never sees
   the empty fallback.
6. **No list size cap** was added, matching the original. The 2500 RAD ceiling is enforced where it
   always was, in `EntityRadiation`.
7. **No client sync / HUD.** The original packet path existed only to feed client-side displays
   that are not part of this port; the list is server-authoritative. `radEnv` still drives the
   already-ported geiger/dosimeter readings.
8. **Config.** `RadiationConfig.ENABLE_CONTAMINATION` is a compile-time `true` in the port, as in
   the rest of the radiation slice. As in the original, disabling it would stop the dose increment
   but not the duration countdown, because `handleContamination` is not gated.

## Tests (`contamination` package, 10 new)

`ContaminationGameTests`:

1. `effectProfileAndDecayMatchOriginal` — fields, first-tick 1.0, 199-tick 0.995, bypass flag.
2. `addGetSetClear` — list order/values, setter replacement, clear.
3. `nbtUsesOriginalKeysAndRoundTrips` — `hfr_cont_count`, `cont_0` keys and time 150, in-memory
   round trip.
4. `contaminationSurvivesEntitySaveLoad` — `Cow.saveWithoutId`/`load` round trip.
5. `tickAppliesRadsAndDecaysToRemoval` — 1 RAD + 1 radEnv on the first tick, exact 100.5 total,
   removal after 200 ticks.
6. `armorResistanceScalesNonBypassEffect` — full hazmat 0.25118864, raw radEnv 1, bypass adds 1.
7. `creativeAndGraceStillTickEffectsDown` — no dose, duration 199, radEnv still 1.
8. `contaminationReachesLethalThresholdSameTick` — 999 + 1 → dead, dose reset.
9. `deconClearsContamination` — list cleared inside the box, 0.5 RAD removed, outside unaffected.
10. `radawayReducesDoseButLeavesContamination` — 100 → 99, list unchanged, next tick back to 100.

Result: **923/923 tests pass** (913 pre-existing + 10 new; the task summary said 900, the actual
base on this branch was 913). See `TEST_OUTPUT.txt`.

## Files

New:

* `port-1.20.1/src/main/java/com/hbm/port/radiation/contamination/ContaminationEffect.java`
* `.../contamination/EntityContamination.java`
* `.../contamination/Contamination.java`
* `.../contamination/ContaminationEvents.java`
* `.../contamination/ContaminationRegistration.java`
* `.../contamination/ContaminationGameTests.java`

Modified:

* `port-1.20.1/src/main/java/com/hbm/port/radiation/RadiationRegistration.java` (chain call)
* `port-1.20.1/src/main/java/com/hbm/port/radiation/EntityRadiationHandler.java` (tick order)
* `port-1.20.1/src/main/java/com/hbm/port/machine/radutil/DeconEntity.java` (clear call)
