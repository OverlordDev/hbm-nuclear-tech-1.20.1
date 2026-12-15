# Machines 4 merge notes

`com.hbm.port.block.machines4.Machines4Registration.register(IEventBus)` is guarded and invoked by the MOD bus construct event. The five block IDs also have BlockItems. The two additional item IDs `linker` and `anchor_remote` provide the original interactions. Merge the ten `lang_*.json` fragments into their matching locale files and include `#hbm:machines4_mineable` in the shared pickaxe tag. The slice supplies only the local tag. No shared registration or language edits are required in this worktree.

## Block values and classes

All five use the full unit cube, stone step sound (the original iron material did not override it), light emission 0, correct-tool harvesting and one self drop. Strength uses the literal `ModBlocks` setter arguments as in machines3. The jammer stays out of creative tabs. The other four use Functional Blocks and the two tools use Tools & Utilities.

| ID | Original class → Forge implementation | Hardness / resistance | Mechanics |
| --- | --- | --- | --- |
| `machine_armor_table` | `BlockArmorTable` → `Machines4Registration.Table`, `TableMenu`, `ArmorUpgrades` | 5 / 10 | 9 modification slots, 1 armor input, 4 equipment slots, 36 inventory slots. No energy, XP, time or material fee. |
| `machine_weapon_table` | `BlockWeaponTable` → `Machines4Registration.Table`, `TableMenu` | 5 / 10 | 7 modification slots, 1 `ItemGunBase`, 36 inventory slots. Per-item configuration count and index reset. No fee. |
| `machine_teleporter` | `MachineTeleporter`, `TileEntityMachineTeleporter` → `MachineTeleporter`, `TeleporterEntity`, `TeleLink` | 5 / 10 | Six HE faces, capacity 1,500,000 HE, cost 1,000,000 per entity. No range limit, cooldown, inventory or accessible menu. |
| `teleanchor` | `MachineTeleanchor` → `Block`, `AnchorRemote` | 5 / 10 | Passive marker. Recall Device holds 1,000,000 HE, charges at 10,000 HE/t, discharge rate 0, spends 10,000 per recall. |
| `field_disturber` | `MachineFieldDisturber` → `MachineFieldDisturber` | 5 / 200 | No HE or inventory. First update after 10 ticks, repeats every 10, valid through last update + 100 inclusive. Same dimension, Euclidean distance strictly below 300 from integer block coordinates. |

## Tables and modifications

`BlockArmorTable` and `BlockWeaponTable` open for a non-sneaking player. Both original containers use temporary slots and always allow interaction. `TableScreen` uses the original 256 atlas coordinates. Armor uses the 176×222 body at x=22 plus the 22×100 tab at (0,31) from (176,96), the 22×22 status indicator and 18×18 slot indicators. Upgrade positions in order are (48,27), (84,27), (120,27), (156,45), (156,81), (120,99), (84,99), (48,99), (30,63). Host (66,63), equipment (5,36+18i), inventory (30,140), hotbar (30,198). Weapon uses 176×240, host (8,108), upgrades (44+18i,108), inventory (8,158), hotbar (8,216), 6×8 index marker at (35,112). The rotating preview uses the port item renderer because the original custom `renderModTable` renderer is absent.

`ArmorModHandler` and `XWeaponModManager` define item applicability, with no separate table recipe list. Each compatible mod occupies one slot. The available `ItemArmorMod` descendants in this port are the three geology loot items below. All use `ntm_armor_mods.mod_slot_7` and retain the full stack tag. Removing the armor keeps installed upgrades. Closing the menu drops upgrades and stripped armor separately.

| Mod | Applicable armor | Original effect |
| --- | --- | --- |
| `serum` | Any `ArmorItem` | Remove poison, apply strength for 100 ticks at amplifier 4. |
| `heart_piece` | Chest | Add 5 max health with the original chest UUID. |
| `scrumpy` | Legs | One revive, restore full health, resistance for 60 ticks at amplifier 99. |

