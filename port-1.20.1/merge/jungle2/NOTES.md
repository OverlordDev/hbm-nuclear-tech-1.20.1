# Jungle2 — red room / corrupted shaft, BOT-Prime circle, tablet & booklets, Trenchmaster loot

Slice over the jungle1/stones1 work, closing the audit §C world line: *spikes damage source
generic, config.corrupted flag + red-keyhole generator missing (corruptedImpact callers dead),
BOT-Prime circle inert, tablet/secret-booklet GUIs unimplemented, Trenchmaster loot falls back
to NCRPA*.

## Merge calls

* `Jungle2Registration.register(IEventBus)` is guarded and the class self-registers from
  `FMLConstructModEvent` (`@Mod.EventBusSubscriber`, bus MOD), so this worktree needs **no**
  `HbmPort.java` edit. At merge, either keep the self-registration or add
  `Jungle2Registration.register(modEventBus)` to `HbmPort`; the guard makes a second call a no-op.
* No other registration changes: `clay_tablet` stays registered by `StonesRegistration` (its
  factory now builds the behavioural `ClayTabletItem` in place), and the damage type, worldgen
  features and biome modifier are data files (below). `HbmPort.java` needs no change for them.
* Data files added: `data/hbm/damage_type/spikes.json`,
  `data/hbm/worldgen/configured_feature/stone_keyhole.json`,
  `data/hbm/worldgen/placed_feature/stone_keyhole.json`,
  `data/hbm/forge/biome_modifier/stone_keyhole.json`, plus one line (`hbm:spikes`) in the shared
  `data/minecraft/tags/damage_type/bypasses_armor.json`.
* Overlay the ten `merge/jungle2/lang_*.json` fragments on the matching locales. Only new keys
  are included (verified absent from every port locale): `item.hbm.book_secret`,
  `item.hbm.trenchmaster_*`, `item.hbm.item_secret_aberrator/folly/glob`, `armor.moreAmmo`,
  `death.attack.spikes`, and all `book_lore.*` page/author/name keys. Locales the originals
  lack a key for (fr/pl trenchmaster names and `armor.moreAmmo`, fr `death.attack.spikes`,
  de/fr `book_lore.*`) simply omit it and fall back to English.
* Textures copied byte for byte from the 1.7.10 tree: `gui/guide_pedestal.png`,
  `gui/book/book_lore.png`, `item/book_secret.png`, `item/book_pages.png`,
  `item/trenchmaster_helmet/plate/legs/boots.png`,
  `item/item_secret_aberrator/folly/glob.png`. Item models added for the same nine items.
  The Trenchmaster *worn* armor layers stay the original `starmetal_1/2` files the port
  already carries; the original custom OBJ worn model (`trenchmaster_*.png` armor textures)
  has no port renderer and was not copied.

## Per-feature status

| Feature | Status | Where |
| --- | --- | --- |
| `BulletConfig.corrupted` + `setCorrupted` + clone | done | `weapon/BulletConfig.java` |
| Laser config `setCorrupted(true)` (original `XFactoryRocket.laser`) | done | `weapon/RocketsRegistration.java` |
| `corruptedImpact` callers: MK4 bullet `onImpact`, beam `onImpactBeam` | done | `BulletMK4Entity.hitBlock`, `BeamBulletEntity.applyBlockImpact` (both before the impact lambda, server only, as original) |
| Shaft pedestal + `TEMPORARY_GLUNCH_BEYOND_BLACK_ROOM_ITEM_POOL` reward | done | `RedBrick.corruptedImpact`/`shaftReward` |
| Red-keyhole worldgen (stone_keyhole in stone) | done | configured/placed feature + biome modifier (below) |
| Spikes damage source (`spikes`, bypasses armor) + trap use | done | `SpikesDamageType`, `data/hbm/damage_type/spikes.json`, bypasses_armor tag, `TrappedBrick` SPIKES |
| BOT-Prime circle spawn | fixed | `JungleOre.JungleCircle` — entity added to the level before `finalizeSpawn` so the 74 segments take the head's id, motionY −1 applied before and after |
| Clay tablet item + GUI | done | `ClayTabletItem` (seed stamping), `ClayTabletScreen`, `TabletRecipes` |
| Lore booklet (`book_lore`) item + GUI + loot wiring | done | `BookLoreItem`, `BookLoreScreen`, `LootGenerator.lootBooklet` |
| Secret booklet (`book_secret`) item | done | `SecretBookItem` (no GUI in the original; see Deviations) |
| Trenchmaster armor items + abilities + hurt/attack handlers | done | `Jungle2Registration`, `TrenchmasterArmorItem`, `TrenchmasterArmorHandler` |
| Red-room armor pile rolls Trenchmaster (no forced NCRPA) | done | items registered; `Keyhole`'s existing availability check now passes, original 1-in-5 NCRPA / 4-in-5 Trenchmaster roll unchanged |
| Remaining `item_secret` subtypes (aberrator/folly/glob) | done | flattened items, stones precedent |
| Falling-rocks trap spawns `EntityRubble` (jungle1 skip, now expressible) | done | `TrapDetector.trigger` FALLING_ROCKS; detector refactored to `check` → `trigger` mirroring `TileEntityTrappedBrick` |
| Cellular jungle dungeon (`CellularDungeonFactory.jungle`, `WorldConfig.jungleStructure`) | **still blocked** | whole cellular-dungeon + timed-generator + room subsystem; see Deviations |
| `hell_pellet` / `rebar` corrupted configs | **still blocked** | their guns/configs were not ported by the guns slices; only the laser carries `corrupted` |
| `spikes` *block* | still blocked | no `hbm:spikes` block exists port-side; the trap still applies the damage source when the block lookup misses |
| Clay tablet meta-1 variant (25% reveal) | still blocked | port clay tablet is a flattened single item; screen always reads meta 0 |
| `gun_aberrator` (tablet output) etc. | still blocked | tablet recipe *data* is complete; unregistered outputs/inputs render as empty slots |

