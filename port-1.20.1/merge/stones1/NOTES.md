# Stones and terrain

`StonesRegistration.register(IEventBus)` guards against repeat registration. Its mod bus subscriber handles construction in this worktree. The nine source blocks become 31 blocks and 31 BlockItems. All emit zero light. The table follows `ModBlocks` setter arguments and the port's convention of zero for omitted resistance, including the equivalent `sand_dirty` registration. Both keyholes have default zero hardness.

| ID | Original → port | Hardness | Resistance | Sound | Shape and behavior |
|---|---|---:|---:|---|---|
| `stone_biome` | BlockBiomeStone → BiomeStone | 5 | 10 | stone | Opaque cube. Top texture on both caps. Layered sides unless covered by the same variant. Drops itself. |
| `stone_keyhole` | BlockKeyhole → Keyhole | 0 | 0 | stone | Opaque cube with vanilla stone caps. Picks stone, drops cobblestone or itself with Silk Touch. Opens a red room. |
| `stone_keyhole_meta` | BlockRedBrickKeyhole → Keyhole.Brick | 0 | 10000 | stone | Opaque directional cube. Picks red brick, no normal drop. Opens a black room. |
| `stone_porous` | BlockPorous → Rock | 1.5 | 30 | stone | Opaque cube. Stone ore replacement tag. Drops cobblestone or smooth ordinary stone with Silk Touch. |
| `stone_resource` | BlockResourceStone → ResourceStone | 5 | 10 | stone | Opaque cube. Self drop except malachite. Chrysotile emits asbestos gas on ordinary harvest. Malachite drops `3 + fortune + nextInt(fortune + 2)` chunks, Silk Touch keeps the block. |
| `stalactite` | BlockStalagmite → Formation | 0.5 | 2 | stone | Crossed cutout planes, full selection, no collision or occlusion. Requires a solid underside above. |
| `stalagmite` | BlockStalagmite → Formation | 0.5 | 2 | stone | Same shapes. Requires a solid top below. Both break with drops on support loss. |
| `sand_mix` | BlockNTMSand → MixedSand | 0.5 | 0 | sand | Opaque cube. Two tick falling block, retains its variant, self drop. |
| `sand_boron_layer` | BlockLayering → BoronLayer | 0.1 | 0 | sand | No occlusion, zero light blocking. Outline `(meta + 1)/8`, collision `meta/8`. No drop. Accepts opaque support, leaves, complete layers, RBMK debris and destroyed Zirnox. Rejects ice and packed ice. |

## Metadata

The following lists are in metadata order starting at zero. The first entry uses the bare ID. Append an underscore and the listed name for all other entries.

| Base | Ordered enum values |
|---|---|
| `stone_biome` | desert, woodland |
| `stone_resource` | sulfur, asbestos, hematite, malachite, limestone, bauxite |
| `stalactite`, `stalagmite` | sulfur, asbestos, ice, snow, glyphid1, glyphid2, glyphid3 |
| `sand_mix` | boron, lead, uranium, polonium, quartz |

Formation drops in order are sulfur, asbestos powder, ice powder, snowball and three empty drops. `BlockStalagmite` has no growth or falling-entity tick. `BlockLayering` uses `layers=1..8` for `(meta & 7) + 1`. The original plain BlockItem places one layer. Increasing the depth and converting it to sand belongs to the separate extinguisher code. Brick orientation stays in `meta=0..15` for compatibility with `RedBrick`. Down and up use the red top on one face, north/south/west/east use the keyhole on that face, and 6–15 use the plain base. The nine source blocks have no tile entities of their own.

## Rooms and dependencies

Horizontal use with either red key builds the original 9×5×9 shell centered four blocks behind the clicked face and two down. Only a cracked key is consumed. Both rooms install the red door, play the lock sound and clean up item entities. Red rooms roll an inward keyhole, eight torches, five independent one-in-four decorations and a one-in-twenty armor pile. Black rooms retain the entrance wall, place a tablet and four independently rolled extras, and set marker 15 opposite the entrance when the floor is at least Y=15. The port's `LootPile` and display entity store the rewards.

The red pedestal uses the weights in `ItemPoolsRedRoom` among registered entries. Missing Trenchmaster armor falls back to NCRPA. The chunk and five room items are item forms with source art. The tablet and secret booklet do not implement their separate GUIs. No legacy achievement or optional extended logging integration is present. The modern falling engine handles loaded chunks and the modern world minimum. It does not reproduce the legacy instant-fall metadata loss. Porous stone participates in tag-based ore generation. An exact vanilla stone block comparison still tests only vanilla stone.

## Merge

* Include `#hbm:stones1_mineable` in the shared pickaxe tag and `#hbm:stones1_shovel` in the shovel tag. The local rock harvest check follows GeologyRegistration. Merge each of the ten `lang_*.json` fragments. Missing translations fall back to original English. Only pt_BR supplies biome names, so other locales retain the source biome keys.
* The 13 active recipes cover the five sand mixtures, four glass smelts, quartz arc furnace glass, limestone fireclay, limestone shredding and porous stone shredding. `recipes/` here contains the two additional original machine recipes for integration with the mixer and crystallizer. Their existing tests require exactly 45 and 3 recipes respectively, and the mixer explicitly lists bauxite solution as skipped. These two files are outside the runtime resources.
* No matching vitrified waste output, extinguisher ammunition, crucible or rock mill recipe implementation was available for the remaining references. World generation is outside this block slice. Original PNGs were copied byte for byte, including animation metadata where present. The red brick textures are shared with the jungle slice.
* `StonesGameTests` contains eleven GameTests. Run `.\gradlew.bat build runGameTestServer --console=plain` with a fresh `run/world`. See `TEST_OUTPUT.txt`.

## Verification

The final fresh-world build passed all 2,011 required tests in 6m 36s, including all 11 in the dedicated `stones1` batch. Its output starts at line 444 of `TEST_OUTPUT.txt`. The two preceding complete runs reported `nukeentitiesbecomevisibleafterthechunkticks` twice and `exactstoneringbecomesninecobblestone` once. Both passed after moving the stones tests into their own batch. The cause of those earlier failures is unconfirmed. No unrelated tests were edited.
