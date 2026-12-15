# Collectibles

Each path below names both a block and a BlockItem in the `hbm` namespace. Meta is the old item damage or tile `type` ordinal. The old placed block metadata encoded yaw separately. The two `NONE` entries keep the base paths and stay hidden from creative inventory. The other 29 entries appear in Functional Blocks.

| Original | Meta | Enum | Registry path | Title or label |
|---|---:|---|---|---|
| BlockBobble | 0 | NONE | `bobblehead` | — |
| BlockBobble | 1 | STRENGTH | `bobblehead_strength` | Strength |
| BlockBobble | 2 | PERCEPTION | `bobblehead_perception` | Perception |
| BlockBobble | 3 | ENDURANCE | `bobblehead_endurance` | Endurance |
| BlockBobble | 4 | CHARISMA | `bobblehead_charisma` | Charisma |
| BlockBobble | 5 | INTELLIGENCE | `bobblehead_intelligence` | Intelligence |
| BlockBobble | 6 | AGILITY | `bobblehead_agility` | Agility |
| BlockBobble | 7 | LUCK | `bobblehead_luck` | Luck |
| BlockBobble | 8 | BOB | `bobblehead_bob` | Robert "The Bobcat" Katzinsky |
| BlockBobble | 9 | FRIZZLE | `bobblehead_frizzle` | Frooz |
| BlockBobble | 10 | PU238 | `bobblehead_pu238` | Pu-238 |
| BlockBobble | 11 | VT | `bobblehead_vt` | VT-6/24 |
| BlockBobble | 12 | DOC | `bobblehead_doc` | The Doctor |
| BlockBobble | 13 | BLUEHAT | `bobblehead_bluehat` | The Blue Hat |
| BlockBobble | 14 | PHEO | `bobblehead_pheo` | Pheo |
| BlockBobble | 15 | ADAM29 | `bobblehead_adam29` | Adam29 |
| BlockBobble | 16 | UFFR | `bobblehead_uffr` | UFFR |
| BlockBobble | 17 | VAER | `bobblehead_vaer` | vaer |
| BlockBobble | 18 | NOS | `bobblehead_nos` | Dr Nostalgia |
| BlockBobble | 19 | DRILLGON | `bobblehead_drillgon` | Drillgon200 |
| BlockBobble | 20 | CIRNO | `bobblehead_cirno` | Cirno |
| BlockBobble | 21 | MICROWAVE | `bobblehead_microwave` | Microwave |
| BlockBobble | 22 | PEEP | `bobblehead_peep` | Peep |
| BlockBobble | 23 | MELLOW | `bobblehead_mellow` | MELLOWARPEGGIATION |
| BlockBobble | 24 | ABEL | `bobblehead_abel` | Abel1502 |
| BlockBobble | 25 | WOLF | `bobblehead_wolf` | Wolf |
| BlockPlushie | 0 | NONE | `plushie` | — |
| BlockPlushie | 1 | YOMI | `plushie_yomi` | Yomi |
| BlockPlushie | 2 | NUMBERNINE | `plushie_numbernine` | Number Nine |
| BlockPlushie | 3 | HUNDUN | `plushie_hundun` | Hundun |
| BlockPlushie | 4 | DERG | `plushie_derg` | Dragon |

## Behavior

`CollectRegistration.register(IEventBus)` is guarded and called from the mod's construct event. `CollectBlock` stores the variant in the registry ID and rotation in `rotation=0..15`. Placement uses `floor((yaw + 180) * 16 / 360 + 0.5) & 15`. Each quarter turn adds four steps. The renderer rotates about negative Y by `22.5° × rotation + 90°`.

Both families have hardness 0, explosion resistance 0, no occlusion and no tool requirement. The last resistance setter in the original plushie registration overrides the earlier 500000 value. Bounds below are in sixteenths.

| Original class | Material / step sound | Selection and collision | Placed model scale |
|---|---|---|---|
| BlockBobble | Iron / STONE | (5.5, 0, 5.5) to (10.5, 10, 10.5) | 0.25 |
| BlockPlushie | Cloth / WOOL | (0, 0, 0) to (16, 16, 16) | Yomi 0.5, Number Nine 0.75, Hundun and Dragon 1, NONE invisible |

Pick block preserves the variant. Ordinary loot pools are empty. A noncreative player breaking a display spawns one matching item at `(x + 0.5, y, z + 0.5)` with zero velocity. Harvest awards one mining stat and 0.025 exhaustion. Creative breaks spawn nothing.

Bobbleheads open a nonpausing 300 × 150 inspection screen with `block.bobble`, title, optional contribution and inscription. Mellow's name animates into `GEORGEWILLIAMPATON`. BOB uses the local JVM user name as in the original. Pedestals use the short label. Moving heads rotate by `sin(ms × 0.005)` and `cos(ms × 0.005)` degrees about X and Z. Pu-238 shine alpha is `0.1 + sin(ms × 0.001) × 0.05`.

Plushies show the original inscription in the tooltip. Use starts an 11-tick client squish with Y scale `1 - sin(t) × t × 0.025`, where `t` is remaining ticks minus partial tick. Dragon switches from ColonThree to Blep. The server plays `block.squeakyToy` at 0.25 volume or `block.hunduns_magnificent_howl` at 100 for Hundun, both at pitch 1.

## Integration and deviations

- Merge the ten `lang_*.json` fragments into their corresponding locales. Each has 31 keys. Bobbleheads share the original family translation. Plushie labels fill the translated `%s` slot. Missing translations fall back to English.
- `data/hbm/tags/blocks/collect1_mineable.json` lists the 26 iron bobbleheads for pickaxe tag integration. Shared tags and language files are untouched.
- `CraftingManager.java` lines 1062–1063 require `rag` for Yomi and Number Nine. Number Nine also needs `cigarette`. Those items are absent. `ShredderRecipes.java` line 330 needs unavailable `scrap_plastic` outputs. These recipes are omitted.
- The old structure tile transform randomized a nonzero type. This port handles block rotation and mirroring, with no legacy structure randomization or old save conversion.
- Original OBJ and PNG data use lowercase resource paths and modern block/item directories. Forge block entity and item renderers replace fixed-function OpenGL. Server tests do not verify client appearance, audio playback or the inspection screen.

## Verification

`./gradlew.bat build runGameTestServer --console=plain` passed on a fresh world in 9m 54s. All 1,875 required tests passed, including the eight in batch `collect1:1`. See `TEST_OUTPUT.txt` for the full run. The tests cover both registry mappings, properties and bounds, placement and rotation, interaction and pick block, inscriptions, survival harvest and creative breaks.

All 31 ordinal mappings matched the original enums. All 176 new resources matched their packaged bytes in both JARs. All ten locale fragments contained the same 31 keys.
