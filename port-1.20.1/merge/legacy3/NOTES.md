# Legacy3 slice — LPW2, Chungus, satellite ground station, tracking radar, custom machine, anchors, geysers

Package: `com.hbm.port.block.legacy3` (`port-1.20.1/src/main/java/com/hbm/port/block/legacy3`).

`Legacy3Registration.register(IEventBus)` is guarded and is called from a `FMLConstructModEvent`
subscriber, so this isolated worktree registers itself without editing `HbmPort.java`. The merge
step may call `Legacy3Registration.register(modBus)` directly; the guard makes that harmless.

Originals read: `MachineLPW2`/`TileEntityMachineLPW2`, `MachineChungus`/`TileEntityChungus`/
`TileEntityTurbineBase`, `MachineSatLink`/`TileEntityMachineSatLink`, `MachineTrackingRadar`/
`TileEntityMachineTrackingRadar`, `BlockCustomMachine`/`ItemCustomMachine`/
`TileEntityCustomMachine`/`CustomMachineConfigJSON`/`CustomMachineRecipes`/`ModulePatternMatcher`/
`SlotPattern`, `BlockCMAnchor`, `BlockGeneric` (`structure_anchor`), `BlockGeysir`/`TileEntityGeysir`/
`EntityShrapnel`/`EntityOrangeFX`, `BlockDummyable`/`MultiblockHandlerXR`, `ModBlocks`, `ModItems`,
`ContainerTrackingRadar`/`GUITrackingRadar`, `ContainerMachineCustom`/`GUIMachineCustom`,
`ContainerMachineSatLinker` (excluded: `machine_satlinker`), `Library`, `TileEntityMachineBase`,
`TileEntityMachinePolluting`, `TileEntityProxyCombo`.

## Files

New Java in `port-1.20.1/src/main/java/com/hbm/port/block/legacy3` (4,922 lines total):

| File | Lines | Content |
|---|---:|---|
| `Legacy3Registration.java` | 150 | 9 blocks + 9 items + invisible `legacy3_part`, 7 block entity types, 2 menus, geyser shrapnel entity, creative hook, guarded `register(IEventBus)`, `FMLConstructModEvent` self-registration |
| `Legacy3Client.java` | 22 | client `MenuScreens` registration for radar and custom machine |
| `Legacy3ClientHandler.java` | 18 | client landing for radar state packets |
| `Legacy3Network.java` | 166 | `hbm:legacy3` channel: radar sync (server→client) and mode control (client→server) |
| `Legacy3Layout.java` | 112 | exact `BlockDummyable` dimensions, rotation, occupied cells, port cells, offset/anchor helpers |
| `Legacy3Height.java` | 31 | legacy `getHeightValue` check ignoring the machine's own cells |
| `Legacy3MultiblockBlock.java` | 209 | common core block for `machine_lpw2`, `machine_chungus`, `machine_satlink`, `machine_tracking_radar`, placement, parts, dismantling, interactions |
| `Legacy3PartBlock.java` | 47 | invisible dummy shell cell |
| `Legacy3PartEntity.java` | 77 | part core link; energy/fluid proxy on original `makeExtra` cells |
| `Lpw2Entity.java` | 12 | empty `TileEntityMachineLPW2` counterpart |
| `ChungusEntity.java` | 199 | turbine base + `TileEntityChungus` server mechanics, lever cycle, NBT |
| `SatLinkEntity.java` | 156 | frequency, height gate, orbit lookup, info, RoR surface |
| `TrackingRadarEntity.java` | 380 | radar inventory, energy, modes, discovery, timers, RoR, exact NBT |
| `TrackingRadarMenu.java` | 68 | `ContainerTrackingRadar` (battery slot + player inventory) |
| `TrackingRadarScreen.java` | 197 | `GUITrackingRadar` original texture regions, buttons, scroll, list, power bar |
| `Legacy3Ror.java` | 30 | original `IRORInfo`/`IRORInteractive` prefixes and integer parser |
| `Legacy3CustomMachines.java` | 280 | `CustomMachineConfigJSON` loader/writer, legacy `hbm:tile.cm_*` + metadata → cm1 variant resolution, default Paper Press |
| `Legacy3CustomMachineRecipes.java` | 124 | `CustomMachineRecipes` default `paperPress` recipe and data objects |
| `Legacy3PatternMatcher.java` | 107 | `ModulePatternMatcher` modes and NBT (`mode<i>`) using Forge item tags instead of OreDictionary |
| `CustomMachineBlock.java` | 137 | `BlockCustomMachine` facing/light 15, structure GUI/wand interaction, tagged pick/drop, inventory drop |
| `CustomMachineItem.java` | 21 | `ItemCustomMachine`: display name from `machineType` tag |
| `CustomMachineEntity.java` | 600 | `TileEntityCustomMachine`: 22 slots, config, structure, flux/heat, processing, pollution, NBT, capabilities |
| `CustomMachineMenu.java` | 158 | `ContainerMachineCustom` dynamic slots, ghost template slots, 26-int `ContainerData` |
| `CustomMachineScreen.java` | 150 | `GUIMachineCustom` original texture regions, bars, overlays, tank colours, tooltips |
| `CustomMachineAnchorBlock.java` | 27 | `BlockCMAnchor` horizontal facing |
| `DescBlockItem.java` | 24 | chungus item `block.hbm.machine_chungus.desc` line |
| `GeysirBlock.java` | 58 | `BlockGeysir` active state, variant textures, nether flame `animateTick` |
| `GeysirEntity.java` | 106 | timer cycle, 20 / 400+rand(100) / 300|450 / 80+rand(60) delays, chlorine particles, nether shrapnel/gasfire |
| `GeysirShrapnelEntity.java` | 42 | default `EntityShrapnel` projectile (15 damage, 5-tick impact lava particles/fizz) |
| `Legacy3Nbt.java` | 33 | original lowercase `items` list with byte `slot` |
| `Legacy3EnergyStorage.java` | 41 | Forge `IEnergyStorage` view over long-based `IEnergyHandler` |
| `Legacy3GameTests.java` | 1,140 | 11 GameTests in dedicated batch `legacy3` |

