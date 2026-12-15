# World/loot/lock completion (`world1`) — 1.7.10 -> 1.20.1 / Forge 47.4.29

Packages: `com.hbm.port.world.loot` (pools, generator), `com.hbm.port.item.lock`
(lock items/behaviour). Originals: `com.hbm.util.LootGenerator`,
`com.hbm.itempool.ItemPool`/`ItemPoolsPile`, `com.hbm.blocks.generic.BlockLoot`,
`com.hbm.items.tool.ItemLock`/`ItemCounterfeitKeys`/`ItemKeyPin`/`ItemKey`,
`com.hbm.tileentity.machine.TileEntityLockableBase`, `com.hbm.items.machine.ItemMuffler`,
`com.hbm.world.feature.GlyphidHive`, `ModItems`/`CraftingManager` registrations and
recipes, and the original lang/texture assets.

## Merge steps

- Call `LockItemsRegistration.register(modBus)` from the mod constructor. The guarded
  `FMLConstructModEvent` subscriber already covers this worktree; `HbmPort.java` is untouched.
- Merge the ten `merge/world1/lang_<code>.json` fragments (7 keys each: the four padlocks,
  `key_kit`, `pin`, `upgrade_muffler`) into `assets/hbm/lang/<code>.json`. `block.hbm.deco_loot`
  already exists in every port locale, so it is not repeated.
- No shared tag edits. No assembly/anvil/chem recipe counts change (see Verification).

## 1. Loot: pools, generator, `deco_loot`, wand wiring

The `deco_loot` block and its pile block entity were already ported by the ladders slice
(`block/ladders/BlockLoot` + `LootPile`, same NBT keys `count`/`item<i>`/`x<i>`/`y<i>`/`z<i>`,
same plate shape and spill-on-break). This slice reuses them (one visibility widening each in
`LaddersRegistration.LOOT` and `LootPile.Entry`/`items()`) instead of registering a duplicate.

New code:

| File | Lines | Role |
|---|---:|---|
| `world/loot/LootPool.java` | 133 | `ItemPool` port: weighted roll + count roll in original RNG order, backup pool, `fillContainer` |
| `world/loot/LootPoolsPile.java` | 154 | the 14 `ItemPoolsPile` pools, exact weights/counts (below) |
| `world/loot/LootGenerator.java` | 277 | the 14 named layouts + `lootBookLore`, exact offsets/order |
| `world/loot/World1GameTests.java` | 610 | 11 tests, batch `world1` |

Roll semantics (`ItemPool.getStack`): `rand.nextInt(totalWeight)` walk, then count
`min + rand.nextInt(max-min+1)`. Entries whose port item does not exist resolve to nothing
at roll time (weights renormalise, like the crate pools); definitions keep the original id
so the tables stay auditable. Unknown pool names roll the original backup pool
(bread 1-3 w10, stick 2-5 w10, scrap 1-3 w10, dust 2-5 w5).

Pool sizes/weights (original order preserved):

| Pool | Entries | Total weight | Notes |
|---|---:|---:|---|
| `POOL_PILE_HIVE` | 23 | 197 | grenades via `ItemGrenadeUniversal.make`; `ammo_g40_he`, `bottle_nuka`, `bottle_quantum` unresolved |
| `POOL_PILE_BONES` | 3 | 17 | bone 1-1 w10, rotten flesh w5, biomass w2 |
| `POOL_PILE_CAPS` | 3 | 24 | 4-4 each |
| `POOL_PILE_MED_SYRINGE` / `MED_PILLS` | 3 / 4 | 20 / 40 | `siox` unresolved |
| `POOL_PILE_MAKESHIFT_GUN/WRENCH/PLATES/WIRE` | 1 each | 10 each | `wrench` unresolved (wrench-pool draws fall back to backup) |
| `POOL_PILE_NUKE_STORAGE` | 3 | 70 | nuke_standard w50, high/tots w10 |
| `POOL_PILE_OF_GARBAGE` | 23 | 355 | pipe meta 2600 = iron -> `pipes_iron`; bolt meta 8200 = lead -> `bolt_lead`; conserve meta 2 -> `canned_mystery` (EnumFoodType order); `powder_ash` unresolved; `pin` now resolves to this slice's pin |
| `POOL_PILE_MECHANICAL` | 7 | 340 | `defuser` unresolved |
| `POOL_PILE_GEAR` | 11 | 340 | `canteen_vodka`, `casing_*`, taurun set unresolved; conserve meta 0 -> `canned_beef` |
| `POOL_PILE_SUPPLIES` | 7 | 170 | frag grenade entry repeated 3x as in the original; `ammo_container` unresolved |

