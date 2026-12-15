# Wands, Guide and Lighting Beams

Port of `book_guide` (`Guide` block + `ItemGuideBook`), the six structure/logic wand blocks
(`wand_air`, `wand_jigsaw`, `wand_logic`, `wand_loot`, `wand_structure`, `wand_tandem`) with the
`ItemWand`/`ItemWandS` tools, and `floodlight`, `floodlight_beam`, `spotlight_beam`.
All port Java code is in `com.hbm.port.block.wands` (new package). `WandsRegistration.register(IEventBus)`
is guarded and called from `FMLConstructModEvent` through `@Mod.EventBusSubscriber`; `HbmPort.java`
is not edited. Source values come from `ModBlocks.java` lines 309-312, 1124-1125, 1220-1226,
1493-1496, 2157, 2373-2380, 2639-2644, 3443-3444, 3527-3533; `ModItems.java` lines 2007, 3713-3715,
4282, 6299-6303, 6367; and the original class/tile files listed below.

## Per-block/item table

H/R are the values passed to `ModBlocks` (`setHardness` / `setResistance`); the port convention copies
them literally into Forge `strength(H, R)`. Legacy `setResistance(r)` stored `3r` and
`getExplosionResistance()` divided by 5 (effective `0.6r`); `setHardness(h)` alone gives effective
resistance `h`; `setBlockUnbreakable()` is hardness `-1` with default resistance `10`. No port block
adds an explosion-resistance override. Every block keeps the original default stone step sound
(none of the originals call `setStepSound`). All ten blocks have a matching `BlockItem`; all block
item stacks are 64. All ten have loot tables, blockstates, block models and item models.

| Registry ID | Original class -> port class | H / R | Requires tool | Light | Block entity / key values | Drops |
|---|---|---|---:|---:|---|---|
| `book_guide` | `Guide` -> `GuideBlock` | 5 / 10 | pickaxe | 0 | none; 4 horizontal `facing` states | self |
| `wand_air` | `BlockWand(Blocks.air)` -> `WandAirBlock` | 5 / 10 | no | 0 | none; hitbox `1..15/16`, empty collision | none |
| `wand_jigsaw` | `BlockWandJigsaw` -> `WandJigsawBlock` / `WandJigsawEntity` | -1 / 10 | pickaxe | 0 | `WAND_JIGSAW_ENTITY`; 6-direction `facing` | none |
| `wand_logic` | `BlockWandLogic` -> `WandLogicBlock` / `WandLogicEntity` | -1 / 10 | pickaxe | 0 | `WAND_LOGIC_ENTITY`; `rotation` 0..3 | none |
| `wand_loot` | `BlockWandLoot` -> `WandLootBlock` / `WandLootEntity` | -1 / 10 | pickaxe | 0 | `WAND_LOOT_ENTITY`; `rotation` 0..3 | none |
| `wand_structure` | `BlockWandStructure` -> `WandStructureBlock` / `WandStructureEntity` | -1 / 10 | pickaxe | 0 | `WAND_STRUCTURE_ENTITY`; `load` false=save, true=load | none |
| `wand_tandem` | `BlockWandTandem` -> `WandTandemBlock` / `WandTandemEntity` | -1 / 10 | pickaxe | 0 | `WAND_TANDEM_ENTITY`; 6-direction `facing` | none |
| `floodlight` | `Floodlight` -> `FloodlightBlock` / `FloodlightEntity` | 5 / 10 | pickaxe | 0 | `FLOODLIGHT_ENTITY`; `facing` (6) + `horizontal` boolean (original meta 6/7) | self |
| `floodlight_beam` | `FloodlightBeam` -> `FloodlightBeamBlock` / `FloodlightBeamEntity` | -1 / 1,000,000 | no | 15 | `FLOODLIGHT_BEAM_ENTITY`; air-like, empty shape, invisible render | none |
| `spotlight_beam` | `SpotlightBeam` -> `SpotlightBeamBlock` / `SpotlightBeamEntity` | -1 / 1,000,000 | no | 15 | `SPOTLIGHT_BEAM_ENTITY`; `color` 0..2; air-like, empty shape, invisible render | none |

Extra pure items registered by this slice (the tools the wand blocks interact with):

