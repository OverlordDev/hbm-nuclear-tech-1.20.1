# Radiation stage 2 - block radiation sources

Port of the chunk-radiation part of `com.hbm.blocks.generic.BlockHazard` and of the RADIATION
values in `com.hbm.hazard.HazardRegistry` for the blocks that exist in the port.
Package: `com.hbm.port.radiation.source`.

## Files

Java:

- `radiation/source/HazardRegistry.java` (new) - original isotope constants, item shape factors
  and block/item lookups.
- `radiation/source/HazardBlock.java` (new) - `BlockHazard` replacement: schedule on placement,
  increment chunk radiation every 20 ticks and reschedule.
- `radiation/source/RadiationSourceGameTests.java` (new) - 6 game tests.
- `material/NuclearMaterials.java` (edited) - the 17 storage/fuel blocks are now constructed with
  `HazardBlock`; nothing else in the registration changed. The class javadoc now states that only
  the block radiation part is ported.

Resources: none. No lang key changed, no new block id, no texture/model/tag/recipe change.

`HbmPort.java`, the existing lang JSONs, `MaterialGameTests.java` and the original 1.7.10 sources
were not touched.

## Mapped blocks

`HazardRegistry.getBlockRadiation` resolves `hbm:block_<material>` (and `hbm:ore_<material>` for the
item lookup) to the original `HazardRegistry` material constant. `HazardBlock.getRadiation()` is
that value times 0.1, exactly the arithmetic of `BlockHazard.onBlockAdded`.

| Block | Material | Hazard (original constant) | Chunk rad per 20-tick update |
| --- | --- | ---: | ---: |
| `block_uranium` | U | 0.35 | 0.035 |
| `block_thorium` | TH232 | 0.1 | 0.01 |
| `block_u233` | U233 | 5.0 | 0.5 |
| `block_u235` | U235 | 1.0 | 0.1 |
| `block_u238` | U238 | 0.25 | 0.025 |
| `block_plutonium` | PU | 7.5 | 0.75 |
| `block_pu238` | PU238 | 10.0 | 1.0 |
| `block_pu239` | PU239 | 5.0 | 0.5 |
| `block_pu240` | PU240 | 7.5 | 0.75 |
| `block_neptunium` | NP237 | 2.5 | 0.25 |
| `block_polonium` | PO210 | 75.0 | 7.5 |
| `block_ra226` | RA226 | 7.5 | 0.75 |
| `block_pu_mix` | PURG | 6.25 | 0.625 |
| `block_uranium_fuel` | UF | 0.5 | 0.05 |
| `block_thorium_fuel` | THF | 1.75 | 0.175 |
| `block_plutonium_fuel` | PUF | 4.25 | 0.425 |
| `block_mox_fuel` | MOX | 2.5 | 0.25 |

Item forms use the original `DictFrame` shape multipliers: ingot x1, nugget x0.1, billet x0.5,
powder x3, ore x1. Examples: `ingot_uranium` 0.35, `nugget_uranium` 0.035,
`billet_uranium` 0.175, `powder_uranium` 1.05. `getRadiation(ItemStack)` resolves block items
through `getBlockRadiation`, so `new ItemStack(block_uranium)` reads 0.35.

The constants are copied from `HazardRegistry.java` lines 74-110 (`th232`, `u`, `u233`, `u235`,
`u238`, `uf`, `thf`, `np237`, `pu`, `purg`, `pu238`, `pu239`, `pu240`, `pu241`, `puf`, `am241`,
`am242`, `amrg`, `mox`, `po210`, `ra226`, `tc99`, `co60`, `sr90`). Constants without a ported block
or item are carried in the class but the lookup only returns values for names the port registers
(`am241`/`am242`/`am_mix` items exist; `pu241` has no block; `co60`/`sr90` have items only).

## Ported behaviour

- `onPlace` computes `rad = materialRad * 0.1F`. If `rad > 0` it calls
  `level.scheduleTick(pos, this, 20)`. Placing does not emit immediately, matching
  `onBlockAdded`, which only schedules.
