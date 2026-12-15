# Chicago Pile for Forge 1.20.1

`com.hbm.port.block.pile.PileRegistration.register(IEventBus)` runs once through the mod-bus `FMLConstructModEvent` subscriber. The synchronized guard also permits a later explicit call from the mod entry point. Keep the four integration edits in `AnvilRecipes`, `AssemblyRecipes`, `CrystallizerRecipes` and `data/minecraft/tags/blocks/mineable/pickaxe.json` when merging.

Merge the 46 keys in each `lang_<code>.json` into the corresponding `assets/hbm/lang/<code>.json`. The fragments are outside the runtime pack. English fallback counts are de_de 36, en_us 0, fr_fr 46, it_it 23, ja_jp 5, pl_pl 23, pt_br 4, ru_ru 22, uk_ua 1 and zh_cn 4. The French source supplied none of these keys.

## Block values

H/R gives registered hardness and explosion resistance in the port. All 12 blocks use metal sound, light 0 and full cube collision. Graphite and its eight channel variants plus `pile_brick` use fire spread 30 and flammability 5. The device is nonopaque. Loader and control support the facing side only. Vents offer no support.

| Registry path | Port class | H/R | Game behavior |
|---|---|---|---|
| `block_graphite` | Graphite | 5/10 | Self drop. Nine graphite ingots craft one block and unpack back to nine. |
| `block_graphite_detector` | Channel.Active + LegacyEntity | 5/10 | Threshold 10, minimum 1. Toggles matching rods on threshold and releases after two consecutive low readings. |
| `block_graphite_drilled` | Channel | 5/10 | End-face insertion, aluminium sleeve and graphite refill. Screwdriver removes sleeve. Push chain moves up to three occupied positions. |
| `block_graphite_fuel` | Channel.Active + LegacyEntity | 5/10 | Rich at 49,000, plutonium at 50,000. Heat loss 5% or 6.5% sleeved, fan 2.5%. Comparator clamps progress × 15 / 49,000 to 0–15. Heat ≥1,000 triggers strength 4. |
| `block_graphite_lithium` | Channel.Active + LegacyEntity | 5/10 | Two rays of 1 on positive flux. Converts at 30,000. |
| `block_graphite_plutonium` | Channel.Active + LegacyEntity | 5/10 | 12 rays of 2 per tick. Ejects the legacy plutonium rod. |
| `block_graphite_rod` | Channel | 5/10 | Boron rod toggles bit 8 along both directions of the same axis and metadata. |
| `block_graphite_source` | Channel.Active + LegacyEntity | 5/10 | 12 rays of 1 per tick. |
| `block_graphite_tritium` | Channel | 5/10 | Inert product. Screwdriver returns a tritium cell. |
| `pile_block` | PileBlock + PileEntity + Simulation | 15/10 | No loot. Roles 0 dummy, 1 core, 2 bore, 3/4 fuel, 5/6 air, 7 control, 8 edge. Passive heat ×0.999 with floor 20. Above 800 triggers strength 15. |
| `pile_brick` | PileBrick | 5/10 | Self drop. Hand drill on a horizontal face forms a solid volume with the core off the edges. Width and height 5–15, depth 5–16 including the original extra probe. |
| `pile_device` | PileDevice + DeviceEntity | 5/10 | Loader 0–3, vent 4–7, control 8–11. Loader travels 1/7 per tick with 5 ticks of delay. Vent holds 4,000 air at pressure 1. Control travels 1/60 per tick. Drops its own subtype. |

## State and simulation

Legacy `meta` stores axis Y/Z/X/unused in bits 0–1, sleeve in bit 2 and rich or withdrawn state in bit 3. A mined channel drops eight graphite ingots plus any sleeve and inserted item except fuel. The old fuel check calls the parameterless getter, so mining omits both fuel variants. Screwdriver extraction uses the metadata-aware getter. Pushes move the rod NBT and leave sleeves in place.

