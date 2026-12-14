# NTM anvils for Forge 1.20.1

`AnvilRegistration.register(modBus)` already runs from the mod constructor. Merge the ten `lang_*.json` fragments into the matching locale files and retain the `#hbm:anvils_mineable` entry in the shared pickaxe tag. No additional Java wiring is needed.

## Original values

`ModBlocks` supplies `Material.iron` for every row. `NTMAnvil` supplies hardness 5, resistance 100 and `soundTypeAnvil`. The first eight rows each have two ordered tier 1 smithing recipes in `inventory/recipes/anvil/AnvilRecipes`. Put one iron or lead HBM anvil on the left and ten of the indicated ingot on the right. Each produces one anvil. `main/CraftingManager` supplies the last row.

| Block | Tier | Hardness / resistance | Ingredient or shaped recipe |
|---|---|---|---|
| `anvil_desh` | OIL 3 | 5 / 100 | DESH (WorkersAlloy), `ingot_desh` |
| `anvil_ferrouranium` | NUCLEAR 4 | 5 / 100 | Exact `ingot_ferrouranium` |
| `anvil_saturnite` | RBMK 5 | 5 / 100 | BIGMT, `ingot_saturnite` |
| `anvil_bismuth_bronze` | RBMK 5 | 5 / 100 | BBRONZE, `ingot_bismuth_bronze` |
| `anvil_arsenic_bronze` | RBMK 5 | 5 / 100 | ABRONZE, `ingot_arsenic_bronze` |
| `anvil_schrabidate` | FUSION 6 | 5 / 100 | SBD, `ingot_schrabidate` |
| `anvil_dnt` | PARTICLE 7 | 5 / 100 | DNT, `ingot_dineutronium` |
| `anvil_osmiridium` | GERALD 8 | 5 / 100 | OSMIRIDIUM, `ingot_osmiridium` |
| `anvil_murky` | 1916169 | 5 / 100 | `UUU/UAU/UUU` with `anvil_steel` at A and `undefined` at U |

## Port details

- Forge 1.20.1 uses metal map color, correct-tool drops and pickaxe mining for iron material. The original sets no special harvest level, weight, durability, wear or usage limit. All nine reuse the falling block, gold tier tooltip and player menu. The source has no tile entity. GameTests require `hasBlockEntity()` to be false.
- Selection and collision in sixteenths run from (0,0,4) to (16,12,12) for north and south, and (4,0,0) to (12,12,16) for east and west. The player faces the placement direction.
- Seven Ore Dictionary inputs use `forge:ingots/<material>` tags named after the port items, including `desh` for WorkersAlloy. Ferrouranium uses the original fixed item. `AnvilSmithingRecipe` now enforces the minimum stack size from `matchesRecipe(input, false)` for all upgrades, including steel.
- The smithing count assertion lives in `AnvilGameTests` and changes from 2 to 18. Construction counts and tier limits are unchanged. Nine new GameTests cover registry identity, physical properties, all facings, tier access to steel plates and fine copper wire, both upgrade bases and Murky crafting.
- All nine block PNGs match the source bytes. Murky uses the shared steel texture except on the OBJ Top group. Its OBJ differs from the existing port mesh only by two material switches. Client rendering has not been visually inspected.
- All nine French keys and the Polish Desh, Saturnite and two bronze keys are absent from the original locales. These 13 entries use the original English names. Other names come from the corresponding original language files.
