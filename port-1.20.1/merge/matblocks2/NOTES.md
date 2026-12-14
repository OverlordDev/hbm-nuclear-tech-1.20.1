# Material blocks 2

`MatBlocks2Registration.register(IEventBus)` has a guarded MOD-bus construct subscriber. Merge the shared tag additions and `radiation/source/HazardRegistry.java` with other slices. The ten `lang_*.json` fragments are for merging into the matching asset locales.

## Original values

All IDs have the `block_` prefix. All emit light 0. H/R uses the literal ModBlocks hardness and resistance. RAD shows stack hazard / chunk increment every 20 ticks. P means a required pickaxe with no minimum tier, S means a shovel is effective and hand harvest works, and hand means no tool requirement. Beacon bases are unconditional for Beaconable and both hazard classes here, including lithium by inheritance. Pillars are excluded.

|ID suffix|Original class|H/R|Sound|Tool|Beacon|RAD|Mechanics|
|---|---|---|---|---|---|---|---|
|lithium|BlockLithium|5/10|metal|P|yes|0|Six adjacent water checks on placement and neighbor change, no drop, centered power 15, terrain damage, no fire. Large rain smoke. Wet stack power 10.|
|magnetized_tungsten|BlockBeaconable|5/75|metal|P|yes|0|Static|
|polymer|BlockBeaconable|3/10|piston → stone|P|yes|0|Static|
|red_phosphorus|BlockHazardFalling|5/10|sand|S|yes|0|Normal falling delay of 2 ticks|
|rubber|BlockBeaconable|3/15|piston → stone|P|yes|0|Static|
|schrabidate|BlockHazard|5/600|metal|P|yes|15/1.5|Cyan fog, blindness 500 ticks, rare|
|schrabidium|BlockHazard|5/600|metal|P|yes|150/15|Cyan fog, blindness 500 ticks, common|
|schrabidium_cluster|BlockRotatablePillar|5/60000|stone|P|no|0|X/Y/Z axis, rare|
|schrabidium_fuel|BlockHazard|5/600|metal|P|yes|58.5/5.85|Cyan fog, blindness 50 ticks, rare|
|schraranium|BlockHazard|5/250|metal|P|yes|15/1.5|Cyan fog, blindness 500 ticks, rare|
|solinium|BlockHazard|5/600|metal|P|yes|175/17.5|Cyan fog, blindness 500 ticks, rare|
|starmetal|BlockBeaconable|5/400|metal|P|yes|0|Static|
|tcalloy|BlockBeaconable|5/70|metal|P|yes|0|Static|
|tritium|BlockRotatablePillar|3/2|glass|hand|no|0|X/Y/Z axis|
|white_phosphorus|BlockHazard|5/10|stone|P|yes|0|Dry carrier burns for 50 seconds|
|yellowcake|BlockHazardFalling|5/10|sand|S|yes|10.5/1.05|Emits before falling, 20-tick delay|

Sources are `blocks/ModBlocks`, `blocks/generic/Block*`, `inventory/OreDictManager.DictFrame`, `hazard/HazardRegistry`, `hazard/type/HazardType*` and `main/ClientProxy`. The block factor is 10. Yellowcake uses U × 10 × 3. The original rare list repeats schraranium and omits schrabidium. No tweezers or explosion override exists in the two generic hazard classes.

## Crafting

`data/hbm/recipes/matblocks2` contains 24 shaped recipes from `crafting/MineralRecipes`. Each full 3×3 grid packs into one block and a single block unpacks into nine. The eight matching `ingot_` suffixes are magnetized_tungsten, polymer, rubber, schrabidate, schrabidium, schrabidium_fuel, solinium and tcalloy. Lithium uses `lithium`, red phosphorus uses `powder_fire`, white phosphorus uses `ingot_phosphorus` and yellowcake uses `powder_yellowcake`.

Skipped both directions for schraranium and starmetal because `ingot_schraranium` and `ingot_starmetal` are absent. The cluster also needs `ingot_starmetal`. No original tritium block crafting recipe was found. `ArmorRecipes` needs absent `starmetal_legs` and `starmetal_boots` for the BJ pieces. Ore-dictionary `SA326.block()` consumers in `ToolRecipes` and `ConsumableRecipes` lack the four schrabidium tool outputs and `apple_schrabidium` metadata 2. The axe and pickaxe also need missing `blades_desh`.

## Adaptations and limits

The port uses stone for legacy piston sound, cyan mycelium particles for EntityAuraFX and Forge water fluid tags including waterlogged neighbors. The lithium placement check runs after block insertion. Falling delay uses the resolved hazard immediately, avoiding the original shared mutable field's first-placement timing quirk. Item effects use vanilla inventory and dropped-item hooks with the port's mask and armor light protection and original default settings. The legacy reacher item, global hazard switches and full living-inventory scanner are unavailable here. Radiation follows the existing stack lookup and placed-block API. Client particles and sounds were not visually or audibly tested. French lacks 13 original names and falls back to en_US except for magnetized tungsten, schrabidium and yellowcake.

## Files and verification

Java line counts are 188 for `MatBlocks2Registration`, 60 for `HazardStorageItem`, 204 for `MatBlocks2GameTests` and five added lines in `HazardRegistry`. The three shared vanilla tag files gain pickaxe and beacon references and two shovel entries. Slice tags are 18 lines for mineable and 19 for beacon. The 14 cube and two pillar blockstates use 7 and 16 lines each, block models 6 and 7, all 16 item models 3, all 16 loot tables 19, packing recipes 17, unpacking recipes 15 and all ten locale fragments 18. All 18 PNGs were byte-compared with the originals.

After clearing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` completed 1,545 GameTests with 1,543 passing, including all ten mat2 tests. `TEST_OUTPUT.txt` contains the final 210-line run. Both runs failed only in `AssetGapContentGameTests`. `auditLoot` expects 25 in section 2a and HEAD's `merge/audit_assets/REPORT.md` contains 22. `fragmentCoverage` expects 105 in 3a and the report contains 102. Its subsequent 3b check expects 27 and the report contains 25. These inputs and tests were left intact. No listed flaky test failed.