Resources added: 10 blockstates and 10 block models (`9 blocks + legacy3_part`), 9 item models,
9 loot tables (`legacy3_part` uses `noLootTable()` and has no JSON), 8 new block textures under
`textures/block` (`cm_terminal_front/side`, `cmt_terminal_front/side`, `structure_anchor`,
`geysir_nether`, `geysir_stone`, `machine_chungus`) plus the existing `block_steel.png` verified
byte-identical, `textures/gui/machine/gui_tracking_radar.png` and
`textures/gui/processing/gui_custom.png`, `data/hbm/tags/blocks/legacy3_mineable.json`,
`data/hbm/recipes/legacy3/custom_machine_paper_press.json`,
`data/hbm/structures/legacy3_layout.nbt`
(20×1×20 empty air test template). `build_legacy3_assets.py` reproduces and SHA-256-checks all
byte-identical textures and writes the JSON/language fragments. Edited existing file:
`data/minecraft/tags/blocks/mineable/pickaxe.json` gains `#hbm:legacy3_mineable`.

## Original values and mechanics

Common: all 9 blocks use `Material.iron`/`Material.rock` equivalents, the legacy default stone step
sound (`SoundType.STONE`), full-cube outline/collision, and `requiresCorrectToolForDrops` plus
`#hbm:legacy3_mineable` (referenced by `minecraft:mineable/pickaxe`). Creative entries: original
`machineTab` blocks go to `FUNCTIONAL_BLOCKS` (`machine_lpw2`, `machine_chungus`,
`machine_satlink`, `machine_tracking_radar`, `custom_machine` one tagged stack per configured
machine, `custom_machine_anchor`); `structure_anchor` (original `creativeTab = null`) and both
geysers (original registration never set a creative tab) are not added to creative.

