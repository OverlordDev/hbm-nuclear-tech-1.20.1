# Solar boiler and heliostat mirror (1.20.1 / Forge 47.4.29)

Port of `com.hbm.tileentity.machine.TileEntitySolarBoiler`, `TileEntitySolarMirror`,
`com.hbm.blocks.machine.MachineSolarBoiler` and `SolarMirror`. No original source, existing lang
JSON, `HbmPort.java` or `MaterialGameTests.java` was modified.

## Files

Java, package `com.hbm.port.machine.solar`:

| File | Port of |
| --- | --- |
| `SolarRegistration.java` | `ModBlocks.machine_solar_boiler` / `solar_mirror` registration |
| `SolarBoilerLayout.java` | `MultiblockHandlerXR` dimensions and `getAllPorts` |
| `SolarBoilerBlock.java` | `MachineSolarBoiler` |
| `SolarBoilerPartBlock.java` | invisible dummy cells, `makeExtra` top port |
| `SolarBoilerEntity.java` | `TileEntitySolarBoiler` |
| `SolarBoilerPortEntity.java` | `TileEntityProxyCombo(false, false, true)` |
| `SolarMirrorBlock.java` | `SolarMirror` |
| `SolarMirrorEntity.java` | `TileEntitySolarMirror` |
| `SolarMirrorRenderer.java` | moving panel part of `RenderMirror` |
| `SolarClient.java` | client model/render-layer/renderer wiring |
| `SolarGameTests.java` | 12 game tests |

Resources:

- `assets/hbm/blockstates/machine_solar_boiler.json`, `solar_mirror.json`
- `assets/hbm/models/block/machine_solar_boiler.json`, `solar_mirror.json`,
  `solar_mirror_panel.json`, `solar_mirror_item.json`
- `assets/hbm/models/item/machine_solar_boiler.json`, `solar_mirror.json`
- `assets/hbm/models/machines/solar_boiler.obj`, `solar_mirror_base.obj`,
  `solar_mirror_panel.obj`, `solar_mirror_item.obj` and the two `.mtl` files
- `assets/hbm/textures/block/machine_solar_boiler.png`, `solar_mirror.png`
- `assets/hbm/textures/models/machines/solar_boiler.png`, `solar_mirror.png`
- `data/hbm/loot_tables/blocks/machine_solar_boiler.json`, `solar_mirror.json`
- `data/hbm/structures/solar_layout.nbt` (16 x 12 x 16, all air)
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (three entries appended)

Registration names are exactly `machine_solar_boiler`, `machine_solar_boiler_part` and
`solar_mirror`; both block items are in the functional-blocks creative tab.

Language fragments are in `merge/solar/lang_<code>.json` for all ten locales. The values are read
from the original `src/main/resources/assets/hbm/lang/*.lang` files (UTF-8) with `en_US` used only
for keys missing in a locale (`fr_FR` has neither solar key). Keys are the original
`tile.machine_solar_boiler.name` and `tile.solar_mirror.name`, and the blocks override
`getDescriptionId()` with those keys.

## Behaviour transferred

### Boiler

- Multiblock: `getDimensions() = {2, 0, 1, 1, 1, 1}`, offset 1, i.e. 3 x 3 x 3 with the core at the
  bottom-centre; the clicked block is the front-middle bottom cell. The shell is 26 invisible
  parts.
- Ports: node at the core connecting `DOWN`, and node at `(x, y + 2, z)` connecting `UP`. The
  top-centre cell is the only part with a block entity, matching `makeExtra` of the original
  `getAllPorts`.
- Hardness 5.0, resistance 10.0, metal sound, pickaxe tag, one self-drop from a block loot table;
  the invisible parts have no loot table.
- Tanks: `WATER` 100 mB and `STEAM` 10,000 mB, `IFluidStandardTransceiver` (water receives, steam
  sends).
- Every server tick: `process = heat / 50`; `display = process`; `process = min(process, water)`;
  `process = min(process, (steamMax - steam) / 100)`; clamp at zero; `water -= process`;
  `steam += process * 100`; `heat = 0`. Thus 1 mB water produces 100 mB steam for 50 heat.
- NBT: original `water` and `steam` tank prefix keys (`*_max`, `*_type`, `*_p` included). The heat
  buffer and `display` are not saved, exactly like the original.
- `primary` / `secondary` are the original client render queues: mirrors add their position to
  `primary`, and the boiler's client tick moves it into `secondary` and clears `primary`.
- `isLoaded()` drops the loaded flag on chunk unload and removal, as the original
  `TileEntityLoadedBase` does.
- The static boiler model is the original `Base` OBJ group (the original renderer rendered only
  `Base`), rotated by the block facing.

### Mirror

- Target is one block above the boiler core (`targetX/Y/Z`). A target below the mirror
  (`tY < y`) turns it off.
- Sun value: `level.getBrightness(LightLayer.SKY, pos) - level.getSkyDarken() - 11`
  (the 1.20.1 equivalents of `getSavedLightValue(EnumSkyBlock.Sky, ...)` and
  `skylightSubtracted`).
- Off when `sun <= 0` or the block above the mirror cannot see the sky; otherwise `isOn = true`
  and `sun` is added to the boiler's `heat`.
- The target lookup is `getBlockEntity(targetX, targetY - 1, targetZ)`; a malformed target (no
  boiler below it) simply heats nothing.