The legacy ray loop uses cumulative steps 1 through 5 by 0.5 and returns on a missing block entity, including a withdrawn boron rod. Fuel uses integer reaction `flux × (1 − cooledHeat / 2000)` truncated toward zero. Positive reaction emits 12 rays of `max(1, reaction / 4)` with integer division. Default lifetimes follow `enable528=false`.

The assembled core saves its dimensions, orientation, channel arrays, stacks, heat, incoming flux, control and air. Other parts store core coordinates. A second drill on the same entry and direction removes that bore. Dismantling releases rods and restores bricks. Negative world heights use valid coordinates. An air channel holds 1,000, consumes `ceil(5 × fillFraction)` and cools rows within one Y level by `5% × fillFraction` each tick.

The seven legacy rod IDs use underscores. Nine MK2 IDs use `pile_rod.<variant>` to distinguish the two PU239 items. RA226BE and PO210BE each output 1. ZR outputs 0. NU → PU239 → RGP → waste uses lifetimes 25,000 / 500 / 1,000 and heat multipliers 0.25 / 0.5 / 0.5. Thorium → thorium fuel → waste uses 35,000 / 2,000 and 0.25 / 0.5. Waste has heat multiplier 1.5. Ejected rods lose `depletion` as in the original.

## Recipes and compatibility

Five crafting JSONs cover graphite packing, unpacking and the three device items. The assembly extension `hbm:pile_assembly` uses the existing serializer format and appends six entries after the strand recipe with no blueprint installed. The base catalogue and plate blueprint indices stay stable. Five rods use 40 ticks, power 200 and `autoswitch.pilerod`. The brick uses 20 ticks, power 250, one plank, two graphite ingots and two steel bolts. The alternate `inputItemsEx` variant with one plank, eight ingots and one steel plate has no corresponding mode in this assembly machine.

The crystallizer checks datapack recipes first and then the coal block fallback with 500 peroxide, 600 ticks and zero productivity. This follows the concrete rebar fallback. The separate crane partitioner scans only datapack entries. Four tier-2 rod constructions and four tier-4 RBMK recycling entries follow the thresher in the selectable anvil list.

## Differences and verification limits

- State properties and separate item IDs replace 1.7.10 damage variants. Block entity tags use current ItemStack serialization. No old-world converter is included. Device loading accepts both `redstone` and `wasRedstone`.
- Legacy rays execute synchronously during the server tick. Order can differ from the old handler. The alternate `enable528` mode, external fan and push machines, OpenComputers and radio integrations are absent. The detector accepts the DEFUSER tool type, but this port supplies no defuser item. Dense radon placement depends on a separately registered `hbm:gas_radon_dense` block.
- The vent uses the port's standard fluid receiver and directional connection check. No legacy port FIFO is emulated. Original HUD overlays, vent tower particles and the 15 meltdown debris entities are omitted. Tool errors use chat. Client animation uses block entity updates and Forge OBJ parts translated by 0.5 on X and Z. The connected model uses the original corner and sheet mapping. Client visuals and external fluid networks require in-game verification.
- All 51 PNGs matched the original bytes. Static checks covered JSON parsing, blockstate and model references, OBJ indices and all ten locale fragments. `FILES.tsv` lists paths and line counts, with byte sizes for binary files.

## GameTests

The clean-world rerun passed all 1,827 required tests, including the 11 pile cases. Gradle reported `BUILD SUCCESSFUL in 8m 36s`. The first run exposed six catalogue or menu-index failures and the known exposure-chamber flake. The recipe integration changes preserved the original tests.

`PileGameTests` covers registration and properties, loot, sleeve and rich rod interaction, detector rays, heat and breeding, push NBT, channel formation and persistence, dismantling, device operation, MK2 conversion and machine recipe lookup. Run `./gradlew.bat build runGameTestServer --console=plain` after clearing `run/world`. See `TEST_OUTPUT.txt` for the full Gradle and GameTest log.
