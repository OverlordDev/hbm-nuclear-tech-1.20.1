# RBMK stage 3 — automatic control, ReaSim, debris and column radiation

Port target: Minecraft 1.20.1 / Forge 47.4.29, package `com.hbm.port.machine.rbmk`.
Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-rbmk4`.
Original: `src\main\java\com\hbm` (1.7.10).

## 1. What was added

| Kind | Files |
| --- | --- |
| Automatic control | `RbmkControlAutoEntity`, `RbmkControlAutoBlock`, `RbmkControlMenu`, `RbmkControlScreen`, `RbmkControlAutoNetwork` |
| ReaSim | `RbmkRodReaSimEntity`, `RbmkReaSimControlBlock`, `RbmkPoweredBlock` |
| Debris | `RbmkDebrisType`, `RbmkDebrisEntity`, `RbmkDebrisBlock`, `RbmkBurningDebrisBlock`, `RbmkRadiatingDebrisBlock`, `RbmkDigammaDebrisBlock`, `RbmkDebrisRenderer`, `RbmkStage3Client` |
| Registration | `RbmkStage3Registration` (called from `RbmkRegistration.register`, `HbmPort` untouched) |
| Tests | `RbmkStage3GameTests` (14 tests, template `empty`) |
| Assets | 9 blockstates, 9 block models, 9 item models, 9 loot tables, 16 textures, `hbm:rbmk_stage3` block tag, pickaxe tag entry |
| Lang | `merge/rbmk4/lang_<code>.json` for all 10 locales |

Modified port files: `RbmkControlEntity` (power/tick gate/settings), `RbmkControlManualEntity` (BE type + settings),
`RbmkRodEntity` (radiation, melt, digamma flag, BE type), `RbmkRodBlock` (ReaSim factory),
`RbmkColumnEntity` (lid-less radiation helper, meltdown/debris/shell), `RbmkNeutronStream` (double ray
geometry + original radiation spray), `RbmkSimulation` (test view of pending streams), `RbmkRegistration`
(stage 3 call + doc). No original source file and no existing lang JSON was edited.

## 2. Value tables (all copied from the original)

### Automatic control (`TileEntityRBMKControlAuto`)

| Item | Value |
| --- | --- |
| Functions | `LINEAR`, `QUAD_UP` (Quadratic), `QUAD_DOWN` (Inverse Quadratic) |
| LINEAR | `(heat - heatLower) * ((levelUpper - levelLower) / (heatUpper - heatLower)) + levelLower` |
| QUAD_UP | `((heat - heatLower) / (heatUpper - heatLower))^2 * (levelUpper - levelLower) + levelLower` |
| QUAD_DOWN | `((heat - heatUpper) / (heatLower - heatUpper))^2 * (levelLower - levelUpper) + levelUpper` |
| Below/above bounds | `levelLower` / `levelUpper`; bounds sorted only for these two early-outs |
| Target conversion | `targetLevel = clamp(fauxLevel * 0.01, 0, 1)` |
| Rod movement | `0.00277 * dialControlSpeed` per tick (shared with the manual control) |
| NBT | `levelLower`, `levelUpper`, `heatLower`, `heatUpper`, `function` (ordinal) |
| GUI clamps | levels 0..100, heat 0..9999, `function` 0..2 |
| Permission | distance < 20 blocks |
| Heat input | the column heat only (`this.heat`), which the flux heats through the rod |

### ReaSim fuel channels

| Item | Value |
| --- | --- |
| Rays per output | 8 |
| Ray flux | `flux * 0.75` |
| Start rotation | `rand.nextInt(4) * 9` degrees, then +45 degrees per ray |
| Console type | `FUEL_SIM` |
| Water/steam buffers | 16,000 / 16,000 (inherited `TileEntityRBMKBase`) |
| Boil gate | heat >= 100 |
| Boil amount | `floor(min((heat-100)/0.1, water, 16000-steam) * dialReaSimBoilerSpeed)` |
| Boil cost | `water * 0.1` heat |
| Boil speed dial | 0.05 default, clamped 0..1 |

### ReaSim controls (`rbmk_control_reasim`, `rbmk_control_reasim_auto`)

| Item | Value |
| --- | --- |
| Power per movement tick | 5,000 HE |
| Buffer | 50,000 HE (`consumption * 10`) |
| Connection | bottom face only |
| Priority | LOW |
| Unpowered movement | none (`hasPower = false`) |
| `rbmk_control_auto` | same movement, no power requirement |

### Debris blocks

| Block id | Original class | Hardness / resistance | Tick | Chance | Result |
| --- | --- | --- | --- | --- | --- |
| `pribris` | `RBMKDebris` | 50 / 600 | — | — | — |
| `pribris_burning` | `RBMKDebrisBurning` | 50 / 600 | `100 + rand(20)` | 1/100 | `pribris` |
| `pribris_radiating` | `RBMKDebrisRadiating` | 50 / 600 | `20 + rand(20)` | 1/1000 | charge +1, at 15 -> `pribris_burning` |
| `pribris_digamma` | `RBMKDebrisDigamma` | 50 / 600 | 2 | — | adjacent debris -> digamma |

Radiating shell: 1,000,000 RAD at the shell, 100 block search, `rads / sum(explosion resistance) / distance^2`
through the CREATIVE contamination path, plus 100 fire damage below 5 blocks. Charge state 0..15.
The four ids are the original `ModBlocks` names; the task's "rbmk_debris" is the debris **entity** id
(`EntityRBMKDebris` -> `hbm:rbmk_debris`), since no original block is named `rbmk_debris`.

### Debris entity (`EntityRBMKDebris`)

| Type | Size (w/h) | Lifetime (ticks) |
| --- | --- | --- |
| BLANK | 0.5 / 0.5 | 3 * 60 * 20 = 3,600 |
| ELEMENT | 1.0 / 1.0 | 3 * 60 * 20 = 3,600 |
| FUEL | 0.25 / 0.25 | 10 * 60 * 20 = 12,000 |
| ROD | 0.75 / 0.5 | 60 * 20 = 1,200 |
| GRAPHITE | 0.25 / 0.25 | 15 * 60 * 20 = 18,000 |
| LID | 1.0 / 0.5 | 30 * 20 = 600 |

Physics: gravity 0.04, ground damping 0.85/ -0.5, 10 degree spin. Despawn when
`!permaScrap && tickCount > lifetime + id % 50`. FUEL/GRAPHITE apply the radiation potion
(amplifier 9/4, 1,200 ticks) to living entities within 2.5 blocks. LID ray-casts two ticks ahead and
erases the 3x3x3 shell with `rn <= 1 || rand(rn) == 0`.

### Meltdown

* Flood-fill the connected columns, `minDist + 1` per column, one-in-three `reduce++`.
* `standardMelt`: pribris over `y..y+h`, `pribris_burning` at the top of the reduced segment when
  `reduce > 1`, air above; `h = dialColumnHeight` (3 by default, 4 blocks including the core).
* Rod: 1..3 FUEL debris (`1 + rand(columnHeight)`), 2..3 GRAPHITE when moderated, 1 ELEMENT,
  plus the LID debris only when the original lid metadata is present (never in stage 1).
* Control: 2..3 ROD debris, 2..3 GRAPHITE when moderated, then `standardMelt`.
* A DRX rod marks the meltdown digamma; the original 3x3x3 corner pass replaces pribris shells
  with pribris_digamma at 1/3 chance.
* Base columns: `standardMelt` only.

### Column radiation

The original RBMK adds chunk radiation in exactly three places, all ported with the port's
`RadiationData` (float RAD/s per chunk):

| Source | Amount |
| --- | --- |
| Empty or partly blocked stream cell | `flux * 0.05 * (1 - hits / columnHeight)` |
| Lid-less RBMK column hit by a stream | `flux * 0.05` |
| Lid-less rod during its own tick | `flux * 0.05` |
| End-of-stream fallback (original `irradiateFromFlux`) | same formula at the original cell |

Stage 1 has no lid/cover system, so `hasLid()` is `false` for every column, which is the original
no-lid default. The original `meltdown()` itself adds **no** chunk radiation; the meltdown's only
radiation is the radiating debris shell's direct entity contamination (above). No value was invented.

## 3. Registration

`RbmkStage3Registration.register(IEventBus)` registers blocks, block items, block entities, the
menu type, the debris entity type and the control network, then adds the nine items to
`CreativeModeTabs.FUNCTIONAL_BLOCKS`. It is called from `RbmkRegistration.register`, which
`HbmPort` already calls; the guard makes repeat calls harmless. `HbmPort.java` is untouched.

Pickaxe: the five column blocks are in `data/hbm/tags/blocks/rbmk_stage3.json` and the aggregate
`data/minecraft/tags/blocks/mineable/pickaxe.json` gets the line `#hbm:rbmk_stage3`. The debris
shells deliberately do **not** require the correct tool, because the original
`Block(Material.iron)` had no harvest level; they are therefore not in the pickaxe tag.