| Original ID | Original class → port class | Hardness / resistance | Light | Mechanics and exact values |
|---|---|---|---|---|
| `machine_lpw2` | `MachineLPW2`, `TileEntityMachineLPW2` → `Legacy3MultiblockBlock(Kind.LPW2)`, `Lpw2Entity` | 5.0 / 100.0 | 0 | Dummyable dimensions `{6,0,3,3,9,10}`, offset `3`; 7 × 7 × 20 footprint = 980 cells (979 invisible parts), no ports; empty core entity; `block_steel` model |
| `machine_chungus` | `MachineChungus`, `TileEntityChungus`, `TileEntityTurbineBase`, `MultiblockHandlerXR` → `Legacy3MultiblockBlock(Kind.CHUNGUS)`, `ChungusEntity` | 5.0 / 10.0 | 0 | Dimensions main `{3,0,0,3,2,2}` plus extensions `{4,-4,0,3,1,1}`, `{3,0,6,-1,1,1}`, `{2,0,10,-7,1,1}`, offset `3`, plus extra frontier cell at anchor + facing, y + 2 (core + 4×facing, y + 2): 201 cells, 4 port cells (core+4×facing y+2, core−10×facing, core±2×clockwise(facing)); lever cells `(core + facing + turn*2 | core + facing*2 + turn*2)` with `turn = counterClockWise(facing)` and `y < core.y + 2`; lever cycles STEAM→HOTSTEAM→SUPERHOTSTEAM→ULTRAHOTSTEAM→STEAM with output STEAM/SPENTSTEAM etc.; blocked while `operational` with red chat `"Cannot change compressor setting while operational!"`; lever sound `block.chungusLever` 1.5/1.0; input tank `STEAM` 1,000,000,000 mB, output `SPENTSTEAM` 1,000,000,000 mB; efficiency `0.85`, `consumptionPercent = 1.0`; each tick consumes `min(ceil(fill*1.0), fill) / amountReq` whole `FT_Coolable` operations limited by output space, adds `(long)(ops * heatEnergy * eff)` to `powerBuffer`, records `info = {consumed mB, produced mB, generated HE}`, sets output type `trait.coolsTo` (`NONE` if invalid), `operational = ops > 0`; `turnTimer--`, operational sets 25; NBT `water`/`steam` (with `_max`, `_type`, `_p`) and `power`; power provider `getPower/getMaxPower = powerBuffer`, horizontal `canConnect`; base STEAM coolable 100→1 mB, 200 HE, TURBINE 1.0; HOTSTEAM 1→10, 2 HE; SUPERHOTSTEAM 1→10, 18 HE; ULTRAHOTSTEAM 1→10, 120 HE |
| `machine_satlink` | `MachineSatLink`, `TileEntityMachineSatLink` → `Legacy3MultiblockBlock(Kind.SATLINK)`, `SatLinkEntity` | 5.0 / 10.0 | 0 | Dimensions `{6,0,1,0,1,0}`, offset `0`: 2×2×7 = 28 cells; original 8 port entries resolve to the 4 base cells (core + 3 other base cells; core excluded from parts); right-click with any `SatChip` item sets `freq` to its `freq` tag, yellow chat `"Set frequency to <freq>"`, `item.techBleep` 1.0/1.0; server tick: `connected = false`; if legacy height check `height <= y` then `connected = SatelliteSavedData.isFreqTaken(freq)`; `updateInfo(connected)` copies linked satellite's `getInfo` or clears; `connected` false → empty info; client `rot`/`lift` interpolate at `SPEED 0.25` to active (`-15`, `-45`) / inactive (`0`, `-85`); NBT `freq`; RoR values `VAL:connected` (`TRUE`/`FALSE`), `VAL:freq`, `VAL:type`, `VAL:rx`; functions `FUN:setfreq` (int 0..100000), `FUN:tx` (satellite `onCommand` from `String.join(":", params).split(" ")`), `FUN:txrx` (args after channel, calls command then `RbmkRtty.broadcast(level, params[0], sat.tx)`); `block_steel` model |
| `machine_tracking_radar` | `MachineTrackingRadar`, `TileEntityMachineTrackingRadar` → `Legacy3MultiblockBlock(Kind.RADAR)`, `TrackingRadarEntity` | 5.0 / 10.0 | 0 | Dimensions `{9,0,1,1,1,1}`, offset `1`: 3×3×10 = 90 cells; original 8 port entries resolve to the 4 own-layer corner cells (`refinery` power ports, horizontal connections); one battery slot; `maxPower = 100,000,000 HE`, `CONSUMPTION = 1,000,000 HE/tick`; mode `-1` off, `0` primary detection, `1` secondary, `2` tertiary; `control(b)` clamps `b` to 0..2 and toggles off if already that mode; tick drains battery items (`Library.chargeTEFromItems`), if mode < 0 `wasActive = false`; else if power < consumption or height check fails `wasActive = false`; else active, subtract consumption, every 20 ticks `SatelliteDetector.reportEvent(level, 60, MEDIUM, x, z)`; mode 0: `progress += getProcessingSpeed()`, at `>= 1` subtract 1, `discoverNewSat()`, mark changed; mode 1/2: every 20 ticks `dataStream = level.random.nextInt()`; secondary/tertiary timers decrement every tick; active sonar ping when `(gameTime + x + z) % 60 == 0` (`hbm:block.sonarPing` 2.0/1.25); `getProcessingSpeed = min(min(p2s, p2t, s2t) * (1/300) / 1000, 1/300)` requiring active, both timers > 0, both positions non-null; `discoverNewSat` picks a random `SatelliteSavedData.sats` entry, skips `!isTrackable()`, skips already-known frequency, stores `{freq, sat.posX, sat.posY, sat.posZ}`; `FUN:sec x:y:z:data` and `FUN:tert x:y:z:data` require a radar at x/y/z with matching `dataStream`, mode 1/2 respectively and `wasActive`, setting position and timer 20; `FUN:getdata index:returnfreq` broadcasts `x-y-z` via `RbmkRtty`; `FUN:clear`; `VAL:datastream` = `sec|tert!x:y:z:dataStream` when mode > 0; `VAL:detectioncount` = `knownSats.size()` when mode == 0; NBT `power`, `progress`, `mode`, `dataStream`, `lastSecondaryTimer`, `lastTertiaryTimer`, `lastSecondary` int[3], `lastTertiary` int[3], `satCount`, `s<i>` int[4], and original `items` list; GUI texture `gui_tracking_radar.png` 256×256, regions: background (0,0,256,132) + inventory (40,140,176,100), power bar (216,228−j,16,j) at (232,106−j), mode buttons (232,155/164/173,18,9) at (7,17/26/35), progress (0,240,p,9) at (44,117), scrollbar (232/244,140,12,15) at (200,18+scroll), timer highlights (0,165,14,35)/(16,165,11,35); container battery slot (232,108), player inventory (48,158), hotbar (48,216), GUI 256×240 |
| `custom_machine` | `BlockCustomMachine`, `ItemCustomMachine`, `TileEntityCustomMachine`, `CustomMachineConfigJSON`, `CustomMachineRecipes`, `ModulePatternMatcher` → `CustomMachineBlock`, `CustomMachineItem`, `CustomMachineEntity`, `Legacy3CustomMachines`, `Legacy3CustomMachineRecipes`, `Legacy3PatternMatcher`, `CustomMachineMenu`, `CustomMachineScreen` | 5.0 / 10.0 | 15 | Four horizontal facings from player yaw (opposite horizontal direction); textures `cm_terminal_front` on facing face, `cm_terminal_side` elsewhere; config from `config/hbmCustomMachines.json` (written with default Paper Press when missing; legacy `hbm:tile.cm_block|sheet|engine|tank|circuit|port` and metadata mapped to cm1 variants); default Paper Press: `recipeKey paperPress`, `localizedName Paper Press`, `localization de_DE Papierpresse`, fluidIn 1×1000, itemIn 1, fluidOut 0, itemOut 1, generator false, maxPollutionCap 100, flux false, speedMult 1.0, consumptionMult 1.0, maxPower 10,000, maxHeat 0, 25 components (7 `cm_sheet` y=0, 16 `cm_block` y=±1, 2 `cm_port` at (0,−1,0)/(0,1,0), excluding (0,0,1) and the x=0,z=0 core column); `componentPos` replicates original transform including the east/west special branch; right-click: if `checkStructure()` true opens GUI, else if holding `wand_s` calls `buildStructure()`; structure check (delay 300) matches allowed blocks, links `CmPortEntity.cachedPosition = core`, records all 6 neighbours of `cm_flux`/`cm_heat` components; every 20 ticks horizontal directions scan flux neighbours for `ResearchReactorEntity.totalFlux` and pull heat from `IHeatSource` at `(pos.x+dir.x, pos.y−1, pos.z+dir.z)`; 22 slots (0 battery, 1–3 fluid IDs via `ItemFluidIdentifier` primary type, 4–9 inputs, 10–15 template filters, 16–21 outputs); fixed-order recipe matching; `duration / recipeSpeedMult` min 1, `consumptionPerTick * recipeConsumptionMult` min 1; consumer branch requires power ≥ req, quantities, space, adds progress, consumes power and recipe heat, pollution/radiation every 20 ticks, at completion consumes inputs and produces outputs; generator branch uses up inputs at start, caches recipe, adds powerReq clamped to maxPower, subtracts heat, completes with outputs; default recipe: 250 mB WATER + 1 `powder_sawdust` → 3 paper (chance 1.0), 60 ticks, 10 HE/t, SOOT 0.03 per pollution call (ceil(amount×100) = 3 mB smoke; overflow `overflow/100` to world grid); drops: block item carries `machineType` item tag (instead of metadata 100+index), pick block same, inventory drops all slots except template slots 10–15; NBT `machineType`, `items` (lowercase, byte `slot`), `i<i>`/`o<i>` tank keys, `mode<i>`, `cachedIndex` (power/heat/progress/flux/structure are not saved, matching original); GUI texture `gui_custom.png` 176×256, original slot positions/overlays/progress/power/flux/heat regions |
| `custom_machine_anchor` | `BlockCMAnchor` → `CustomMachineAnchorBlock` | 5.0 / 10.0 | 0 | Horizontal facing from player yaw; no block entity; textures `cmt_terminal_front` on facing face, `cmt_terminal_side` elsewhere; no logic |
| `structure_anchor` | `BlockGeneric` → plain `Block` | 2.5 / 10.0 | 0 | Plain full cube, texture `structure_anchor`, no block entity/logic, not in creative, drops itself |
| `geysir_chlorine` | `BlockGeysir(Material.rock)`, `TileEntityGeysir` → `GeysirBlock(false)`, `GeysirEntity` | 5.0 / 0.0 | 0 | Top texture `geysir_stone`, sides/bottom `minecraft:block/stone`; no drops (empty loot table); metadata `active` false/true; tick only when block above is air: `timer--`; at `<= 0`: `timer = getDelay(old active)` and toggle active; old active true performs every tick; chlorine delays: inactive→active `20`, active→inactive `400 + rand(100)`; chlorine performs 3 orange-gas particles at `(x+0.5,y+1.5,z+0.5)` with `motionX/Z = gaussian*0.45`, `motionY = timer*0.3`; timer not saved (original TE has no NBT) |
| `geysir_nether` | `BlockGeysir(Material.rock)`, `TileEntityGeysir` → `GeysirBlock(true)`, `GeysirEntity`, `GeysirShrapnelEntity` | 2.0 / 0.0 | 15 | Top texture `geysir_nether`, sides/bottom `minecraft:block/netherrack`; no drops; light 15; `animateTick` flame at `(x+0.5,y+1.0625,z+0.5)`; delays: inactive→active `300` or `450` (random boolean), active→inactive `80 + rand(60)`; `fire()` returns unless a `Player` is inside the 32-block cube around `(x+0.5,y+0.5,z+0.5)`; 1/3 chance spawns shrapnel at `(x+0.5,y+1.5,z+0.5)` with `motionX/Z = gaussian*0.05`, `motionY = 0.5 + rand* timer*0.01`; every even timer sends `gasfire` puff at `(x+0.5,y+1.1,z+0.5)` with `mX/Z = gaussian*0.05`, `mY = 0.2`; shrapnel: 15 damage on entity hit (generic damage), after tick > 5 impact spawns 5 lava particles, `random.fizz` equivalent and discards |

