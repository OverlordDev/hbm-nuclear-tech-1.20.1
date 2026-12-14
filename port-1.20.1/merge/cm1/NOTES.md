# Custom machine component blocks (cm1)

Package: `com.hbm.port.block.cm` (`port-1.20.1/src/main/java/com/hbm/port/block/cm`).
Original sources: `blocks/machine/BlockCM.java`, `BlockCMGlass.java`, `BlockCMPort.java`, `BlockCMFlux.java`,
`BlockCMHeat.java`, `BlockPillar.java`; `blocks/BlockEnumMulti.java`, `BlockMulti.java`, `BlockBase.java`,
`BlockEnums.java`; `ModBlocks.java` lines 1979-1986 and `register` lines 3356-3363;
`tileentity/TileEntityProxyCombo.java`, `TileEntityProxyBase.java`; `tileentity/machine/TileEntityCustomMachine.java`
and `config/CustomMachineConfigJSON.java` (reference only, core not ported); `main/CraftingManager.java`
lines 1040-1060; `inventory/OreDictManager.java`, `inventory/material/Mats.java`; the ten `assets/hbm/lang/*.lang`.

## Files

New Java in `port-1.20.1/src/main/java/com/hbm/port/block/cm`:

|File|Lines|Content|
|---|---:|---|
|`CustomMachineRegistration.java`|122|block/item/block-entity DeferredRegisters, 26 block+item ids, `CM_PORT_ENTITY`, `CM_TEST_CORE`, `CM_TEST_CORE_ENTITY`, guarded `register(IEventBus)`, `FMLConstructModEvent` subscriber, `FUNCTIONAL_BLOCKS` creative entries|
|`CmTankBlock.java`|36|port of `BlockCMGlass` (non-occluding cube, `skipRendering` between all tank variants)|
|`CmPortBlock.java`|30|port of `BlockCMPort` (`BaseEntityBlock`, `RenderShape.MODEL`, creates `CmPortEntity`)|
|`CmPortEntity.java`|111|port of `TileEntityProxyCombo().inventory().power().fluid()` and its `TileEntityProxyBase` link/NBT|
|`CmTestCore.java`|98|test scaffolding core block entity (`IEnergyReceiver`, `IFluidStandardReceiver`, item handler capability); not an original block|
|`CustomMachineGameTests.java`|516|13 game tests|

Helper: `port-1.20.1/build_cm1_assets.py` (211 lines) copies and hash-checks the 28 textures and generates the
26 blockstates, 26 block models, 26 item models, 26 loot tables, `cm1_mineable.json`, the ten lang fragments and
the 22 recipes. Full run log: `port-1.20.1/cm1_test_run.log`.

Resources added: `assets/hbm/blockstates/cm_*.json` (26), `assets/hbm/models/block/cm_*.json` (26),
`assets/hbm/models/item/cm_*.json` (26), `assets/hbm/textures/block/cm_*.png` (28 byte-identical originals),
`data/hbm/loot_tables/blocks/cm_*.json` (26), `data/hbm/tags/blocks/cm1_mineable.json` (26 values),
`data/hbm/recipes/cm1/*.json` (22), `merge/cm1/lang_<code>.json` (10 x 26 keys).

