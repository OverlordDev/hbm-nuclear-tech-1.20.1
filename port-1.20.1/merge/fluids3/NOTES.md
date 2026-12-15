# Fluids3 merge notes

`com.hbm.port.block.fluids3.Fluids3Registration` registers itself on `FMLConstructModEvent`. A centralized merge can also call `Fluids3Registration.register(modBus)` once. The synchronized guard covers either order. Merge each `lang_<code>.json` into the corresponding `assets/hbm/lang/<code>.json`. The fragments use original names with English fallback, including the identical English names of the two lavas. Keep the additions to the vanilla pickaxe and armor bypass tags.

## Values from ModBlocks and com.hbm.blocks.fluid

The last pair gives the reported tick rate and the actual scheduled delay in ticks. Forge 1.7.10 `BlockFluidBase` schedules its field (`viscosity / 200`) directly. Corium overrides that field to 30. Light gives the fluid luminosity and full block emission. For q quanta and capacity Q, emission is `floor((q - 1) * luminosity / Q)`.

| Block | 1.7.10 class | Density | Viscosity | K | Light | Q | Rate / delay |
| --- | --- | ---: | ---: | ---: | --- | ---: | --- |
| acid_block | AcidBlock | 2500 | 1500 | 2773 | 5 / 3 | 4 | 5 / 7 |
| toxic_block | ToxicBlock | 2500 | 2000 | 2773 | 15 / 11 | 4 | 15 / 10 |
| sulfuric_acid_block | GenericFluidBlock | 1840 | 1000 | 273 | 0 / 0 | 8 | 5 / 5 |
| schrabidic_block | SchrabidicBlock | 31200 | 500 | 273 | 0 / 0 | 4 | 15 / 2 |
| mud_block | MudBlock | 2500 | 3000 | 2773 | 5 / 3 | 4 | 15 / 15 |
| corium_block | CoriumFinite via GenericFiniteFluid | 600000 | 12000 | 1500 | 10 / 8 | 5 | 30 / 30 |
| rad_lava_block | RadBlock via VolcanicBlock | 3000 | 3000 | 1300 | 15 / 11 | 4 | 15 / 15 |
| volcanic_lava_block | VolcanicBlock | 3000 | 3000 | 1300 | 15 / 11 | 4 | 15 / 15 |

All eight have hardness 0, stone sound, empty outline and collision, random ticks, no loot, and effective blast resistance 300 (legacy `setResistance(500F)` multiplies by 3 and the explosion getter divides by 5). Only corium resists replacement. All use the original animated still and flowing sprites. Corium, schrabidic and the lavas use the solid render layer. The others use translucent rendering.

## Behavior

`HazardBlock` owns scheduled and random ticks. `HazardFluid` exposes the fluid state with one registry identity per original fluid. `LegacyFlow` implements classic downward flow, four-way slope search, persistent sources and decay. Corium uses finite flow. The state stores positive quanta, equivalent to Q minus classic metadata or finite metadata plus one. Web contact applies vanilla cobweb movement multipliers. Doses below use `RadiationContamination` with `CREATIVE`, subject to the port's immunities and resistance.

- **Acid** webs and deals 10,000 acid damage per contact. Neighbor changes and post-flow checks remove every non-acid block on the six faces, including bedrock.
- **Toxic** webs and gives 1 rad per contact. A foreign liquid on a face during a neighbor update converts the toxic block to slaked Sellafite.
- **Sulfuric acid** deals 5 acid damage and halves vertical speed below -0.2. It stops items, applies 0.5 damage every 20 ticks, emits item clouds every 5 ticks and fizzes every 5 ticks. Dissolving a slime ball grants `hbm:sulfuric` to players in the item box expanded by 10 on each axis.
- **Schrabidic acid** webs, gives 1 rad and solidifies like toxic. Each display tick spawns a cyan aura particle within one block of the center on each axis.
- **Mud** webs everyone. It deals 8 armor-bypassing damage except to players wearing a matching full suit from `ArmorUtil.checkForHazmat` or `checkForHaz2`. It deletes adjacent foreign liquids on neighbor change. After flow it converts stone, stone bricks, stone brick stairs or legacy stone slabs to cobble (1/20), cobble to gravel (1/15), sandstone to sand (1/5) and terracotta to clay (1/10). It removes listed fragile materials and other blocks with resistance below 1.2.
- **Corium** webs, ignites for 3 seconds, deals 2 radiation damage and gives 1 rad. It falls, fills lower cells first, swaps with lighter hazard fluids, then divides volume among lower horizontal neighbors. Nonliquid erosion uses `floor(3 * sqrt(resistance))` as the one-in-N bound, always eroding below 1. A 1/10 cooling roll with no corium below yields `block_corium` 1/3 of the time and `block_corium_cobble` otherwise.
- **Volcanic lava** burns on contact. Neighbor changes convert water material to stone, logs and planks to waste variants, leaves to fire and diamond ore to volcanic gem ore. Cooling rolls 0–199. Rolls 0–1 give sulfur, 2 fluorite, 3 asbestos, 4 molysite, 5–14 a gated gem, otherwise basalt.
- **Radioactive lava** also gives 5 rad per contact. Diamond ore becomes Sellafite radioactive gem ore. Uranium and gneiss uranium become Sellafite schrabidium ore 1/5 of the time and scorched uranium ore otherwise. Cooling rolls 0–399. Rolls 0–1 give diamond, 2 emerald, 3–19 a gated radioactive gem, otherwise slaked Sellafite. All cooling products receive char 5–7.

Both lavas cool after flow only without the same lava below. Non-sources with fewer than two matching neighbors cool immediately. Otherwise a 1/5 roll requires fewer than five matching neighbors. Gems require all six faces occupied by matching lava or its base rock, fewer than three lava faces, and matching rock or lava ten blocks above. The five `ore_sellafield_*` blocks supply the missing products with legacy overlays, gem Fortune drops and 3–7 XP, or self drops for the two metal ores. The existing `machines5` scan recognizes both lava IDs (+150). `ore_volcano` is a separate fissure block explicitly excluded by `OreGameTests`. No block entity or direct crafting recipe was found for these eight blocks.

## Compatibility and limits

- Modern block tags, block classes and sound types approximate removed material categories, especially mud's wood, circuitry, glass, plants and other fragile materials. Modded blocks and waterlogged solids may classify differently. The unported mutation potion cannot grant its original mud exemption. Suit checks require the corresponding items to exist.
- Modern Forge handles fluid motion and surface interpolation. The unstacked surface uses `0.875 * q / Q`. Lava uses `lavaHurt()` on contact and sulfuric uses swim and drown flags. These custom fluid types do not reproduce every vanilla water or lava material query, fog or immersion effect. Legacy `IFluidBlock` container draining and bucket integration are outside this block port.
- Finite flow removes an empty center instead of wrapping metadata -1 to 15. Density swaps cover the ported hazard fluids. The old CoFH invalid cast workaround has no corresponding code path. Tick RNG replaces separately constructed Java random generators, preserving roll probabilities without reproducing random sequences.
- The sulfuric advancement uses a slime-ball icon and standalone challenge in place of the old achievement tree and custom icon. Ore char is stored in `SellafieldBlock.CHAR` but uses the port's single slaked background texture for all stages. The headless suite does not exercise client rendering or sound.

## Verification

From `port-1.20.1`, remove `run/world` and run `.\gradlew.bat build runGameTestServer --console=plain`. `TEST_OUTPUT.txt` contains the full run. `Fluids3GameTests` uses the existing `fluidvalves_layout` template for ten tests covering all eight types, physical properties and flow.
