# Crates 1

## Verification

**1531/1532 passed, including all 11 crate tests.** The only failure on the completed retry was `fusevaluesandtriggersmatchoriginal`, a known pre-existing flake already stabilized on main. This worktree lacks that fix, so Gradle returned 1.

`TEST_OUTPUT.txt` contains both clean-world runs of `.\gradlew.bat build runGameTestServer --console=plain`. The first timed out after 20 minutes with failures in `exposurechamberhullandbreak` and `fusevaluesandtriggersmatchoriginal`. No existing tests were edited. All 48 new JSON files parsed and all 16 PNGs matched the originals byte for byte. Client rendering was not exercised.

`com.hbm.port.block.crate.CrateRegistration.register(IEventBus)` is guarded and invoked by `FMLConstructModEvent`. The merge can call it from the constructor. Merge the ten `lang_*.json` fragments and include `#hbm:crates_mineable` in the vanilla pickaxe tag. The two wood blocks do not require tools. The port uses the numeric strength parameters from `ModBlocks.java`.

| ID | Original class | Sound | Hardness | Resistance | Slots | Behavior |
| --- | --- | --- | ---: | ---: | ---: | --- |
| `crate` | BlockCrate | wood | 5 | 10 | 0 | Falls. Crowbar rolls 3–5 times with replacement. Supply weights 10, 5, 8, 6, 4, 2. |
| `crate_ammo` | BlockAmmoCrate | metal | 1 | 2.5 | 0 | Crowbar drops 12–32 caps and 1–3 stimpaks. Fourteen independent 50% rolls, first twelve 16–32 and final two 2–4. 10% chance of two super stimpaks. |
| `crate_can` | BlockCanCrate | wood | 1 | 2.5 | 0 | Crowbar draws 5–8 single items uniformly with replacement from 27 conserve variants, eight drinks and pudding. Non-opaque. |
| `crate_desh` | BlockStorageCrate | metal | 5 | 10 | 104 | 13 × 8, 248 × 256 screen. Player inventory at (44,174), hotbar y=232. |
| `crate_iron` | BlockStorageCrate | metal | 5 | 10 | 36 | 9 × 4, 176 × 186 screen. Player inventory at (8,104), hotbar y=162. |
| `crate_jungle` | BlockJungleCrate | stone | 1 | 2.5 | 0 | Mining drops gold ingots 4–7, nuggets 8–17, powder 2–4, fine wire 4–8, dense wire 1–2, 50% plates 1–2, 1/3 crystal ×1. |
| `crate_lead` | BlockCrate | metal | 5 | 10 | 0 | Falls. Crowbar draws 3–5. Ingot and nugget groups each use 10,8,7,6,7,8,7,6. Four cells each weigh 8, pellets 6 and 7, yellowcake 10. |
| `crate_metal` | BlockCrate | metal | 5 | 10 | 0 | Falls. Crowbar draws 3–5 with weights 10,6,10,8,4,9,10,8,10,7,6,8,7,3,10,3,6. |
| `crate_red` | BlockCrate | metal | 5 | 10 | 0 | Falls. Hidden in creative. Crowbar gives one of each collection entry, originally 14. |

## Behavior and integration

The six crowbar blocks self-drop when harvested. Opening consumes the block and plays `block.crateBreak` at 0.5/1. The four falling blocks keep the original randomized item motion. The port lacked `crowbar`, so this slice registers it using the existing steel tier with 750 uses. Coordinate that ID with any future tool slice.

Both storage blocks share `CrateEntity`, `StorageCrateItem`, `CrateMenu` and `CrateScreen`. Server options `CRATE_OPEN_HELD` and `CRATE_KEEP_CONTENTS` in `hbm-crates.toml` default to true. Right-click a single held crate to open, sneak to place. The held slot is protected. Both screens start crate slots at (8,18), spaced 18 pixels apart. The original GUI images are used unchanged. `HbmSounds` open/close volume is 1, pitch 1 placed or 0.8 held.

World inventory uses `items` with byte `slot`, item inventory uses `slotN`. Item stacks use current Minecraft IDs and custom names use components. Filled crates carry a random `stacklock`. The compressed NBT threshold is strictly greater than 6000 bytes. Oversized containers eject their inventory. Ordinary non-player removal spills the contents and no shell. Both sizes have a 64 stack limit, eight-block access radius, comparator output and all-face automation blocked by a lock. Crates preserve `lock`, `lockMod`, custom name and the one-shot `spiders` flag for three cave spiders.

## Dependencies and differences

- Registry lookups omit unavailable items. Weighted draws preserve the relative weights of available entries. Independent missing rolls drop nothing. The Red collection includes each registered entry once. Existing flattened IDs include `machine_electric_furnace`, `ammo_*`, `canned_*`, `wire_fine_gold` and `wire_dense_gold`.
- The missing dependencies are `ammo_container`, `ammo_g40_he`, `canned_bhole`, `canned_fist`, `canned_recursion`, the eight `can_*` drinks, `machine_reactor_breeding`, `red_pylon`, `battery_pack_lead`, `mysteryshovel`, `gun_autoshotgun_sexy`, the three `ammo_*_equestrian` variants, `bottle_sparkle`, `bottle_rad`, `flame_pony`, `ntm_dirt` and `broadcaster_pc`. Reconcile these IDs when their slices land. `FoodGameTests` explicitly requires those three missing conserve variants to stay unregistered.
- Matching `ItemKeyPin` items work for held and placed storage. External lock placement, key kits, lock picking and the look-at name overlay are outside this slice. The screen uses the standard Forge mouse handling. The storage menu title uses the block translation or the custom name.
- The conserve OBJ is shifted by half a block on X and Z for Forge, with an added material binding. All copied PNGs are byte-identical. French lacked seven crate names, supplied from original English. The original English name is Starmetal Crate.
- Functional Blocks substitutes for the old consumable/machine tabs. The crowbar appears in Tools and Utilities. No changes to existing lang files, central registration or shared tags.
