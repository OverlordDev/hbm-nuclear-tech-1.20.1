# PA1 particle accelerator, Forge 1.20.1

`com.hbm.port.block.pa.PARegistration` subscribes to `FMLConstructModEvent` and calls the guarded `register(IEventBus)`. Each `Kind` registers its own block, block item and block entity type. `PABlock` and `PAEntity` share the implementations of the six `BlockPA*` and `TileEntityPA*` classes from `machine/albion`. `PAPart` stores offsets to the core and `PAPort` forwards HE, fluid and sided inventory access. `Particle` replaces the nested source particle. `PAMenu` and `PAScreen` cover the five 176×204 GUIs.

## Original values and behavior

All six use hardness 5, resistance 10, metal sound, no occlusion and zero light emission. The pickaxe tag includes `#hbm:pa1_mineable` for the cores and shell. Dimensions below follow beam length × height × width. Placement raises the core by half the height rounded down and uses zero horizontal offset. With north facing, the beam travels west.

| ID and original class suffix | Size | Ports | Slots | HE stored / per operation | Behavior |
| --- | --- | ---: | ---: | ---: | --- |
| `pa_source` / PASource | 9×3×3 | 10 | 5 | 10,000,000 / 100,000 | One item per slot. Launch five blocks from center, return containers to 3 and 4. Advance 1 + clamp(momentum / 1000, 0, 9) steps per tick. Pause in unloaded chunks. |
| `pa_detector` / PADetector | 9×5×5 | 5 | 5 | 1,000,000 / 100,000 | Require zero defocus, HE and cooling. Spend HE before checking recipe and minimum momentum. Accept either input order. Preserve SUCCESS with no products on blocked output or missing containers. |
| `pa_dipole` / PADipole | 3×3×3 | 8 | 2 | 2,500,000 / 100,000 base | Select lower below threshold, otherwise upper or redstone override. Straight adds 3 and bypasses range penalties. Turns reset distance. Exit two blocks from center. |
| `pa_quadrupole` / PAQuadrupole | 3×3×3 | 4 | 2 | 2,500,000 / 100,000 base | Add 3 distance and subtract 100 defocus, floor zero. |
| `pa_rfc` / PARFC | 9×3×3 | 6 | 1 | 1,000,000 / 250,000 | Add 9 distance, 100 momentum and 100 defocus. Crash only above 1000 defocus. |
| `pa_beamline` / PABeamline | 3×1×1 | 0 | 0 | 0 / 0 | One-way travel adds 3. Screwdriver toggles the saved window. Passage sets flash to 2, decaying 0.25 per tick. |

`TileEntityCooledBase` applies to all except beamline. Slot 0 charges from batteries. Cold perfluoromethyl and return perfluoromethyl have 4000 mB each. Start at 293 K, warm by 2.5 K per tick capped at 293 K, then cool up to 7.5 K toward 123 K at 0.5 K/mB. Limit conversion by cold supply and return space. Maintenance costs 5 mB/tick. NBT saves inventory, tanks, power, temperature, dipole controls, window and in-flight particle data where applicable.

`ItemPACoil.EnumCoilType` maps to four unstackable items. Momentum range and dipole minimum distance are gold 0–2200 / 15, niobium 1500–8400 / 21, BSCCO 7500–15000 / 27 and chlorophyte 14500–75000 / 51. Each missed minimum multiplies cost by 10. Exceeding maximum momentum crashes the particle except on a straight dipole pass. Both magnets require a coil.

## Recipes and integration

`AssemblyMachineRecipes` supplies all six machines plus gold and chlorophyte coils. Each costs 100 HE/tick over 400 ticks except beamline at 200 ticks. Hard plastic accepts PC or PVC. Default recipes are unpooled. `AssemblyGameTests` and `AssemblyDataGameTests` retain exact comparisons updated for eight additions, from 169 to 177 total, 166 to 174 available and copper index 116 to 124.

`Particle.Recipe` implements nine defaults from `ParticleAcceleratorRecipes`. Hydrogen + copper → amat at 300, amat pair → aschrab at 400, aschrab pair → dark at 10000, hydrogen + amat → muon at 2500, hydrogen + lead → Higgs at 6500, muon + Higgs → tachyon at 5000, muon + dark → strange at 12500, strange + magic powder → sparkticle and dust at 12500, chicken pair → two nuggets at 100.

Three collisions await missing items. Copper + U-238 billet at 10000 needs proto singularity alongside tiny nuclear waste. Sparkticle + Higgs at 70000 needs digamma. Expensive gold dust + SBD ingot at 10000 needs the expensive-item variants including degenerate matter and the SBD ingredient. Niobium and BSCCO coils lack their dense wire recipes. Both coils are available from creative inventory.

## Merge and limitations

Merge the ten `lang_*.json` fragments into their corresponding locales. Missing translations use original English text. The 15 PNGs (six machine, five GUI, four coil) are byte-identical to the originals. Forge OBJ models translate vertices to block coordinates and add materials. `BeamlineRenderer` draws the window glass separately. Static item transforms, tank fills, dipole controls and flash rendering are client adaptations. A dedicated server does not verify their appearance.

The port uses cuboid shell collision and standard block interaction in place of the legacy custom outlines and placement preview. Menu data and block events replace the old packet broadcasts. The collision list is built in. Legacy recipe-file overrides, NEI `ParticleAcceleratorHandler`, optional 528 pools, OpenComputers, redstone over radio, satellite events and achievements are outside this slice. The source-to-detector test uses a source core at the edge of the template. Separate tests place and remove full shells for all six blocks.