## Generation and formula details

### Corrupted shaft (`BlockRedBrick.buildShaft`, called from both bullet bases)

Only a `brick_red` at meta 15 struck by a `corrupted` bullet/beam. Shaft centre is 4 blocks
along the hit-face opposite direction and 12 down; shell is 9×9×15 (floor/ceiling and walls
meta 6, interior air). The entrance wall (the side facing the shooter) is omitted for layers
10–13 (`i >= height - 5`), leaving the two doorway blocks; the hit block and the block below
it are destroyed. Counts: 550 wall blocks, 636 interior air cells. The centre cell at
floor+1 then receives a `pedestal` whose item is rolled from
`TEMPORARY_GLUNCH_BEYOND_BLACK_ROOM_ITEM_POOL` — aberrator part ×2 (weight 10), folly part ×2
(10), secret blueprint folder ×1 (10) — over whichever of those items are registered (all
three now are). The port's earlier `corruptedImpact` already matched the shell; the pedestal
was the missing piece.

### Red keyhole worldgen (`HbmWorldGen.generateSurface`, tail)

Per chunk: `rand.nextInt(4) == 0`, then one block at
`x = chunkX*16 + rand.nextInt(16) + 8`, `y = 12 + rand.nextInt(24)`, `z = chunkZ*16 + rand.nextInt(16) + 8`,
placed only where the existing block is replaceable ore-gen stone. Port form: ore feature
(size 1, discard 0, `block_match` minecraft:stone → `hbm:stone_keyhole`), placed with
rarity_filter chance 4 (≈1 attempt per 4 chunks), in_square, uniform height 12–35 absolute,
biome placement, injected into `#minecraft:is_overworld` at `underground_ores`. The +8 chunk
overflow of the original roll is not reproduced by the placement modifiers (in_square stays
inside the chunk); density and height range are the original values. The red/black room
generators themselves (`BlockKeyhole.generateRoom`, `BlockRedBrickKeyhole.generateRoom`) were
already ported by stones1 and are unchanged except that their availability checks now resolve.

### BOT-Prime circle (`BlockBallsSpawner`)

Mech key consumed (server), head spawned at `(x+0.5, 300, z+0.5)` with rotation 0 and
`motionY = -1`, `onSpawnWithEgg` → `finalizeSpawn` (74 segments, part numbers 0–73, head id),
circle becomes cracked jungle brick, interaction returns PASS/false. Port fix: the head is
added to the level *before* `finalizeSpawn`, because segments spawned inside it read
`getId()`, which in 1.20.1 is only assigned once the entity is in the level; the jungle1 code
finalized first, so segment head-tracking was broken even though the key was consumed.

### Spikes trap (`TrappedBrick.SPIKES`, `ModDamageSource.spikes`)

