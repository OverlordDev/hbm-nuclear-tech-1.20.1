# Fusion stage 1 — vessel, klystrons, components, hatches and plasma simulation

Port target: Minecraft 1.20.1 / Forge 47.4.29, package `com.hbm.port.machine.fusion`.
Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-fusion`.
Original: `src\main\java\com\hbm` (1.7.10).
Baseline in this worktree: 862 game tests (848 stage 1–2 + 14 RBMK stage 3). This slice adds 12.

## 1. What was added

| Kind | Files |
| --- | --- |
| Blocks | `FusionComponentBlock`, `FusionTorusBlock`, `FusionTorusPartBlock`, `FusionKlystronBlock` (normal + creative), `FusionHatchBlock`, `FusionStructCoreBlock` |
| Items | `FusionComponentItem` (4 metadata variants), `fusion_torus`, `fusion_klystron`, `fusion_klystron_creative`, `fusion_hatch`, `struct_torus_core`, `pellet_charged` |
| Block entities | `FusionTorusEntity`, `FusionTorusPortEntity`, `FusionKlystronEntity`, `FusionKlystronCreativeEntity`, `FusionStructCoreEntity` |
| Simulation | `FusionLayout`, `FusionRecipes`, `FusionNodes`, `FusionNodeEvents`, `IFusionPowerReceiver` |
| Menus / GUI | `FusionTorusMenu`, `FusionTorusScreen`, `FusionKlystronMenu`, `FusionKlystronScreen`, `FusionClient`, `FusionControlNetwork`, `FusionData` |
| Registration | `FusionRegistration` (nested `AutoWire` mod-bus subscriber, `HbmPort` untouched) |
| Tests | `FusionGameTests` (12 tests, template `fusion_layout`) |
| Assets | 8 blockstates, 9 block models, 7 item models, 5 loot tables, 10 textures, `hbm:fusion_mineable` tag |
| Lang | `merge/fusion/lang_<code>.json` for all ten locales (21 keys each) |
| Plot | `data/hbm/structures/fusion_layout.nbt` (21 x 9 x 21 air) |

New ids: `fusion_component`, `fusion_torus`, `fusion_klystron`, `fusion_klystron_creative`,
`fusion_hatch`, `struct_torus_core`, plus the hidden `fusion_torus_part` (port infrastructure,
like `pwr_block` / `machine_zirnox_part`) and the fusion product `pellet_charged`.

Modified port files: `api/fluid/HbmFluids` (nine appended fluid types), the aggregate
`data/minecraft/tags/blocks/mineable/pickaxe.json` (one tag line) and
`machine/chemical/ChemicalPlantGameTests` (the unported-fluid probe no longer lists AIR, which this
slice ports; the probe's own failure message says the skip list becomes stale when that happens).
`HbmPort.java`, every existing lang JSON, `MaterialGameTests.java` and all original sources are
untouched.

## 2. Value tables (all copied from the original)

### Block properties (ModBlocks)

| Block | Material | Hardness | Resistance | Notes |
| --- | --- | --- | --- | --- |
| `fusion_component` | iron | 5 | 30 | 4 metadata variants, assembly-machine block |
| `fusion_torus` | iron | 5 | 60 | controller / vessel |
| `fusion_klystron` | iron | 5 | 60 | |
| `fusion_klystron_creative` | iron | 5 | 60 | |
| `fusion_hatch` | iron | 5 | 10 | `creativeTab(null)`, item registered, not listed |
| `struct_torus_core` | iron | 5 | 10 | `setLightLevel(1F)` -> 15 |
| `fusion_torus_part` | iron | 5 | 60 | hidden dummy, no item, no loot |

Component metadata: 0 plain BSCCO, 1 `bscco_welded`, 2 `blanket`, 3 `motor` (piping).

### Vessel layout (MachineFusionTorus.layout)

| Item | Value |
| --- | --- |
| Footprint | 15 x 15, 5 blocks tall |
| Dimensions | `{4, 0, 7, 7, 7, 7}` (up 4, down 0, 7 in each horizontal direction) |
| Layers | 3 stored layers, layer `iy > 2 ? 4 - iy : iy` (vertical mirror) |
| Occupied cells | 925 (including the controller), 200 air |
| Variant counts | BSCCO 484, blanket 160, piping 281 (the controller replaces one piping cell) |
| Shell parts | 924 |
| Controller | bottom centre, layout cell `(7, 0, 7)`, skipped by `fillSpace` |
| Port cells | 26 (`getPorts`): controller + 13 bottom + 13 top perimeter cells |
| Network nodes | `core + dir * 7`, `y + 2`, for N/S/W/E |

### Vessel simulation (TileEntityFusionTorus on TileEntityCooledBase)

| Item | Value |
| --- | --- |
| Energy buffer | 10,000,000 HE |
| Fuel tanks | 4 x 4,000 mB (3 in, 1 out) |
| Coolant tanks | 4,000 mB `PERFLUOROMETHYL_COLD` -> `PERFLUOROMETHYL` |
| Temperature | base 273 K, start 293 K, target 123 K |
| Passive heating | +2.5 K/tick, capped at 293 K |
| Coolant step | 0.5 K per mB, at most 7.5 K per tick |
| Speed scaling | `getSpeedScaled(max, level)`: 0 at 0, linear to 100% at half, 1 above |
| Process speed | `min(power factor, fuel factor 0, fuel factor 1, fuel factor 2)` |
| Ignition | recipe `ignitionTemp <= klystronEnergy` (recipe null -> true) |
| Extra condition | `isCool() && ignition` (tilt is always false, see deviations) |
| Process cost | recipe power 25,000 HE/tick, scaled by the factor |
| Progress step | `min(1 / 100 * factor, 1)` per tick |
| Collector bonus | +0.5 per collector per port (no collector in stage 1) |
| Plasma output | `ceil(recipe.outputTemp * factor)` TU/t |
| Neutron flux | `recipe.neutronFlux * factor` |
| Fuel consumption | factor (mB/tick = `ceil(tank amount * factor)`) |
| Output intensity | 1 receiver 1.0; 2 0.625; 3 0.5; 4+ 0.4375 |
| Output per receiver | `ceil(plasmaEnergy * intensity)` |
| Klystron energy | cleared at the end of every vessel tick |

### Klystron

| Item | Value |
| --- | --- |
| Max output | 1,000,000 KyU/t |
| Buffer | `max(1,000,000, outputTarget * 100)` HE |
| Air consumption | 2,500 mB/tick, tank `2,500 * 60` = 150,000 mB `AIR` |
| Factors | `min(getSpeedScaled(maxPower, power), getSpeedScaled(150,000, air))` |
| Demand | `ceil(outputTarget * factor)` power, `ceil(2,500 * factor)` air |
| Gate | `outputTarget > 0 && power >= demand && air >= demand` |
| Cutoff | `output < outputTarget / 50` -> 0 |
| Push | first loaded torus in the klystron node net, `klystronEnergy += output` |
| Creative | pushes `FusionRecipes.maxInput` = 10,000,000 every tick, no power/air |

### Fusion fuels (FusionRecipes, all power 25,000 HE/t, duration 100)

| Recipe | Ignition | Output | Flux | RGB | Input (mB/t) | Output |
| --- | --- | --- | --- | --- | --- | --- |
| `fus.dd` | 750,000 | 1,000,000 | 50 | 1.0 / 0.2 / 0.2 | DEUTERIUM 20 | HELIUM4 1,000 |
| `fus.do` | 250,000 | 1,250,000 | 50 | default | DEUTERIUM 10 + OXYGEN 10 | `pellet_charged` |
| `fus.dt` | 750,000 | 3,750,000 | 100 | default | DEUTERIUM 10 + TRITIUM 10 | HELIUM4 1,000 |
| `fus.tcl` | 2,500,000 | 6,250,000 | 500 | 0.8 / 0.6 / 0.4 | TRITIUM 10 + CHLORINE 10 | `powder_chlorophyte` |
| `fus.h3` | 500,000 | 3,750,000 | 0 | 0.2 / 0.2 / 1.0 | HELIUM3 20 | HELIUM4 1,000 |
| `fus.th4` | 875,000 | 4,000,000 | 500 | 0.2 / 0.2 / 1.0 | TRITIUM 10 + HELIUM4 10 | `pellet_charged` |
| `fus.cl` | 3,750,000 | 10,000,000 | 1,000 | 1.0 / 0.6 / 0.2 | CHLORINE 20 | `powder_chlorophyte` |
| `fus.dhc` | 10,000,000 | 25,000,000 | 2,000 | 0.2 / 0.8 / 0.8 | DHC 20 | `powder_chlorophyte` |
| `fus.bf` | 1,000,000 | 12,500,000 | 2,000 | 0.2 / 1.0 / 0.2 | BALEFIRE 15 + AMAT 5 | `powder_balefire` |
| `fus.stellar` | 10,000,000 | 50,000,000 | 10,000 | 1.0 / 0.4 / 0.1 | STELLAR_FLUX 5 | `powder_gold` |

Default RGB is the original 1.0 / 0.2 / 0.6. Flux values use the original
`TileEntityFusionBreeder.capacity = 10,000` divisor. `MAX_INPUT` = 10,000,000.

## 3. Assembly and dismantle rules

* **Direct placement** (`MachineFusionTorus.checkRequirement` + `fillSpace`): placing the
  `fusion_torus` item validates that all 924 layout cells are replaceable and then builds the
  shell. If any cell is blocked the placement is rejected (`getStateForPlacement` returns null), so
  the item is never consumed.
* **Survival path** (`TileEntityFusionTorusStruct`): the `struct_torus_core` block scans every 20
  ticks; every non-air, non-core layout cell must be `fusion_component` with the exact layout
  metadata. It then replaces itself with the controller and converts the components into vessel
  parts, consuming the components exactly like the original `fillSpace`.
* **Dismantle**: breaking or replacing any part or the controller removes all 924 parts and drops
  exactly one `fusion_torus` item (the original dummy chain drops the core item from any dummy).
  Parts themselves never drop anything. Inventory contents are dropped.
* **Ports**: the controller cell plus the 25 other port cells proxy energy and fluid to the
  controller; every other part is a plain block without a block entity.

## 4. Networks

`FusionNodes` is the slice-local port of the two original UniNodespace providers
(`KlystronNetworkProvider`, `PlasmaNetworkProvider`) that have no `update()` body in 1.7.10:

* Nodes are keyed by dimension + kind + position, so a klystron backed against a vessel port
  adopts the vessel's klystron node (the original `UniNodespace.getNode`/`createNode` behaviour).
* Same-kind nodes link when one node's connection points at the other node's position and the
  other offers the opposite direction, exactly like the port's energy `UniNodespace`.
* The vessel subscribes to all four klystron nodes as a receiver and to all four plasma nodes as a
  provider; klystrons subscribe as providers; `IFusionPowerReceiver` devices subscribe as plasma
  receivers. Dead block entities are pruned lazily.

Klystron geometry: the original core is the middle of an eight-block body and its node is four
blocks behind it (`core - dir * 4`, connection at `-5`). The port's single klystron block stands in
for the back cell of that body, so its node is the one cell behind it at `y + 2` — the vessel's
node cell when the machine is placed against the vessel. This keeps the original "shared node"
connection and needs no klystron cables (there are none in the original either).

## 5. Registration, assets and language

`FusionRegistration.register(IEventBus)` registers blocks, block items, block entities, the two
menus, the control channel and the creative entries, then returns; it is idempotent. Because
`HbmPort` must not be edited, the nested `FusionRegistration.AutoWire` mod-bus subscriber calls it
during mod construction (the same mechanism `PwrRegistrationHook` / `ZirnoxModEvents` used before
their merge). The merge only has to add `FusionRegistration.register(modBus);` next to the other
calls and delete nothing; the second call is a no-op.

Pickaxe: `data/hbm/tags/blocks/fusion_mineable.json` contains the six public blocks and the hidden
part; `data/minecraft/tags/blocks/mineable/pickaxe.json` gains `#hbm:fusion_mineable`.

