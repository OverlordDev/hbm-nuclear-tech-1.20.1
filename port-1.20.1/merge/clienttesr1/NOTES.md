# clienttesr1 — TESR/BER port batch (audit §D/E item 16)

Ports the highest-visibility 1.7.10 `TileEntitySpecialRenderer`s of the machines whose port
blocks were static steel cubes. New code lives in `com.hbm.port.client.tesr` (38 files);
registration is client-only and self-wired (see "Registration" below). The 31 machine block
models that the renderers now draw have been replaced by an empty model
(`models/block/tesr1_steel_cube.json` is the shared inventory fallback the item models point
to); part/shell blocks already used the air model and are unchanged.

## Registration / merge call

`ClientTesr1Client` is a client-only `@Mod.EventBusSubscriber` (MOD bus, `Dist.CLIENT`):
annotation scanning wires it in this worktree with no `HbmPort` edit, and its
`FMLConstructModEvent` handler marks the wiring done. It also exposes the guarded entry
point for the merge:

```java
ClientTesr1Client.register(modBus);
```

to be added to `HbmPort`'s mod-bus setup. The guard makes a second call a no-op, and the
`RegisterRenderers` handler itself is idempotent. Renderer registration resolves each block
entity type by registry id via `ForgeRegistries.BLOCK_ENTITY_TYPES`; an unresolvable id logs
a warning instead of crashing the client (the GameTests assert all 32 ids resolve).
`ClientTesr1Mapping` is a common (server-safe) string-only twin of the wiring table, used by
the tests so no client class ever loads on the dedicated server.

## Renderer migration table

Facing rotations transcribe the original dummyable-metadata switches under
case 2=NORTH, 3=SOUTH, 4=WEST, 5=EAST (ForgeDirection ordinals). "Anim source" notes where
the port entity lacks the original client animation counter; those arms are driven by
replaying the original cycle math off world time against synced state (progress/isOn/etc.).