| Registry ID | Original class -> port class | Stack | Values / behaviour |
|---|---|---:|---|
| `guide_book` | `ItemGuideBook` -> `GuideBookItem` (+ client `GuideBookScreen`) | 1 | Original item `book_guide`; NBT `BookType` 0 TEST / 1 RBMK / 2 HADRON / 3 STARTER; creative RBMK+STARTER only; recipes `book+potato -> 1`, `book+iron_ingot -> 3`; right-click opens the guide screen |
| `wand_k` | `ItemWand` -> `ConstructionWandItem` | 1 | Creative-only; right-click set two corners, second fills inclusive box; sneak-use block saves block + state, sneak-use air clears to air; `wand_air` fills air cells only |
| `wand_s` | `ItemWandS` -> `StructureWandItem` | 1 | Creative-only; two right-clicks configure and place `wand_structure` at `(minX, minY-1, minZ)` with `sizeX/Y/Z`; sneak-use block toggles blacklist pair, sneak-use air clears blacklist |

## `book_guide` (Guide)

- **Block** (`GuideBlock`): hardness 5, resistance 10, stone sound, pickaxe tool. Placement yaw maps
  to `north/east/south/west` exactly as original metadata 2/5/3/4 (`Direction.fromYRot(yaw).getOpposite()`).
  Face icons follow original metadata tables: north `north=left,south=right,west=front,east=back`;
  south `north=right,south=left,west=back,east=front`; east `north=front,south=back,west=right,east=left`;
  west `north=back,south=front,west=left,east=right`; `down=guide_bottom`, `up=guide_top`. The item model
  uses the original unplaced meta 0 icon mapping, which equals the south table. Right-click without
  sneak opens `https://nucleartech.wiki/wiki/Main_Page` on the client and returns PASS on the server
  exactly like original `world.isRemote` handling; sneaking does nothing. Drops one of itself.
- **Recipe**: `"IBI","LBL","IBI"` -> 1; `B=minecraft:book`, `I=#forge:dyes/black` (legacy
  `dyeBlack`), `L=#forge:dyes/blue` (legacy `dyeBlue`).
- **Item** (`GuideBookItem`, ID `guide_book`): max stack 1; `onItemRightClick` opens the book screen on
  the client only. All four `BookType`s and page data are ported verbatim (TEST 7 pages scale 2.0,
  RBMK 16 pages scale 1.5, HADRON 9 pages scale 1.5, STARTER 18 pages scale 1.5; exact titles, text
  keys, scales, offsets, widths, images, colors including STARTER page 12 `0xfece00`, RBMK page 5
  `.scale` lang override, `getType(i)=values()[abs(i)%4]`). Creative stacks are RBMK and STARTER
  (original damage 1 and 3; HADRON damage 2 excluded). Tooltip prints the cover title lines joined
  by spaces. `GuideBookScreen` ports the cover/page/arrow/click/scale/word-wrap logic of
  `GUIScreenGuide`; all 32 original `textures/gui/book/*.png` are copied byte-for-byte. The starter
  page images `mask_piss`, `template_folder`, `stamp_iron_flat`, `ingot_polymer`, `ingot_desh`,
  `solid_fuel_presto_triplet`, `assembly_template` exist in `textures/item` (assembly_template copied);
  `chemistry_template.png` and `canister_gasoline.png` do not exist in the original 1.7.10 assets
  either, so those two original paths are remapped to `textures/item` and remain missing as before.

## `wand_air` and the construction wand (`wand_k`)

- `WandAirBlock`: `Material.glass`, no explicit setters -> Block defaults hardness 5 / resistance 10,
  no tool requirement, stone sound. Bounds `0.0625..0.9375` (1/16..15/16), no collision, no
  occlusion, `skipRendering` hides shared faces between adjacent `wand_air` (original
  `shouldSideBeRendered: block != this`). Inner+outer render pass is represented by the inset cube
  model. Drops nothing (`getItemDropped` null; empty loot table).
- `ConstructionWandItem`: original NBT keys `x`, `y`, `z`, `block` (raw registry int id), `meta`
  (always 0 on modern items; an additional `state` BlockStateTag preserves the full clicked state,
  the modern equivalent of legacy metadata 0..15). Sneak-use block saves block id + state; sneak-use
  air sets `block=0`, `meta=0` and removes `state`. Non-sneak first use sets the corner; second use
  resets `x/y/z` to 0 and fills the inclusive min..max box on the server with the saved block/state;
  if saved block is `wand_air`, only positions whose state `isAir()` are replaced. Client-side chat
  messages match original text. Creative-only stack size 1.