Edited existing file: `data/minecraft/tags/blocks/mineable/pickaxe.json` gains one reference line
`#hbm:cm1_mineable` after `#hbm:crate2_mineable`. Not edited: `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, original sources, unrelated tests. Nothing committed.

## Original registrations and enums

`ModBlocks.java` 1979-1986 register all eight with `Material.iron`, `setHardness(5.0F)`, `setResistance(10.0F)`,
`MainRegistry.machineTab`, no `setLightLevel`, no `setStepSound`, no harvest-level call, no tooltip/beacon/container.

|Enum|Constants in metadata order|Used by|
|---|---|---|
|`BlockEnums.EnumCMMaterials`|`STEEL` 0, `ALLOY` 1, `DESH` 2, `TCALLOY` 3|`cm_block`, `cm_sheet`, `cm_tank`, `cm_port`|
|`BlockEnums.EnumCMEngines`|`STANDARD` 0, `DESH` 1, `BISMUTH` 2|`cm_engine`|
|`BlockEnums.EnumCMCircuit`|`ALUMINIUM` 0, `COPPER` 1, `RED_COPPER` 2, `GOLD` 3, `SCHRABIDIUM` 4|`cm_circuit`|

`BlockEnumMulti` (`multiName=true`, `multiTexture=true`) names each icon `<textureName>_<enum lower case>` and
each item `<base>.<enum lower case>.name`; `BlockMulti.damageDropped(meta)` returns the metadata so every variant
drops itself. `BlockCM` only overrides `registerBlockIcons` to build that icon array. Metadata 0 of every family
keeps the original unsuffixed block id; the other metadata values append the lower-case enum name because 1.20.1
has no item metadata subtypes (same convention as `mass_storage`/`rad_absorber`).

## Per-block table (26 block/item ids)

Common to all 26: hardness 5.0, resistance property 10.0 (effective `getExplosionResistance` 10.0), light emission 0,
sound `SoundType.STONE` (legacy default; the registration never calls `setStepSound`), `requiresCorrectToolForDrops`,
pickaxe in `#hbm:cm1_mineable` (referenced by `minecraft:mineable/pickaxe`), normal drop is one matching item
(loot table `survives_explosion` only, like the original `damageDropped` self-drop), creative tab
`FUNCTIONAL_BLOCKS` (port equivalent of the machines tab), no GUI, no container, no recipe beyond the table below.