Metadata mapping: `ammo_standard` ordinals become per-calibre items (`ammo_g12`,
`ammo_m357_sp`, `ammo_nuke_standard/high/tots`, `ammo_rocket_heat`); `wire_fine` material
ids become `wire_fine_aluminium/lead/copper` (Mats ids 1300/8200/2900 verified).

`LootGenerator` layouts keep the original RNG order, offsets and gaussian deviation
(sigma 0.02): cap-nuke (1 round: 1-in-5 `NUKE_STANDARD` else `ROCKET_HEAT`, 4+6 cap pairs,
2 stimpaks = 13 stacks), medicine (5), cap stash (3x3 grid of 3-7), makeshift gun
(bool gun, bool-or wrench, 1-2 plates, 2-3 wire), nuke storage (4x4 coin flips),
bones/hive/shit (3-5, `nextInt(3)+3`), mechanical/gear (1-6, `nextInt(6)+1`),
supplies (4-6, `nextInt(3)+4`), flare gun and lore-book layouts. Every layout only fills
an empty pile (original `loot.items.isEmpty()` guard); unknown names fall back to bones.
`LOOT_BOOKLET` (needs `ItemBookLore`, no port item) and `LOOT_METEOR` (needs
`MKUCraftingHandler`, unported) are documented no-ops; the flare-gun layout resolves
`gun_flaregun`/`g26_flare*` by id/`EnumAmmo.byId` and currently adds nothing while still
consuming its count rolls.

Wand wiring (`block/wands`): `WandLootBlock.use` records `lockMod`/`lockCode` from a held
`ItemLock` (original lines 164-168, also while sneaking). `WandLootEntity.replace` now
applies the lock to an `ILockable` target when `lockCode != 0`
(`cheesable = lockMod != 0`, the original rule), fills a `Container` target with
`LootPool.fillContainer` (`minItems + rand.nextInt(maxItems-minItems)` rolls) or a
`LootPile` target via `LootGenerator.applyLoot`. Container pool names outside the pile
set (the other `ItemPools*` families) roll the backup pool, matching
`ItemPool.getPool`'s fallback; porting those six pool files is out of this slice.

## 2. Locks: items, behaviour, target wiring

New code (`item/lock`): `ILockable` (28) — the `TileEntityLockableBase` field set
(`lock`, `isLocked`, `lockMod` default 0.1, `cheesable` default true, same NBT keys in
each entity); `LockLogic` (92) — `canAccess`/`tryPick` verbatim (matching `ItemKey`,
`key_red`, sounds `block.lockOpen`/`item.pinUnlock`/`item.pinBreak`; pin consumed on both
screwdriver paths; chance `lockMod*100`, x100 with a `jackt`/`jackt2` chest piece — those
armour items are unregistered in the port, so the bonus resolves by id and currently never
fires); `LockResolver` (46) — `CompatExternal.getCoreFromPos` equivalent (blast-door
segments and generic-door parts forward to their cores); `ItemLock` (42),
`ItemCounterfeitKeys` (62), `ItemMuffler` (32), `IMuffled` (13),
`LockItemsRegistration` (73, guarded `register(IEventBus)` + `FMLConstructModEvent`
self-registration).

Items (all stack sizes and lockMods original):

| id | class | stack | lockMod | notes |
|---|---|---:|---:|---|
| `pin` | plain item | 8 | — | consumed by picking |
| `padlock_rusty` | `ItemLock` | 1 | 1.0 | |
| `padlock` | `ItemLock` | 1 | 0.1 | |
| `padlock_reinforced` | `ItemLock` | 1 | 0.02 | |
| `padlock_unbreakable` | `ItemLock` | 1 | 0 | no creative entry (original tab null) |
| `key_kit` | `ItemCounterfeitKeys` | 1 | — | texture `key_pair`; makes two `key_fake` — one replaces the held kit, one is added/dropped. Reads the clicked BE directly, like the original. Uncheesable locks print the two original light-purple lines |
| `upgrade_muffler` | `ItemMuffler` | 64 | — | plugs `IMuffled` cores, sound `item.upgradeplug` |

Recipes (`CraftingManager` lines 547-552, 599, 306; all crafting-table, count 1 unless noted):
`pin` (copper fine wire diagonal), `key_kit` (gold plates, key, desh dust `powder_desh`,
screwdriver), `padlock_rusty` (iron ingot/steel bolt), `padlock` (steel plates/bolt),
`padlock_reinforced` (dura plate, desh plate, dura bolt), `upgrade_muffler` x16 (rubber
ingots + wool), `machine_keyforge` (steel plates, padlock, tungsten ingots, planks — now
portable). `padlock_unbreakable` has **no recipe**: `BIGMT.plate()` has no port item/tag.

Target wiring (existing entities now implement `ILockable`; lock NBT keys unchanged):
- `door/BlastDoorEntity` — `canAccess` was stubbed to `!locked`; now full `LockLogic`.
  `lock()` still propagates to unlocked neighbours. Segment clicks resolve via
  `BlastDoorPartBlock.core`.