## `wand_structure` and the structure wand (`wand_s`)

- `WandStructureBlock`: original metal save/load block. `load=false` (default/save) uses
  `wand_structure_save`, `load=true` uses `wand_structure_load`. `WandStructureItem` gives
  `block.hbm.wand_structure.save` / `.load` names via `BlockStateTag {load:"true"}`. Right-click
  without sneak with a non-structure `BlockItem` toggles `Pair<Block,0>` in the TE blacklist
  (`isStructureBlock(block, true)` so `wand_air` counts as structure and is ignored); otherwise the
  click is consumed (original opened `GuiStructureSave`/`GuiStructureLoad`). Sneak returns PASS so
  `ItemWandS` can run. Drops nothing.
- `WandStructureEntity`: `MAX_SAVE_VOLUME = 8*1024*1024`; `name=""`, `sizeX/Y/Z=1`; blacklist
  `Set<Block,Integer>`; NBT keys `name`, `sizeX`, `sizeY`, `sizeZ`, `blocks` (int[] raw registry ids),
  `metas` (int[]). Update tag/packet implemented; no periodic tick packet.
- `StructureWandItem`: keys `x`, `y`, `z`; `blocks` is now a string `ListTag` of registry names and
  `metas` int[] (legacy int[] block ids replaced because numeric ids cannot persist in 1.20.1).
  Second right-click places `wand_structure` at `minX=min(x,px)`, `minY=min(y,py)-1`,
  `minZ=min(z,pz)` with `sizeX=|x-px|+1`, `sizeY=|y-py|+1`, `sizeZ=|z-pz|+1` and copies the wand
  blacklist into the TE. Sneak-use block toggles that block in `blocks/metas`; sneak-use air clears
  both. Tooltip lines and colors match original; stack size 1.

## `wand_jigsaw` and `wand_tandem`

- Both extend the metal debug placeholder family. `FACING` (6 dirs) is placed with
  `BlockPistonBase.determineOrientation` ported as `WandUtil.pistonOrientation` (near-player vertical
  check `y+1.82`, otherwise `Direction.fromYRot(yaw).getOpposite()`), with rotate/mirror. Face
  textures follow the original `getIcon` rule: facing face = front texture, opposite = `_back`,
  up/down = `_top`, west/east when facing up/down = `_top`, otherwise `_side`. The original
  `IBlockSideRotation` per-face UV rotation for side faces was not reproduced (plain face UVs; see
  deviations). Drops nothing.
- `wand_jigsaw` TE defaults: `pool,name,target="default"`, `replaceBlock=air`, `replaceMeta=0`,
  `selectionPriority=placementPriority=0`, `isRollable=true`. NBT keys exactly `direction`,
  `selection`, `placement`, `pool`, `name`, `target`, `block` (registry name string), `meta`, `roll`.
  `receiveControl(tag)` reads the full config NBT. Right-click with a `BlockItem` (not sneaking):
  `wand_air` converts to air; accepted if not a structure block -> stores `replaceBlock` and
  `replaceMeta=0`; holding `wand_s` returns PASS; otherwise the click is consumed (GUI skipped).
- `wand_tandem` TE defaults same config fields plus `isArmed=false` and `structureName=""` (string
  stand-in for the absent `SpawnCondition`); NBT keys `direction`, `isArmed`, `structure` (only when
  armed), `pool`, `target`, `block`, `meta`, `roll`. Paper copy mode (`static copyMode`) writes/reads
  only `pool,target,block,meta,roll` and omits `direction/isArmed/structure`, exactly like
  `writeToNBT/readFromNBT` with `copyMode=true`; first click on paper writes a new tag, further
  clicks restore the block config from paper without touching armed data. Right-click block
  selection mirrors jigsaw; `wand_s` returns PASS; GUI skipped. `tryGenerate()` returns at the
  original `structure == null` guard because the port has no `NBTStructure`/`JigsawPool` system.
- Both TE tick methods sync every 20 ticks via `sendBlockUpdated` instead of original
  `networkPackNT` every tick.