|Original id (meta)|Port id|Original class|Port class|Texture (all faces unless noted)|Shape / occlusion|Tile entity|
|---|---|---|---|---|---|---|
|`cm_block` (0 STEEL)|`cm_block`|`BlockCM`|`Block`|`cm_block_steel`|full cube, opaque|none|
|`cm_block` (1 ALLOY)|`cm_block_alloy`|`BlockCM`|`Block`|`cm_block_alloy`|full cube, opaque|none|
|`cm_block` (2 DESH)|`cm_block_desh`|`BlockCM`|`Block`|`cm_block_desh`|full cube, opaque|none|
|`cm_block` (3 TCALLOY)|`cm_block_tcalloy`|`BlockCM`|`Block`|`cm_block_tcalloy`|full cube, opaque|none|
|`cm_sheet` (0 STEEL)|`cm_sheet`|`BlockCM`|`Block`|`cm_sheet_steel`|full cube, opaque|none|
|`cm_sheet` (1 ALLOY)|`cm_sheet_alloy`|`BlockCM`|`Block`|`cm_sheet_alloy`|full cube, opaque|none|
|`cm_sheet` (2 DESH)|`cm_sheet_desh`|`BlockCM`|`Block`|`cm_sheet_desh`|full cube, opaque|none|
|`cm_sheet` (3 TCALLOY)|`cm_sheet_tcalloy`|`BlockCM`|`Block`|`cm_sheet_tcalloy`|full cube, opaque|none|
|`cm_engine` (0 STANDARD)|`cm_engine`|`BlockCM`|`Block`|`cm_engine_standard`|full cube, opaque|none|
|`cm_engine` (1 DESH)|`cm_engine_desh`|`BlockCM`|`Block`|`cm_engine_desh`|full cube, opaque|none|
|`cm_engine` (2 BISMUTH)|`cm_engine_bismuth`|`BlockCM`|`Block`|`cm_engine_bismuth`|full cube, opaque|none|
|`cm_tank` (0 STEEL)|`cm_tank`|`BlockCMGlass`|`CmTankBlock`|`cm_tank_steel`|full cube shape+collision, `canOcclude=false`, lightBlock 0, skylight passes, `getShadeBrightness` 1.0, cutout model, hides faces only against another tank variant|none|
|`cm_tank` (1 ALLOY)|`cm_tank_alloy`|`BlockCMGlass`|`CmTankBlock`|`cm_tank_alloy`|same|none|
|`cm_tank` (2 DESH)|`cm_tank_desh`|`BlockCMGlass`|`CmTankBlock`|`cm_tank_desh`|same|none|
|`cm_tank` (3 TCALLOY)|`cm_tank_tcalloy`|`BlockCMGlass`|`CmTankBlock`|`cm_tank_tcalloy`|same|none|
|`cm_circuit` (0 ALUMINIUM)|`cm_circuit`|`BlockCM`|`Block`|`cm_circuit_aluminium`|full cube, opaque|none|
|`cm_circuit` (1 COPPER)|`cm_circuit_copper`|`BlockCM`|`Block`|`cm_circuit_copper`|full cube, opaque|none|
|`cm_circuit` (2 RED_COPPER)|`cm_circuit_red_copper`|`BlockCM`|`Block`|`cm_circuit_red_copper`|full cube, opaque|none|
|`cm_circuit` (3 GOLD)|`cm_circuit_gold`|`BlockCM`|`Block`|`cm_circuit_gold`|full cube, opaque|none|
|`cm_circuit` (4 SCHRABIDIUM)|`cm_circuit_schrabidium`|`BlockCM`|`Block`|`cm_circuit_schrabidium`|full cube, opaque|none|
|`cm_port` (0 STEEL)|`cm_port`|`BlockCMPort`|`CmPortBlock`|`cm_port_steel`|full cube, opaque|`CmPortEntity`|
|`cm_port` (1 ALLOY)|`cm_port_alloy`|`BlockCMPort`|`CmPortBlock`|`cm_port_alloy`|full cube, opaque|`CmPortEntity`|
|`cm_port` (2 DESH)|`cm_port_desh`|`BlockCMPort`|`CmPortBlock`|`cm_port_desh`|full cube, opaque|`CmPortEntity`|
|`cm_port` (3 TCALLOY)|`cm_port_tcalloy`|`BlockCMPort`|`CmPortBlock`|`cm_port_tcalloy`|full cube, opaque|`CmPortEntity`|
|`cm_flux`|-|`BlockCMFlux` (`BlockPillar`)|`Block`|end (`up`/`down`) `cm_flux_top`, sides `cm_flux_side`|full cube, opaque|none|
|`cm_heat`|-|`BlockCMHeat` (`BlockPillar`)|`Block`|end (`up`/`down`) `cm_heat_top`, sides `cm_heat_side`|full cube, opaque|none|

`BlockPillar.getIcon` returns `iconTop` for side 1 and side 0 and `blockIcon` otherwise; `setBlockTextureName`
filled `textureAlt` with the side name, so the port uses `minecraft:block/cube_column` with `end` = top texture
and `side` = side texture (byte-identical PNGs).

## Linkage, flux, heat, tank and NBT facts

Only `cm_port` has a tile entity. `cm_flux`, `cm_heat`, all four `cm_tank` variants and the casing/sheet/engine/circuit
blocks are plain blocks: **no tile entity, no flux/heat capacity, no transfer rate, no priority, no stored NBT, no
tank capacity and no fluid handler exist in the original for any of them**. Nothing of that kind was invented in
the port; the game tests assert the absence.

### `cm_port` (`TileEntityProxyCombo().inventory().power().fluid()`)

- Flags after construction: `inventory=true`, `power=true`, `conductor=false`, `fluid=true`, `moltenMetal=false`,
  `heat=false`.
- `TileEntityProxyBase.getTE()`: if `cachedPosition != null`, look it up (loaded chunk); return it when non-null and
  not a `TileEntityProxyBase`; otherwise clear `cachedPosition` and `markDirty()`. Then it tries
  `BlockDummyable.findCore` and `IProxyController.getCore`; `BlockCMPort` implements neither, so **there is no
  fallback search**: an unlinked port ignores adjacent blocks.