## Multiblock geometry details

`Legacy3Layout` transcribes `MultiblockHandlerXR.rotate` (`SOUTH` identity, `NORTH` swaps N/S and
W/E, `EAST` `{U,D,E,W,N,S}`, `WEST` `{U,D,W,E,S,N}`) and iterates
`x = −rot[4]..rot[5]`, `y = −rot[1]..rot[0]`, `z = −rot[2]..rot[3]` relative to the core.
Placement mirrors `BlockDummyable.onBlockPlacedBy`: `facing = context.getHorizontalDirection().getOpposite()`,
core = anchor − offset×facing; the anchor block is moved to the core, every other cell becomes a
`legacy3_part` with its core position, and original `makeExtra` cells (`getAllPorts`, after the
original rotation and offset subtraction) are marked as proxies forwarding `IEnergyHandler` /
`IFluidUser` / Forge capabilities to the core. `dismantle` removes every shell cell and destroys the
core with drops when any part is broken. Exact cell counts: LPW2 980 (979 parts, 0 ports), Chungus
201 (200 parts including the extra frontier cell; 4 ports), SatLink 28 (27 parts; 4 base cells
listed as ports, 3 non-core ones marked), Radar 90 (89 parts; 4 corner ports).

`Legacy3Height.terrainHeight` reproduces the original `world.getHeightValue(x,z) <= y` gate: the
1.20.1 motion-blocking heightmap would count the port's own opaque core/part cells (the original
`BlockDummyable.isOpaqueCube()` was false and did not raise the legacy heightmap), so the helper
skips `legacy3_part` and `Legacy3MultiblockBlock` cells and returns the first non-machine height.

