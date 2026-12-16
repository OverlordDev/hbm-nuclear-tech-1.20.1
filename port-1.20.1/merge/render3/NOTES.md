# render3 — deferred machine TESRs and missing entity renderers

Continues the render pass after `clienttesr1` (32 machine BERs) and `render2`
(turrets/nukes/precass/ICF-multiblock + 53 machine item forms). This slice ports the next
high-value batch from the audit backlog: thirteen block-entity renderer classes covering
fourteen machine block entities (the two centrifuge machines share `RenderCentrifuge`), and
three entity renderer classes covering five registered entity types (the three nuke clouds,
the falling custom nuke and the primed explosive/TNT entity). Eight of the machine items also
get their original `IItemRendererProvider` item-form renderers, so the empty BER block models
do not degrade the inventories to a steel cube.

All new code lives in `com.hbm.port.client.tesr` (same package as the previous two batches, so
it reuses the package-private `TesrObjMesh`, `TesrBeam` and `TesrRenderer` infrastructure).
`HbmPort.java` is untouched.

## Registration / merge call

`ClientRender3Client` is a client-only `@Mod.EventBusSubscriber` (MOD bus, `Dist.CLIENT`) and
self-registers the `EntityRenderersEvent.RegisterRenderers` handler in this worktree. It also
exposes the guarded merge entry point:

```java
ClientRender3Client.register(modBus);
```

to be added to `HbmPort`'s mod-bus setup. The guard makes a second call a no-op. Block entity
types and entity types are resolved by registry id; an unresolvable id logs a warning instead
of crashing the client (the GameTests assert every id in `ClientRender3Mapping` resolves).

Item forms use the `render2`/`clientitems1` BEWLR pattern: `Render3BlockItem extends BlockItem`
overrides `initializeClient` with a `FMLEnvironment.dist == CLIENT` guard and delegates to
`Render3Items.attach`, which resolves the item id against `Render3ItemSpecs` and attaches a
`Render3ItemRenderer`. The existing `SawmillItem` now extends `Render3BlockItem` (it keeps its
placement override) and the plain `BlockItem` suppliers were swapped to `Render3BlockItem` in
eight registration files. No item behaviour changed apart from the client renderer hook.

## Renderer migration table (block entities)

Facing tables transcribe the original dummyable-metadata switches under 2=NORTH, 3=SOUTH,
4=WEST, 5=EAST. The port machine blocks carry `BlockStateProperties.HORIZONTAL_FACING`;
`Render3BaseRenderer.horizontalFacing` reads that property explicitly (the previous package
helper only knew the six-way `FACING` property). Smooth/flat shading and cull-face toggles have
no 1.20.1 equivalent and are dropped (as in clienttesr1/render2).