- `door2/GenericDoorEntity` — manual toggle now goes through `LockLogic` (matching key,
  `key_red`, pin-picking) instead of the inline key check; passcode path unchanged, so a
  locked door still ignores power (`tryToggle(-1/square)` ported strictness), and the
  `ULTRA_LARP_MODE` manual-toggle gate stays at its port default false (no config system).
  `GenericDoorBlock.coreEntity` added for part clicks.
- `crate/CrateEntity` — lock state over its flag tag; placed-crate `open()` now uses
  `canAccess` (picking works); held-crate key matching in `StorageCrateItem` is unchanged.
  Unlocking keeps the pins in the flag tag (original `unlock()` semantics); legacy tags
  without `isLocked` still read as locked.
- `deco2/CabinetEntity` — `accessible()` delegates to `LockLogic`; legacy missing
  `cheesable` now defaults true (its load previously forced false).
- `power3/PowerReceiver` — implements `IMuffled` over its existing persisted flag; this is
  the only port family with a muffled flag, so the muffler plug only works there (see
  deviations).

Not wired (documented): mass storage (`UtilityEntity` has no lock fields in the port; the
original `TileEntityMassStorage` extends the lockable crate base), the vanilla-style
`door_*` blocks (no block entity/lock in the original either), and lock installation on
any other machine (original `ItemLock` only ever worked on `TileEntityLockableBase`
subclasses).

## 3. Hive worldgen + nest loot

The placed feature itself already shipped in the `hiveworld` slice
(`worldgen/hive/GlyphidHiveFeature`, rarity 256, in-square + offset 8, `WORLD_SURFACE_WG`,
`#minecraft:is_overworld` biome modifier, `surface_structures`, 3-above/1-below ground
search, 1-in-10 infected roll) and is unchanged. This slice completes its nest loot:
`GlyphidHive.generateSmall` case 3 now runs the original three-way roll — skeleton skull,
`deco_loot` + `lootBones`, or (only with `loot=true`) `deco_loot` + `lootGlyphidHive`,
else hive wall. Scout-built hives use the same generator, so they gain bone piles too
(the original bones branch ignores the `loot` flag; only the hive-loot branch checks it).

Test updates forced by the nest loot (counts were previously wall-substituted):
- `HiveWorldgenGameTests.missedSpawnerAndNestRollsFallBackToHiveWall`: roll 2 now yields
  220 wall / 0 spawner / 0 skull / 9 loot piles (was 229 wall). The ground-search water
  cell is a case-3 nest cell, now a `deco_loot` pile.
- `Glyphid2GameTests.hiveSchematicAndScoutExpansionMatch`: the infected-hive scan now
  also allows `deco_loot` cells (bones branch ignores the loot flag).

## Assets / lang

7 item textures copied byte-for-byte from the original pack (`padlock`, `padlock_rusty`,
`padlock_reinforced`, `padlock_unbreakable`, `key_pair`, `pin`, `upgrade_muffler`) with
generated-parent item models; `key_kit` uses the `key_pair` texture as in the original.
`deco_loot` blockstate/model/loot-table already existed from the ladders slice and are
untouched. Lang fragments contain only the 7 new item keys per locale (original locale
text, English fallback where the original locale lacks the key — `fr_FR` for all seven;
`pin` is English-only in the original pack).

## Deviations / skipped

1. **Existing ladders `deco_loot` reused.** Its block uses `SoundType.STONE` (the original
   is `Material.iron`); its `LootPile.addItem` drops count-0 stacks (garbage-pool rolls
   of 0 are consumed but not stored) and syncs on every add. Both are pre-existing port
   behaviour, kept.
2. **Skipped pool entries** (definitions kept, resolve to nothing): `bottle_nuka`,
   `bottle_quantum`, `siox`, `wrench`, `defuser`, `canteen_vodka`, `taurun_*`,
   `ammo_container`, `powder_ash`, `casing_small_steel/small/buckshot`, `ammo_g40_he`
   (no `EnumAmmo.G40_HE` in the port), `gun_flaregun` + `g26_flare*` (flare layout).
   No substitutes invented.
3. **`LOOT_BOOKLET`/`LOOT_METEOR` layouts are no-ops** (no lore-book item, no MKU handler
   in the port).
4. **Wand container pools** outside the pile set roll the backup pool (original
   `ItemPool.getPool` fallback) until the other `ItemPools*` files are ported.
5. **Wand replace order**: lock+fill now run after the fake-player `setPlacedBy` rotation
   because the port storage crate unpacks (clears) its inventory there; the original
   fills first. Net effect is the original's.