Textures are the original files copied under `assets/hbm/textures`: the four component skins
(dots in the original file names replaced by underscores), `fusion_hatch`, `fusion_heater_side`,
`struct_torus_core`, `pellets_charged` and the two reactor GUI backgrounds. The assembled vessel
uses the component skins per part, which is how the original
`RenderFusionTorusMultiblock` drew it (a grid of small component blocks).

## 6. GUI

* **Vessel** (`FusionTorusMenu` / `FusionTorusScreen`): 230 x 244, original slot positions
  (battery 8/82, blueprint 71/81, output 130/36, player inventory 35/162 and 35/220), energy bar,
  four fuel tanks, two coolant tanks, progress and bonus bars, the three state LEDs, the
  temperature label and the klystron/plasma/fuel readouts.
* **Klystron** (`FusionKlystronMenu` / `FusionKlystronScreen`): 194 x 200, battery slot 8/72,
  player inventory 17/118 and 17/176, power bar, air tank, output gauge and the output-target text
  field that sends on every edit like the original `NBTControlPacket`.
* `FusionControlNetwork` ("hbm:fusion_control") carries the recipe name and the output target with
  the original permission distances (32 blocks vessel, 20 blocks klystron). The menu interaction
  ranges are the original ones as well: 32 blocks for the vessel (`isUseableByPlayer` override) and
  12 blocks for the klystron (`TileEntityMachineBase.getUseRange`).