Places `hbm:spikes` above when replaceable (block still absent port-side), damages every
entity in the block above for 10 through `DamageSource("spikes")` with
`setDamageBypassesArmor()`, plays `entity.slicer` 1/1, clicks and resets to jungle brick.
Port damage type: message id `spikes`, exhaustion 0.1, scaling never, present only in the
`bypasses_armor` tag (not absolute — effects/enchantments still apply), death text
`death.attack.spikes` from the originals.

### Clay tablet (`ItemClayTablet`, `GUIScreenClayTablet`, `PedestalRecipes`)

First server right-click stamps `tabletSeed` (player RNG long) into the stack tag; the client
screen (142×84, `guide_pedestal.png`) reads recipe set `abs(meta) % 2`, picks
`set.get(new Random(seed).nextInt(set.size()))`, then for each of the 9 ring cells consumes
one `nextFloat()`: above the reveal chance (0.5, or 0.25 for meta 1) shows the hidden-cell
icon at (142+iconOffset, 16), otherwise the ingredient (empty slots use the (…, 0) icon;
unregistered port ids also fall back to it). Extra-condition icons at +120/+62: FULL_MOON
(…, 32), NEW_MOON (…, 48), SUN (…, 64); GOOD_KARMA/BAD_KARMA draw none, as in the original.
Output renders at centre−8, −20 with its name centred at −30 in white. Cells are at
+7+27·r / +7+27·l. The port's flattened tablet is always meta 0, so set 0 (11 recipes) and
50% reveal are the live path; set 1 (7 recipes) is present as data. Recipe data transcribes
all 18 `registerDefaults` recipes with port ids for the original stacks/ore-dict frames
(`plate_lead` for `PB.plate()`, `item_secret_selenium_steel` for the flattened subtype,
`weapon_mod_special_scope`, `ammo_folly_sm` for `ammo_secret[FOLLY_SM]`, `chunk_ore_moonstone`
for `chunk_ore[MOONSTONE]`, `hbm:chain` for `ModBlocks.chain`, `bigmt_mechanism` for
`BIGMT.mechanism()`); ids the port has not registered are documented still-blocked above.

### Lore booklet (`ItemBookLore`, `GUIBookLore`)

Stack NBT: `k` book key, `p` page count (short), `cov_col`, `tit_col`; `addArgs` stores
`a1…` under `p<page>`. Name is `book_lore.<k>.name` (`book_lore.test.name` when untagged);
tooltip adds `book_lore.author` formatted with `book_lore.<k>.author` when defined. Screen
272×182 (`gui/book/book_lore.png`): cover tinted by `cov_col` (default 0x303030), page pair
text from `book_lore.<k>.page.<n>` with page args, wrapped greedily at width 100 with `$`
forcing a break, colour 0x0F0F0F at +20/+20+9·l per line; page-turn areas at +24/+230, y+155
(18×10, hover icons 295/272), spread count `ceil(p/2)−1`. Acquisition in this slice:
`LootGenerator.lootBooklet` now creates `createBook("beacon", 12, 0x404040, 0xD637B3)` (the 12
beacon pages ship in the lang fragments), plus the `generateOfficeBook`/`generateLabBook`
helpers from `HbmChestContents` (5 office books cover 0x6BC8FF/title 0x0A0A0A; 5 lab books
0x1E1E1E/0x46EA44). The MKU handler's book generation stays with that unported handler.

### Secret booklet (`book_secret`, `ItemCustomLore`)

No right-click GUI exists in the original — the item is NEI-hidden, creative-tab-null except
a polaroid-ID-conditional tab (no port equivalent), stack size 64, name
`3-596-50802-9` in every locale, and a `$`-split `desc` tooltip that no locale defines.
Ported exactly so: plain item with the desc-tooltip logic, empty in practice.

### Trenchmaster armor (`ArmorTrenchmaster`, `ModItemsArmor`)

Material `HBM_TRENCH`: factor 150, defense {3, 8, 6, 3}, enchantment 0, repair `plate_iron`.
Helmet (cloned to all pieces): DAMAGE_BOOST 20t amp 2, DIG_SPEED 20t amp 1, JUMP 20t amp 1,
MOVEMENT_SPEED 20t amp 0, step size 1, rad resist 1.0, `FULL_PACKAGE` hazards; every piece
`setMaxDamage(0)` (undamageable). Worn layers are `starmetal_1` (legs `starmetal_2`).
Handlers, full set only: self-caused explosion damage → 0; attacks cancelled on
`nextInt(3) == 0` with a 0.5-volume break sound at pitch `1 + nextFloat()*0.5`. Tooltip adds
red `"  " + armor.moreAmmo`. VATS and the hat-hide flag are dropped (no `ArmorAbilities`
field, same as every other set). Red-room pile (`BlockKeyhole`): 1-in-20 rooms, then 1-in-5
NCRPA else Trenchmaster, four pieces at palette offsets 0,0,0 — unchanged code, now resolving
to Trenchmaster 4 times out of 5 instead of always falling back.