| Original | Port class | BE id | Assets (byte-identical copies) | Anim source / fidelity |
|---|---|---|---|---|
| RenderChemicalFactory | ChemFactoryRenderer | machine_chemical_factory | chemical_factory.obj/.png | fans -anim*45; anim=world time while any module progresses (port has no anim counter; fans snap to 0 idle). Frame=block 3 above. |
| RenderAmmoPress | AmmoPressRenderer | ammo_press | ammo_press.obj/.png | original 40/20/20/40 LIFTING/PRESSING/RETRACTING/LOWERING cycle replayed off time while a recipe is selected; yaw from ALONG_Z (block has no FACING). |
| RenderCyclotron | CyclotronRenderer | machine_cyclotron | cyclotron.obj + 9 plug textures | plug textures by getPlug (exact). Motto ring: default font, normal blending (no public galactic font in 1.20.1); same spiral math/color. |
| RenderPUREX | PurexRenderer | machine_purex | purex.obj/.png | fan/pump math exact; anim=world time while progress>0. Frame=block 5 above. |
| RenderOrbus | OrbusRenderer | machine_orbus | orbus.obj/.png, sphere_uv.obj | exact (fill-scaled sphere, bob sine, 3 beams w/ original seeds). |
| RenderLaserMiner | MiningLaserRenderer | machine_mining_laser | mining_laser.obj + 3 textures | exact aim math; isOn stands in for beam flag; 3 spiral beams exact. |
| RenderICF | IcfRenderer | icf | icf.obj/.png | static; NORTH row (90°) constant — port block has no FACING. |
| RenderICFController | IcfControllerRenderer | icf_controller | none (beam only) | exact beam; block keeps cube model as original. |
| RenderAutosaw | AutosawRenderer | machine_autosaw | autosaw.obj/.png | exact (synced yaw/pitch/spin fields exist). Item variant not wired (cube item). |
| RenderEPress | EPressRenderer | epress | epress_body/head.obj+.png | head height from renderPress (exact); NORTH row constant (no FACING); held item via FIXED context. |
| RenderExposureChamber | ExposureChamberRenderer | exposure_chamber | exposure_chamber.obj/.png | rotation=(time*10)%720 while on (original +10/tick wrap 720); Core/beams/RNG exact. |
| RenderIndustrialBoiler | IndustrialBoilerRenderer | machine_industrial_boiler | industrial_boiler.obj/.png | static exact. |
| RenderHydrotreater | HydrotreaterRenderer | machine_hydrotreater | hydrotreater.obj/.png | static exact. |
| RenderMicrowave | MicrowaveRenderer | machine_microwave | microwave.obj/.png | plate spin exact; NORTH row constant (port dropped facing state). |
| RenderRTG | RtgRenderer | machine_rtg | rtg.obj/.png | Gen exact; connectors via neighbour IEnergyConnector.canConnect (no client TilePort scan). |
| RenderCombustionEngine | CombustionEngineRenderer | machine_combustion_engine | combustion_engine.obj/.png | canister tint = tank fluid color (no CD_Canister trait); hatch snaps 0/135 on isOn (no playersUsing/doorAngle). |
| RenderTurbofan | TurbofanRenderer | machine_turbofan | turbofan.obj + 3 textures | afterburner texture exact; blades fixed 15°/tick while wasOn (no spin accumulator). |
| RenderPyroOven | PyroOvenRenderer | machine_pyrooven | pyrooven.obj/.png | slider/fan math exact; anim=world time while isProgressing. |
| RenderCoker | CokerRenderer | machine_coker | coker.obj/.png | static exact. |
| RenderOreSlopper | OreSlopperRenderer | machine_ore_slopper | ore_slopper.obj/.png | original 280t animation cycle + blade/fan rates replayed off time while processing; idle parts rest at 0. |
| RenderRadiolysis | RadiolysisRenderer | machine_radiolysis | radiolysis.obj/.png | static exact. |
| RenderFurnaceCombination | CombinationOvenRenderer | furnace_combination | combination_oven.obj/.png, rbmk_fire.png | flame billboard + UV math exact; depth-write differs (entityTranslucent vs original depthMask off). |
| RenderChungus | ChungusRenderer | machine_chungus | chungus.obj/.png | rotor exact; lever uses fluid getId()-2 for original ordinal()-2. |
| RenderSatLink | SatLinkRenderer | machine_satlink | satlink.obj/.png | exact; DOWN-rotation = getCounterClockWise (same table). |
| RenderTrackingRadar | TrackingRadarRenderer | machine_tracking_radar | tracking_radar.obj/.png | exact. |
| RenderLPW2 | Lpw2Renderer | machine_lpw2 | lpw2.obj/.png, lpw2_term_error.png | full sway/bell/piston/rotor/turbine/shroud/server math exact (original reads no TE fields); Screen scroll = UV offset. |
| RenderBatterySocket | BatterySocketRenderer | machine_battery_socket | battery.obj/.png, battery_sc.png, 12 pack textures | pack/SC parts exact; generic item via FIXED context; creative branch: beams only (HorsePronter horse has no port equivalent). Frame=block 2 above. |
| RenderBAT9000 | Bat9000Renderer | machine_bat9000 | bat9000.obj/.png, danger_diamond.png | model + level panels exact; diamond plate only — digits/symbol omitted (port HbmFluid has no 0-5 hazard ratings/symbol). |
| RenderBatteryREDD | BatteryReddRenderer | machine_battery_redd | fensu2.obj/.png, plasma*.png | blur quads/zaps/sparkle math exact; wheel angle = time*speed (no rotation counter); HDR sparkle colors clamp. |
| RenderDrain | DrainRenderer | machine_drain | drain.obj/.png | static exact. |
| RenderCraneConsole | CraneConsoleRenderer | rbmk_crane_console | crane_console.obj/.png, crane.obj, rbmk_crane.png | console+crane transforms/lamps exact; uses OBJ group "Joystick" (original asks "JoyStick", which the HFR loader cannot match — joystick was silently missing in 1.7.10). |
| RenderBombMulti | BombMultiRenderer | tileentity_bombmulti | BombGeneric.obj/.png | static exact. |

Shared infra: `TesrObjMesh` (HFR-style OBJ loader: V flip, no scale, triangle→degenerate-quad,
missing vt/vn fallbacks, lazy parse on first draw), `TesrBeam` (faithful `BeamPronter` port:
SPIRAL/RANDOM spinners, SOLID 4-quad layers, LINE polylines, unlit full-bright; SOLID uses an
additive untextured render type after the in-tree `CollectRenderer` glow precedent),
`TesrRenderer` (facing tables, `sps`, time helpers).

## Skipped (with reasons)

- **RenderICFMultiblock** — the port ICF slice places real `icf_component` blocks for the
  structure; the original TESR only drew those same blocks as small blocks over a shell.
  Redrawing would double the shell.