## `wand_logic`

- `WandLogicBlock`: `rotation` 0..3 = original metadata permutation `[3,2,0,1]` for yaw quadrants
  0..3; top/bottom textures use `wand_logic_top` with face rotation `meta*90` and
  `topToBottom(meta)*90`. `setPlacedBy` stores `placedRotation` = SOUTH/WEST/NORTH/EAST 3D ids
  `3/4/2/5` for yaw quadrants 0/1/2/3. Right-click with a solid `BlockItem` (non-sneak, block != this,
  `defaultBlockState().isSolidRender`) sets `disguise` and `disguiseMeta=0` (approximating
  `renderAsNormalBlock()` and `stack.getItemDamage() & 15`). Tools:
  SCREWDRIVER cycles `LogicBlockActions.getActionNames()`, DEFUSER cycles
  `LogicBlockConditions.getConditionNames()`, HAND_DRILL cycles
  `LogicBlockInteractions.getInteractionNames()`; non-sneak index+1, sneak index-1, clamped to list;
  other tools false. `BombBlock.explode` sets `triggerReplace=true`, returns `TRIGGERED`.
- `WandLogicEntity`: defaults `actionID="FODDER_WAVE"`, `conditionID="PLAYER_CUBE_5"`,
  `interactionID=null`, `disguise=null`, `disguiseMeta=0`, `placedRotation=0`. On tick with
  `triggerReplace`, replaces with `logic_block` (or `logic_block_invis` when disguise is null),
  recreates the TE through `EntityBlock` if missing, and copies `actionID`, `conditionID`,
  `interactionID`, `direction` (`Direction.from3DDataValue(placedRotation)` for 0..5, else null =
  legacy UNKNOWN), `disguise`, `disguiseMeta`. NBT keys `triggerReplace`, `actionID`, `conditionID`,
  optional `interactionID`, `rotation`, optional `disguise` registry name + `disguiseMeta`.
  `getSettings()` keys match original; `pasteSettings` keeps the original literal bug where
  `placedRotation = nbt.getInt("disguiseMeta")`. Drops nothing.

## `wand_loot`

- `WandLootBlock`: same `rotation` 0..3 placement permutation and top/bottom face rotations as logic.
  `setPlacedBy` stores `placedRotation = player.getYRot()` float. Right-click with a lootable block:
  `deco_loot`, or any `EntityBlock` whose `newBlockEntity(BlockPos.ZERO, defaultState)` is a
  `Container`; stores `replaceBlock`, `replaceMeta=0`, and resets `poolName` to the first valid name
  for the new target when the old name is not valid. Tools: SCREWDRIVER min++ / sneak min--
  (clamped 0, max=max(min,max)); HAND_DRILL max++ / sneak max-- (clamped 0, min=min(min,max)); DEFUSER
  cycles pool names of the current target (sneak backwards, clamp). `explode` sets
  `triggerReplace=true`, returns `TRIGGERED`. Drops nothing.
- `WandLootEntity`: defaults `replaceBlock=deco_loot`, `replaceMeta=0`, `poolName="LOOT_BOOKLET"`,
  `minItems=0`, `maxItems=1`, `placedRotation=0`, `lockMod=0`, `lockCode=0`, `cheesable=true`,
  `triggerReplace=false`. NBT keys `block` (registry name, unknown/missing -> `deco_loot`), `meta`,
  `min`, `max`, `pool`, `rot`, `lockCode`, `lockMod`, `cheesable`, `trigger`. `getSettings` /
  `pasteSettings` keys `replaceBlock` (raw registry int id), `replaceMeta`, `minItems`, `maxItems`,
  `poolName`, `lockCode`, `lockMod`, `cheesable` match original. Replacement sets the target block's
  default state with flags 2, recreates the BE through `EntityBlock` if absent, then rotates it with
  a `FakePlayer` profile `839eb18c-50bc-400c-8291-9383f09763e7` / `[NTM]` (yaw `placedRotation`,
  pitch 0) calling `setPlacedBy` exactly like original lines 317-333. Original `ItemPool` contents
  and `LootGenerator.applyLoot` are absent in the port, so no loot items are inserted; `ItemLock` /
  `TileEntityLockableBase` are also absent, so lock fields persist but no lock is applied. Pool name
  lists are the original static names: 14 `LootGenerator` names in original order, and 50
  `ItemPool` pool names (all original `new ItemPool(...)` names including
  `TEMPORARY_GLUNCH_BEYOND_BLACK_ROOM_ITEM_POOL`, declaration order; original `HashMap.keySet()`
  iteration order is not reproduced).