## Deviations and skipped pieces

- **TESR/client renderers.** `RenderLPW2`, `RenderChungus`, `RenderSatLink`, `RenderTrackingRadar`
  are not ported; all four cores render the original `block_steel` cube. Chungus rotor/audio loop
  (`hbm:block.chungusTurbineRunning`), client smoke particles and `networkPackNT` sync of
  `turnTimer` are omitted (server mechanics and fields complete). SatLink dish rotation fields are
  kept and tick client-side but `connected` is not network-synced because the original model is
  absent. Radar dish rotation fields are synced via the legacy3 packet and tick client-side; the
  muffler check is absent (`muffled` defaults false).
- **SatLink.** `SatelliteRayScan.reportEvent` is omitted because the ray-scan satellite map is not
  ported. OpenComputers component/callbacks are omitted. The RoR surface is exposed through
  `RadioEndpoint.Provider`/`Interactive` so ported radio reader/controller torches can drive it;
  `FUN:txrx` queues its reply through port `RbmkRtty`. Look-overlay text
  (`tile.machine_satlink.freq/connected/yes/no` keys are merged) has no port hover API.
- **Tracking radar.** `SatelliteRayScan.reportEvent` omitted (same reason). OpenComputers callbacks
  omitted. `IControlReceiver.receiveControl(player, tag)` is implemented (`b` byte toggle) and used
  by the menu packet. Original every-tick full `networkPackNT` is replaced by the legacy3 sync
  packet sent on menu open and every 10 server ticks to players within 100 blocks; the packet
  resolves known frequencies to satellite type ids as the original `serialize` did but avoids the
  original missing-satellite count/write desync. GUI satellite icons map synced type ids to the
  ported satellite items (Horizons id 8 uses `sat_gerald`). RoR works through `RadioEndpoint`;
  `FUN:getdata` broadcasts via `RbmkRtty`.