## 4. Recipes

None. The original recipes for `rbmk_control_auto`, `rbmk_control_reasim`,
`rbmk_control_reasim_auto`, `rbmk_rod_reasim` and `rbmk_rod_reasim_mod` need the advanced circuit
variant, `crt_display`, the electric motor, steel shells, zirconium ingots and the "any resistant
alloy" dictionary entry, which do not all exist in the port. All nine blocks are creative-only.
The debris shells never had recipes.

## 5. Deviations and single-block adaptations (documented, not invented values)

1. **Column shape.** The four-block RBMK multiblock is a single block entity, as in stages 1/2.
   Meltdown still writes the original `y..y+h` shell volume.
2. **Corium.** `corium_block` is not ported. A melted loaded rod uses `standardMelt` (pribris)
   instead of the corium fill, but keeps the original FUEL debris count. The digamma corner pass
   runs without the corium precondition, keyed on the melted DRX rod instead.
3. **Lids and covers.** No lid items, lid metadata or `hasLid()` state. No LID debris is ever
   spawned; the lid-gated radiation is always active (original no-lid default).
4. **Particles, sound, achievements, spear.** The original mushroom particle, the
   `hbm:block.rbmk_explosion` sound, the `achRBMKBoom` achievement and the digamma `EntitySpear`
   are replaced by a vanilla explosion-emitter burst (or omitted); no TESR and no custom sound.