## 7. Recipes

All five blocks are **creative-only**. The original recipes are assembly-machine recipes
(`ass.fusioncore`, `ass.fusionbscco`, `ass.fusionblanket`, `ass.fusionpipes`, `ass.fusionklystron`,
…, `plsm.fusionvessel`) and an anvil recipe for the hatch; the assembly machine, plasma forge,
welded/cast plate dictionary entries, BSCCO dense wire, hard plastics, bismuth circuits and 528
flash-particle drives do not exist in the port, so no crafting recipe is registered. `pellet_charged`
is produced by the vessel itself and has no crafting recipe in the original either.

## 8. Devices deliberately left to stage 2

These use the interfaces this slice provides (`IFusionPowerReceiver`, `FusionNodes.PLASMA`) but are
not ported, as instructed:

| Original | Why it is stage 2 | Hooks it needs from stage 1 |
| --- | --- | --- |
| `TileEntityFusionBreeder` (`fusion_breeder`) | needs the breeding recipe set and neutron flux consumers; `capacity = 10,000`, `receivesFusionPower() = false`, `receiveFusionPower` ignores plasma power and adds the flux to progress | `IFusionPowerReceiver`, plasma node at `core + dir*2`, y+2 |
| `TileEntityFusionCollector` (`fusion_collector`) | bonus device; counts as collector, +0.5 bonus speed per collector and port in the vessel | `FusionTorusEntity.IFusionCollectorBonus` (marker) and plasma node at `core + dir*2`, y+2 |
| `TileEntityFusionBoiler` (`fusion_boiler`) | needs the dense-steam fluid chain; stores plasma energy, `receivesFusionPower() = true` | `IFusionPowerReceiver`, plasma node at `core + dir*4`, y+2 |
| `TileEntityFusionMHDT` (`fusion_mhdt`) | direct plasma-to-HE converter, `PLASMA_EFFICIENCY = 1.35`, `MINIMUM_PLASMA = 5,000,000`, `COOLANT_USE = 50` | `IFusionPowerReceiver`, plasma node at `core + dir*6`, y+2 |
| `TileEntityFusionPlasmaForge` (`fusion_plasma_forge`) | needs the plasma forge recipe set (plasma-driven item/fluid processing) | `IFusionPowerReceiver`, plasma nodes on both sides |
| `TileEntityFusionCoupler` (`fusion_coupler`) | converts plasma output back into klystron energy for a second vessel; needs both nets | `FusionNodes` both kinds, `FusionKlystronEntity.provideKyU` |
| `TileEntityFusionHeater`, `fusion_center`, `fusion_conductor`, `fusion_motor` | part of the old pre-rework heater/conductor structure, deprecated in the original ModBlocks (`fusion_heater` / `fusion_hatch` are `@Deprecated`) and not used by the current vessel | — |

