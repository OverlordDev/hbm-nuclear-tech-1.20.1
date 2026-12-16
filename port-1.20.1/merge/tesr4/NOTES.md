# tesr4 — deferred machine/multiblock TESRs, sync state and item forms

Audit §D/§G item 13 follow-up batch after `clienttesr1` (32 BERs), `render2`
(turrets/nukes/precass/ICF multiblock) and `render3` (14 machine BERs + 3 entity
renderers). This slice ports the next high-visibility set of 1.7.10
`com.hbm.render.tileentity.*` TESRs that were still static cubes, static baked
models or unbuilt in the port: **19 original renderer classes covering 19 block
entity types through 18 new BER classes**, plus the **15 original
`IItemRendererProvider` item forms** of those machines so their inventories no
longer fall back to a steel cube. `HbmPort.java` is untouched. No block, item or
recipe was added or removed; all asserted recipe/item counts are unchanged.

All new code lives in `com.hbm.port.client.tesr` (same package as the three
previous batches, reusing package-private `TesrObjMesh`, `TesrBeam` and
`TesrRenderer`, and extending `Render3BaseRenderer` for the horizontal facing
tables). Smooth/flat shading toggles have no 1.20.1 equivalent and are dropped
throughout, as in the previous batches.

## Files (lines)

| File | Lines | Role |
|---|---:|---|
| `src/main/java/com/hbm/port/client/tesr/Tesr4GameTests.java` | 568 | new, 13 GameTests, batch `tesr4` |
| `src/main/java/com/hbm/port/client/tesr/ClientRender4Client.java` | 84 | new, client-only self-subscribed BER registration, guarded merge entry point |
| `src/main/java/com/hbm/port/client/tesr/ClientRender4Mapping.java` | 65 | new, common-safe mapping/asset table for server-side tests |
| `src/main/java/com/hbm/port/client/tesr/Render4ItemSpecs.java` | 102 | new, common-safe 15 item-form specs |
| `src/main/java/com/hbm/port/client/tesr/Render4Items.java` | 35 | new, BEWLR attachment point |
| `src/main/java/com/hbm/port/client/tesr/Render4ItemRenderer.java` | 87 | new, generic `ItemRenderBase` transform replays |
| `src/main/java/com/hbm/port/client/tesr/Render4BlockItem.java` | 25 | new, dist-guarded `BlockItem` hook |
| `src/main/java/com/hbm/port/client/tesr/PumpjackRenderer.java` | 120 | new BER (`RenderPumpjack`) |
| `src/main/java/com/hbm/port/client/tesr/FusionTorusRenderer.java` | 107 | new BER (`RenderFusionTorus`) |
| `src/main/java/com/hbm/port/client/tesr/KlystronRenderer.java` | 48 | new BER (normal + creative klystron) |
| `src/main/java/com/hbm/port/client/tesr/FelRenderer.java` | 45 | new BER (`RenderFEL`) |
| `src/main/java/com/hbm/port/client/tesr/CrystallizerRenderer.java` | 44 | new BER (`RenderCrystallizer`) |
| `src/main/java/com/hbm/port/client/tesr/IndustrialTurbineRenderer.java` | 40 | new BER (`RenderIndustrialTurbine`) |
| `src/main/java/com/hbm/port/client/tesr/CompressorRenderer.java` | 38 | new BER (`RenderCompressor`) |
| `src/main/java/com/hbm/port/client/tesr/LargeTurbineRenderer.java` | 36 | new BER (`RenderBigTurbine`) |
| `src/main/java/com/hbm/port/client/tesr/MhdtRenderer.java` | 32 | new BER (`RenderFusionMHDT`) |
| `src/main/java/com/hbm/port/client/tesr/RotaryFurnaceRenderer.java` | 30 | new BER (`RenderRotaryFurnace`) |
| `src/main/java/com/hbm/port/client/tesr/FlareRenderer.java` | 27 | new BER (`RenderGasFlare`) |
| `src/main/java/com/hbm/port/client/tesr/GeigerRenderer.java` | 25 | new BER (`RenderGeiger`) |
| `src/main/java/com/hbm/port/client/tesr/DerrickRenderer.java` | 24 | new BER (`RenderDerrick`) |
| `src/main/java/com/hbm/port/client/tesr/FusionCouplerRenderer.java` | 21 | new BER (`RenderFusionCoupler`) |
| `src/main/java/com/hbm/port/client/tesr/CompressorCompactRenderer.java` | 20 | new BER (`RenderCompressorCompact`) |
| `src/main/java/com/hbm/port/client/tesr/FusionBreederRenderer.java` | 20 | new BER (`RenderFusionBreeder`) |
| `src/main/java/com/hbm/port/client/tesr/FusionCollectorRenderer.java` | 20 | new BER (`RenderFusionCollector`) |
| `src/main/java/com/hbm/port/client/tesr/FusionBoilerRenderer.java` | 20 | new BER (`RenderFusionBoiler`) |

New Java total: 1683 lines (25 files). Modified existing code (all small,
additive sync/ticker/hook edits): `CrystallizerEntity/Block`,
`PumpjackEntity/Block`, `IndustrialTurbineEntity/Block`,
`RotaryFurnaceEntity/Block`, `FusionKlystronEntity`, `FusionKlystronCreativeEntity`,
`FusionKlystronBlock`, `FusionRegistration` (item class),
`FusionMhdtEntity`, `FusionMachineBlock`, `FusionTorusEntity`, `FusionTorusBlock`,
`FusionStage2Registration` (item classes), `OreProcRegistration`,
`FluidUtilRegistration`, `TurbineRegistration`, `WorkshopRegistration`,
`UtilityRegistration` (item classes). New `merge/tesr4/lang_<code>.json` ×10 are
empty JSON objects (`{}`, no new translation keys were introduced).

## Registration / merge call

`ClientRender4Client` is a client-only `@Mod.EventBusSubscriber` (MOD bus,
`Dist.CLIENT`) that self-registers the `EntityRenderersEvent.RegisterRenderers`
handler in this worktree. Merge entry point (add to `HbmPort`'s mod-bus setup; no
`HbmPort` edit here):

```java
ClientRender4Client.register(modBus);
```

