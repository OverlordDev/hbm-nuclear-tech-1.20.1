# render2 — turret, nuke, precass, ICF-multiblock TESRs and machine item forms

Ports the high-visibility 1.7.10 TESRs deferred by clienttesr1/clientitems1: the twelve
concrete `RenderTurret*` classes (plus the `RenderTurretBase` connector helper), the eleven
`RenderNuke*` classes the tree actually contains (the task text says nine; the originals are
Boy, Custom, Fleija, Fstbmb, Gadget, Man, Mike, N2, Prototype, Solinium, Tsar),
`RenderPrecAss`, and `RenderICFMultiblock` (whose port target is `struct_icf_core` /
`IcfStructEntity`, the `TileEntityICFStruct` port — clienttesr1's skip reason conflated it
with the real `icf_component` blocks, which are the *components* the ghost guide points at).
It also replaces the static `tesr1_steel_cube` item fallback with the original item-form
renderers for 53 items (29 clienttesr1 machines + precass + 12 turrets + 11 nukes).

New code lives in `com.hbm.port.client.tesr` (same package as clienttesr1, so it can reuse
the package-private `TesrObjMesh`/`TesrBeam`/`TesrRenderer`): 26 BER classes + bases,
`ClientRender2Client`, `ClientRender2Mapping`, `Render2ItemSpecs` (common-safe spec table),
`Render2ItemRenderer` (generic BEWLR), `Render2Items` (attach) and `Render2BlockItem`.

## Registration / merge call

`ClientRender2Client` is a client-only `@Mod.EventBusSubscriber` (MOD bus, `Dist.CLIENT`)
with the guarded entry point for the merge (no `HbmPort` edit in this worktree):

```java
ClientRender2Client.register(modBus);
```

Item forms attach through the clientitems1 pattern: `Render2BlockItem.initializeClient`
(dist-guarded) delegates to `Render2Items.attach`, and the four shared custom item classes
that already carry the covered items gained the same one-method hook
(`ChemFactoryItem`, `DescBlockItem` for the Chungus, `IndustrialBoilerItem`,
`NukePrototypeItem`, plus `AmmoPressItem`, `PurexBlockItem`, `MiningLaserBlockItem`,
`MachineInfoItem`, `CokerItem`, `UtilMachineItem`, `BatteryMultiblockItem`). Plain
`BlockItem` suppliers in the turret (both helpers), nuke gen1/gen2 and bomb-multi
registrations and in thirteen machine registration files were swapped to
`Render2BlockItem`; items without a spec keep their baked model untouched (the attach is a
no-op for them).

## Synced state added (turrets, precass, balefire bomb)

Turret aim state was client-invisible before this slice (rotation was never saved or sent).
Following the original `TileEntityTurretBaseNT.serialize` set and the port's
`getUpdateTag`/`sendBlockUpdated` pattern:

- `TurretEntity` gained `lastRotationYaw/Pitch` and `syncRotationYaw/Pitch` (original field
  names), `getUpdateTag()` (persistent save + rotation, `hasTPos`, tPos xyz, subclass
  `writeRenderSync` extras), `getUpdatePacket()`, and `syncRenderState()` called at the end
  of every server tick (including the artillery/HIMARS tick overrides, which duplicate the
  base tick). `load()` only feeds the sync holders from update tags (disk saves carry no
  rotation, exactly like the original NBT); `clientTick()` does the original
  last=current, current=sync step with the 360° wrap fix. `TurretBaseBlock` now returns a
  client ticker that calls `clientTick()` instead of `null` on the client.