- Core side (`TileEntityCustomMachine.checkStructure`, lines 373-428): every 300 ticks, for each configured
  component it computes the rotated offset from the core metadata, requires block == `comp.block` and metadata in
  `comp.allowedMetas`; if the component tile entity is a `TileEntityProxyBase` it sets
  `proxy.cachedPosition = new BlockPos(coreX, coreY, coreZ)` and `proxy.markDirty()` and appends a `PortDef` for
  `setupAllPorts`. The core itself is added to the port list as well.
- Delegation in `TileEntityProxyCombo`: energy methods (`setPower`/`getPower`/`getMaxPower`/`transferPower`/`canConnect`)
  forward to the core only while `power` is set and the core is an energy receiver/connector; fluid methods
  (`getAllTanks`/`transferFluid`/`getDemand`/`canConnect`) forward while `fluid` is set (`canConnect` returns true
  when the core is not an `IFluidConnectorMK2`); inventory methods forward while `inventory` is set and the core is
  an `ISidedInventory`; heat and crucible methods are inert because those flags are false.
- NBT written by `TileEntityProxyCombo` + `TileEntityProxyBase`: booleans `inv`, `power`, `conductor`, `fluid`,
  `metal`, `heat` always; `hasPos=true`, `pX`, `pY`, `pZ` only while `cachedPosition != null`. Loading uses
  `getBoolean`/`getInt` so missing booleans become false, exactly like the original. The OpenComputers-only
  `ocname` string is not written (no OC integration in the port).
- Port implementation `CmPortEntity`: `cachedPosition` public field, `inventory/power/conductor/fluid/moltenMetal/heat`
  fields, `getCore()` = `getTE()` above (a `CmPortEntity` counts as the rejecting proxy), `getEnergyHandler()` when
  `power` and core is `IEnergyHandler` (`IEnergyProxy`, used by `UniNodespace`), `getFluidCore()` when `fluid` and core
  is `IFluidUser` (`IFluidProxy`, used by `FluidNodespace`), and `getCapability` forwards to the core with
  `ITEM_HANDLER` gated by `inventory`, `ENERGY` by `power`, `FLUID_HANDLER` by `fluid`, and any other capability by
  the OR of all six flags. Block entity type id `hbm:cm_port`, valid for all four port blocks.

### Core-side flux/heat rules (reference only; `custom_machine` core is outside this slice)

- `checkStructure`: when a matched component is `ModBlocks.cm_flux`, it adds the six neighbour positions
  `(x+dx, y+dy, z+dz, facing)` to `fluxPos`; for `cm_heat` it does the same into `heatPos`. The lists are not
  cleared between structure checks in the original, so re-checks append duplicates.
- Flux sampling (every 20 ticks when `structureOK`): for the four horizontal `ForgeDirection` values 2..5, for each
  `fluxPos` it checks the block at `(pos.x+dx, pos.y, pos.z+dz)`; if it is `reactor_research`, `findCore` locates the
  core tile entity and, when it is `TileEntityReactorResearch`, sets `this.flux = reactor.totalFlux`. Otherwise
  `flux` keeps its previous value. No flux is stored in the receiver block.
- Heat pulling (every 20 ticks when `structureOK` and `config.maxHeat > 0`): for each `heatPos` and each horizontal
  direction 2..5 it calls `tryPullHeat(pos.x+dx, pos.y-1, pos.z+dz)` (one block below the horizontal neighbour). If
  that tile is an `IHeatSource`: `diff = source.getHeatStored() - this.heat`; `diff == 0` returns; `diff > 0` calls
  `source.useUpHeat(diff)`, adds `diff` to `this.heat`, then clamps `this.heat` to `config.maxHeat` (the source loses
  the full `diff` even when the core clamps).
- `hasRequiredQuantities`: recipe flux requirement applies only when `config.fluxMode`, heat requirement only when
  `config.maxHeat > 0 && recipe.heat > 0`.