The guard makes a second call a no-op and the register handler is idempotent.
Block entity types resolve by registry id; an unresolvable id logs a warning
instead of crashing (the GameTests assert all 19 ids resolve). `ClientRender4Mapping`
is the common-safe (strings only) twin used by tests so no client class loads on
the dedicated server. Item forms use the `render2`/`render3` BEWLR pattern:
`Render4BlockItem.initializeClient` (dist-guarded) delegates to `Render4Items.attach`;
the item registration suppliers for the 15 covered items were swapped to
`Render4BlockItem` in `OreProcRegistration`, `FluidUtilRegistration`,
`TurbineRegistration`, `WorkshopRegistration`, `FusionRegistration`,
`FusionStage2Registration` (breeder/collector/boiler/mhdt/coupler only; plasma forge
item stays plain `BlockItem`) and `UtilityRegistration` (`geiger`, `machine_well`).

## Renderer migration table (ported now)

Facing tables transcribe the original metadata switches under 2=NORTH, 3=SOUTH,
4=WEST, 5=EAST (the port horizontal `FACING` property maps onto these; extra
pre-rotations are listed explicitly, as in the original GL order). Textures and
OBJ group names are the original constants.

| Original | Port class | BE id(s) | Assets (byte-identical originals) | Anim source / fidelity |
|---|---|---|---|---|
| RenderCrystallizer | CrystallizerRenderer | machine_crystallizer | acidizer.obj, acidizer.png, fluid texture `textures/gui/fluids/<fluid>.png` | Body, Spinner at `lerp(prevAngle, angle)` around Y, Fluid overlay while `prevAngle != angle` with fluid texture and `entityTranslucent` (original blend SRC_ALPHA/ONE_MINUS_SRC_ALPHA + depthMask false; port keeps depth writes). Facing N90/S270/W180/E0. Client tick `angle += 5 * cycleCount` while `isOn`, wrap 360 (matches original client branch). |
| RenderCompressor | CompressorRenderer | machine_compressor | compressor.obj, compressor.png | Compressor; Pump at `lift * 3 - 3` with `lerp(prevPiston, piston)`; Fan at pivot (0,1.5,0) rotated about X by `lerp(prevFanSpin, fanSpin)`. Client animation already ticked by `CompressorNormalEntity`; `isOn` already synced. Facing N90/S270/W180/E0. |
| RenderCompressorCompact | CompressorCompactRenderer | machine_compressor_compact | compressor_compact.obj, compressor_compact.png | Static all groups; facing N90/S270/W180/E0. |
| RenderPumpjack | PumpjackRenderer | machine_pumpjack | pumpjack.obj, pumpjack.png | Base, Rotor pivot (0,1.5,-5.5) rotX(rotation-90), Head pivot (0,3.5,-3.5) rotX(deg(sin(rot))*0.25), Carriage Y `-sin(rotation)`; grey belt and dark rod quads transcribed vertex-for-vertex into `debugQuads` (original Tessellator untextured quads). Facing N90/S270/W180/E0. `rot/prevRot/speed` added and synced, client branch exact. |
| RenderBigTurbine | LargeTurbineRenderer | machine_large_turbine | turbine.obj, turbine.png, turbofan_blades.png | Pre-rotY 90, facing N90/S270/W180/E0, translate (0,0,-1); Body; Blades at pivot (0,1,0) rotZ(lerp(lastRotor, rotor)). `lastRotor/rotor/fanAcceleration` already client-ticked by `LargeTurbineEntity`; `operational -> shouldTurn` already synced. |
| RenderIndustrialTurbine | IndustrialTurbineRenderer | machine_industrial_turbine | industrial_turbine.obj, industrial_turbine.png | Facing N180/S0/W270/E90; Turbine; Gauge rotZ `135 - (tank0Type.id - STEAM.id) * 90` at pivot (0,1.5,0); Flywheel rotZ `-lerp(lastRotor, rotor)` at pivot (0,1.5,0). `rotor/lastRotor` + client tick added; `spin` and tanks synced. |
| RenderRotaryFurnace | RotaryFurnaceRenderer | machine_rotary_furnace | rotary_furnace.obj, rotary_furnace.png | Facing N90/S270/W180/E0; Furnace; Piston Y `sps(anim * 0.75 * 0.125) * 0.5 - 0.5` (Plane group deliberately not drawn, as original). `anim/lastAnim/animSpeed` added and synced; client tick exact. |
| RenderFEL | FelRenderer | machine_fel | fel.obj, fel.png | Facing N0/S180/W90/E270; all groups; original beam colour (HSB worldTime/50, .5, .1 when renderedBeamColor 0 else mode colour), translate (0,1.5,-1.5), SPIRAL SOLID beam `(0,0,-length-1)`, start 0, segments 1, size 0, layers 2, thickness .0625; RANDOM SOLID beam seed `worldTime % 1000 / 2`, segments `(length/2)+1`, size/thickness .0625; condition `power > 1250 * 2^ordinal && isOn && mode != NULL && length > 0`. Uses already-synced FelEntity fields. |
| RenderGasFlare | FlareRenderer | machine_flare | flare_stack.obj, flare_stack.png | Fixed rotY 180 (original ignores metadata), all groups, culling disabled (`entityCutoutNoCull`). Original `tilted` foundation wobble omitted: port entity has no `tilted` field (same deviation as render3 refinery). |
| RenderFusionKlystron | KlystronRenderer | fusion_klystron | fusion/klystron.obj, fusion/klystron.png | Facing N90/S270/W180/E0, translate (-1,0,0); Klystron; Rotor pivot (0,2.5,0) rotX(lerp(prevFan, fan)); Pipes group not drawn (as original). Sync tag now carries `output`; client fan acceleration uses original `getSpeedScaled(outputTarget, output)`, acceleration .125, clamp 5*mult, wrap 360. |
| RenderFusionKlystronCreative | KlystronRenderer | fusion_klystron_creative | fusion/klystron.obj, fusion/klystron_creative.png | Same geometry, creative texture; client fan driven by synced `isConnected` (accel .125, clamp 5, wrap). |
| RenderFusionMHDT | MhdtRenderer | fusion_mhdt | fusion/mhdt.obj, fusion/mhdt.png | Facing N90/S270/W180/E0; Turbine; Coils pivot (0,1.5,0) rotX(lerp(prevRotor, rotor) % 15). `rotor/prevRotor/rotorSpeed` added; client tick exact (accel .125, clamp 15 or 10 by minimum plasma); sync carries `plasmaEnergySync` + tanks. |
| RenderFusionBreeder | FusionBreederRenderer | fusion_breeder | fusion/breeder.obj, fusion/breeder.png | Facing N90/S270/W180/E0; `Breeder` group only (`BreederAlt` not drawn by original). |
| RenderFusionCollector | FusionCollectorRenderer | fusion_collector | fusion/collector.obj, fusion/collector.png | Facing N90/S270/W180/E0; all groups. |
| RenderFusionBoiler | FusionBoilerRenderer | fusion_boiler | fusion/boiler.obj, fusion/boiler.png | Facing N90/S270/W180/E0; all groups. |
| RenderFusionCoupler | FusionCouplerRenderer | fusion_coupler | fusion/coupler.obj, fusion/coupler.png | Pre-rotY 90 + facing N90/S270/W180/E0 (total N180/S0/W270/E90); all groups. |
| RenderFusionTorus | FusionTorusRenderer | fusion_torus | fusion/torus.obj, fusion/torus.png, fusion/plasma.png, fusion/plasma_glow.png, fusion/plasma_sparkle.png | Torus; Magnet rotY(lerp(prevMagnet, magnet)); connections [0]->Bolts2, [1]->Bolts4, [2]->Bolts3, [3]->Bolts1; plasma when plasmaEnergy > 0 and recipe non-null: original wall-clock sine offsets (mainOsc/glowOsc/glowExtra/sparkleSpin/sparkleOsc), UV scroll via OBJ draw UV offsets, additive emissive translucent render type (SRC_ALPHA/ONE, no cull, no depth write, full-bright) for plasma (r,g,b,alpha), glow (2r,2g,2b,2alpha) and sparkle (2r,2g,2b,0.75) layers, extra layers only within 100 blocks. `magnet/prevMagnet/magnetSpeed/timeOffset` + client tick added; sync carries didProcess/connections/plasma. Original tilted wobble omitted (no port entity field). |
| RenderDerrick | DerrickRenderer | machine_well | derrick.obj, derrick.png | Pre-rotY 90 + facing N90/S270/W180/E0; all groups (single Plane group by original model). |
| RenderGeiger | GeigerRenderer | geiger | blocks/geiger_counter.obj, blocks/geiger.png | Raw metadata facing table transcribed as N0/S180/W90/E270; all groups. Port UtilityBlock places the geiger in the player's facing direction, identical to the original yaw->metadata mapping. |