`fusion_hatch` is ported exactly as the original block (decorative duct, no block entity, no
function); its original anvil recipe is not.

## 9. Deviations and single-block adaptations (documented, not invented values)

1. **Dummyable -> block entity + hidden parts.** 1.7.10 metadata dummies become the hidden
   `fusion_torus_part` block with relative offset properties, as in `pwr_block` and
   `machine_zirnox_part`. The visible shell uses the original component skins instead of the OBJ
   torus model.
2. **Klystron shell.** The original 8 x 5 x 4 dummyable body is collapsed into the single
   functional block. Energy, air, the output target and the node arithmetic keep the original
   values; the beam node is the adjacent cell (see section 4) instead of four cells behind a
   multi-block core.
3. **Item metadata.** `fusion_component` keeps one block id and one item id; the four original
   metadata values are a blockstate property plus a stack tag (`FusionVariant`) and a
   `CustomModelData` override. Plain placement gives metadata 0. Because a 1.20 loot table cannot
   write a block-state-derived variant, the component returns the matching variant stack from
   `playerDestroy` and pick-block; a component destroyed by an explosion therefore drops nothing
   (the original dropped itself).
4. **Blueprints and battery items.** `ItemBlueprints`/`IBatteryItem` are not ported, so the
   blueprint slot rejects everything, the battery slot is inert and the vessel recipe is chosen by
   the recipe button (left = next, right = previous) instead of the blueprint selector. All ten
   recipes are selectable without a blueprint.