### Falling-rocks trap (`TileEntityTrappedBrick.FALLING_ROCKS`)

Nine `EntityRubble` at `(x−0.5+dx, y−0.5, z−0.5+dz)` for dx,dz ∈ 0..2, block
`reinforced_stone` meta 0, then click + reset. `EntityRubble` exists in the port since the
mobs slice, so this jungle1 skip is now wired (detector player scan unchanged).

## Items / blocks / loot added

| Id | Kind | Original values |
| --- | --- | --- |
| `book_secret` | item, stack 64, no creative tab | name `3-596-50802-9` |
| `book_lore` | item, stack 1, no creative tab | NBT book (above), texture `book_pages` |
| `trenchmaster_helmet/plate/legs/boots` | armor, combat tab | material/abilities above |
| `item_secret_aberrator/folly/glob` | item, stack 64 (original `ItemEnumMulti` default), no creative tab | flattened subtypes of `item_secret` |
| `clay_tablet` | existing id, behaviour added | seed stamp + screen |

No blocks, recipes or loot tables change. No recipe/asserted-count changes anywhere this
slice touches (assembly/chemplant/anvil/etc. counts in the task header are unaffected; no new
`BulletConfig` instances are created, so config ids do not shift).

## Test count updates

* `World1GameTests.lootGeneratorNamedLayouts`: `LOOT_BOOKLET` pile size **0 → 1**. The lore
  book item exists now, so `lootBooklet` piles the beacon book instead of nothing; this is
  the original behaviour, asserted exactly.
* `JungleGameTests.redRoomMarker`: the shaft centre cell (floor+1) is now the pedestal the
  original places there, not air; the assertion updated to the pedestal block (reward pool
  contents are asserted in the new batch).
* New batch `jungle2` (`Jungle2GameTests`, 10 tests): keyhole worldgen feature/biome wiring,
  spikes damage source + trap, corrupted shaft geometry/pedestal/reward determinism, laser
  beam builds the shaft, BOT-Prime circle spawn (74 segments, head ids, motionY −1), tablet
  seed/recipes/screen class, booklet create/pages/loot pile, Trenchmaster armor/equipment/
  loot pile, falling-rocks rubble, still-blocked absences. Screen classes are checked by
  classloader resource (dedicated server cannot load client `Screen` subclasses); their
  rendering is **client-unverified** like every other slice's screens.

## Deviations

* `hell_pellet` (762 electric) and `rebar` (.44) are the other two `setCorrupted(true)`
  configs in the originals; the guns slices did not port those configs/guns, so recreating
  them here would also shift `BulletConfig` sync ids for every later config. The flag, both
  entity callers and the laser are wired; the two configs remain still-blocked (test asserts
  exactly one corrupted config).
* The cellular jungle dungeon (3 stacked cellular floors at y 20/24/28 with a circle block
  placed by a timed job, gated by `WorldConfig.jungleStructure` in jungle biomes) is a
  whole subsystem (`CellularDungeonFactory`, `CellularDungeon`, `DungeonToolbox`,
  `TimedGenerator`, room generators) and is not expressible as a small slice; still blocked,
  asserted by absence of `hbm:jungle_dungeon`.
* Tablet meta-1 visuals (offset 84/16, 25% reveal, set 1 live path) need a meta-variant
  tablet item; the port's flattened `clay_tablet` has none. Data for both sets is complete.
* `ItemCustomLore`'s polaroid `.desc.P11` branch and the `book_secret` polaroid creative tab
  have no port system and no locale defines the keys; dropped (tooltip behaviour identical).
* Red/black room generation keeps the stones1 implementation (wall-torch substitution,
  weighted-pool renormalization over registered items); this slice only supplies the missing
  items it rolls (Trenchmaster, aberrator/folly) and the shaft pedestal. Legacy achievements
  and extended-logging lines from stones1 remain unported there.
* Trenchmaster tooltip renders only the original's added `armor.moreAmmo` line;
  `ArmorFSB.addInformation`'s full-set listing is not ported for any set.
* Screens (`ClayTabletScreen`, `BookLoreScreen`) are compile-checked and data-checked, not
  visually verified (no client run in this harness).