## Synced state added (all update-tag / `sendBlockUpdated` pattern)

- `CrystallizerEntity`: `angle/prevAngle` client fields + `clientTick`/`tickClientAnimation`
  (`angle += 5 * cycleCount` while on, wrap copies the original `prevAngle -= 360`).
  `cycleCount` (original `getCycleCount(overdrive)`) added to the existing compact update
  tag as `cycles`; `CrystallizerBlock` now returns the client ticker. Existing tag fields
  (`on`, `tankFill`, `tankType`, power/progress/duration) already carried the renderer input.
- `PumpjackEntity`: `rot/prevRot/speed`; server tick computes speed
  `indicator == 0 ? (5 + 2*speedLevel) + (overLevel-1)*10 : 0` and sends a compact tag
  (`indicator`, `speed`) every 25 ticks or when `indicator` changes; `getUpdatePacket`/
  `onDataPacket` added; client branch `prevRot=rot; if(indicator==0) rot+=speed; wrap`.
  `PumpjackBlock` returns the client ticker.
- `IndustrialTurbineEntity`: `rotor/lastRotor` + client branch
  (`speed = spin >= .5 ? 30 : sqrt(spin*2)*30`; wrap); compact update tag carries both tanks,
  `power`, `spin` (original serialize set); server tick pushes every 150 ticks (original
  `networkPackNT(150)`); `IndustrialTurbineBlock` returns the client ticker.
- `RotaryFurnaceEntity`: `anim/lastAnim/animSpeed`; server tick computes the original
  burn-module heat mod step
  (`max(BURN_MODULE.getHeatMod(slot4), 1)`), sends `progressing` + `animSpeed` every 50
  ticks or on progressing change; client tick `lastAnim=anim; if(isProgressing) anim+=animSpeed`;
  `RotaryFurnaceBlock` returns the client ticker.
- `FusionKlystronEntity`: `fan/prevFan/fanSpeed` + original client branch using
  `FusionTorusEntity.getSpeedScaled`; update tag now appends `syncOutput` (live output is
  transient and not in `saveAdditional`); `handleUpdateTag` loads then reads it; server
  tick pushes every 100 ticks or on active-state change; `FusionKlystronBlock` returns
  client tickers for both variants.
- `FusionKlystronCreativeEntity`: `fan/prevFan/fanSpeed` + original `isConnected`-driven
  client branch; `handleUpdateTag`/`onDataPacket` added; server tick pushes every 100 ticks
  or on `isConnected` change.
- `FusionMhdtEntity`: `rotor/prevRotor/rotorSpeed` + original client branch (coolant check
  from synced tank fills, minimum-plasma cap 15 vs 10); update tag appends `syncPlasma`
  (`plasmaEnergySync`), `handleUpdateTag` loads tanks then sets `plasmaEnergySync` and
  `plasmaEnergy`; server tick pushes every 150 ticks or when sync plasma changes;
  `FusionMachineBlock` returns a client ticker for MHDT.
- `FusionTorusEntity`: `magnet/prevMagnet/magnetSpeed/timeOffset` + original client branch;
  update tag appends `syncDidProcess`, `syncConnections` (4-bit mask) and `syncPlasma`;
  `handleUpdateTag`/`onDataPacket` added; server tick pushes every 150 ticks or when
  didProcess/connections change; `setRecipe` pushes immediately so plasma colours update;
  `FusionTorusBlock` returns the client ticker.
- `FelEntity`, `CompressorNormalEntity`, `LargeTurbineEntity`: no new fields needed; their
  existing update tags already carry `mode/power/isOn/distance`, `isOn`, `operational`.

## Item-form renderers (15 specs)