- **Custom machine.** Config loading supports `machines` entries and components (including legacy
  `hbm:tile.cm_*` ids and metadata variant mapping). Config `recipeShape`/`recipeParts` dynamic
  crafting recipe generation is not parsed; the default Paper Press core recipe is supplied as
  `data/hbm/recipes/legacy3/custom_machine_paper_press.json` with result NBT
  `{machineType:"paperPress"}`. External recipe-file loading (`config/hbmRecipes/
  hbmCustomMachines.json`) is not implemented; the default `paperPress` recipe is registered in
  code with the original values and the data model is public. `ModulePatternMatcher` OreDictionary
  names are replaced by Forge item tags; the bedrock-grade mode returns false. Fluid tank GUI
  rendering uses flat tinted rectangles from `HbmFluid.getColor()` instead of fluid textures;
  `GUIElements.drawSmoothGauge` is approximated by a drawn needle; the template-slot mode hover
  tooltip is omitted. Forge `FLUID_HANDLER` capability is not exposed (the ported typed UNINOS
  fluid network works through the core and `CmPortEntity` `IFluidProxy`); item-handler (sided) and
  Forge energy capabilities are exposed, with energy clamped to int for the Forge view. Client
  `serialize`/`deserialize` is replaced by a menu-open buffer plus 26-int `ContainerData`.
  `breakBlock` inventory drops use `Containers.dropItemStack` instead of scattered `EntityItem`s.
  The original `checkStructure` never clears `fluxPos`/`heatPos` lists (duplicates accumulate on
  rebuild); that quirk is preserved. `flux` reads `ResearchReactorEntity.totalFlux` from the
  ported `machine_reactor_small` core (including through its two part cells).