## `floodlight`, `floodlight_beam`, `spotlight_beam`

- `FloodlightBlock`: hardness 5, resistance 10, stone sound, pickaxe tool. State `facing` (6) = placed
  clicked face (original metadata 0..5); `horizontal` boolean represents original metadata +6/7 for
  floor/ceiling mounts. `setAngle` is verbatim: yaw quadrant `i = floor(yaw*4/360+0.5)&3`, pitch
  `rotation = player.rotationPitch`; for facing DOWN/UP if `i==0||i==2` and updateMeta, sets
  `horizontal=true`; UP flips `180-rotation` when `i==0||i==1`; DOWN flips when `i==0||i==3`;
  `tile.rotation = -Math.round(rotation/5F)*5F`; if on, `destroyLights()`; called on placement
  (`updateMeta=true`) and by screwdriver (`updateMeta=false`). No redstone reaction. Drops self.
- `FloodlightEntity`: `MAX_POWER=5_000`, `power` long, `delay` int, `isOn` boolean, `rotation` float,
  `lightPos[15]`. Power enters through the port's `IEnergyReceiver` network subscription; `canConnect`
  is true only on the side opposite `facing`, matching original `PortDef.make(x,y,z, opposite facing)`.
  Tick: if `delay>0` decrement and return; if `power>=100` consume 100, turn on and `castLights()`
  when off, otherwise on `gameTime%5==0` cast `abs((gameTime/5) % 15)`; if `power<100` and on, turn
  off, set `delay=60`, destroy all 15 lights. Ray geometry ports `getVariation` exactly:
  `angles[0]=((index/3-2)*7.5°)*π/180`, `angles[1]=((index%3-1)*15°)*π/180` (index 7 is straight,
  index 3/6 etc. spread); initial direction `(1,0,0)` rotated around Z by
  `rotation/180*π + angles[0]` (with `rotation=180-rotation` for meta 1/7/6), then around Y by +90°
  for meta 6/7/2, -90° for meta 3, 180° for meta 4, then `angles[1]`; 63-step march from block centre
  checking `state.getLightBlock(level,pos) >= 15` (modern mapping of legacy `lightOpacity >= 127`);
  returns previous cell `i-1` if `i>1`, else null. `castLight`: removes previous beam only if its
  `TileEntityFloodlightBeam.cache == this`; places `floodlight_beam` when the target block is exactly
  `Blocks.AIR`, calls `setSource(this, newPos.x, newPos.y, newPos.z, index)` (literal original call,
  including passing the beam position), records `lightPos[index]`; if target already is
  `floodlight_beam`, records it without replacing. `destroyLights()` removes beam blocks at all
  `lightPos` without clearing the array. NBT `rotation` (float), `power` (long), `isOn` (boolean);
  update tag/packet implemented.
- **Floodlight render/model**: `models/block/floodlight.json` is a `forge:obj` model using a copy of
  original `models/blocks/floodlight.obj` transformed by `+0.5` in X/Z into block coordinates
  (`models/lighting/floodlight.obj`, `floodlight.mtl`), texture `floodlight.png` copied byte-for-byte
  from original `textures/models/machines/floodlight.png`. Blockstate has 12 variants (6 facings x
  horizontal false/true) with static approximate x/y rotations (up 0/0, down 180/0, north 90/180,
  south 90/0, west 90/90, east 90/270). The original dynamic TESR (head pitch `rotation`, on/off lamp
  texture/fullbright and item -30° pose) is not ported; static model only.
- **Recipe**: `"CSC","TST","G G"` -> 2; `C=circuit_capacitor`, `S=plate_steel`, `T=coil_tungsten`,
  `G=#forge:glass_panes`.
