# Barbwire1 merge notes

`BarbwireRegistration.register(IEventBus)` is guarded and also called by the mod construction subscriber. The package is `com.hbm.port.block.barbwire`. Merge the ten `lang_*.json` fragments into the corresponding locale files. No central Java entry point change is required.

## Original behavior

Values follow `blocks/ModBlocks.java` lines 1465, 1498, 1941 and 2074–2079, `blocks/generic` and `main/CraftingManager.java` lines 443–466. Resistance is the number passed to `setResistance`, following the port's `strength` convention. All nine inherit the default stone step sound and drop one of themselves. The iron blocks use the pickaxe tag. Ground-material sandbags use the shovel tag and allow hand harvesting.

| ID | Original and port class | Hardness / resistance | Contact or shape | Crafting output and inputs |
|---|---|---|---|---|
| `barbed_wire` | `BarbedWire` | 5 / 10 | 2 cactus | 16 from four fine steel wires at corners and four iron ingots at edge centers |
| `barbed_wire_acid` | `BarbedWire` | 5 / 10 | 2 cactus and 1 extra durability per player armor slot | 8 from a wire ring around a full peroxide tank (Fluid 24) |
| `barbed_wire_fire` | `BarbedWire` | 5 / 10 | 2 cactus and 1 second of fire on any entity | 8 from a wire ring around red phosphorus (`powder_fire`) |
| `barbed_wire_poison` | `BarbedWire` | 5 / 10 | 2 cactus and poison for 100 ticks, amplifier 2 | 8 from a wire ring around poison powder |
| `barbed_wire_ultradeath` | `BarbedWire` | 5 / 10 | 5 absolute `pc` and radiation for 100 ticks, amplifier 9 | 4 from wire corners, yellowcake edge centers and nuclear waste center |
| `barbed_wire_wither` | `BarbedWire` | 5 / 10 | 2 cactus and wither for 100 ticks, amplifier 4 | 8 from a wire ring around a wither skeleton skull |
| `sandbags` | `BlockSandbags` | 5 / 30 | Full height, X/Z 4–12 of 16, extends to each connected face | 4 from a polymer plate and three sand, shapeless |
| `rebar` | `BlockRebar` and `RebarEntity` | 15 / 20 | Full selection and collision, no support or climbing requirement | 8 from 2×2 steel bolts |
| `dungeon_chain` | `BlockChain` | 0.25 / 2 | Climbable without collision, wall or hanging support | 8 from a vertical column of three steel beams |

Wire has a full selection cube, empty collision and no block entity. Each contact calls web slowdown and multiplies current X/Y/Z motion by 0.15/0.1/0.15. Damage attempts use normal hurt cooldowns. Potion effects apply to living entities. Five variants reuse vanilla cactus. `ModDamageSource.pc` maps to the new `hbm:pc` with original message key, zero exhaustion, no scaling and the armor/effects bypass tags used for `cloud` in this port. The original renderer groups yaw metadata 4/5 and 2/3 into two axes.

Chain selection is X/Z 6–10 of 16 in the center, or 6–10 parallel to the wall and 0–2 or 14–16 against it. The bottom starts at 4 unless a solid top or aligned chain continues below. Placement prefers the clicked wall, then the chain above, a solid ceiling, then the last valid wall in north/south/west/east order. Removing matching support breaks the chain. Sandbags use a single rectangular selection and collision box even at corners.

## Integration and differences

- The original rebar tile uses a six-way network. The port's `FluidNodespace` discovers `IFluidReceiver` directly. The receiver traverses loaded neighbors at transfer time, accepts concrete only from above, reports demand 10,000 and shares up to 50 mB per lowest-layer link per transfer using the original integer target. Each link holds 1,000 mB and hardens on the next server tick. Saved target names replace numeric block metadata. The default is `concrete_rebar`. The separate rebar placer tool and its preview are outside this block slice.
- The client renders the synchronized concrete height through a block entity renderer. The original optional simple rod mode and client render limit are absent. The twelve-rod model, chain planes and sandbag bounds use the original dimensions. The wire OBJ is translated into block coordinates and assigned a Forge material. Eleven PNGs come directly from the original textures. Client appearance has not been visually tested.
- The original chain shredder output is one `powder_steel_tiny`. The crystallizer lookup handles one rebar plus 1,000 mB concrete in one tick with zero productivity after datapack recipes. This built-in conversion preserves the three-entry recipe list checked by `OreProcGameTests`. The other tools and machines that consume these blocks are outside this slice.
- French lacks all nine names and the `pc` message. Italian and Polish lack sandbags and rebar. Those entries use original English fallback text.
- The initial server launch failed before tests because `Stairs1Registration` copied `asphalt` before `Deco2Registration` ran. The stairs registers now attach at mod construction after their base registrations. Keep this ordering fix if the merge still registers stairs before the base blocks.

## Verification

Both fresh-world runs of the final code with `.\gradlew.bat build runGameTestServer --console=plain` completed 1,615 tests. All 13 `BarbwireGameTests` passed. The only failure on both runs was the existing `custommissilefliesanddetonateswiththewarhead`. Gradle completed `build` and exited 1 at `runGameTestServer`. See `TEST_OUTPUT.txt` lines 128 and 156–159 for the retry. Existing tests were untouched.

All 77 new JSON files parsed, all 39 state variants reference existing models, and 11 texture files matched the originals byte for byte. `git diff --check` passed.

| New Java file | Lines |
|---|---:|
| BarbedWire.java | 71 |
| BarbwireRegistration.java | 74 |
| BlockChain.java | 107 |
| BlockRebar.java | 27 |
| BlockSandbags.java | 48 |
| RebarEntity.java | 135 |
| RebarRenderer.java | 41 |
| BarbwireGameTests.java | 268 |

The resource groups contain 171 blockstate lines, 1,399 block model JSON lines, 718 OBJ and MTL lines, 455 item model lines, 171 loot lines, 186 recipe lines, 13 mining tag lines and 6 damage type lines. The ten language fragments total 120 lines. The final test log has 202 lines.