| Original | Port class | BE id(s) | Assets (byte-identical copies) | Anim source / fidelity |
|---|---|---|---|---|
| RenderSILEX | SilexRenderer | machine_silex | silex.obj, silex.png | static; original facing table (N90/S270/W180/E0) |
| RenderCentrifuge | CentrifugeRenderer | machine_centrifuge, machine_gascent | centrifuge.obj/.png, gascent.obj/.png | static; gascent branch rotates 180 and draws the original `Centrifuge` + `Flag` groups |
| RenderElectrolyser | ElectrolyserRenderer | machine_electrolyser | electrolyser.obj/.png | static; facing table then the original unconditional 180 turn |
| RenderArcWelder | ArcWelderRenderer | machine_arc_welder | arc_welder.obj/.png | static + the original recipe `display` item in frame (`FIXED` context); display is now synced |
| RenderMixer | MixerRenderer | machine_mixer | mixer.obj/.png | rotation from client-ticked `prevRotation/rotation` (+20/tick, wrap); fluid height from the summed non-NONE tanks, colour from tank 2, alpha 0.75. Original untextured fluid/depthMask(false) becomes a white-textured `entityTranslucent` draw |
| RenderLiquefactor | LiquefactorRenderer | machine_liquefactor | liquefactor.obj/.png | static + synced tank fluid (colour/height) + original Glass overlay (0.75,1,1,0.15) |
| RenderSolidifier | SolidifierRenderer | machine_solidifier | solidifier.obj/.png | facing table + synced tank fluid at the 1.25 pivot + Glass overlay |
| RenderChemicalPlant | ChemicalPlantRenderer | machine_chemical_plant | chemical_plant.obj/.png, chemical_plant_fluid.png | Base/Frame/Slider/Spinner; anim/prevAnim client tick; `frame` = block 3 above, refreshed every 20 ticks; fluid colour is the original output-then-input average, alpha 0.5, UV scroll (-anim/100, sps(anim*0.1)*0.1-0.25); full-bright `entityTranslucent` (depth writes stay on) |
| RenderArcFurnace | ArcFurnaceRenderer | machine_arc_furnace | arc_furnace.obj/.png | all original parts: Furnace, hot/cold contents, Lid (2*lid lift + 0.005 progress bob), Ring1-3, fresh/used/depleted electrodes, three swaying cables (progress sin(t/2)*30). Uses the already-synced lid/electrodes/hasMaterial/liquids; original client lid easing (`syncLid`) is not replayed |
| RenderRefinery | RefineryRenderer | machine_refinery | refinery.obj, refinery_exploded.obj, refinery.png | 180 turn; `hasExploded` now synced selects the exploded mesh. Original `tilted` foundation wobble is omitted (no port entity counterpart) |
| RenderCatalyticCracker | CrackerRenderer | machine_catalytic_cracker | catalytic_cracker.obj, catalytic_cracker.png | static + facing table |
| RenderFractionTower | FractionTowerRenderer | machine_fraction_tower | fraction_tower.obj/.png | static, no facing (as original) |
| RenderSawmill | SawmillRenderer | machine_sawmill | sawmill.obj/.png | original `lastSpin/spin` client animation driven by the synced per-tick `heat` (momentum = heat*25/300, wrap); Blade -rot*2, counter-rotating gears |

## Renderer migration table (entities)

| Original | Port class | Entity id(s) | Assets | Fidelity notes |
|---|---|---|---|---|
| RenderCloudFleija | NukeCloudRenderer | entity_cloud_fleija | sphere_new.obj (white-textured emissive draw) | exact age→scale/shockwave math and 3×1.05 outer additive layers; original solid GL colours become vertex colours |
| RenderCloudSolinium | NukeCloudRenderer | entity_cloud_solinium | sphere_new.obj | exact 0x27FFDA colour, 3×1.025 additive layers at alpha 0.125 |
| RenderCloudRainbow | NukeCloudRenderer | entity_cloud_rainbow | Sphere.obj | exact random-colour sequence (3 draws per colour), 0.5 base scale and the 0.6→1.0 additive layer loop |
| RenderFallingNuke | FallingNukeRenderer | entity_falling_bomb | LilBoy1.obj, CustomNuke.png | exact facing data value switch (2/4/3/5 + the -2 X shift), pitch rotZ with the <-80 reset; facing now synced through entity data and the pitch follows the original 2°/tick drop |
| RenderTNTPrimedBase | PrimedTntRenderer | entity_ntm_tnt_primed | none (block model of the synced bomb block) | exact -90 Y turn, last-10-tick 1+0.3·f⁴ scale, every-fifth-tick white flash with alpha (1-(fuse+1)/100)*0.8 multiplied into the block model vertices; fuse is now synced through entity data |

Additive cloud layers reuse `TesrBeam.SOLID_TYPE` (lightning/one transparency, white texture,
no cull), the same untextured additive bucket as the ported beam renderer. The originals
ignored frustum culling (`ignoreFrustumCheck`); `NukeCloudRenderer.shouldRender` returns true.

## Synced state added (all follow the existing update-tag/sendBlockUpdated conventions)

- `MixerEntity`: `gameTime`-free client animation fields `rotation/prevRotation` (original
  names) + `clientTick()`; compact `getUpdateTag()` carrying `r3wasOn` and the three tanks
  under the persistent `0/1/2` keys, `handleUpdateTag`, `getUpdatePacket`/`onDataPacket`; the
  server tick pushes the tag when `wasOn` or any tank type/fill changed. `MixerBlock` now
  returns a client ticker. `load()` also accepts the compact `r3wasOn` key.