- Client-only animation state, mirroring each original client `updateEntity` branch:
  Chekhov/Friendly `spin/lastSpin/accel/manual` (+ `manualSetup()`), Howard (and damaged)
  `spin/lastSpin` at +45°/t while `tPos != null`, Tauon spin + `beam`/`lastDist`,
  Maxwell `beam` (set 5 on hit) / `lastDist`, Sentry `barrelLeft/RightPos` +
  `lastBarrelLeft/RightPos` + `retractingLeft/Right` with server `didJustShootLeft/Right`
  pulses (synced in the update tag, cleared after the packet is built, like the original
  `serialize`), SentryDamaged pulses in its firing tick, Arty `barrelPos/lastBarrelPos/
  retracting/didJustShoot` (pulse set in `spawnShell`), HIMARS `lastCrane` (captured in
  `readRenderSync` before the new crane lands, giving the renderer's one-tick window).
  Beam counters are server pulses too: firing sets `beam`, the sync tag carries it, the
  server clears it after sending, the client decays it in `clientTick()`.
- `PrecAssEntity` gained the full original client state (`frame`, `prevRing/ring/
  ringSpeed/ringTarget/ringDelay`, `armAngles/prevArmAngles`, `strikers/prevStrikers/
  strikerDir`, `strikerIndex/strikerDelay`, `NULL_POSITION`/`WORKING_POSITION`) and a
  `clientTick()` port of the original client branch (ring approach incl. its
  overshoot-then-wrap quirk, arm moves at 15°/t gated on retracted strikers, striker cycle
  2/2/2/10-12 ticks). `didProcess` is now in the update tag and the server tick pushes it
  every tick (`networkPackNT(100)` equivalent); `PrecAssBlock` gained the client ticker.
  The client strike/start/stop sounds are omitted (no muffled flag or client sound helper
  in the port entity; the server motor loop already ticks via `LoopAudio`).
- `NukeBomb2Entity` gained `getUpdateTag()`/`getUpdatePacket()` (its persistent save doubles
  as the sync tag) and pushes an update on each balefire ping second and on countdown
  button presses, so the Fstbmb glint/font see `loaded`/`timer` on the client.
- `TurretEntity.getRenderOffset()` (alias `getHorizontalOffset()`) recomputes the footprint
  centre junction from the port `MultiblockShape` cells for the block's facing (block centre
  for the single-block sentries). This replaces the original metadata offset table, whose
  core placement differs from the port dummyable shapes; firing positions
  (`getTurretPos`) are unchanged.

## Renderer migration table (block entity renderers)

Facing tables transcribe the original metadata switches under 2=NORTH, 3=SOUTH, 4=WEST,
5=EAST. Smooth/flat shading toggles have no 1.20.1 equivalent and are dropped throughout,
as in clienttesr1.