- `tick(BlockState, ServerLevel, BlockPos, RandomSource)` is called by the scheduled tick. It first
  checks that the world still holds this block, then adds `rad` through
  `RadiationData.increment(level, x, y, z, rad)` and schedules itself again 20 ticks later. This is
  the `updateTick` body plus `tickRate(world) = 20`.
- A removed block leaves its already queued tick in the save, as in 1.7.10, but the tick is inert:
  vanilla only dispatches it when the position still holds the block, and the explicit
  `level.getBlockState(pos).is(this)` guard also rejects a manually replayed stale tick.
- `RadiationData.increment` keeps its existing clamp (`0..100000`) and respects
  `RadiationConfig.ENABLE_CHUNK_RADIATION`.
- Hardness, resistance, light level (pu238 = 5), sound, mining tags, beacon tags, textures, models,
  block ids and recipes are unchanged: only the Java class of the 17 blocks changed.

## Deliberate deviations / limits

1. Block hazard uses the material constant, not the ore-dictionary block shape multiplier. In
   1.7.10 `DictFrame.block(...)` registers `block<Material>` with `HazardRegistry.block = 10`, so
   the literal `HazardSystem.getHazardLevelFromStack(new ItemStack(block_uranium))` was 3.5 and
   `BlockHazard.rad` was 0.35 per 20-tick update. Stage 2 specifies the material constant
   (`u * 0.1F = 0.035`), and the test suite asserts those values, so the port stores 0.035
   (10x lower than the literal 1.7.10 result). This applies uniformly to all 17 blocks, including
   the four fuel blocks whose 1.7.10 hazards were written explicitly as `uf * block` etc.
2. `ore_uranium` and `ore_thorium` are not radiation sources. The original `ore_uranium` is a
   `BlockOutgas` (radon) and `ore_thorium` a `BlockGeneric`, not a `BlockHazard`; the radon system
   is outside this slice. Their items still report the original ore hazard through
   `HazardRegistry.getRadiation`.
3. `block_polonium` was `BlockHotHazard` (a `BlockHazard` subclass with hot-water particles).
   Only the radiation part is ported; the hot/particle behaviour is not.
4. Item-in-inventory radiation is not applied. `HazardRegistry` only exposes the values; the
   hazard system's player/entity/dropped-item application is a separate slice.
5. `BlockHazard`'s beacon flag, tooltip hook, rarity override and display-effect particles are not
   ported. They have no effect on chunk radiation.
6. Only blocks already present in the port were mapped. Yellow barrels, waste/trinitite/corium
   blocks, sellafield, actinium and other unported sources are absent.
7. `getBlockRadiation` maps `ore_*` names as well as `block_*` names so the item lookup matches the
   original ore hazard. The ore blocks themselves are plain `Block`s and never schedule a tick.

## Tests

`RadiationSourceGameTests` (all driven directly, no waiting on the server ticker):

1. `hazardValuesMatchOriginal` - all 17 mapped blocks against the table above, block-item lookup,
   uranium ingot/nugget/billet/powder shape factors, empty stack.
2. `uraniumBlockSchedulesAndEmits` - placement schedules, no pre-tick emission, one tick adds
   0.035, a second adds another 0.035, reschedule is present.
3. `isotopeBlocksEmitTheirOwnValue` - `block_pu238` adds 1.0, `block_u233` adds 0.5.
4. `blocksWithoutHazardDoNotEmit` - `block_cobalt` has no hazard, schedules nothing and emits
   nothing; `block_uranium` is a `HazardBlock`; the uranium ore item keeps its original value.
5. `radiationIncrementAndRead` - `RadiationData.increment`/`get` accumulate and address the chunk.
6. `removalStopsEmission` - after `destroyBlock`, replaying the block tick leaves the chunk value
   unchanged.

Result: 458 existing tests + 6 new = 464.

```
All 464 required tests passed :)
BUILD SUCCESSFUL in 1m 5s
```

Exact tail: `merge/radsrc/TEST_OUTPUT.txt`. Command, run from `port-1.20.1` after deleting
`run/world`:

```
gradlew.bat build runGameTestServer --console=plain
```