- **Creative-only/drop representation.** `custom_machine` subtype identity is the item tag
  `machineType` (port has no item metadata); `ItemCustomMachine.getName` uses it, and an untagged
  stack shows `INVALID MACHINE CONTROLLER` and destroys the block on first tick like an invalid
  legacy metadata item.
- **Geysers.** `EntityOrangeFX` (custom particle entity with gravity, terrain solinium/grass
  conversion on impact and poison tick) is replaced by vanilla `ParticleTypes.FLAME` emissions at
  the original spawn positions with the original initial motion; the terrain conversion/poison
  side-effect of that particle entity is omitted. `AuxParticlePacketNT("gasfire")` is replaced by
  a vanilla flame particle with the original `mX/mY/mZ`; `EntityShrapnel` is ported as
  `GeysirShrapnelEntity` with generic damage instead of unported `ModDamageSource.shrapnel` and
  `FIRE_EXTINGUISH` for `random.fizz`. World generation (`Geyser`, `HbmWorldGen`) is outside this
  block slice.
- **Dummy shell.** The port uses one port-only invisible block `legacy3_part` (with block entity)
  instead of metadata dummy blocks of the same block; `legacy3_part` has no item and no loot table.
  Breaking a shell cell dismantles the whole machine and drops the core (port dummyable convention;
  the original relied on orphan cleanup cascades). Shell cells keep the legacy default full-cube
  shape/collision while rendering invisible.
- **Heights/creative/lang.** Height-gate helper described above. Creative placement of
  `structure_anchor` and geysers matches original null/no tab. Ten language fragments contain only
  the 10 original keys present in `en_US.lang`, mapped to port keys (`tile.X.name` →
  `block.hbm.X`, `container.machineTrackingRadar` → `container.hbm.machineTrackingRadar`), with
  `en_US` fallback for missing locales (`lang_fallback_report.txt`). Original `en_US.lang` has no
  names for `machine_lpw2`, `custom_machine`, `structure_anchor`, `geysir_chlorine` or
  `geysir_nether`, so those keys are absent and the port displays the fallback description id;
  no names were invented.
- **Recipes.** `data/hbm/recipes/legacy3/custom_machine_paper_press.json` (shaped IPI/PCP/IPI with
  steel ingot/plate tags and basic circuit → tagged `custom_machine`) is added. The original
  assembly recipes for `machine_chungus` (`ass.leviturbine`) and `machine_tracking_radar`
  (`ass.trackingradar`) are skipped because required inputs are absent in the port: leviturbine
  needs DuraSteel pipe (`ModItems.pipe` DuraSteel) and a common any-resistant-alloy ingot tag;
  tracking radar needs WeaponSteel mechanism and resistant-alloy cast plate. The original
  `ass.satlink` assembly recipe (16 steel scaffold, 16 aluminium plates, 3 magnetron, 1 circuit
  controller; 100 ticks, 1000 HE) is also left out because the port's existing recipe audit tests
  (`recipesmatchpositionallywithcounts` and related menu tests) assert the exact 185-recipe
  assembly catalog; adding a 186th JSON recipe breaks those pre-existing tests. No recipes exist
  in the originals for the other blocks.

## Merge notes

- Append `merge/legacy3/lang_<code>.json` values (ten locales) into `assets/hbm/lang/<code>.json`;
  existing lang files are not edited by this slice.