- NBT: `TileEntityCustomMachine.writeToNBT`/`readFromNBT` persist `machineType`, input/output tanks, matcher,
  `cachedIndex` and the base inventory; `flux` and `heat` are only fields serialized into the network buffer
  (`serialize`/`deserialize`), not to disk.
- These rules live in the unported core. Implementing them, the config JSON, GUI or recipes of `custom_machine`
  is outside the eight-block slice; no surrogate storage was added to the component blocks.

### `cm_tank`

`BlockCMGlass` overrides only `isOpaqueCube() = false`, `renderAsNormalBlock() = false` and
`shouldSideBeRendered(world,x,y,z,side)`: false when the neighbour block is the same block instance (all four
metadata values share that instance), otherwise `super`. Bounds/collision stay the full cube. The port maps this to
`noOcclusion()`, full cube shape/collision, `LightBlock 0` + `propagatesSkylightDown` + `getShadeBrightness 1.0`,
`render_type: minecraft:cutout` (textures are 1-bit alpha) and `skipRendering` true against any `CmTankBlock`,
false against every other block. No capacity or fluid handling exists on the block.

## Recipes (CraftingManager 1040-1060, 26 original shaped recipes)

22 recipes added under `data/hbm/recipes/cm1/`:

|Recipe ids|Pattern|Inputs (original ore dict -> port)|Output|
|---|---|---|---|
|`cm_block_steel`|`" I " / "IPI" / " I "`|`ingotSteel` -> `#forge:ingots/steel`; `plateTripleSteel` -> `#forge:plates/cast_steel`|4 `cm_block`|
|`cm_sheet_{steel,alloy,desh,tcalloy}`|`"BB" / "BB"`|`cm_block` variant N|16 `cm_sheet` variant N|
|`cm_tank_{steel,alloy,desh,tcalloy}`|`" B " / "BGB" / " B "`|`cm_block` variant N; `blockGlass` -> `#forge:glass`|4 `cm_tank` variant N|
|`cm_port_{steel,alloy,desh,tcalloy}`|`"P" / "B" / "P"`|`plateIron` -> `#forge:plates/iron`; `cm_block` variant N|1 `cm_port` variant N|
|`cm_engine_standard`, `cm_engine_desh`, `cm_engine_bismuth`|`" I " / "IMI" / " I "`|`#forge:ingots/steel`; `hbm:motor`, `hbm:motor_desh`, `hbm:motor_bismuth`|1 `cm_engine`, `cm_engine_desh`, `cm_engine_bismuth`|
|`cm_circuit_aluminium`, `_copper`, `_red_copper`, `_gold`, `_schrabidium`|`" I " / "IMI" / " I "`|`#forge:ingots/steel`; `hbm:circuit_vacuum_tube` (VACUUM_TUBE), `circuit_analog` (ANALOG), `circuit_basic` (BASIC), `circuit_advanced` (ADVANCED), `circuit_bismoid` (BISMOID)|1 `cm_circuit`, `_copper`, `_red_copper`, `_gold`, `_schrabidium`|
|`cm_heat`|`"PCP" / "PCP" / "PCP"`|`hbm:plate_polymer`; `ingotCopper` -> `#forge:ingots/copper`|1 `cm_heat`|

Skipped (4) because the cast-plate autogen items do not exist in the port (`CastPlateMaterial` has only iron, gold,
titanium, copper, tungsten, aluminium, lead, steel):

- `cm_block` meta 1 (ALLOY/Bronze, 4): needs `ingotAnyBismoidBronze` + `plateTripleAnyBismoidBronze`
  (`plate_cast_bismuth_bronze`, `plate_cast_arsenic_bronze`; `Mats.MAT_BBRONZE`/`MAT_ABRONZE` have `CASTPLATE`).
- `cm_block` meta 2 (DESH, 4): needs `ingot_desh` (exists) + `plateTripleWorkersAlloy` = `plate_cast_desh` (missing).
- `cm_block` meta 3 (TCALLOY, 4): needs `ingotAnyResistantAlloy` (`ingot_tcalloy`/`ingot_cdalloy` exist) +
  `plateTripleAnyResistantAlloy` (`plate_cast_tcalloy`, `plate_cast_cdalloy`; missing).
