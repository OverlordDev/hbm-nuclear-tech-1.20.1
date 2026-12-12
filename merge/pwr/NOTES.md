# PWR port (Minecraft 1.20.1 / Forge 47.4.29)

Ported from `com.hbm.blocks.machine.BlockPWR`, `BlockPillarPWR`,
`MachinePWRController`, `TileEntityPWRController`, `ContainerPWR` and `GUIPWR`.
The fuel items and the `PwrFuel`/`PwrFuels` table were already present and are used
unchanged; the reactor reads rows with `PwrFuels.byIndex(originalEnumOrdinal)`.

## Files

Java, package `com.hbm.port.machine.pwr`:

- `PwrRegistration` / `PwrRegistrationHook` — blocks, items, block entities, menu,
  creative tab; self-registration on the mod bus.
- `PwrBlock`, `PwrBlockItem`, `PwrControllerBlock`, `PwrShellBlock` — the ten
  obtainable blocks plus the hidden assembled shell.
- `PwrControllerEntity`, `PwrShellEntity` — assembly, simulation, NBT, fluid and
  item delegation.
- `PwrAssembly` — the original flood fill, extracted so the scan can be tested.
- `PwrData`, `PwrMenu`, `PwrScreen`, `PwrClient` — container data packing, the
  original `ContainerPWR` slots and the `GUIPWR` layout.
- `PwrGameTests` — ten game tests.

Other Java:

- `com.hbm.port.api.fluid.trait.FT_PWRModerator` — the original moderator trait
  (no ported fluid carries it yet; the controller reads it exactly like the
  original, so the multiplier is 1.0 until a moderator fluid is ported).
- `com.hbm.port.api.fluid.HbmFluids` — appended `COOLANT` (id 28) and
  `COOLANT_HOT` (id 29) with the original colour, temperature and trait data.
  They are appended so all earlier ids remain stable.
- `com.hbm.port.material.pwr.PwrFuelGameTests` — the old “the PWR fuel block must
  stay out until the reactor slice exists” guard is inverted, because this slice
  now registers that block. This is the only existing test touched.

Resources:

- `assets/hbm/blockstates/pwr_*.json`, `models/block/pwr_*.json`,
  `models/item/pwr_*.json` — the original `pwr_*` textures, including the
  `pwr_casing_blank` controller sides, `pwr_casing_port` assembled port and the
  pillar top/side textures for fuel/control/channel.
- `textures/block/pwr_*.png`, `textures/gui/reactors/gui_pwr.png` — copied from
  the 1.7.10 source.
- `data/hbm/loot_tables/blocks/pwr_*.json` — self drops for the ten obtainable
  blocks; `pwr_block` deliberately has no item and no loot table.
- `data/minecraft/tags/blocks/mineable/pickaxe.json` — all eleven blocks appended.
- `data/hbm/structures/pwr_layout.nbt` — empty 9 x 7 x 9 game-test template.
- `merge/pwr/lang_<code>.json` — ten locale fragments.

## Registration

`PwrRegistration.register(IEventBus)` is the public entry point and is
idempotent. `HbmPort` is owned by the merge step and was not edited, so
`PwrRegistrationHook` is an `@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)`
class that Forge loads during mod construction; its static initializer calls
`PwrRegistration.register(FMLJavaModLoadingContext.get().getModEventBus())`
before any registry event. If the merge step later adds the explicit call to
`HbmPort`, the guard makes it a no-op.

Blocks: `pwr_casing`, `pwr_fuel`, `pwr_control`, `pwr_channel`, `pwr_heatex`,
`pwr_heatsink`, `pwr_neutron_source`, `pwr_reflector`, `pwr_port`,
`pwr_controller` (five hardness / ten resistance, metal sound, pickaxe,
self-drop) and the hidden `pwr_block` (fifteen / ten, no item, no loot).
`pwr_controller` has the horizontal facing property; the front is the face the
player sees when placing it, exactly like the original metadata 2..5 mapping.

## Assembly

The scan is a direct port of `MachinePWRController.assemble`:

- seed the part map with the controller;
- start at the cell behind the controller's front face;
- casing = `pwr_casing`, `pwr_reflector`, `pwr_port`: recorded, no further walk;
- core = `pwr_fuel`, `pwr_control`, `pwr_channel`, `pwr_heatex`,
  `pwr_heatsink`, `pwr_neutron_source`: recorded, walk the six directions in the
  original x+, x-, y+, y-, z+, z- order;
- anything else, including air, is “Non-reactor block”;
- 4096-part limit, “Fuel rods required”, “Neutron sources required”.

