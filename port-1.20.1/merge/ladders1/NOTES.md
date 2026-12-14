# Ladders, laboratory tiles and loot pile

`ModBlocks.java` lines 1451, 1563–1565 and 1943–1947 supply the literal hardness and resistance settings. The ladder constructor and loot pile inherit the old default stone step sound. `CraftingManager.java` lines 378–380 and 784–788 supply the eight recipes.

| ID | Original and port class | Hardness | Resistance | Sound | Mechanics and recipe |
| --- | --- | ---: | ---: | --- | --- |
| `ladder_copper` | `BlockNTMLadder` | 0.25 | 2 | Stone | Climbable, copper ingot center, yields 8 |
| `ladder_gold` | `BlockNTMLadder` | 0.25 | 2 | Stone | Climbable, gold ingot center, yields 8 |
| `ladder_steel` | `BlockNTMLadder` | 0.25 | 2 | Stone | Climbable, steel ingot center, yields 8 |
| `ladder_sturdy` | `BlockNTMLadder` | 0.25 | 2 | Stone | Climbable, plank center, yields 8 |
| `ladder_titanium` | `BlockNTMLadder` | 0.25 | 2 | Stone | Climbable, titanium ingot center, yields 8 |
| `tile_lab` | `BlockOutgas` | 1 | 20 | Glass | Break emission, no random ticks. Three rows of brick, asbestos ingot, brick yield 4 |
| `tile_lab_cracked` | `BlockOutgas` | 1 | 20 | Glass | Break emission, no random ticks. Four intact tiles in a diamond yield 6 |
| `tile_lab_broken` | `BlockOutgas` | 1 | 20 | Glass | Break, random tick and walking emissions. Four cracked tiles in a diamond yield 6 |
| `deco_loot` | `BlockLoot` | 0 | 0 | Stone | 16 × 1 × 16 pixels, stored stacks only, no recipe or creative entry |

Each ladder recipe surrounds its center with eight vanilla ladders. The ladder shape is 2/16 deep. Placement favors the clicked solid side, then tries north, south, west and east facing, matching Forge 1.7.10 `BlockLadder` metadata 2–5. Losing that support dislodges the ladder. Modern `LadderBlock` supplies support updates and waterlogging. All ladders and tiles drop one of themselves, including with Fortune.

`BlockOutgas.getGas()` selects `hbm:gas_asbestos` for all three tiles. The original rate 5 was a tick delay accessor with no self-scheduling. A tick tries one of six adjacent blocks. Only broken tiles random tick and give a 1/10 walking chance above with five `townaura` particles (modern `MYCELIUM`). No neighbor trigger. The port follows `block/radiation/Outgas.java` for air checks, non-Silk Touch harvest and late gas lookup. Gas placement stays inactive until that ID exists. The separate carried-item asbestos hazard of 1 for broken tiles lacks a port hazard type.

`LootPile` persists `count`, `itemN`, `xN`, `yN`, `zN` with modern stack NBT. Normal use removes the pile. Sneaking passes through on the server. Breaking or removing it releases each stack once at the bottom center. The client renderer uses each stack's model at the saved offset with the standard flat-item transform. Legacy special-case meshes are omitted. World generation and loot producers can populate the empty pile through `addItem`. This slice adds no world generation. The eight new PNGs and existing `block_steel.png` were compared byte for byte with the originals.

## Merge and verification

- `LaddersRegistration.register(IEventBus)` is guarded and called by the mod construct event. Building Blocks holds the eight visible items.
- Include `#hbm:ladders_mineable` in the shared pickaxe tag at merge for mining speed. Until then the lab tiles check the vanilla stone harvest rule, following the decorative pipes slice. The new additive `minecraft:climbable` tag works directly.
- Merge the ten `lang_*.json` fragments into their corresponding locales. English source names fill all nine missing French entries and the missing German, Italian and Polish loot pile names.
- `LaddersGameTests` has eight tests covering registry pairs, values, tags, shapes, drops, placement, support loss, random tick flags, pile sync, click, break and all eight recipes. Client rendering was not exercised by the server.
- `TEST_OUTPUT.txt` records two clean-world runs of `.\gradlew.bat build runGameTestServer --console=plain` after correcting the placement fixture. Each completed 1,654 tests with all eight new tests passing. Both returned failure for `custommissilefliesanddetonateswiththewarhead` and `exposurechamberhullandbreak` (clear footprint rejected). The latter was previously observed in `merge/crates1/NOTES.md`. No existing tests were edited.