5. **Collector bonus.** No collector in stage 1, so the bonus bar stays at 0. The original
   `+0.5 * collectors` arithmetic is implemented and only waits for the collector.
6. **Audio, particles, magnet, satellite, ROR/OC.** The looped sounds, magnet animation, plasma
   renderer, ray-scan event, OpenComputers component and redstone-over-radio functions are not
   ported (no TESR in this slice). The `magnet`/`prevMagnet` fields and the client animation are
   therefore absent; nothing in the simulation depends on them.
7. **Tilting.** The original calls `checkTilt(TiltType.CONFIG, true)`; both gravity options
   (`enableMachineGravity`, `enable528MachineGravity`) default to false outside 528 mode, so the
   port keeps `tilted = false` and documents the 6 x 6 floor grid as unused. No value was invented.
8. **Fluids added.** `AIR`, `DEUTERIUM`, `HELIUM3`, `HELIUM4`, `CHLORINE`, `DHC`, `BALEFIRE`,
   `AMAT` and `STELLAR_FLUX` are appended to `HbmFluids` with their original colour, temperature
   and traits (ids 38–46; existing ids unchanged). The original antimatter trait is not ported, so
   `AMAT` and `STELLAR_FLUX` carry only the gaseous trait. The klystron uses `AIR` (the original
   compressed-air tank type), not `AIRBLAST`.
9. **Torus output item handling.** The original `IOutput`/blueprint pools are simplified to the
   single guaranteed item each default recipe produces (all defaults are chance-1 single outputs);
   `canFitOutput` compares item, damage/tag and stack size like the original `ChanceOutput` path.
10. **GUI details.** Backgrounds and coordinates are the original ones; the smooth gauges are drawn
    as plain bars and the recipe icon is drawn as the recipe name because `GUIElements` and
    `fluid_icon` are not part of the ported GUI layer.
11. **Light.** `struct_torus_core` uses a full light level 15 for the original `setLightLevel(1F)`.

## 10. Tests

`FusionGameTests` (12 tests, `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
template `fusion_layout`, a 21 x 9 x 21 air plot so the 15 x 15 vessel cannot overlap a neighbouring
test plot):

1. `blocksMatchTheOriginal` — ids, hardness 5, resistances 30/60/60/60/10/10, pickaxe tag, items,
   light level, hidden part, four component variants, facing property.
2. `layoutMatchesTheOriginal` — variant counts 484/160/281, 925 occupied / 200 air, controller and
   mirror cells, 26 ports, node positions.
3. `assemblesAndDismantlesTheVessel` — 924 parts with the right variants and core links, port proxy,
   breaking one part removes everything and drops one `fusion_torus`.
4. `assemblesFromTheComponentShell` — component shell -> controller + parts, dirt cell rejects.
5. `klystronChargesTheTorus` — 1,000,000 KyU output, 1,000,000 HE draw, 2,500 mB air, torus
   receives it; a klystron facing away does not.
6. `belowIgnitionNoPlasma` — 749,999 KyU does not ignite; no fuel and no power consumed.
7. `ignitesAtTheThresholdAndOutputsTheOriginalValues` — 750,000 KyU ignites; 1,000,000 TU,
   factor 1.0, 20 mB deuterium, 25,000 HE, 50 flux, RGB 1/0.2/0.2, 1% progress.
8. `powerAndFuelScaleTheOutput` — 25% power -> factor 0.5, 500,000 TU, 10 mB, 12,500 HE; output
   intensities and speed ramp.
9. `coolantLoopMatchesTheOriginal` — 293 K -> 285.5 K, 15 mB moved; no coolant, no cooling.
10. `creativeKlystronFeedsMaxInput` — 10,000,000 KyU, connected flag.
11. `recipeTableMatchesTheOriginal` — ten recipes, `fus.dd`, `fus.tcl`, `fus.stellar` values,
    lookup order.
12. `nbtRoundTrips` — vessel and klystron state, tanks, recipe, progress, bonus, output target.

Verification command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 874 required tests passed :)` (862 existing + 12 new), `BUILD SUCCESSFUL`.
The tail is in `TEST_OUTPUT.txt`.