- Client tick: when `isOn`, the mirror position is added to the target boiler's `primary` set.
- NBT: `targetX`, `targetY`, `targetZ`. `isOn` is recomputed and not saved; it is carried only in
  `getUpdateTag()` so the client queue can work, mirroring the original `networkPackNT(200)`
  payload.
- The mirror has no tanks and no power.
- Link rules from `ItemMirrorTool`: distance to the target at most 100 blocks, and
  `(x - tx)^2 + (z - tz)^2 <= (y - ty)^2` (at least 45 degrees of elevation). `linkTo(core)`
  applies both and stores `core.above()`.

## Deviations / omissions

1. **Mirror adjustment tool is not ported.** It is a separate item outside the two-block slice.
   `SolarMirrorEntity.linkTo(BlockPos core)` reproduces its reach/angle checks, and the raw
   `setTarget` remains public for NBT and automation. There is no in-game item for pointing a
   mirror in this slice; the public API is the replacement.
2. **Heliostat beam renderer omitted** as allowed. `RenderSolarBoiler`'s translucent beams from
   `secondary` are not drawn; the server heat transfer and both client queue sets work and are
   tested. The mirror's own moving panel (`RenderMirror`) is ported, because it is the mirror's
   block orientation, not a beam effect.
3. **Boiler look overlay omitted.** `MachineSolarBoiler.printHook` (fluid contents and "Too cold!")
   is an overlay feature with no counterpart in the port; the tanks and `display` are still
   correct server-side.
4. **Network sync is change-based.** The original sent a buffer packet every tick (boiler) / every
   20 ticks (mirror). The port sends `sendBlockUpdated` only when the boiler's display/tank values
   or the mirror's target/`isOn` change. State is the same; traffic is lower.
5. **Sky visibility check.** The original used `canBlockSeeTheSky(x, y + 1, z)` against the 1.7.10
   height map. In 1.20.1 `Level.canSeeSky(pos)` is the daylight-visibility check (sky light 15 at
   that position), so the port uses that at `pos.above()`.
6. **Mirror light blocking.** `SolarMirrorBlock.getLightBlock()` returns 0 so the sky light value
   at the mirror's own position stays open, like the original non-opaque block. Without this, the
   1.20.1 light engine stores 0 at the full-cube mirror position and the sun check can never pass.
7. **Model packaging.** The original OBJs have no `mtllib`/`usemtl`; Forge's OBJ loader needs a
   material, so the extracted groups reference small `.mtl` files with the original texture. The
   boiler file contains only the rendered `Base` group. The mirror is split into a static `Base`
   block model and a `Mirror` group baked for the block entity renderer; a combined `Base+Mirror`
   OBJ is used for the 3D item model. The block item model for the boiler is the block model with
   the usual GUI display transform.
8. **Registration without editing `HbmPort`.** `SolarRegistration` is an automatic mod event
   subscriber for the mod bus; `FMLConstructModEvent` is posted after automatic subscriber
   injection and before the registry events, so `register(IEventBus)` attaches the deferred
   registers in time. `register` is idempotent if a later merge adds the call to `HbmPort`.
9. **Game-test daylight setup.** The Forge game-test overworld places structures at y = -60, deep
   below the surface (sky light is 0 there). The two sun-dependent mirror tests build the same
   boiler and mirror field above the terrain (surface + 20) so `getBrightness(SKY)` and
   `canSeeSky` are real. The roof checks are split over two test ticks because the threaded light
   engine updates asynchronously. All other tests use the template-local positions.
10. **No crafting recipe / no manual entry.** The original recipe and manual page are outside this
    task's block/behaviour slice.

## Game tests (12 new, 289 existing kept)

- `blocksHaveOriginalProperties` - hardness/resistance, pickaxe tag, loot tables, name keys.
- `boilerBuildsAndDismantlesMultiblock` - 27 cells, one top proxy, original port pair, shell/core
  dismantling.
- `boilerPlacesFromTheFrontAnchorForEveryFacing` - placement offset and facing for all four
  directions.
- `boilerConvertsAtTheOriginalRate` - heat/water/space limits, truncation of `heat / 50`,
  `display`, heat reset.
- `noHeatMeansNoConversion` - capacities and zero-heat no-op.
- `mirrorRequiresSunAndSky` - heat delivery in daylight, night, blocked sky, target below.
- `thirteenMirrorsConvertOneWaterPerTick` - 13 mirrors x 4 heat = 52, one water to 100 steam.
- `mirrorRejectsInvalidTargets` - 100-block reach, 45-degree angle, non-boiler target, correct
  `core.above()` target.
- `mirrorFillsTheClientRenderQueue` - `primary`/`secondary` rotation and set replacement.
- `nbtRoundTripUsesOriginalKeys` - `water`/`steam` keys, no saved heat, `targetX/Y/Z`, no saved
  `isOn` but present in the update tag.
- `steamFlowsThroughTopPortIntoBarrel` - top proxy through `FluidNodespace` into a steel barrel.
- `waterFlowsThroughBottomPort` - bottom core port through `FluidNodespace` from a provider.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: 301 game tests (289 existing + 12 new), all passed, `BUILD SUCCESSFUL`. The tail is saved in
`merge/solar/TEST_OUTPUT.txt`.