Only the cells reached by the flood fill are converted to `pwr_block`; outer
casing cells that do not touch a core cell stay as they were, exactly like the
original. Each shell cell stores the original block and the controller position.
Breaking any shell cell restores the original block and clears the controller's
`assembled` flag. The shell also re-checks every 20 ticks whether the controller
still exists and is assembled, and restores itself if not (skipping the check
when the controller's chunk is not loaded, like the original `chunkExists`
guard).

`setup` is the original pre-calculation: fuel/heatex/channel/heatsink/source
counts, port list, fuel-rod list, paired connections (walk 1..15 cells; a control
rod between two fuel rods makes the pair controlled; a reflector gives +2 and
stops; `pwr_casing` stops; other parts continue), connections divided by two,
heatsinks capped at 80 and `coreHeatCapacity = 10,000,000 + heatsinks * 500,000`.

## Transferred constants and formulas

- core heat capacity base: **10,000,000 TU**
- hull heat capacity base: **10,000,000 TU** (GUI capacity)
- heatsink bonus: **500,000 TU** each, **80** maximum
- cold/hot coolant tanks: **128,000 mB** each
- neutron source: **20 flux** each
- flux per rod: `flux / rodCount`
- fuel output: `function.effonix(fluxPerRod) * amountLoaded * connectionMultiplier`
- heat: `output * fuel.heatEmission` (multiplied by the moderator multiplier
  only when the cold tank is not empty)
- connection multiplier: `c / 10 * (1 - e^(-c/300)) + c / 150 * e^(-c/300)`,
  with `c = connections + controlledConnections * (1 - rodLevel/100)`
- core/hull equalisation: `(1 - e^(-(heatexCount * 5 / rodCountForCoolant) / 2)) / 2`
- coolant: `channelCount / rodCountForCoolant * 0.1` capped at 1; cycles are the
  minimum of cold-tank amount, hot-tank space and hull heat; **300 TU per 1 mB
  COOLANT -> 1 mB COOLANT_HOT**; the heat-exchanger trait is 1.0
- `rodCountForCoolant = rodCount + ceil(heatsinks / 4)`
- heat decay: both core and hull `*= 0.999` per tick
- fuel yield: **1,000,000,000** (two BFB rods: **250,000,000**); progress per tick
  is the total output; one fresh rod becomes one hot rod of the same fuel in the
  output slot and `amountLoaded--`
- control rod movement: one unit per tick, snaps when within one unit of target;
  `rodTarget` 100 = fully inserted
- meltdown: strictly `coreHeat > coreHeatCapacity`; power **15** explosion
- assembly limit: **4096** parts

Fuel table (from the already-ported `PwrFuels`, original enum order):

| id | heat | yield | function |
|---|---:|---:|---|
| MEU | 5.0 | 1e9 | log10(x/2500 + 1) * 600 |
| HEU233 | 7.5 | 1e9 | sqrt(x) * 25 |
| HEU235 | 7.5 | 1e9 | sqrt(x) * 22.5 |
| MEN | 7.5 | 1e9 | log10(x/2500 + 1) * 675 |
| HEN237 | 7.5 | 1e9 | sqrt(x) * 27.5 |
| MOX | 7.5 | 1e9 | log10(x/2500 + 1) * 600 |
| MEP | 7.5 | 1e9 | log10(x/2500 + 1) * 675 |
| HEP239 | 10.0 | 1e9 | sqrt(x) * 22.5 |
| HEP241 | 10.0 | 1e9 | sqrt(x) * 25 |
| MEA | 7.5 | 1e9 | log10(x/2500 + 1) * 750 |
| HEA242 | 10.0 | 1e9 | sqrt(x) * 25 |
| HES326 | 12.5 | 1e9 | sqrt(x) * 27.5 |
| HES327 | 12.5 | 1e9 | sqrt(x) * 30 |
| BFB_AM_MIX | 2.5 | 250e6 | sqrt(x) * 15 |
| BFB_PU241 | 2.5 | 250e6 | sqrt(x) * 15 |

## GUI and menu

`PwrMenu` keeps the original `ContainerPWR` coordinates: fuel (53, 5), take-only
output (89, 32), fluid identifier (8, 59), player inventory (8, 106) and hotbar
(8, 164), 39 slots in total. Shift-click sends machine slots to the player,
identifiers to slot 2 and everything else to slot 0. The control-rod field sends
`100 - level`; the menu button id is `1000 + level` and the server clamps the
target to 0..100.