- `cm_flux` (1): `"NNN" / "ZCZ" / "NNN"`, `Z` = `plateTripleZirconium` = `plate_cast_zirconium` (missing; `MAT_ZIRCONIUM`
  has `CASTPLATE`), `N` = `neutron_reflector`, `C` = `reactor_core`. The two existing ingredients do not make the
  recipe available without its cast zirconium plate, so the whole recipe is omitted rather than invented.

No other original recipe (shredder, assembly, anvil, arc furnace) references these ids.

## Assets, lang and merge

- Textures: all 28 PNGs copied from `src/main/resources/assets/hbm/textures/blocks` and byte-compared (SHA-256
  equal in source tree and in both built jars). Short SHA-256 (first 12 hex):
  `cm_block_steel=8c5eb92992cb`, `cm_block_alloy=484b5f223b27`, `cm_block_desh=9a8af6c13aec`,
  `cm_block_tcalloy=e411c1983c17`, `cm_sheet_steel=6777333e4d81`, `cm_sheet_alloy=693363f2c583`,
  `cm_sheet_desh=d0c1221359bb`, `cm_sheet_tcalloy=53ffef684377`, `cm_engine_standard=8d6b808d04d6`,
  `cm_engine_desh=3ee2eba69618`, `cm_engine_bismuth=885ed1cb0899`, `cm_tank_steel=02145a3995cc`,
  `cm_tank_alloy=838f6e20ad02`, `cm_tank_desh=29cee21abe10`, `cm_tank_tcalloy=4bfbb05630e8`,
  `cm_circuit_aluminium=72e68ed97d7e`, `cm_circuit_copper=b76ee8b71b1e`, `cm_circuit_red_copper=45757eb215ce`,
  `cm_circuit_gold=0c2672599e11`, `cm_circuit_schrabidium=ed62f3b2c850`, `cm_port_steel=68fc21b7a75f`,
  `cm_port_alloy=667a5ad24e00`, `cm_port_desh=07d090fe5a17`, `cm_port_tcalloy=4835fbf0d2d9`,
  `cm_flux_top=8c5eb92992cb`, `cm_flux_side=7c5c8004416f`, `cm_heat_top=563e90a13fe5`, `cm_heat_side=6f443d9c5571`.
- Models: `cube_all` for 24 ids (`render_type: minecraft:cutout` only for the four tanks), `cube_column` with
  `end`/`side` for `cm_flux` and `cm_heat`, item models parent `hbm:block/<id>`, blockstate single `""` variant.
- Loot: one pool, one roll, item `hbm:<id>`, condition `minecraft:survives_explosion`.
- Tag: `data/hbm/tags/blocks/cm1_mineable.json` lists all 26 ids; `#hbm:cm1_mineable` is appended to
  `data/minecraft/tags/blocks/mineable/pickaxe.json` in this worktree as well (the other slices do the same).
- Lang fragments `merge/cm1/lang_<code>.json` (`de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`,
  `uk_ua`, `zh_cn`), 26 keys `block.hbm.<id>`. Values are the original `tile.cm_<family>.<enum>.name` /
  `tile.cm_flux.name` / `tile.cm_heat.name` strings. Fallback to en_US: `de_de` 26/26 (legacy file has no cm keys),
  `fr_fr` 26/26 (no cm keys), `pl_pl` 2/26 (only `cm_flux`, `cm_heat` missing). All other locales are complete and
  use their own strings (including it_IT/pl_PL "Advanced Alloy ..." and uk_UA "(CM)" names).

## Deviations and limits

1. **Metadata -> separate ids.** One block and item per enum value; metadata 0 keeps the original id, the others get
   the lower-case enum suffix (`_alloy`, `_desh`, `_tcalloy`, `_copper`, `_red_copper`, `_gold`, `_schrabidium`,
   `_bismuth`). Item damage subtypes and `ItemBlockBase.getUnlocalizedName` are replaced by per-id `BlockItem`s and
   `block.hbm.<id>` lang keys.