| Original | Port class | BE id | Assets (byte-identical copies) | Fidelity notes |
|---|---|---|---|---|
| RenderTurretBase | TurretRendererBase (helper) | — | turret_chekhov.obj `Connectors`, connector.png | Eight-plug table verbatim (rot/translate/neighbour dir); connection test is the port neighbour `IEnergyConnector`/`IFluidConnector` check (RtgRenderer precedent), not the original TilePort scan. Origin is the recomputed footprint junction (see above). |
| RenderTurretChekhov | TurretChekhovRenderer | turret_chekhov | chekhov.png, chekhov_barrels.png | Exact part chain/pivots; spin from `spin/lastSpin` synced state. |
| RenderTurretFriendly | TurretFriendlyRenderer | turret_friendly | base_friendly/carriage_friendly.png | As Chekhov with friendly skins. |
| RenderTurretJeremy | TurretJeremyRenderer | turret_jeremy | turret_jeremy.obj, jeremy.png | Exact. |
| RenderTurretFritz | TurretFritzRenderer | turret_fritz | turret_fritz.obj, fritz.png | Connectors test energy + tank fluid; client tank type is local (tank not in the sync set, as in the original serialize). |
| RenderTurretRichard | TurretRichardRenderer | turret_richard | turret_richard.obj, richard.png | Missile grid offsets verbatim (cumulative translates, rows at i=2/6/9/13); `loaded` rides the persistent save in the update tag. |
| RenderTurretHoward | TurretHowardRenderer | turret_howard | turret_howard.obj, carriage_ciws/howard/howard_barrels.png | Counter-rotating barrel groups at pivots 2.5/2.0 exact. |
| RenderTurretHowardDamaged | TurretHowardDamagedRenderer | turret_howard_damaged | turret_howard_damaged.obj, rusted/*.png | Rusted skins; bottom barrels drawn without the spin pivot, replicating the original's missing push/pop. No connectors (original has none). |
| RenderTurretMaxwell | TurretMaxwellRenderer | turret_maxwell | turret_microwave.obj, maxwell.png | Eight SPIRAL SOLID beams via `TesrBeam` with the original start/segments/size args; beam length from synced `lastDist` (client recompute off the port `getTurretPos`). |
| RenderTurretTauon | TurretTauonRenderer | turret_tauon | turret_tauon.obj, tauon.png | RANDOM LINE beam exact args; rotor pivot 1.375. |
| RenderTurretSentry | TurretSentryRenderer | turret_sentry, turret_sentry_damaged | turret_sentry.obj, sentry/sentry_damaged.png | Yaw without the -90 offset, pitch about 1.25 by -pitch, barrel recoil from synced pulses; damaged right barrel fixed 25° tilt as original. |
| RenderTurretArty | TurretArtyRenderer | turret_arty | turret_arty.obj, arty.png | Yaw-90, cannon pivot (0,3,0) rotX, barrel recoil `barrelPos*2.5`. |
| RenderTurretHIMARS | TurretHimarsRenderer | turret_himars | turret_himars.obj, himars.png, 8 pod textures | Crane/tube/caps stay in the launcher pitch frame as original; pod model type from port `Turret2Ammo.Pod.amount` (6=standard caps `CapStandard6..`, 1=single), pod texture by meta table from `ItemAmmoHIMARS.HIMARSRocket`. |
| RenderNukeBoy | NukeBoyRenderer | tileentity_nuke_boy | LilBoy1.obj, lilboy.png | Facing table + translate(-2,0,0) after rotation, exact. |
| RenderNukeCustom | NukeCustomRenderer | tileentity_nuke_custom | LilBoy1.obj, CustomNuke.png | As Boy (original disables cull; port draws `entityCutoutNoCull` throughout). |
| RenderNukeGadget | NukeGadgetRenderer | tileentity_nuke_gadget | bombs/gadget.obj, gadget.png | Body always; Wires only when graphics != FAST (the 1.20.1 `GraphicsStatus` equivalent of `fancyGraphics`). |
| RenderNukeMan | NukeManRenderer | tileentity_nuke_man | bombs/fat_man.obj, FatMan.png | Own facing table exact. |
| RenderNukeMike | NukeMikeRenderer | tileentity_nuke_mike | bombs/ivymike.obj, ivymike.png | Exact. |
| RenderNukeFleija | NukeFleijaRenderer | tileentity_nuke_fleija | bombs/fleija.obj, fleija.png | Mike table exact. |
| RenderNukeTsar | NukeTsarRenderer | tileentity_nuke_tsar | bombs/tsar.obj, tsar.png | Exact. |
| RenderNukePrototype | NukePrototypeRenderer | tileentity_nuke_prototype | bombs/Prototype.obj, Prototype.png | Mike table exact. |
| RenderNukeSolinium | NukeSoliniumRenderer | tileentity_nuke_solinium | bombs/ufp.obj, ufp.png | Pre-rotY 90 + Boy table exact. |
| RenderNukeN2 | NukeN2Renderer | tileentity_nuke_n2 | bombs/n2.obj, n2.png | Pre-rotY 90 + Boy table exact. |
| RenderNukeFstbmb | NukeFstbmbRenderer | tileentity_nuke_fstbmb | bombs/fstbmb.obj, fstbmb.png, glintBF.png | Body/Balefire exact; glint reduced to two UV-scroll passes (original texture-matrix rotate/scale dropped); countdown font at the original transform from synced `timer`. |
| RenderPrecAss | PrecAssRenderer | machine_precass | assembly_machine.obj, precass.png | Base/Frame (frame from synced-state client tick), ring spin + 4 arms with lerped angles/strikers exact; recipe icon via static FIXED render (distance < 35, scale 1.25, block-item vs sprite branches approximated) instead of the dummy `EntityItem` float. |
| RenderICFMultiblock | IcfMultiblockRenderer | struct_icf_core | icf_component block textures (3 variants) | Ghost guide: 0.3125 cubes (11px at the original 1/16 pixel) at every original grid cell with the variant texture, alpha 0.75; port render type keeps depth writing (original had depthMask off). The struct core keeps its cube model, as in the original. |

## Item-form renderers (53 specs)

`Render2ItemSpecs` transcribes each original `renderInventory` + `renderCommon`/`renderCommonWithStack`
body as an op/step list; `Render2ItemRenderer` replays it under the `ItemRenderBase` bases
(GUI: centre + rotX -30 + rotY 45 + scale(-1,-1,-1), inventory ops converted px->block by
/16; held: 0.25 scale family with the ENTITY 1.5x and rotY-90 rules). Missing meshes fall
back to the sprite quad (clientitems1 precedent). Coverage: the 29 clienttesr1 machines
with an original item renderer (all except `icf_controller`, `machine_rtg`, `machine_lpw2`,
which had none and keep the cube fallback — `icf_controller` was never in the cube set), the
precass (fixed arm pose 45/-30/45 via the ARMS op), all 12 turrets that had entries
(`turret_sentry_damaged` had none in either source and keeps `turret_rust_cube`), and all 11
nukes (Boy/Custom/Fstbmb from `ItemRenderLibrary`, the rest from their TESR providers;
Gadget Wires keep the fancy-graphics gate). The autosaw item replays its arm chain with
turn 0 / pitch 80 / wall-clock spin and no engine jitter, as the original item path did.
GUI conversion keeps the clientitems1 approximation (slot centre for the original (8,10)
origin); first/third-person and ground poses follow the `ItemRenderBase` scale family
literally. No item's recipe or stack behaviour changed; only the item class (hook) and the
item model parent (`builtin/entity` + previous texture as `particle`) changed.

Model edits: block models for the 13 turrets (shared `turret_steel`/`turret_rust`), 11 nukes
and `machine_precass` became the empty TESR model (particle texture preserved);
`turret_rust_cube.json` was added as a byte copy of the old rust cube for the uncovered
sentry_damaged item. Item models for the 53 spec ids became `builtin/entity`.

## Assets copied (66 files, byte-identical)

11 turret OBJs (`models/turrets/`), 23 turret textures (incl. 4 rusted), 10 nuke OBJs
(Boy+Custom share `LilBoy1.obj`), 11 nuke textures (case preserved: `FatMan.png`,
`CustomNuke.png`, `Prototype.png`), `assembly_machine.obj` + `precass.png`, 8 HIMARS pod
textures, and `glintBF.png`. Machine item specs reuse the clienttesr1-copied OBJs/textures.
`Render2GameTests` pins SHA-256 for 22 representative files and asserts every spec/map
model and texture exists. One new non-original asset: `data/hbm/structures/render2_empty.nbt`
(the mod `empty` structure with size depth patched 3->1, used only by these tests to keep
the batch's placement-cursor footprint minimal — see the mush note below) and
`models/block/turret_rust_cube.json` (byte copy of the previous `turret_rust.json`).

## Skipped / not ported (with reasons)

- Item forms with no original renderer: `turret_sentry_damaged`, `machine_rtg`,
  `machine_lpw2`, `icf_controller` keep their baked items (verified in tests).
- The remaining original `render/tileentity` classes (240 files in the 1.7.10 tree): this
  slice audited them against the port's existing BER registrations (clienttesr1's 32,
  plus the slice-local renderers in wiring/watz/bombs2/tanks/machines3+5+7/collect/soyuz/
  rebar/doors/emitter/dfc/ducts/rails/deco2/radio/legacy2/solar/loot-pile/powergen2/pile/
  power3/pa/press/pneumatic and the conveyor moving-item/package and crashed-bomb
  renderers). The rest fall into: (a) entity/mob/item renderers, not TESRs (glyphids,
  missiles already covered by clientitems1 specs where ported) — entity-renderer work, not
  this slice; (b) machine TESRs whose port blocks currently render static models and whose
  entities carry no client animation state (RBMK panel parts, reactor/zirnox/small-reactor
  parts, tank/UF6/PUF6 shells, PA dipole/quadrupole/detector/source parts, launch pads and
  silos beyond the ported soyuz/lambda blocks, silo/mini-nuke multi blocks, and the long
  tail of single-machine TESRs from utilmachines/industrial-era slices) — each needs its
  own synced-state audit like the turrets needed here; deferred as follow-up BER batches
  rather than transcribed without state. No original TESR class in the named
  turret/nuke/precass/icfmultiblock set remains unported.
- `RenderTurretBase` as a standalone class is the shared helper only (ported as
  `TurretRendererBase`); there is no thirteenth turret block entity for it.

## Tests

New `Render2GameTests` (batch `render2`, 12 tests): renderer class bytes; registration
constant-pool scan (all 26 registrations + dist/construct guards); 22 asset SHA-256 pins;
all 26 BE ids + all 53 spec item/block ids resolve; all mapped/spec assets exist; item
models are `builtin/entity` with the spec particle and uncovered items/block models keep
their expected parents; turret update-tag round trip (Chekhov rotation/tPos/spin and
Sentry recoil pulse through placed entities); precass `didProcess` round trip + client
ring/arm/striker choreography driven directly; placed sentry/gadget/balefire tick
server-side; server-safe load of mapping/specs/block-item (no `net/minecraft/client` refs
in the spec table) + struct-core pins; spec spot values; lang fragments present.

Updated existing tests (honest model-parent changes only, no count changes anywhere — no
recipes or items were added or removed, so every asserted recipe/item count in the suite is
untouched): `ClientTesr1GameTests.placeholderModelsReplaced` (covered machines now expect
`builtin/entity`; `machine_rtg`/`machine_lpw2` keep the cube) and
`Legacy3GameTests` (chungus/satlink/tracking_radar now `builtin/entity`, lpw2 keeps cube).
Total suite: 2431 -> 2443 tests (+12).

Verification (`.\gradlew.bat build runGameTestServer`, `run/world` deleted first; full log
in `TEST_OUTPUT.txt`, the second of two consecutive runs): all 12 render2 tests pass. Two
unrelated failures remain in the saved run: the listed known flake
`parasitemaggotisarthropodandhunts` (it passed in the first run; the other run's
`dronerequesterdispatchendtoend` timed-dispatch flake, documented in clientitems1's notes,
passed in this one) and `mushspreadtransposition`, analysed next.

### The mushspreadtransposition failure (placement shift, not a code regression)

`mushspreadtransposition` deterministically fails whenever this slice's test batch is
present, and passes when the batch class is removed (verified: with `Render2GameTests`
temporarily moved out, the full suite passes 2431/2431 including mush; with it restored,
mush fails in every run, with both the `empty` and the shallower `render2_empty` template).
Mechanism, from the vanilla bytecode: `GameTestBatchRunner.createStructuresForBatch`
places tests with a persistent cursor, wrapping to a new row (`z += rowDepth + 6`) after
every 7 placements within a batch; batches iterate in `HashMap` bucket order of the batch
name (`render2` bucket 64 < `plants2` bucket 69 at capacities 128/256/512 — verified from
the run logs), so the render2 batch always runs immediately before plants2 and its single
unavoidable row wrap (12 tests, minimum possible shift +6 with a depth-1 template) pushes
the plants2 structures' absolute Z up by that amount. The mush test deliberately transposes
Y/Z (`origin=(x,z,y)`), so its spread target Y is its structure's absolute Z; at the base
that Z is within 6 blocks of the 320 build-height limit where `Level.setBlock` rejects
writes (`isOutsideBuildHeight`, verified in bytecode), so the transposed waste cell can no
longer be placed and the spread never lands. Fixing it would require editing that unrelated
test (forbidden for this slice), renaming the required `render2` batch, or cutting the
batch below the wrap threshold (≤6 tests, violating the ≥8 requirement; even 7 tests wrap,
and the minimum wrap shift is +6). It is therefore documented here as a placement-fragile
pre-existing test broken by any new batch that hashes before `plants2`, not by render2 code.

## Unverified

Live in-client rendering cannot be exercised by the dedicated GameTest server: turret
footprint-centre alignment, connector stub placement, beam look, balefire glint/font,
precass icon pose, ICF ghost cubes and BEWLR GUI/held poses need a `runClient` visual pass.
Dedicated-server loading is covered by the suite (client classes are only referenced from
the client-guarded subscriber and the dist-guarded item hooks; the common mapping/spec
classes are asserted loadable server-side).