6. **Muffler coverage**: only `IMuffled` cores accept the plug — currently the power3
   receiver family (`capacitor_bus`/capacitors, `charger`, `tesla`), the only port
   entities persisting a `muffled` flag. The original's universal
   `TileEntityLoadedBase.muffled` has no port-wide equivalent.
7. **Jacket pick bonus** is implemented by registry id (`hbm:jackt`/`jackt2` chest slot)
   but those armour items are unregistered in the port, so it never fires yet.
8. **Mass-storage locks** not wired (`UtilityEntity` has no lock state); vanilla
   `door_*` never had locks in the original.
9. **`ULTRA_LARP_MODE`** has no config system in the port; manual door toggling stays
   ungated (original default false) while locked doors remain power-proof.
10. **Padlock consumption is unconditional** (creative mode included), matching the
    original `stackSize--`; the counterfeit kit replaces the held slot exactly like the
    original (kit destroyed).
11. **Hive config gates** remain as documented by the hiveworld slice (defaults only:
    `enableHives=true`, `hiveSpawn=256`; no map-features or modded-dimension gate).

## Recipes / counts

New crafting recipes only (7 files listed above). Assembly (`all` 523 /
`available(POOL_PLATES)` 520 / `plate_copper` index 453) and anvil construction (112)
counts are unchanged — verified by the green suite, no test edits needed. Chem-plant
counts unchanged (no chem recipes). `BobmazonOffers` has no padlock/pin/muffler offers
and crate expectations are unchanged (both suites green); the garbage pile pool is the
only loot consumer of the new `pin` item.

## Tests (11, batch `world1`)

`World1GameTests`: `lootPoolDefinitionsMatchOriginal` (sizes, weights, pin/pipe/conserve
mapping, exact weighted picks at rolls 0/10/15/16, backup fallback),
`decoLootBlockAndPileNbt` (registration, plate shape, strength 0, bones pile, NBT
round-trip, break spill), `lootGeneratorNamedLayouts` (cap-nuke 13 with 1 round/10 cap
pairs/2 stimpaks, medicine 5, bones+unknown-fallback ranges, booklet/flare/meteor empty,
hive pile non-empty, filled piles not refilled), `padlockInstallsAndKeyUnlocks`
(cabinet: pin-less refusal, install pins/mod/consumption, re-lock refusal, wrong key,
matching key, `key_red`, unlock keeps pins), `pinPickingConsumesPin` (held-pin and
screwdriver-held paths, no-screwdriver refusal without consumption, lockMod 0 refusal),
`counterfeitKeyKitMakesTwoFakeKeys` (two fakes with pins, elaborate lock refusal),
`mufflerPlugAndPinItems` (charger plug/consume/second refusal/stone refusal, item values),
`doorAndCrateLockModes` (blast-door segment padlock -> core, generic-door locked-vs-power
passcode, crate padlock blocks automation faces), `wandLootFillsAndLocks` (padlock
recording on `wand_loot`, crate replacement filled with 3 items and locked 31337/0.1),
`hiveNestLootRolls` (roll 0 skulls, roll 1 four-bone piles, roll 2 five-item hive piles,
loot-disabled 229 wall), `lockRecipesAndAssets` (7 recipes present, unbreakable absent,
textures/models present, description ids).

Edited existing tests: `HiveWorldgenGameTests` (2 assertions, above) and
`Glyphid2GameTests` (1 assertion allowance). No counts in
`AssemblyGameTests`/`AssemblyDataGameTests`/`PipesGameTests`/`PartsAutoGameTests`/
`AnvilRecipePortGameTests.TOTAL_CONSTRUCTION` changed.

## Edited existing files (wiring only)

`block/door/BlastDoorEntity.java`, `block/door2/GenericDoorEntity.java`,
`block/door2/GenericDoorBlock.java` (+`coreEntity`), `block/crate/CrateEntity.java`,
`block/deco2/CabinetEntity.java`, `block/power3/PowerReceiver.java` (+`IMuffled`),
`block/ladders/LaddersRegistration.java` (LOOT public), `block/ladders/LootPile.java`
(public Entry/items), `block/glyphid/GlyphidHive.java` (nest loot),
`block/wands/WandLootBlock.java` (padlock recording), `block/wands/WandLootEntity.java`
(lock+fill), plus the two hive test files above. `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java` and the originals are untouched.

## Verification

From `wt-world1/port-1.20.1`, after deleting `run/world`:
`.\gradlew.bat build runGameTestServer --console=plain` — **2199 game tests, all passed**
(2188 pre-existing + 11 `world1`), `BUILD SUCCESSFUL in 9m 17s`. Full tail in
`merge/world1/TEST_OUTPUT.txt`. No known-flake rerun was needed on the final run.
Client rendering of the pile (existing ladders renderer) and lock sounds were not
exercised by the dedicated-server suite.