The remaining original armor mod items are absent, including all dedicated helmet, plate, legs, boots, servo, cladding, insert and battery inputs. No `weapon_mod_test`, `weapon_mod_generic`, `weapon_mod_special` or `weapon_mod_caliber` items exist here. Consequently no weapon modification pair can be installed. Existing gun NBT is preserved across configuration switches and close. There is no conversion of unknown `KEY_MOD_LIST_<index>` IDs to items, installation callbacks or magazine conversion. The original slots and configuration selection are usable.

## Recipes

| Output ×1 | Pattern | Ingredients |
| --- | --- | --- |
| `machine_armor_table` | `PPP/TCT/TST` | P steel plate, T tungsten ingot, C crafting table, S steel block |
| `machine_weapon_table` | `PPP/TCT/TST` | P gunmetal plate, T steel ingot, C crafting table, S steel block |
| `teleanchor` | `ODO/EAE/ODO` | O obsidian, D diamond, E magic powder, A alexandrite |
| `field_disturber` | `ICI/CAC/ICI` | I starmetal ingot, C bismoid circuit, A alexandrite |
| `linker` | `I I/ICI/GGG` | I iron plate, C advanced circuit, G gold plate |
| `anchor_remote` | shapeless | Diamond, duct tape, basic circuit. Output has `charge:0L`. |

`AssemblyMachineRecipes` entry `ass.teleporter` (100 ticks, 100 HE/t) requires 12 titanium plates, 12 dura steel plates, 32 fine gold wires, 1 entanglement kit and 1 `battery_pack` of type `BATTERY_LITHIUM`. The last ingredient is absent, so the recipe is skipped. The standard `lithium` battery is a different item. The shaped recipes follow `ArmorRecipes`, `WeaponRecipes`, `ToolRecipes` and `CraftingManager`. Gunmetal plate and starmetal ingot use the exact items because their Forge tags are missing.

## Teleportation and field behavior

`ItemTeleLink` stores x/y/z/dim on a non-pad block and copies them to a pad. Pad persistence uses long `power`, integers `x1/y1/z1` (default −1), `dim` (default 0). Y = −1 disables transport. Vanilla dimensions retain the original integer mapping, custom dimensions use registry names. The per-tick entity AABB is (0.25,0,0.25) to (0.75,2,0.75) relative to the block. Arrival is (x+0.5,y+1.5,z+0.5) preserving rotation. The port uses the modern entity transfer API and consumes power on success. No legacy entity-specific Y offset or failed-dimension debit. Tracking chunks receive block entity updates on changes instead of the legacy 15-block packet broadcast. The overlay uses the original status strings with Forge HUD placement. Charged linked pads emit the original colored dust.

`ItemAnchorRemote` stores only x/y/z and loads the target chunk in the current dimension. A valid anchor dismounts the player, creates the strength-2 non-terrain explosion at destination plus half player height, plays the portal sound, sends the player to (x+0.5,y+1,z+0.5), resets fall distance and emits 32 portal particles. Sneaking skips recall. Failed checks preserve charge.

The jammer intercepts fresh `NukeMK3Explosion` arrivals including solinium through `EntityJoinLevelEvent`, discards the entity to release its ticket and plays `entity.ufoblast` at both positions at volume 15 and pitch 0.7 + random × 0.2. The original `plasmablast` packet (RGB 0/0.75/1, scale 7.5, radius 150) and `TileEntityCore` consumer are absent. The active field survives removal until expiry. No ordinary explosion cancellation or teleport blocking.

## Assets and verification

All 12 block, 2 item and 2 GUI PNGs were compared byte for byte with `src/main/resources/assets/hbm/textures`. Names come from the original locale files with `en_US` fallback for missing keys. French lacks the two table names, anchor and jammer. Italian and Polish lack the weapon table. The fragments also contain the two item names, menu titles and armor hints. Client rendering was not visually exercised by the dedicated GameTest server.