- `FloodlightBeamBlock` / `FloodlightBeamEntity`: `BlockBeamBase` values -> air-like, replaceable,
  no collision/occlusion, empty shape, `RenderShape.INVISIBLE`, light 15, hardness -1, resistance
  1,000,000, stone sound, no drops. BE fields `sourceX/Y/Z` int, `index` int and transient
  `FloodlightEntity cache`; NBT keys `sourceX`, `sourceY`, `sourceZ`, `index`. Tick every 5 game
  ticks (`gameTime%5==0`): when `cache==null` and source chunk loaded, looks up
  `FloodlightEntity` at `sourceX/Y/Z` (cache) or removes self; removes self when
  `cache.isRemoved() || !cache.isOn || index invalid || lightPos[index] != pos || sourceY == 0`.
  `setSource(floodlight,x,y,z,i)` stores cache and fields verbatim.
- `SpotlightBeamBlock` / `SpotlightBeamEntity`: same beam base plus `color` 0..2 (original
  `META_YELLOW=0`, `META_GREEN=1`, `META_BLUE=2`); blockstate has 3 color variants, all empty model.
  BE stores `metadata` int under NBT `meta` (original `TileEntityData`). Direction bits are
  `1 << Direction.ordinal()` (down 1, up 2, north 4, south 8, west 16, east 32). Static API:
  `flag`, `getDirections(level,pos)` / `getDirections(metadata)`, `setDirection` (returns 0 when the
  beam TE is absent, otherwise new metadata), `applyDirection`, `propagateBeam(level,origin,dir,
  distance,color)` (decrements distance before each cell, requires `state.isAir()` which includes
  beam blocks because of `.air()`, places beam with `clamp(color,0,2)` if not a beam, ORs the
  incoming direction bit, stops if 0), `unpropagateBeam` (clears bit, removes block at 0, continues),
  `backPropagate` (walks back to a `BeamSource`, repropagates with `source.getBeamLength()` and the
  beam's color, stops on non-beam/non-source). `onRemove` (server, replaced by a different block)
  unpropagates every stored direction; `neighborChanged` ignores beam neighbors and back-propagates
  every stored direction with the state color. `BeamSource` (`int getBeamLength()`) is the port of
  `ISpotlight`. The existing lighting1 `TritiumLamp`/`Spotlight` classes were deliberately not edited;
  see deviations.

## Assets, lang, tag

- 10 blockstates, 30 block models, 13 item models, 10 loot tables, 4 recipe JSONs
  (`book_guide.json`, `floodlight.json`, `guide_book_rbmk.json`, `guide_book_starter.json`).
- 22 block textures + 32 `gui/book` PNGs + 4 item PNGs (`book_guide`, `wand`, `wand_s`,
  `assembly_template`) were copied byte-for-byte (SHA-256 compared at copy time; sizes asserted in
  `WandsGameTests`). `models/lighting/floodlight.obj` is the coordinate-transformed copy of original
  `models/blocks/floodlight.obj`; `floodlight.mtl` is new boilerplate (`newmtl fixture`, map_Kd
  `hbm:block/floodlight`) matching the port's OBJ loader convention.
- `data/hbm/tags/blocks/wands1_mineable.json`: `replace=false`, 7 pickaxe blocks (`book_guide`,
  `floodlight`, `wand_jigsaw`, `wand_logic`, `wand_loot`, `wand_structure`, `wand_tandem`). Include
  `#hbm:wands1_mineable` in `minecraft:mineable/pickaxe` at merge; until then the pickaxe-required
  blocks need the normal pickaxe tag for harvest speed/drops.
- Ten lang fragments `merge/wands1/lang_<code>.json` (`de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`,
  `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`). Each contains the 14 name keys and the 92 `book.*`
  page keys from `en_US.lang` (locale text where present, en_US fallback where missing; `$` converted
  to `\n`). Missing name locales use original en_US text; `en_US` itself has no name for
  `wand_tandem`, `floodlight_beam`, `spotlight_beam` (original `pt_BR` has debug names for the first
  two: `Varinha Tandem (DEBUG)`, `Feixe de Holofote (DEBUG)`; none anywhere for `spotlight_beam`).
  Port fallback strings are `Tandem Wand (DEBUG)`, `Floodlight Beam (DEBUG)`, `Spotlight Beam (DEBUG)`.

## Deviations and skipped pieces

1. **Guide book item ID**: original registered block and item both as `book_guide` in separate 1.7.10
   registries. In 1.20.1 the block's BlockItem owns `hbm:book_guide`, so `ItemGuideBook` is registered
   as `hbm:guide_book` (name key `item.hbm.guide_book`, creative tab `TOOLS_AND_UTILITIES`). Original
   tabs (`nukeTab`, `blockTab`, `consumableTab`) do not exist; `book_guide` and `floodlight` block
   items are added to `FUNCTIONAL_BLOCKS`, `wand_k`, `wand_s` and the two guide books to
   `TOOLS_AND_UTILITIES`; hidden/debug wand blocks and beams are not added to creative tabs like
   original creativeTab-less blocks.
2. **Resistance convention**: literal `ModBlocks` arguments are passed to `strength`; legacy
   `setResistance * 3 / 5` effective explosion values are not reproduced by overrides (same as other
   port slices).
3. **Wand tooling**: `ItemWand` (`wand_k`) and `ItemWandS` (`wand_s`) are ported as items with the
   original stack size 1, full3D replaced by handheld item models, textures copied. `ItemWandD`
   (`wand_d`, Debug Wand) is skipped: its only action calls `StructureManager.crane.build`, and the
   port has no `StructureManager`/crane structure system. Wand world edits run server-side only
   (original also set blocks on the client for prediction); messages keep original client-side
   conditions, so server-only tests do not observe chat lines.
4. **Metadata to modern state**: legacy numeric metadata is replaced by blockstate properties
   (`facing`, `rotation`, `load`, `color`, `horizontal`). For item metadata saved in wand NBT,
   `wand_k` stores raw registry block ids and `meta=0` plus an extra `"state"` `BlockStateTag`; `wand_s`
   stores `blocks` as registry-name strings (`meta=0`), `wand_loot`/`wand_logic`/jigsaw/tandem
   capture `replaceMeta=0` and `disguiseMeta=0`, and replacement uses the target's default block
   state. `wand_s`/`wand_loot`/`wand_logic` `IBlockSideRotation` side texture rotation is not
   reproduced for jigsaw/tandem (flat UVs); logic/loot top/bottom face rotations are reproduced in
   the four per-rotation models. Structure `load` uses `BlockStateTag {load:"true"}` so the placed
   block picks the load texture.
5. **Skipped client/editor UIs**: the wand structure save/load screens, jigsaw editor and tandem
   editor are not ported (no menus/screens registered). Non-sneak clicks with no block item consume
   the interaction without opening a screen. Structure `.nbt` save/load (`NBTStructure.quickSaveArea`,
   `new NBTStructure(file)`, `structure.build`), `receiveControl` for structure, and `transformTE`
   hooks (`INBTTileEntityTransformable`/`INBTBlockTransformable` static transform flags) are skipped
   because the port has no `NBTStructure`/`NBTStructure` registry; `wand_jigsaw` and `wand_tandem`
   therefore remain placeholders and `wand_tandem.tryGenerate` is a no-op at its original
   `structure == null` guard. `wand_logic` replacement into `logic_block`/`logic_block_invis` and
   copying to the ported `LogicBlock.TileEntityLogicBlock` is fully implemented and tested.
6. **`wand_loot` loot/lock**: no `ItemPool`, `LootGenerator`, `ItemLock` or `TileEntityLockableBase`
   exists in the port; replacement swaps the block, recreates the BE, and applies fake-player
   rotation, but inserts no items and applies no lock. Pool name cycling uses the original static
   name lists in declaration order (original `ItemPool.pools.keySet()` HashMap order is not
   reproduced). `getSettings`/`pasteSettings` keep raw registry int ids like port `OcCableEntity`.
7. **Floodlight ray opacity**: legacy `block.getLightOpacity >= 127` mapped to modern
   `BlockState.getLightBlock(level,pos) >= 15` (modern opacity scale is 0..15; glass/water/air pass,
   full opaque blocks stop). Floodlight dynamic TESR omitted (static forge OBJ model + blockstate
   rotations); beam blocks are invisible `RenderShape.INVISIBLE` with empty models (no original
   beam textures exist). Original `setSource` call passes beam coordinates as `sourceX/Y/Z` (which
   makes persisted beams orphan after reload); kept literally.
8. **Spotlight beam producers**: `SpotlightBeamBlock` ports the complete block, TE, direction bit
   vector, propagation/unpropagation and back-propagation API, but existing port `TritiumLamp` and
   `Spotlight` (lighting1 slice) were not modified and do not call it, so tritium lamps and
   spotlights do not place beam blocks automatically yet. `BeamSource` and `propagateBeam` are public
   for the merge/lighting slice to wire (tritium: six dirs, length 8, colors 1 green/2 blue; spotlights:
   facing dir, lengths 2/8/32, color 0). Color values are clamped to 0..2 on the `color` property.
9. **Networking**: `networkPackNT` tick packets replaced by `getUpdateTag`/`getUpdatePacket` plus a
   20-tick periodic `sendBlockUpdated` for jigsaw/logic/loot/tandem; structure entity syncs on
   change/update tag with no ticker. `wand_logic.explode` returns `UNDEFINED` when the TE is missing
   instead of original null (avoids NPE in the ported detonator).
10. **Lang**: page keys are extra content in the fragments beyond the original names; 18 extra
    it_IT-only book keys not present in en_US are not included. `test.lang` is not a port locale.

## Files

Java lines (4-space, compact, no wildcard imports):

| File | Lines |
|---|---:|
| `BeamBaseBlock.java` | 48 |
| `BeamSource.java` | 6 |
| `ConstructionWandItem.java` | 115 |
| `FloodlightBeamBlock.java` | 27 |
| `FloodlightBeamEntity.java` | 72 |
| `FloodlightBlock.java` | 107 |
| `FloodlightEntity.java` | 229 |
| `GuideBlock.java` | 46 |
| `GuideBookItem.java` | 310 |
| `GuideBookScreen.java` | 192 |
| `SpotlightBeamBlock.java` | 119 |
| `SpotlightBeamEntity.java` | 27 |
| `StructureWandItem.java` | 156 |
| `WandAirBlock.java` | 44 |
| `WandJigsawBlock.java` | 84 |
| `WandJigsawEntity.java` | 81 |
| `WandLogicBlock.java` | 147 |
| `WandLogicEntity.java` | 132 |
| `WandLootBlock.java` | 151 |
| `WandLootEntity.java` | 176 |
| `WandStructureBlock.java` | 54 |
| `WandStructureEntity.java` | 69 |
| `WandStructureItem.java` | 40 |
| `WandTandemBlock.java` | 102 |
| `WandTandemEntity.java` | 104 |
| `WandUtil.java` | 93 |
| `WandsGameTests.java` | 979 |
| `WandsRegistration.java` | 142 |
| **Total** | **3852** |

No edits to `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals, or unrelated
tests. Only new files under `src/main/java/com/hbm/port/block/wands/`, `src/main/resources/...`
(blockstates, models, textures, loot tables, recipes, `data/hbm/tags/blocks/wands1_mineable.json`) and
`merge/wands1/`.

## Verification

`WandsGameTests` has 14 tests in batch `wands`: `wandsRegistrationAndValues`,
`guidePlacementAndWiki`, `guideBookPagesTooltipAndRecipes`, `wandsAssetsAndLang`,
`constructionWandAndWandAir`, `structureWandAndStructureBlock`, `jigsawAndTandemConfig`,
`logicWandToolsAndReplace`, `lootWandToolsAndReplace`, `floodlightRotationAndGeometry`,
`floodlightPowerCycleAndBeam`, `floodlightBeamLifetime`, `spotlightBeamDirectionsAndNbt`,
`spotlightBeamPropagation`. Coverage includes all registrations, exact strength/light/sound/tool/BE
values, drops through the real loot tables, textures/model/blockstate/lang artifacts, guide placement
and book pages/recipes, construction/structure wand placement and blacklists, jigsaw/tandem configs
and paper copy, logic tools and replacement into the real logic block, loot tools/selection/NBT/
replacement with fake-player rotation, floodlight rotation/ray geometry/power cycle/delay/beams/NBT,
beam lifetime, spotlight beam direction bits/NBT and propagation/merge/unpropagation/obstacle/cleanup.

After deleting `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` completed **2075
GameTests, all 2075 passed**, including all 14 `wands` tests (`wands:1` batch). See `TEST_OUTPUT.txt`.
No pre-existing test needed to be rerun for a flake in this final run and no existing tests were
edited or weakened.