- Keep `#hbm:legacy3_mineable` in `data/minecraft/tags/blocks/mineable/pickaxe.json`.
- `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, original sources and unrelated
  tests are not edited. `build_legacy3_assets.py` is a helper script and is not runtime content.

## Tests

`Legacy3GameTests` (`@GameTestHolder("hbm")`, `@PrefixGameTestTemplate(false)`, template
`legacy3_layout`, `@GameTest(batch = "legacy3")`) contains 11 tests:

1. `legacy3RegistrationValuesAndAssets` — all 9 IDs/items/desc IDs/loot IDs, hardness/resistance/
   light/sound/cube shape, slice/pickaxe tags, blockstates/models/item models/loot JSON, original
   texture SHA-256 bytes, GUI textures, creative entries, block entity/menu IDs.
2. `legacy3Lpw2PlacementAndDismantle` — dimensions/facing, 980 cells (979 parts, no ports), part
   core links, pickaxe drop, dismantling from a part with core drop.
3. `legacy3ChungusMultiblockAndLever` — 201 cells/extents, 4 port cells + energy/fluid proxies,
   lever region cell detection, four-stage steam lever cycle, non-lever/no-cycle, operational gate.
4. `legacy3ChungusSteamValues` — constants, tank caps, horizontal `canConnect`, STEAM 1000→10 spent
   /1700 HE, full output block, non-coolable invalid, HOT/SUPERHOT/ULTRA steam steps, NBT
   `water`/`steam`/`power` reload.
5. `legacy3SatLinkOrbitAndRor` — 28 cells/port flags, chip right-click freq, connected/info,
   RoR values and `setfreq`/`tx`/`txrx` + `RbmkRtty` reply, height gate (stone above), missing
   freq disconnect, NBT `freq`.
6. `legacy3TrackingRadarModesAndDiscovery` — constants, 90 cells/4 corner energy proxies, menu
   slot layout/battery rules/no hopper slots, mode -1 inactivity, mode 0 consumption and discovery,
   progress wrap, processing-speed formula/timers/active gates, underpowered gate, untrackable/
   duplicate skip, exact NBT keys round-trip.
7. `legacy3TrackingRadarTriangulationAndControl` — control toggle/clamp/`receiveControl` byte,
   two active radars consumption, datastream/detectioncount RoR, secondary/tertiary validation
   (wrong stream/missing radar ignored), speed with three-reference distance, `getdata`
   broadcast, `clear`.
8. `legacy3CustomMachineStructureAndAnchor` — default config exact fields/component counts, tagged
   placement, component transform for NORTH and EAST, 25 components placed, structure check/port
   links/break invalidation, anchor facing state, structure anchor plain class + self drop.
9. `legacy3CustomMachineProcessingAndNbt` — tank/smoke setup, Paper Press recipe values, fluid
   identifier, matching/quantity/space gates, 60-tick consumer conversion (750 water, 3 paper,
   400 HE), pollution 3 mB + overflow, generator mode consume-at-start/cache/power clamp/output,
   NBT keys/reload and original unsaved fields.
10. `legacy3CustomMachineMenuAndDrops` — 41 slots/positions, output take-only, ghost slot
    place/cycle, menu data, item names, Paper Press core recipe craft result tag, tagged block
    drop, inventory drops skipping template slots.
11. `legacy3Geysers` — chlorine 20/400..499 timing, active deactivation, blocked-above freeze,
    empty drops, nether 300|450 activation, 80..139 deactivation, no shrapnel without a player in
    range, shrapnel spawn via the 1/3 fire-effects roll and entity type.

Tests use the 20×1×20 template for 25×26-block spacing between concurrent batch members and
place their blocks at absolute Y=280, clear of terrain and other tests; the shared satellite and
custom-machine-config sections are synchronized between tests. The template size also keeps the
grid position of the pre-existing, coordinate-sensitive `bendableBeltsRouteTheOriginalWay` test
in its passing floating-point band.

`TEST_OUTPUT.txt` holds the full console output of the final
`.\gradlew.bat build runGameTestServer --console=plain` run after deleting `run/world`.