- `SawmillEntity`: `spin/lastSpin` + `clientTick()` (original client branch); the server tick
  sends a block update while `heat` is or becomes non-zero (original `networkPackNT(150)`);
  the blade-refit interaction also sends an update so `hasBlade` reaches the renderer.
  `SawmillBlock` now returns a client ticker; explicit `onDataPacket` added.
- `ChemicalPlantEntity`: `anim/prevAnim/frame` client fields + `clientTick()` (anim++ while
  `didProcess`; frame refreshed when `getGameTime() % 20 == 0`); compact update tag with
  `r3didProcess` and the averaged recipe colour components; server tick recomputes the colour
  and pushes when the process flag/colour changes; `load()` also accepts the compact keys.
  `ChemicalPlantBlock` now returns a client ticker.
- `ArcWelderEntity`: `renderDisplay` (the original packet-only `display` field) is recomputed
  from the current recipe each server tick and pushed through a compact `r3display` update tag
  every 25 ticks (original `networkPackNT(25)`) or when the output changes.
- `RefineryEntity`: `getUpdateTag()` = `saveWithoutMetadata()` (already contains `exploded` /
  `onFire`), `getUpdatePacket`/`onDataPacket`; `explode()` pushes an update.
- `LiquefactorEntity` / `SolidifierEntity`: compact update tag with the tank under the
  persistent `tank` key, `handleUpdateTag`, `getUpdatePacket`/`onDataPacket`; the server tick
  pushes when tank type/fill changes.
- `NukeFallingBomb`: original `facing` now also lives in entity data (original data watcher
  20); `setFacing/getFacing` use the accessor, NBT keeps the `facing` key. The original
  constructor rotation (yaw/pitch 90) and `rotation()` (-2°/tick to -75) are restored; the
  custom-nuke spawn path applies the original `setPositionAndRotation(..., 0, 0)` reset and
  encodes the original metadata facing (2=NORTH, 3=SOUTH, 4=WEST, 5=EAST).
- `PrimedExplosiveEntity`: `DATA_FUSE` accessor, synced every server tick; `getRenderFuse()`
  returns the synced value on the client and the live field on the server.

## Item-form renderers (8 specs)

`Render3ItemSpecs` transcribes each original `renderInventory` + `renderCommon(WithStack)`
op list; `Render3ItemRenderer` replays it with the same `ItemRenderBase` base transforms as
render2 (GUI centre + rotX -30 / rotY 45 / scale(-1,-1,-1), inventory pixels /16; 0.25 held
family with the ENTITY 1.5× + rotY-90 rule). Coverage: machine_centrifuge (centrifuge.obj),
machine_gascent (gascent `Centrifuge` group, the original stack branch), machine_electrolyser,
machine_mixer (Main + Mixer), machine_arc_welder, machine_chemical_plant (Base/Slider/Spinner/
Frame at rotY 90 + 0.75), machine_arc_furnace (11 original parts + 0.5 scale), machine_sawmill
(Main/Blade/GearLeft/GearRight at wall-clock spin, cog present as the original meta-0 item).
`silex/liquefactor/solidifier/refinery/catalytic_cracker/fraction_tower` had no original item
renderer and keep the clienttesr1 steel-cube fallback item model.

## Assets copied (32 files, byte-identical copies of the 1.7.10 originals)

Models: silex, centrifuge, gascent, electrolyser, arc_welder, mixer, liquefactor, solidifier,
chemical_plant, arc_furnace, refinery, refinery_exploded, catalytic_cracker, fraction_tower,
sawmill, sphere_new, Sphere. Textures: silex, centrifuge, gascent, electrolyser, arc_welder,
mixer, liquefactor, solidifier, chemical_plant, chemical_plant_fluid, refinery, arc_furnace,
catalytic_cracker, fraction_tower, sawmill. `centrifuge.obj`, `arc_furnace.obj` and
`sawmill.obj` had earlier port-local re-exports in the tree (only referenced by the old Forge
OBJ block models); they were replaced with the byte-identical originals. The GameTests pin
SHA-256 for all 32 files.