`PwrScreen` is the 176 x 188 `gui_pwr.png` layout: 33 x 14 progress bar at
(54, 33), 52 x 2 control-rod bar at (53, 54), heat-gauge needles at (124, 40)
and (160, 40), warning overlay at (147, 0), fuel display at (89, 5), tanks at
(8, 5) and (26, 5), rod field at (57, 63) and the click hotspot at (88, 58).
The display name is `container.hbm.pwr`; the original foreground drew only
`container.inventory`, so the title is not drawn.

All reactor values travel through a 56-entry `ContainerData`; 64-bit values are
split into five 15-bit words because the vanilla data packet writes shorts.

## Language fragments

`merge/pwr/lang_<code>.json` for `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`,
`pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`. Each has 22 keys: the container
title, eleven block names (`block.hbm.pwr_*`, including the hidden `pwr_block`)
and ten original descriptions. Values come from the matching 1.7.10 `.lang`
when present, otherwise from `en_US`; the `$` line separator is preserved and
the original `5%%` in the heatsink description is normalised to the displayed
`5%`. The original source has no `container.pwr*` key, so
`container.hbm.pwr` is the port key requested by the task and its value is the
locale's `tile.pwr_controller.name` (en_US “PWR Controller” when the locale has
no controller name).

## Deviations and omissions

- **COOLANT / COOLANT_HOT added.** The 1.7.10 PWR default loop is
  `Fluids.COOLANT -> COOLANT_HOT` (300 TU / 1 mB), not CO2 or water. Those two
  types were missing from the port, so they are appended with the original
  values; without them the original loop could not run. `WATER` keeps its
  original lack of a PWR efficiency, so it is still rejected exactly like the
  original. CO2 is the ZIRNOX medium, not a PWR one.
- **No pressure field.** The original PWR has no pressure value; pressure is a
  ZIRNOX concept. The PWR port therefore has none.
- **Corium omitted.** On meltdown the original restores the fuel cells and sets
  `corium_block` metadata 5 at each rod. Corium is not ported, so the controller
  is destroyed, the rods are restored and the original power-15 explosion is
  created; the corium placement is documented here instead of invented.
- **No steam output.** The original PWR output is hot coolant. The task text
  mentions water/steam/CO2, but the 1.7.10 controller source uses the
  COOLANT/COOLANT_HOT pair; that is what was transferred.
- **Not ported hooks:** OpenComputers component/callbacks, redstone-over-radio
  value/function list, `SatelliteRayScan` reports, the geiger audio loop,
  `ItemPWRPrinter` and its packet piggyback, the fluid-identifier selection GUI
  and the `AuxParticle` red marker packet. Assembly errors are shown as an action
  bar message instead of the marker particle.
- **CT renderer:** the original connected-texture `pwr_block` renderer is
  replaced with static cube models (`pwr_block` and `pwr_casing_port`).
- **Port machinery:** the original `TilePort`/`PortDef` FIFO is replaced by
  direct shell proxies (`PwrShellEntity` implements `IFluidProxy` and a
  `WorldlyContainer` that delegates to the controller for port cells). The
  controller still stores the original port coordinate list in NBT.
- **Fluid identifier slot:** the original `isItemValidForSlot` returned true
  only for slot 0, although the container routed identifiers to slot 2. The port
  lets slot 2 accept identifiers so the documented shift-click path works.
- **Controller drops:** the original controller loses its inventory when broken;
  the port also does not drop the three slots on break.
- **NBT:** `unloadDelay` is not saved, matching the original `writeToNBT`.
- **Meltdown test:** the game test checks the exact `> capacity` threshold and
  the base capacity. The power-15 explosion itself is implemented but not fired
  in the test suite, to avoid destroying neighbouring test structures.
- **Meltdown/explosion** uses `Level.ExplosionInteraction.TNT` as the closest
  1.20 equivalent of `newExplosion(..., true, true)`.
- **Existing test:** `PwrFuelGameTests.skippedPwrFuelRecipesStayAbsent` asserted
  that the `pwr_fuel` block did not exist yet; it now asserts the block exists,
  because this slice registers it. The recipe-skip assertions are unchanged.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `557 tests are now running!`, `All 557 required tests passed :)`,
`BUILD SUCCESSFUL in 1m 11s`. The tail is saved in
`merge/pwr/TEST_OUTPUT.txt`. The ten new tests cover block properties; full
assembly and dismantling; the three rejection paths; Flux/heat and depletion;
control-rod reactivity; the coolant cycle; the meltdown threshold; NBT; and the
menu slots/buttons/data.
