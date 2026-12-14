# Forgotten, jungle and red room blocks

`JungleRegistration.register(IEventBus)` is guarded and called by the MOD bus at `FMLConstructModEvent`. The slice needs no `HbmPort.java` edit. Merge `#hbm:jungle1_mineable` into the shared pickaxe tag and overlay the ten `lang_*.json` fragments on the matching locales. This worktree keeps both shared resources untouched. The `Deco2GameTests` check that required `brick_forgotten` to remain absent now verifies its registry identity alongside the existing blocks.

## Source values

The values follow `ModBlocks.java` lines 1528–1529 and 1584–1592 and the port's `DecoRegistration` convention of retaining the literal resistance argument. All nine use rock, stone sound and the correct-tool flag. Light is the 0–15 emission. Drop counts describe the loot table when harvested. Both forgotten blocks are unbreakable in survival.

| Block | Original → port | Hardness | Resistance | Light | Drop | Behaviour |
| --- | --- | ---: | ---: | ---: | --- | --- |
| `brick_forgotten` | BlockForgottenBrick → ForgottenBrick | -1 | 666666 | 0 | 1 same meta | Seven states. Empty hand takes one eternal coal from meta 3 and leaves meta 4. |
| `brick_forgotten_lock` | BlockForgottenLock → ForgottenLock | -1 | 666666 | 0 | 1 same meta | Three subtypes. Horizontal red key use cuts a 5×5×15 tunnel with a 3×3 opening and solid end at depth 14. Only the cracked key is consumed. `block.lockOpen` volume 1, pitch 1. |
| `brick_jungle_circle` | BlockBallsSpawner → JungleCircle | 15 | 360 | 0 | 1 self | Consumes a mech key, changes to cracked jungle brick and returns PASS. Optional BOT Prime spawn at x+0.5, 300, z+0.5 with vertical speed -1. |
| `brick_jungle_fragile` | FragileBrick → FragileBrick | 15 | 360 | 0 | none | Any entity collapses it immediately. Removal schedules six adjacent fragile neighbours after 8–11 ticks. |
| `brick_jungle_glyph` | BlockGlyph → VariantBrick | 15 | 360 | 0 | 1 same meta | Sixteen side designs, ordinary jungle caps and original ItemGlyphBlock tooltips. No effect in BlockGlyph. |
| `brick_jungle_mystic` | BlockOre → JungleOre | 15 | 360 | 5 | 1 self | Living entities receive taint for 300 ticks at amplifier 2. |
| `brick_jungle_ooze` | BlockOre → JungleOre | 15 | 360 | 5 | 1 self | Living entities receive radiation for 300 ticks at amplifier 9. |
| `brick_jungle_trap` | TrappedBrick + TileEntityTrappedBrick → TrappedBrick + TrapDetector | 15 | 360 | 0 | 1 meta 0 | Fifteen variants. Players trigger one use, a click at 0.3 volume and 0.6 pitch, then ordinary jungle brick. |
| `brick_red` | BlockRedBrick → RedBrick | 0 | 10000 | 0 | none | Default hardness. Piston-style placement, faces 0–5, plain 6–15. Corrupted impact on 15 opens the shaft. |

The two BlockOre blocks also preserve the neighbour update over `ore_oil_empty`, replacing themselves with the empty deposit and the lower block with `ore_oil`. Neither has a Fortune multiplier or passive chunk radiation. The metadata blocks use integer `meta` and vanilla `BlockStateTag`. The original lock declares an unused constant 3 but advertises only three subtypes, 0–2. Trap drops follow inherited damage 0. Fragile removal schedules once through `onRemove`, avoiding redundant scheduling from the old walk and tick callbacks.

## Traps and missing dependencies

* Step variants 1 and 5 place fire and web in replaceable space. Variant 3 applies 10 damage in the block above and plays `entity.slicer` at 1/1. `spikes` is looked up conditionally and its original damage source is absent, so damage uses generic. Variant 4 has power 1 with no terrain damage.
* Variants 8 and 9 roll independently at 50% within ±3 on each axis for normal, cracked and lava jungle brick, producing ooze and mystic respectively. Variants 10 and 11 give slowness and weakness for 300 ticks at amplifier 2.
* Detectors check every server tick. Variants 0 and 14 watch 3×3×3 below. The original nine reinforced-stone `EntityRubble` spawns are unavailable, so 0 clicks and resets. Variant 14 spawns three cave spiders one block down. Variant 7 watches the central 0.2–0.8 square down three and fills three blocks with concrete pillar. Variant 13 watches 3×1×3 above and spawns one zombie with equal rolls for `chernobylsign`, `cobalt_sword`, `cmb_hoe` and drop chance 1. The missing sign roll leaves its hand empty.
* Variants 2, 6 and 12 choose a shuffled horizontal air face, extend a central 0.4–0.6 box by three or fall back to the block volume. The first two spawn an arrow one block out moving at speed 1, with 60 seconds of fire for 6. Poison dart 12 has no payload upstream.
* `entity_balls_o_tron` is the original `EntityMappings` ID. The port lacks BOT Prime, so the circle currently only consumes the key and cracks. Three hidden stack-size-one key items reproduce the `ModItems` IDs and textures. Custom lore handling is omitted. No recipe was found for the nine blocks. The mech key recipe needs missing `ingot_meteorite_forged` and the red key needs the missing pedestal system and selenium steel secrets.
* `RedBrick.corruptedImpact` checks meta 15 and builds a 9×9×15 shell four blocks inward and twelve down, preserving the entrance wall from height 10 to 13 except the two doorway blocks. The original callers `EntityBulletBaseMK4` and `EntityBulletBeamBase` require `config.corrupted`. The port lacks that flag and the red keyhole generator. The method is directly testable but has no gameplay caller. The pedestal at floor +1 and red-room item pool are missing.

## Assets and verification

The nine blockstates, 38 block models, 12 item models, nine loot tables and one tag reference original textures. All 42 added texture files including animation metadata were compared byte for byte. Existing `brick_jungle.png` was also checked. All generated JSON parsed and model and texture references resolved. Missing locale entries fall back to original English when available. `brick_forgotten_lock` has a name only in `pt_BR.lang`, so only that fragment defines it.

`JungleGameTests` covers registrations and drops, coal extraction, both keys and tunnel geometry, circle transformation, fragile propagation, glyph metadata, both contact effects, trap detector allocation and reset, and the red shaft. See `TEST_OUTPUT.txt` for the build and server log.

After removing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` completed 1,669 tests. All ten jungle tests passed. Only the known `custommissilefliesanddetonateswiththewarhead` failure remained, so Gradle returned a failure for `runGameTestServer`. The client was not launched.