5. **Meltdown overpressure.** The RBMK fluid-pipe overpressure event needs the unported RBMK
   pipes; `dialEnableMeltdownOverpressure` is read nowhere else in this stage.
6. **Debris pickup.** `debris_metal`, `debris_fuel`, `debris_graphite` and `rbmk_lid` items are
   not ported, so debris cannot be collected; the entity still expires on its lifetime.
7. **Burning/radiating neighbours.** `gas_meltdown`, foam, `block_foam` and boron sand are not
   ported, so the air-neighbour gas placement and the lower fire-stop chances are omitted; the
   base chances stay the original 1/100 and 1/1000.
8. **`rbmk_control_auto` NBT.** A tag without `function` keeps `LINEAR` instead of the original
   `null` (which would throw on the next tick), and the control packet reduces the function index
   modulo the three-entry function table instead of the original five-entry colour table (which
   could throw). Both are crash-only fixes; all stored values and keys are unchanged.
9. **Power delivery.** 1.7.10 used `TilePort`/`receivePower`; 1.20 uses the port's UNINOS
   `IEnergyReceiver`. The consumption, buffer, side and priority are the original values.
10. **Ray geometry.** `RbmkNeutronStream` now stores `double` direction components and steps with
    the original `floor(0.5 + vector * i)`. Cardinal streams land on the same cells as before;
    the ReaSim diagonals follow the original ray approximation.
11. **Debris renderer.** A static cube of the matching `pribris` texture scaled per type, instead
    of the original wavefront model. No TESR.
12. **GUI.** The original four-number control-auto screen and the manual extraction screen are one
    Forge menu/screen pair with a block-position payload; values and clamps are the original ones.
    The server stays authoritative through a small `rbmk_control` channel.

## 6. Tests

`RbmkStage3GameTests` (14 tests, `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
template `empty`):

1. `stageThreeBlocksMatchTheOriginal` — ids, hardness/resistance, pickaxe tag, flags, registry.
2. `autoControlMapsHeatThroughTheOriginalCurves` — all three curves, early-outs, clamps, movement.
3. `autoControlTargetFollowsColumnHeatFromFlux` — rod heat equalization -> target 0.1.
4. `reaSimRodEmitsEightRaysAtThreeQuartersFlux` — 8 unit rays, 15 flux each (20 * 0.75), 45 deg,
   9-degree rotation; normal rod still emits 4 rays at 20.
5. `reaSimRodBoilsWaterWithTheOriginalRate` — 16,000 water/3,000 heat -> 800 steam, 15,200 water,
   2,920 heat; heat floor 100.
6. `reaSimControlNeedsTheOriginalPower` — 5,000 HE/tick, 50,000 buffer, DOWN, LOW, unpowered stops.
7. `controlAutoNbtRoundTrips` — 5 keys, manual level/target, missing-function fallback.
8. `meltdownWritesTheOriginalShellAndSpawnsDebris` — shell, rod destroyed, 1..3 FUEL + 1 ELEMENT.
9. `meltdownMeltsEveryConnectedColumn` — 3-column flood fill.
10. `superheatedColumnsMeltDownOnTheirOwn` — heat > 1,500 triggers the sequence.
11. `columnAndStreamRadiateLikeTheOriginal` — `0.05 * flux` column value, stream spray.
12. `debrisLifetimesAndNbtMatchTheOriginal` — all six lifetimes, NBT, permaScrap on/off.
13. `fuelDebrisRadiatesNearbyEntities` — amplifier 9, 1,200 ticks, 0.5 RAD applied.
14. `radiatingDebrisContaminatesAndBurns` — charge state, tick rate, distant contamination, close
    fire damage, digamma conversion.

Verification command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 862 required tests passed :)` (848 existing + 14 new), `BUILD SUCCESSFUL`.
The full tail is in `TEST_OUTPUT.txt`.