2. **Sound.** The original registrations do not call `setStepSound`, so the legacy `Block` default stone step sound
   is used (`SoundType.STONE`), not metal (unlike crane/utility blocks that set metal explicitly).
3. **Resistance formula.** Port convention is the literal ModBlocks pair `.strength(5.0F, 10.0F)`; the legacy
   `setResistance * 3 / 5` explosion value (6.0) is not reproduced by an override, matching almost all existing
   port blocks (only `glass_quartz` uses an override). Tests assert both property and effective resistance are 10.
4. **Flux/heat/tank.** No tile entity, capacity, rate, priority, NBT or fluid handling is added because the original
   blocks have none; they only serve as markers for the unported core scan. The core-side rules are documented above
   for the future `custom_machine` port. In particular no `cm_flux`/`cm_heat` receiver buffer was invented.
5. **`cm_port`.** `TileEntityProxyCombo` is ported for its `inventory + power + fluid` configuration through the
   port's proxy interfaces (`IEnergyProxy`, `IFluidProxy`) and Forge capabilities. The original `ISidedInventory`,
   `ICrucibleAcceptor`, Redstone-over-Radio, OpenComputers component and EnergyControl hooks have no port
   equivalents and are omitted; the `conductor`/`heat`/`moltenMetal` flags exist in NBT/fields (default false) and
   gate capability forwarding, but there is no separate conductor or heat delegate method in this class. NBT keys
   `inv`, `power`, `conductor`, `fluid`, `metal`, `heat`, `hasPos`, `pX`, `pY`, `pZ` are exact; `ocname` is omitted.
   Port nodespaces resolve the proxy to the core handler, so a linked port subscribes the core once per net (the
   port's standard proxy idiom, also used by the flare/annihilator/blast-furnace part entities).
6. **`cm_tank` light.** The original only overrides `isOpaqueCube`/`renderAsNormalBlock`/`shouldSideBeRendered` and
   never calls `setLightOpacity`; the port maps `isOpaqueCube=false` to `noOcclusion()` + cutout + skylight pass
   (lightBlock 0), consistent with the port's other `isOpaqueCube=false` glass blocks. Client-side rendering
   (cutout look, face culling at chunk build time) was not exercised by the dedicated-server tests; only the
   server-visible `skipRendering`/occlusion/shape state and the model JSON are tested.
7. **Skipped recipes.** Four recipes whose cast-plate autogen item is missing in the port (all four `cm_block`
   variants except steel, and `cm_flux`), listed above.
8. **Test scaffolding.** `cm_test_core` (`CmTestCore`) is port-only test content in the style of
   `fluid_test_provider`/`power_test_receiver`: no item, no loot table, no creative entry, not in any tag, not
   related to any original block.
9. **Creative tab.** Original `MainRegistry.machineTab` has no one-to-one port tab; entries go to
   `CreativeModeTabs.FUNCTIONAL_BLOCKS` like all other port machine slices.

## Verification

`port-1.20.1` with `run/world` deleted, `.\gradlew.bat build runGameTestServer --console=plain`:
**1727 game tests complete, all 1727 required tests passed, BUILD SUCCESSFUL in 6m 46s** (1714 pre-existing plus the
13 new `cm1` tests; no known flake failed in this run). Both built jars contain the 26 blockstates, 26 block models,
26 item models, 26 loot tables, 22 recipes, the tag and 28 PNGs with SHA-256 equal to the originals. See
`TEST_OUTPUT.txt` for the run excerpt. An earlier run failed only the new `cmdropsrequirepickaxe` test because it
assumed the loot table itself filters bare-hand drops; the test was corrected to check
`Player.hasCorrectToolForDrops` (the 1.20.1 harvest gate) plus the pickaxe loot drop, no production behaviour was
changed or weakened.