`Render4ItemSpecs` transcribes original `renderInventory` + `renderCommon` op lists;
`Render4ItemRenderer` replays them under the `ItemRenderBase` bases (GUI centre + rotX -30
+ rotY 45 + scale(-1,-1,-1), inventory pixels /16; held 0.25 family with ENTITY 1.5 + rotY
90). Coverage: machine_crystallizer, machine_compressor, machine_compressor_compact,
machine_industrial_turbine, machine_rotary_furnace, fusion_klystron,
fusion_klystron_creative, fusion_breeder, fusion_collector, fusion_boiler, fusion_mhdt,
fusion_coupler, fusion_torus, machine_well, geiger. Item models for these 15 ids became
`minecraft:builtin/entity` with the original block texture as `particle`. The four machines
whose originals had **no** `IItemRendererProvider` (machine_pumpjack, machine_large_turbine,
machine_fel, machine_flare) keep the `hbm:block/tesr1_steel_cube` item fallback. Wall-clock
part spins of the original item forms (compressor pump/fan, turbine flywheel, klystron
rotor, MHDT coils, torus magnet) are not replayed; those parts are drawn at rest.

## Assets copied (42 files, byte-identical originals)

Models (18): `models/machines/acidizer.obj` (replaced an older non-original port-local
re-export), `pumpjack.obj`, `compressor.obj`, `compressor_compact.obj`, `turbine.obj`,
`industrial_turbine.obj`, `rotary_furnace.obj`, `fel.obj`, `flare_stack.obj`,
`models/fusion/klystron.obj`, `breeder.obj`, `collector.obj`, `boiler.obj`, `mhdt.obj`,
`coupler.obj`, `torus.obj`, `models/machines/derrick.obj`, `models/blocks/geiger_counter.obj`.
Textures (24): `textures/models/machines/acidizer.png`, `pumpjack.png`, `compressor.png`,
`compressor_compact.png`, `turbine.png`, `industrial_turbine.png`, `rotary_furnace.png`,
`fel.png`, `flare_stack.png`, `derrick.png`, `textures/models/turbofan_blades.png`,
`textures/models/fusion/klystron.png`, `klystron_creative.png`, `breeder.png`,
`collector.png`, `boiler.png`, `mhdt.png`, `coupler.png`, `torus.png` (already identical),
`plasma.png` (already identical), `plasma_glow.png`, `plasma_sparkle.png` (already
identical), `textures/blocks/geiger.png`, `textures/gui/fluids/peroxide.png` (already
identical). `Tesr4GameTests.assetsByteIdentical` pins SHA-256 for all 42 files (and the
extra assets). Existing port-local models `models/utility/geiger.obj`/`machine_well.obj`
and `models/machines/acidizer.obj` are no longer referenced by block states after the
model edits (the two utility files remain orphaned; harmless, left untouched).

## Model edits (19 blocks)