- **RenderPrecAss** (precision assembler ring) — the task's named original is RenderOrbus
  (ported). PrecAssEntity carries no ring/arm/striker client state; its 161-line arm
  choreography would be invented rather than ported.
- **RenderTurret\*** (12) — per-kind aim renderers over distinct models; port turret
  entities do not expose synced yaw/pitch fields for them. Static block models remain.
- **RenderNuke\*** (9 kinds) — per-kind static OBJ draws with differing transforms
  (BOY/CUSTOM translate −2, MIKE a different facing table) over the nukebombs slice's
  thematic cube models; deferred as one follow-up generic renderer rather than nine
  transcriptions in this batch. BombMulti (same family) is ported above.
- **Funnel (converters)** — no original TESR exists (no `ClientProxy` binding for
  `TileEntityMachineFunnel`); nothing to port. Drain is ported.
- **Conveyor RenderMovingItem/RenderMovingPackage** — already ported (`MovingItemRenderer`,
  `MovingPackageRenderer`, `ConveyorClientSetup`); untouched.
- **Crashed bomb (RenderCrashedBomb)** — already ported as `Bombs2Client`'s Dud renderer.
- Item-form renderers (`IItemRendererProvider` inventory/common paths of the originals) —
  block items keep the steel-cube fallback model (`tesr1_steel_cube`) instead of the
  original per-machine inventory transforms; GL smooth/flat shading toggles have no
  1.20.1 equivalent and are dropped throughout (as in the existing port OBJ renderers).

## Assets copied (96 files, byte-identical)

31 OBJ models (incl. sphere_uv, epress body/head, crane+console, fensu2, BombGeneric,
radiolysis, icf) and 65 textures (machine skins, 9 cyclotron plug skins, 3 mining-laser
skins, turbofan back/afterburner, 12 battery-pack skins + battery_sc, plasma/plasma_sparkle,
danger_diamond, rbmk_fire, lpw2_term_error, sunburst). `ClientTesr1GameTests.assetsByteIdentical`
pins SHA-256 for 22 representative files. One new shared model:
`models/block/tesr1_steel_cube.json` (inventory fallback).

Model edits (31 blocks): `models/block/<id>.json` replaced with the empty TESR model
(parent `minecraft:block/block`, particle = block_steel so texture-existence checks keep
passing) and `models/item/<id>.json` reparented to `hbm:block/tesr1_steel_cube`
(display transforms preserved). Blocks: machine_chemical_factory, machine_ammo_press,
machine_cyclotron, machine_purex, machine_orbus, machine_mining_laser, icf, machine_autosaw,
machine_epress, machine_exposure_chamber, machine_industrial_boiler, machine_hydrotreater,
machine_microwave, machine_rtg, machine_combustion_engine, machine_turbofan, machine_pyrooven,
machine_coker, machine_ore_slopper, machine_radiolysis, furnace_combination, machine_chungus,
machine_satlink, machine_tracking_radar, machine_lpw2, machine_battery_socket, machine_bat9000,
machine_battery_redd, machine_drain, rbmk_crane_console, bomb_multi. `icf_controller` keeps
its cube (beam-only BER, as the original).

## Test changes

- New `ClientTesr1GameTests` (batch `clienttesr1`, 8 tests): renderer class bytes present;
  registration class references all 32 renderers + construct/dist guards (constant-pool scan);
  22 asset SHA-256 pins; mapping resolves all 32 BE type ids; all mapping + supplementary
  assets exist; placeholder models replaced (empty block model + steel-cube item parent);
  server-safe mapping class loads; drain/RTG/microwave placed server-side tick with BEs
  present (no renderer needed).
- `Legacy3GameTests.legacy3RegistrationValuesAndAssets`: one assertion updated — the four
  legacy3 machines now drawn by BERs (lpw2/chungus/satlink/tracking_radar) expect item parent
  `hbm:block/tesr1_steel_cube` instead of `hbm:block/<id>`. No counts changed anywhere
  (no recipes/items added; asserted counts in other suites unchanged).

## Unverified

Live in-client rendering cannot be exercised by the dedicated GameTest server: model
orientation/facing alignment, OBJ group coverage, beam look, and the cyclotron motto ring
need a `runClient` visual pass. Dedicated-server loading is covered by the suite (client
classes are only referenced from the client-guarded subscriber; the common mapping class is
asserted loadable server-side).