Model edits (14 blocks): `models/block/<id>.json` became the empty TESR model (parent
`minecraft:block/block`, particle = the block's previous texture) for machine_silex,
machine_centrifuge, machine_gascent, machine_electrolyser, machine_arc_welder, machine_mixer,
machine_liquefactor, machine_solidifier, machine_chemical_plant, machine_arc_furnace,
machine_refinery, machine_catalytic_cracker, machine_fraction_tower, machine_sawmill. Item
models: the 8 spec ids became `minecraft:builtin/entity` with the previous texture as
`particle`; the 6 non-item-form ids were reparented to `hbm:block/tesr1_steel_cube`.

## Audit of the remaining original render tree

Method: every original class under `src/main/java/com/hbm/render` (607 files: 239
`render/tileentity`, 84 `render/entity`, 82 `render/item`, plus model/loader/util helpers) was
compared against the port BER/entity/BEWLR registrations and the shared renderer helpers. The
covered set is: clienttesr1's 32 BERs (`merge/clienttesr1/NOTES.md`), render2's 12 turrets +
11 nukes + precass + ICF multiblock (`merge/render2/NOTES.md`), clientitems1's 26+58 item
renderers/masks/POD (`merge/clientitems1/NOTES.md`), the slice-local BERs registered across
the earlier slices (wiring/wiring2 pylons and connectors; radio AUTOCAL/Telex/deco
models and OC cable; collectible display; deco2 skeleton/pedestal; deco6 emitter; ladders
loot pile; doors/door2; conveyor moving item/package; tanks refueler + vent cloud; power3
charger/tesla; powergen2 engine; pile device; machines3 rock mill/strand caster/thresher/
intake/vending machine; machines5 towers/vacuum distill/spacer/hephaestus; machines7
conveyor press/siren/storage drum/supercomputer/tape drive/piston inserter; press; dfc; PA
beamline; press; pylon; RBMK debris; soyuz/lambda/capsule; bombs2 dud/EMP/firework/shrapnel;
legacy2 DiFurnace extension; satlink/tracking radar/lpw2/chungus; crate/props/obj tester; and
the ported item1/render2 BEWLRs), plus this slice's 13 BERs / 3 entity renderers / 8 item
specs.

Remaining unported original renderers, grouped by the actual port blocker:

### A. Machine TESRs with no port block entity animation state yet (deferred follow-up BERs)

These blocks exist port-side as static baked/OBJ models; each needs its own synced-state
audit like the turrets/render3 batch before a faithful BER can be written:
RBMK panel family (RenderRBMKControlRod, RenderRBMKConsole, RenderRBMKDisplay,
RenderRBMKKeyPad, RenderRBMKGauge, RenderRBMKNumitron, RenderRBMKGraph, RenderRBMKLever,
RenderRBMKIndicator, RenderRBMKTerminal, RenderRBMKFuelChannel, RenderRBMKAutoloader);
fusion family (RenderFusionTorus, RenderFusionTorusMultiblock, RenderFusionKlystron,
RenderFusionKlystronCreative, RenderFusionBreeder, RenderFusionCollector, RenderFusionBoiler,
RenderFusionMHDT, RenderFusionCoupler, RenderFusionPlasmaForge); reactors (RenderSmallReactor,
RenderZirnox, RenderZirnoxDestroyed, RenderBreeder); tank/receiver shells (RenderFluidTank,
RenderBigAssTank, RenderFluidBarrel, RenderStorageDrum, RenderUF6Tank, RenderPuF6Tank);
particle-accelerator magnets (RenderPASource, RenderPARFC, RenderPADipole, RenderPAQuadrupole,
RenderPADetector); launch/silo family (RenderLaunchPad, RenderLaunchPadLarge,
RenderLaunchPadRusted, RenderLaunchpadSoyuz, RenderLaunchpadLambda, RenderLaunchTable,
RenderMissileAssembly, RenderCompactLauncher, RenderSoyuzLauncher, RenderSoyuzMultiblock,
RenderCapsule, RenderWatz, RenderWatzMultiblock, RenderWatzPump); large machines and heat
exchangers (RenderBigTurbine, RenderIndustrialTurbine, RenderTurbineGas, RenderLargeTower,
RenderSmallTower, RenderVacuumDistill, RenderSpacer, RenderHephaestus, RenderCompressor,
RenderCompressorCompact, RenderCondenser, RenderSolarBoiler, RenderDeuteriumTower,
RenderFrackingTower, RenderDerrick, RenderPumpjack, RenderGasFlare, RenderExcavator,
RenderFoundry, RenderCrucible, RenderRotaryFurnace, RenderBlastFurnace, RenderFurnaceIron,
RenderFurnaceSteel, RenderHeaterHeatex, RenderHeatingOven, RenderFirebox, RenderAshpit,
RenderOilburner, RenderElectricHeater, RenderSteamEngine, RenderStirling, RenderDieselGen,
RenderPump, RenderFluidPump, RenderFlowControlPump, RenderNetworkSeparator, RenderAnnihilator,
RenderForceField, RenderMachineForceField, RenderRadGen,
RenderGeiger, RenderCatalyticReformer, RenderChimneyBrick, RenderChimneyIndustrial,
RenderFan, RenderCrystallizer, RenderSolderingStation, RenderWoodBurner,
RenderMultiblock/deco helpers). Reason: faithful animation needs synced progress/direction
fields the port entities do not carry; static models are already shipping.

### B. Decoration TESRs whose port block uses a baked/item model

RenderBobble, RenderPlushie, RenderSnowglobe, RenderPedestalTile, RenderSkeletonHolder,
RenderDemonLamp, RenderLantern, RenderLanternBehemoth, RenderFloodlight, RenderPoleTop,
RenderPoleSatelliteReceiver, RenderFileCabinet, RenderLoot (port has a loot-pile renderer for
`deco_loot` but the original decorative loot pile model is replaced by the item display),
RenderDecoBlock/RenderDecoBlockAlt (the radio/sat-dock subset is ported by `RadioRenderer`;
the remaining deco variants use baked models), RenderVendingMachine (ported by machines3),
RenderWandStructure (port wand structure is a GUI editor, no ghost world model),
RenderRotationTester (debug-only).

### C. Machine TESRs whose original block/machine itself is not ported

RenderAssemblyFactory, RenderAssemblyMachine (port assembly/factory blocks use baked models
and the ported GUIs; original robot arms/inserters not transcribed), RenderChemicalFactory
(ported as clienttesr1), RenderCustomMachine (port custom machine has no renderer/parts),
RendererObjTester (ported by clientitems1), RenderRotationTester (debug), RenderSoyuzMultiblock
(covered by the soyuz block structure), RenderICFMultiblock/RenderPrecAss (already ported by
render2), RenderBombMultiLarge (large multi-bomb block not ported; `bomb_multi` is),
RenderCrashedBomb (ported by bombs2 dud), RenderExplosiveCharge/RenderLandmine (charge/mine
blocks use baked models; original renderers drew the block/charge item), RenderPistonInserter
(ported by machines7), RenderConveyorPress (ported by machines7 `PRESS`), RenderFan (port fan
block is static), RenderBlastDoor/RenderVaultDoor/RenderDoorGeneric (doors2 `DoorRenderer`),
RenderChimneyBrick/Industrial, RenderCargoElevator (elevator BER is the door2 lift renderer),
RenderSoyuz* (see A), RenderWandStructure (GUI-only), RenderFluidBarrel (port barrel entity
uses a block model), RenderCharger/RenderTesla (ported by power3), RenderConnector/
RenderConnectorSuper/RenderPylon*/RenderSubstation (ported by wiring/wiring2),
RenderPipeAnchor (fluid duct anchors use baked anchor models).

### D. Entity renderers remaining

- Original entity classes not present port-side at all (so no renderer can be registered):
  bullets MK3/MK4CL/beam variants, specific missile/rocket classes, black-hole/vortex/quasar/
  spear effects, boxcar/duchester/building/torpedo/meteor (dropship), bomber/C130,
  burning-FOEQ, chopper mine, sawblade, coin, cog, parachute crate, minecarts/boat/train,
  most unported mobs (maskman/FBI/RADBeast/ducks/pigeons/etc.). These are the §A audit list;
  their renderers are deferred with the entities.
- Ported entities that intentionally have no custom renderer: `ChlorineMistEntity` /
  `EntityPhosgeneMist` (original `RenderMist` drew nothing), `NukeMK3Explosion`,
  `NukeBalefireExplosion` (no original renderer registered), `PrimedBarrel` (port `NoopRenderer`
  matches the original particle-only visual), `GeysirShrapnelEntity` (no original renderer
  binding; spawned as an effect shard), `BombEffect` (custom port effect renderer covers the
  EMP/firework visuals).
- `RenderTorex`/`RenderDeathBlast`/`RenderBlackHole`/`RenderQuasar`/`RenderSpear`/`RenderEMPBlast`
  effects target entities the port replaces with the MK5 `NukeTorex` particle helper or does
  not have; no matching port entity is registered.

### E. Item/block renderers remaining

`clientitems1` already ports the 44 Sedna guns, 117 missile parts, generic missiles, battery
packs, grenades, chainsaw/boltgun, transformer tools, masks and the dropship POD; render2 adds
53 machine/turret/nuke item forms; render3 adds 8 machine item forms. Remaining skipped item
renderers are those whose items/blocks do not exist port-side (`ItemRenderLiberator`,
`ItemRenderFlaregun`, `ItemRenderAM180`, `ItemRenderCongoLake`, SPAS12/StarF/StarFAkimbo/
MK108/Chemthrower/Amat/M2/Shredder/Sexy/Hangman/Aberrator/EOTT/DoubleBarrel/ChargeThrower/
Drill, `ItemRendererHot`/`ItemRendererMeteorSword`/`ItemRenderBigSword`/`ItemRenderRedstoneSword`/
`ItemRenderShim`/`ItemRenderGavel`/`ItemRenderCrucible`/`ItemRenderFireExt`/
`ItemRenderDetonatorLaser`, `ItemRenderBlock` (conveyor_wand), `ItemRenderDecoBlock`
(steel_roof)) or are plain baked block items whose original `ItemRenderLibrary` entry was a
TESR proxy for a renderer that remains in group A (`machine_rtg`, `machine_lpw2`,
`icf_controller` had no original item renderer and keep their baked items).

## Tests

New `Render3GameTests` (batch `render3`, 12 tests): compiled class bytes for all 16 renderer/
support classes; registration constant-pool scan (both renderer registration paths, the 14 BE
ids, 5 entity ids, dist/construct guards and the guarded merge entry point); 32 SHA-256 asset
pins; mapping counts + every BE/entity/item id resolves; every mapped/spec model and texture
plus the supplementary assets exists; empty block models (particles preserved), builtin/entity
items for the 8 specs and steel-cube fallback for the 6 non-item-form machines; item class
hooks (`Render3BlockItem`/`SawmillItem`) and placed core blocks tick server-side with BEs;
update-tag round trips and client-tick choreography for mixer (rotation/wrap), sawmill
(spin/wrap), chemical plant (anim/colour/frame inputs), arc welder (display item), refinery
(exploded), liquefactor/solidifier (tank); entity sync round trips for the falling nuke
(facing data + pitch), nuke cloud (type/maxAge + age/scale markers) and primed explosive
(synced fuse); server-safe load of the mapping/spec/block-item classes; spec spot values; the
10 lang fragments exist and parse. No recipes or items were added or removed — every asserted
recipe/item count in the suite is untouched.

Total suite: 2500 -> **2512 tests (+12)**.

Verification (`.\gradlew.bat build runGameTestServer`, `run/world` deleted first; excerpt in
`TEST_OUTPUT.txt`): three sequential runs in this worktree. Run 1 had 6 failures: this slice's
`specspotvalues` (the test expected 13 common steps for machine_arc_furnace; the spec has the
original 11 parts + one scale = 12, fixed) plus the timing/lighting flakes
`dronerequestemptyprogramdropsitem`, `droneflightreachestarget`, `tritiumpowerdelay`,
`spotlightinvertedpower` and the listed `parasitemaggotisarthropodandhunts`. Run 2 had only
the listed `landminetriggersonlywhenprimed` flake. Run 3 (saved) passed **2512/2512**,
including all 12 render3 tests. No test was weakened.

## Unverified

Live in-client rendering cannot be exercised by the dedicated GameTest server: the machine
model orientations, the fluid transparency/depth writes, the arc-furnace lid/electrode
alignment, the sawmill/mixer animation smoothness, the cloud additive look/palette and the
falling-nuke pitch still need a `runClient` visual pass. Dedicated-server loading is covered
by the suite (renderer classes are only referenced from the client-guarded subscriber and the
dist-guarded item hook; the mapping/spec classes are asserted loadable server-side).