`models/block/<id>.json` replaced with the empty TESR model (`parent minecraft:block/block`,
`particle` = the block's previous texture) for: machine_crystallizer, machine_compressor,
machine_compressor_compact, machine_pumpjack, machine_large_turbine,
machine_industrial_turbine, machine_rotary_furnace, machine_fel, machine_flare,
fusion_klystron, fusion_klystron_creative, fusion_mhdt, fusion_breeder, fusion_collector,
fusion_boiler, fusion_coupler, fusion_torus, machine_well, geiger. Item models for the 15
spec ids are `minecraft:builtin/entity` + particle; the 4 cube fallback ids keep
`hbm:block/tesr1_steel_cube`. Blocks keep `RenderShape.MODEL` and their collision shapes
(geiger and heater utility shapes unchanged).

## Deviations / skipped details

- `tilted` foundation wobble (`TileEntityLoadedBase`) is not replayed for flare/fusion
  torus; the port entities have no tilted field (same precedent as render3 refinery).
- Original untextured immediate-mode draws become port render types: pumpjack belt/rods
  use `debugQuads` (unlit vertex colours, as original disabled lighting/texture);
  fusion torus plasma uses an additive emissive translucent render type with colour,
  including original colour components > 1 clamped at 1; plasma/fusion fluid overlays keep
  depth writes on (original `depthMask(false)`), as in render3 chemical plant/mixer.
- Crystallizer fluid overlay texture is derived as `textures/gui/fluids/<lower-name>.png`
  (`HbmFluid` has no stored texture override; every default `FluidType` and all port
  fluid GUI textures follow this path).
- Fel beam world time uses `Level.getGameTime()` (integer, without partial) matching
  original `getTotalWorldTime()`; torus plasma uses wall-clock milliseconds matching
  `Clock.get_ms()`.
- FusionKlystron/Creative/MHDT/Torus UI/audio loops remain as previously documented in
  their slice notes; this slice only adds render-side client animation and sync.
- Metal-electrolysis GUI/particles (electrolyser candidate) remain unported as documented
  in `clientgui3/NOTES.md`; `RenderElectrolyser` itself is already ported in `render3`.
  `RenderFusionPlasmaForge` (arm/ring animation and recipe-icon beam), RBMK panel/rod
  display state, launch pads/silos, foundry/crucible/rotary-adjacent molten overlays,
  PA static parts (already Forge OBJ block models), excavator and the remaining backlog
  are listed with reasons in the full audit table below.

## Full audit table — every `com.hbm.render.tileentity` class (239 files)

239 `.java` files under the 1.7.10 `render/tileentity` directory: 238 renderer classes
plus the `IItemRendererProvider` interface. Status counts: **19 ported now**, **121
already ported** by earlier slices, **13 covered without a BER** (static Forge OBJ block
models, baked block models, interfaces/helpers or replaced by real multiblock blocks),
**86 still unported** (reasons per class).

| Original class | Status | Port target / reason |
|---|---|---|
| `IItemRendererProvider` | covered (no BER) | not a TESR: item-renderer provider interface only |
| `RenderAmmoPress` | already ported | AmmoPressRenderer (clienttesr1) |
| `RenderAnnihilator` | unported | port annihilator block uses a static/baked model; beam/particle state not synced to a BER |
| `RenderArcFurnace` | already ported | ArcFurnaceRenderer (render3) |
| `RenderArcWelder` | already ported | ArcWelderRenderer (render3) |
| `RenderAshpit` | unported | port ashpit uses a baked static model; no BER |
| `RenderAssemblyFactory` | unported | port assembly factory uses baked/static models and ported GUI; original module arms/inserter animation not transcribed (render3 group C) |
| `RenderAssemblyMachine` | unported | port assembly machine uses baked/static models and ported GUI; robot arms not transcribed (render3 group C) |
| `RenderAUTOCAL` | already ported | RadioRenderer (radio) |
| `RenderAutosaw` | already ported | AutosawRenderer (clienttesr1) |
| `RenderBAT9000` | already ported | Bat9000Renderer (clienttesr1) |
| `RenderBatteryREDD` | already ported | BatteryReddRenderer (clienttesr1) |
| `RenderBatterySocket` | already ported | BatterySocketRenderer (clienttesr1) |
| `RenderBigAssTank` | unported | port tank blocks use baked models; original fluid overlay/tilt not synced |
| `RenderBigTurbine` | ported now | LargeTurbineRenderer (machine_large_turbine) |
| `RenderBlastDoor` | already ported | DoorRenderer (door2) |
| `RenderBlastFurnace` | unported | port blast furnace uses baked/static models; lid/flame animation not synced |
| `RenderBobble` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderBoiler` | unported | port heat boiler uses a static/baked model; no BER (industrial boiler is clienttesr1) |
| `RenderBombMulti` | already ported | BombMultiRenderer (clienttesr1) |
| `RenderBombMultiLarge` | unported | original large multi-bomb block is not ported |
| `RenderBreeder` | unported | port breeding reactor uses a static/baked model; rotor/state not synced |
| `RenderCapsule` | already ported | SoyuzRenderer (soyuz) |
| `RenderCargoElevator` | already ported | LiftRenderer (door2) |
| `RenderCatalyticCracker` | already ported | CrackerRenderer (render3) |
| `RenderCatalyticReformer` | unported | port reformer block uses a static cube; reformer animation/state not synced |
| `RenderCentrifuge` | already ported | CentrifugeRenderer (render3) |
| `RenderCharger` | already ported | Power3Client (power3) |
| `RenderChemicalFactory` | already ported | ChemFactoryRenderer (clienttesr1) |
| `RenderChemicalPlant` | already ported | ChemicalPlantRenderer (render3) |
| `RenderChimneyBrick` | unported | port chimney block uses a static baked model (render3 group C) |
| `RenderChimneyIndustrial` | unported | port chimney block uses a static baked model (render3 group C) |
| `RenderChungus` | already ported | ChungusRenderer (clienttesr1) |
| `RenderCoker` | already ported | CokerRenderer (clienttesr1) |
| `RenderCombustionEngine` | already ported | CombustionEngineRenderer (clienttesr1) |
| `RenderCompactLauncher` | unported | port launch/missile block renders a static model; erector/pad animation and the missile item-form draw need ported missile render dispatch and synced toRender/erector/formFactor state |
| `RenderCompressor` | ported now | CompressorRenderer (machine_compressor) |
| `RenderCompressorCompact` | ported now | CompressorCompactRenderer (machine_compressor_compact) |
| `RenderCondenser` | unported | port condenser uses baked/static model; rotor/fluid animation not synced |
| `RenderConnector` | already ported | WireRenderer / WiringClient (wiring) |
| `RenderConnectorSuper` | already ported | WireRenderer (wiring) |
| `RenderConveyorPress` | already ported | machines7 MachineRenderer |
| `RenderCore` | already ported | DfcRenderer (dfc) |
| `RenderCoreComponent` | already ported | DfcRenderer (dfc) |
| `RenderCraneConsole` | already ported | CraneConsoleRenderer (clienttesr1) |
| `RenderCrashedBomb` | already ported | Bombs2Client Dud renderer (bombs2) |
| `RenderCrucible` | unported | port crucible uses a baked model; heat glow/pouring state not synced to a BER |
| `RenderCrystallizer` | ported now | CrystallizerRenderer (machine_crystallizer) |
| `RenderCustomMachine` | unported | port custom machine has no parts/renderer; static model |
| `RenderCyclotron` | already ported | CyclotronRenderer (clienttesr1) |
| `RenderDecoBlock` | already ported | RadioRenderer (radio subset; other deco variants baked models) |
| `RenderDecoBlockAlt` | already ported | RadioRenderer / baked models (radio subset) |
| `RenderDemonLamp` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderDerrick` | ported now | DerrickRenderer (machine_well) |
| `RenderDeuteriumTower` | unported | port tower uses a baked/static model; rotor/fluid state not synced |
| `RenderDieselGen` | already ported | EngineRenderer (powergen2) |
| `RenderDoorGeneric` | already ported | DoorRenderer (door2) |
| `RenderDrain` | already ported | DrainRenderer (clienttesr1) |
| `RenderElectricHeater` | unported | port electric heater uses a static/baked model; no BER |
| `RenderElectrolyser` | already ported | ElectrolyserRenderer (render3) |
| `RenderEmitter` | already ported | EmitterClient (deco6) |
| `RenderEPress` | already ported | EPressRenderer (clienttesr1) |
| `RendererObjTester` | already ported | ObjTesterRenderer (clientitems1) |
| `RenderExcavator` | unported | port excavator uses a static model; wheel/arm animation and conveyor branch state not synced |
| `RenderExplosiveCharge` | covered (no BER) | original drew block/item; port bomb blocks render baked models (bomb slice) |
| `RenderExposureChamber` | already ported | ExposureChamberRenderer (clienttesr1) |
| `RenderFan` | unported | port fan block is static (render3 group C) |
| `RenderFEL` | ported now | FelRenderer (machine_fel) |
| `RenderFileCabinet` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderFirebox` | unported | port firebox uses baked on/off static models; no BER |
| `RenderFloodlight` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderFlowControlPump` | unported | port flow-control pump uses a static/baked model; flow animation not synced |
| `RenderFluidBarrel` | covered (no BER) | port barrel entity renders the baked fluid_barrel block model (tanks) |
| `RenderFluidPump` | unported | port fluid pump uses a static/baked model; flow animation not synced |
| `RenderFluidTank` | unported | port fluid tank uses a baked model; level/type overlay not synced |
| `RenderForceField` | unported | port forcefield block uses a static/baked model; field rendering not ported |
| `RenderFoundry` | unported | port foundry basin/mold use baked JSON models; molten fill/tilt overlay needs synced foundry render state |
| `RenderFrackingTower` | unported | port fracking tower is still a static steel cube; derrick model copied in this slice but pump/pipe animation state not synced yet |
| `RenderFractionTower` | already ported | FractionTowerRenderer (render3) |
| `RenderFurnaceCombination` | already ported | CombinationOvenRenderer (clienttesr1) |
| `RenderFurnaceIron` | unported | port furnace_iron uses baked on/off OBJ models; no BER (static) |
| `RenderFurnaceSteel` | unported | port furnace_steel uses baked OBJ model; no BER (static) |
| `RenderFusionBoiler` | ported now | FusionBoilerRenderer (fusion_boiler) |
| `RenderFusionBreeder` | ported now | FusionBreederRenderer (fusion_breeder) |
| `RenderFusionCollector` | ported now | FusionCollectorRenderer (fusion_collector) |
| `RenderFusionCoupler` | ported now | FusionCouplerRenderer (fusion_coupler) |
| `RenderFusionKlystron` | ported now | KlystronRenderer (fusion_klystron) |
| `RenderFusionKlystronCreative` | ported now | KlystronRenderer (fusion_klystron_creative) |
| `RenderFusionMHDT` | ported now | MhdtRenderer (fusion_mhdt) |
| `RenderFusionPlasmaForge` | unported | port entity lacks synced arm angles/ring/jet/plasma-time/recipe-icon state (fusion notes list arm/ring animation unported); block is a static steel cube |
| `RenderFusionTorus` | ported now | FusionTorusRenderer (fusion_torus) |
| `RenderFusionTorusMultiblock` | covered (no BER) | not needed as BER: port fusion torus builds real fusion_component shell blocks (FusionTorusBlock.buildShell) |
| `RenderGasFlare` | ported now | FlareRenderer (machine_flare) |
| `RenderGeiger` | ported now | GeigerRenderer (geiger) |
| `RenderHeaterHeatex` | unported | port heater_heatex uses a static/baked model; no BER |
| `RenderHeatingOven` | unported | port heating oven uses baked on/off static models; no BER |
| `RenderHephaestus` | already ported | machines5 MachineRenderer |
| `RenderHydrotreater` | already ported | HydrotreaterRenderer (clienttesr1) |
| `RenderICF` | already ported | IcfRenderer (clienttesr1) |
| `RenderICFController` | already ported | IcfControllerRenderer (clienttesr1) |
| `RenderICFMultiblock` | already ported | IcfMultiblockRenderer (render2) |
| `RenderIGenerator` | unported | original machine has no port block entity (no machine_igen block registered) |
| `RenderIndustrialBoiler` | already ported | IndustrialBoilerRenderer (clienttesr1) |
| `RenderIndustrialTurbine` | ported now | IndustrialTurbineRenderer (machine_industrial_turbine) |
| `RenderIntake` | already ported | machines3 MachineRenderer |
| `RenderLandmine` | covered (no BER) | original drew block/item; port landmine block renders its baked model (bomb slice) |
| `RenderLantern` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderLanternBehemoth` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderLargeTower` | already ported | machines5 MachineRenderer |
| `RenderLaserMiner` | already ported | MiningLaserRenderer (clienttesr1) |
| `RenderLaunchPad` | unported | port launch/missile block renders a static model; erector/pad animation and the missile item-form draw need ported missile render dispatch and synced toRender/erector/formFactor state |
| `RenderLaunchpadLambda` | already ported | SoyuzRenderer (soyuz) |
| `RenderLaunchPadLarge` | unported | port launch/missile block renders a static model; erector/pad animation and the missile item-form draw need ported missile render dispatch and synced toRender/erector/formFactor state |
| `RenderLaunchPadRusted` | unported | port launch/missile block renders a static model; erector/pad animation and the missile item-form draw need ported missile render dispatch and synced toRender/erector/formFactor state |
| `RenderLaunchpadSoyuz` | already ported | SoyuzRenderer (soyuz) |
| `RenderLaunchTable` | unported | port launch/missile block renders a static model; erector/pad animation and the missile item-form draw need ported missile render dispatch and synced toRender/erector/formFactor state |
| `RenderLiquefactor` | already ported | LiquefactorRenderer (render3) |
| `RenderLoot` | already ported | LootPileRenderer (ladders; item-display approximation) |
| `RenderLPW2` | already ported | Lpw2Renderer (clienttesr1) |
| `RenderMachineForceField` | unported | port machine forcefield block uses a static/baked model; field/animation not ported |
| `RenderMassStorage` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderMicrowave` | already ported | MicrowaveRenderer (clienttesr1) |
| `RenderMissileAssembly` | unported | port launch/missile block renders a static model; erector/pad animation and the missile item-form draw need ported missile render dispatch and synced toRender/erector/formFactor state |
| `RenderMixer` | already ported | MixerRenderer (render3) |
| `RenderMultiblock` | unported | multiblock ghost preview renderer not ported; port uses real dummy/part blocks and GUI templates |
| `RenderNetworkSeparator` | unported | port network separator uses a static/baked model; flow animation not synced |
| `RenderNukeBoy` | already ported | NukeBoyRenderer (render2) |
| `RenderNukeCustom` | already ported | NukeCustomRenderer (render2) |
| `RenderNukeFleija` | already ported | NukeFleijaRenderer (render2) |
| `RenderNukeFstbmb` | already ported | NukeFstbmbRenderer (render2) |
| `RenderNukeGadget` | already ported | NukeGadgetRenderer (render2) |
| `RenderNukeMan` | already ported | NukeManRenderer (render2) |
| `RenderNukeMike` | already ported | NukeMikeRenderer (render2) |
| `RenderNukeN2` | already ported | NukeN2Renderer (render2) |
| `RenderNukePrototype` | already ported | NukePrototypeRenderer (render2) |
| `RenderNukeSolinium` | already ported | NukeSoliniumRenderer (render2) |
| `RenderNukeTsar` | already ported | NukeTsarRenderer (render2) |
| `RenderOilburner` | unported | port oil burner uses a static/baked model; no BER |
| `RenderOrbus` | already ported | OrbusRenderer (clienttesr1) |
| `RenderOreSlopper` | already ported | OreSlopperRenderer (clienttesr1) |
| `RenderPABeamline` | already ported | BeamlineRenderer (pa) |
| `RenderPADetector` | covered (no BER) | static Forge OBJ block model (pa_detector) |
| `RenderPADipole` | covered (no BER) | static Forge OBJ block model (pa_dipole) |
| `RenderPAQuadrupole` | covered (no BER) | static Forge OBJ block model (pa_quadrupole) |
| `RenderPARFC` | covered (no BER) | static Forge OBJ block model (pa_rfc) |
| `RenderPASource` | covered (no BER) | static Forge OBJ block model (pa_source blockstate/model) |
| `RenderPedestalTile` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderPileControl` | already ported | PileRenderer (pile) |
| `RenderPileLoader` | already ported | PileRenderer (pile) |
| `RenderPileVent` | already ported | PileRenderer (pile) |
| `RenderPipeAnchor` | covered (no BER) | port pipe/exhaust/pneumatic anchors render baked anchor block models (fluidvalves) |
| `RenderPistonInserter` | already ported | machines7 MachineRenderer |
| `RenderPlushie` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderPoleSatelliteReceiver` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderPoleTop` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderPrecAss` | already ported | PrecAssRenderer (render2) |
| `RenderPress` | already ported | PressRenderer (press) |
| `RenderPuF6Tank` | unported | port tank block uses a baked model; overlay/tilt not synced |
| `RenderPump` | unported | port steam/electric pump blocks use static/baked models; pump/lever animation not synced |
| `RenderPumpjack` | ported now | PumpjackRenderer (machine_pumpjack) |
| `RenderPUREX` | already ported | PurexRenderer (clienttesr1) |
| `RenderPylon` | already ported | Wiring2Client (wiring2) |
| `RenderPylonBase` | covered (no BER) | helper base class of the pylon renderers (wiring2) |
| `RenderPylonLarge` | already ported | Wiring2Client (wiring2) |
| `RenderPylonMedium` | already ported | Wiring2Client (wiring2) |
| `RenderPyroOven` | already ported | PyroOvenRenderer (clienttesr1) |
| `RenderRadar` | unported | port radar block uses a static/baked model; dish rotation/state not synced |
| `RenderRadarLarge` | unported | port radar_large block uses a static/baked model; dish rotation/state not synced |
| `RenderRadarScreen` | unported | port radar screen block uses a static/baked model; screen content not synced |
| `RenderRadGen` | unported | port radgen block uses a static/baked model; rotor animation not synced |
| `RenderRadiolysis` | already ported | RadiolysisRenderer (clienttesr1) |
| `RenderRBMKAutoloader` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKConsole` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKControlRod` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKDisplay` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKFuelChannel` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKGauge` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKGraph` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKIndicator` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKKeyPad` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKLever` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKNumitron` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRBMKTerminal` | unported | port RBMK panels/channels use baked/static models; live display/graph/numeric/lever/indicator state not synced to a BER yet (RBMK diagnostic/control UI pass) |
| `RenderRefinery` | already ported | RefineryRenderer (render3) |
| `RenderRefueler` | already ported | RefuelerRenderer (tanks) |
| `RenderRockMill` | already ported | machines3 MachineRenderer |
| `RenderRotaryFurnace` | ported now | RotaryFurnaceRenderer (machine_rotary_furnace) |
| `RenderRotationTester` | unported | debug-only original block/renderer, not needed in port |
| `RenderRTG` | already ported | RtgRenderer (clienttesr1) |
| `RenderSatLink` | already ported | SatLinkRenderer (clienttesr1) |
| `RenderSawmill` | already ported | SawmillRenderer (render3) |
| `RenderSILEX` | already ported | SilexRenderer (render3) |
| `RenderSkeletonHolder` | already ported | PropsClient (deco2) |
| `RenderSmallReactor` | unported | port research reactor uses a static/baked model; rod/particle state not synced |
| `RenderSmallTower` | already ported | machines5 MachineRenderer |
| `RenderSnowglobe` | unported | decoration TESR not ported; port block renders a baked/item model (low visual impact, needs its OBJ copy) |
| `RenderSolarBoiler` | unported | port solar boiler has a static OBJ/baked model; mirror/heat state not synced |
| `RenderSolderingStation` | unported | port soldering station uses a static/baked model; head animation not synced (item form is render3) |
| `RenderSolidifier` | already ported | SolidifierRenderer (render3) |
| `RenderSoyuzLauncher` | already ported | SoyuzRenderer (soyuz) |
| `RenderSoyuzMultiblock` | covered (no BER) | not needed as BER: port soyuz structure uses real blocks |
| `RenderSpacer` | already ported | machines5 MachineRenderer |
| `RenderSteamEngine` | unported | port steam engine uses a static/baked model; piston/flywheel animation not synced |
| `RenderStirling` | unported | port stirling uses a static/baked model; piston/flywheel animation not synced |
| `RenderStorageDrum` | already ported | machines7 MachineRenderer |
| `RenderStrandCaster` | already ported | machines3 MachineRenderer |
| `RenderSubstation` | already ported | Wiring2Client (wiring2) |
| `RenderSuperComputer` | already ported | machines7 MachineRenderer |
| `RenderTapeDrive` | already ported | machines7 MachineRenderer |
| `RenderTelex` | already ported | RadioRenderer (radio) |
| `RenderTesla` | already ported | Power3Client (power3) |
| `RenderThresher` | already ported | machines3 MachineRenderer |
| `RenderTrackingRadar` | already ported | TrackingRadarRenderer (clienttesr1) |
| `RenderTurbineGas` | unported | port turbinegas block uses a static/baked model; gas turbine animation not synced |
| `RenderTurbofan` | already ported | TurbofanRenderer (clienttesr1) |
| `RenderTurretArty` | already ported | TurretArtyRenderer (render2) |
| `RenderTurretBase` | already ported | TurretRendererBase helper (render2) |
| `RenderTurretChekhov` | already ported | TurretChekhovRenderer (render2) |
| `RenderTurretFriendly` | already ported | TurretFriendlyRenderer (render2) |
| `RenderTurretFritz` | already ported | TurretFritzRenderer (render2) |
| `RenderTurretHIMARS` | already ported | TurretHimarsRenderer (render2) |
| `RenderTurretHoward` | already ported | TurretHowardRenderer (render2) |
| `RenderTurretHowardDamaged` | already ported | TurretHowardDamagedRenderer (render2) |
| `RenderTurretJeremy` | already ported | TurretJeremyRenderer (render2) |
| `RenderTurretMaxwell` | already ported | TurretMaxwellRenderer (render2) |
| `RenderTurretRichard` | already ported | TurretRichardRenderer (render2) |
| `RenderTurretSentry` | already ported | TurretSentryRenderer (render2) |
| `RenderTurretTauon` | already ported | TurretTauonRenderer (render2) |
| `RenderUF6Tank` | unported | port tank block uses a baked model; overlay/tilt not synced |
| `RenderVacuumDistill` | already ported | machines5 MachineRenderer |
| `RenderVaultDoor` | already ported | DoorRenderer (door2) |
| `RenderVendingMachine` | already ported | machines3 MachineRenderer |
| `RenderWandStructure` | unported | port wand structure is a GUI editor with no world ghost model (render3 group B) |
| `RenderWatz` | unported | port watz machine block uses a static/baked model; watz reactor state not synced to a BER (only the struct preview WatzPreview is ported) |
| `RenderWatzMultiblock` | already ported | WatzPreview (watz struct core preview) |
| `RenderWatzPump` | unported | port watz pump block uses a static/baked model; pump animation/state not synced |
| `RenderWoodBurner` | unported | port wood burner uses static/baked models; door/flame animation not synced (liquid mode absent) |
| `RenderZirnox` | unported | port Zirnox reactor uses baked/static model; control rod/steam animation not synced |
| `RenderZirnoxDestroyed` | unported | port zirnox_destroyed uses a static baked model; wreck state no BER |

## Tests - `Tesr4GameTests` (batch `tesr4`, 13 tests)

1. `rendererClassBytesPresent` - compiled class bytes for all 18 renderer classes,
   `ClientRender4Client`/`ClientRender4Mapping` and the 4 item-form support classes.
2. `registrationReferencesAllRenderers` - constant-pool scan of `ClientRender4Client`:
   `registerBlockEntityRenderer`, `FMLConstructModEvent`, `Dist`, `register` guard,
   every renderer class and every BE id; 19 registrations, 18 renderer classes, 19 distinct
   original renderer names.
3. `assetsByteIdentical` - SHA-256 pins for all 42 copied/verified assets (18 OBJ,
   24 PNG) against the 1.7.10 originals.
4. `mappingResolvesIdsAndAssets` - every mapped BE type/block/item exists; every mapped
   model/texture + 5 extra assets exist; all 15 item-spec items and their OBJ parts/textures
   exist.
5. `blockAndItemModelsReplaced` - all 19 block models are the empty TESR model
   (`minecraft:block/block` + expected `particle`); the 15 spec item models are
   `minecraft:builtin/entity` with matching particle; the 4 non-item-form items keep
   `hbm:block/tesr1_steel_cube`.
6. `blockEntitiesConstructServerSafe` - every mapped block is an `EntityBlock` whose
   `newBlockEntity(pos, state)` constructs a BE accepted by its registered type; every
   item except the 4 cube fallbacks is a `Render4BlockItem` (no client class loaded).
7. `crystallizerCompressorSync` - crystallizer update-tag round trip (`isOn`, PEROXIDE
   type/fill, cycles 3), client tick `+5*cycles` and wrap (350 -> 5, prev -10), idle
   freeze; compressor `isOn` tag sync and animation field presence; compact entity type.
8. `pumpjackTurbineSync` - pumpjack tag round trip (indicator/speed), client rotor
   advance/wrap/idle freeze; industrial turbine tag round trip (spin/tank), 30 deg/tick
   rotor, wrap, sub-0.5 spool speed `sqrt(spin*2)*30`.
9. `rotaryFurnaceSync` - tag round trip (progressing/animSpeed 3), client anim advance
   `0 -> 3 -> 6`, idle freeze; FEL mode/on/power/distance tag round trip and wavelength
   table spot values; flare entity type.
10. `fusionKlystronAndMhdtSync` - klystron `outputTarget/output` tag round trip, fan
    acceleration 0.1 at mult 0.8, wrap; creative `isConnected` sync + 0.125 accel; MHDT
    plasma/tank sync, 0.125 rotor accel, low-plasma rotor cap 10.
11. `fusionTorusSyncAndClientTick` - connections mask + `didProcess` + recipe +
    `plasmaEnergy` + power tag round trip, timeOffset seed, 0.25 magnet acceleration,
    wrap; static stage-2 entities construct with expected types.
12. `serverSafeClassesLoad` - `ClientRender4Mapping`, `Render4ItemSpecs` and
    `Render4BlockItem` load on the dedicated server; mapping/spec class bytes contain no
    `net/minecraft/client` references; registration keeps its dist guard.
13. `langFragmentsAndRecipeCounts` - 10 `merge/tesr4/lang_<code>.json` fragments parse
    as JSON objects; Assembly 558/555, Crystallizer 286, Press 36, compressor recipes 5
    unchanged.

No recipes or items were added or removed; every asserted recipe/item count in the suite
is unchanged (no existing test file was edited; `HbmPort.java` and originals untouched).

## Verification

`merge/tesr4/TEST_OUTPUT.txt` is the full log of the final clean-world
(`run/world` deleted first) `.\\gradlew.bat build runGameTestServer --console=plain`
run in the worktree:

- **2649 game tests complete, 0 failures - BUILD SUCCESSFUL**, including
  `Running test batch 'tesr4:1' (13 tests)...` (13/13 passed); this is the 2636
  pre-existing tests plus the 13 new `tesr4` tests.
- Two earlier full runs of this slice hit only unrelated known flakes and were re-run
  without weakening any test: run 1 had `parasitemaggotisarthropodandhunts`; run 2 had
  `dronerequesterdispatchendtoend` and `thirteenmirrorsconvertonewaterpertick` (all
  listed timing/lighting flakes in the task brief or prior notes). The final run passed
  every test including those.

## Unverified

Live in-client rendering cannot be exercised by the dedicated GameTest server: facing
alignment of the 19 models relative to the original dummyable multiblock bodies, pumpjack
belt/rod quad lighting, fusion torus additive plasma layers / UV scroll, FEL beam look,
crystallizer fluid overlay texture lookup for non-PEROXIDE identifier fluids, item-form
GUI/held transforms and the BEWLR fallback sprites need a `runClient` visual pass.
Dedicated-server loading is covered by the suite (client classes are only referenced from
the client-guarded subscriber and dist-guarded item hook; mapping/spec classes are
asserted loadable server-side).
