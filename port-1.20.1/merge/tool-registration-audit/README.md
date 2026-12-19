# Tool registration audit

`ToolGameTests.originalToolsAreRegisteredOrDocumented` compares the 63 tool items declared in the original `ModItems` (pickaxe/axe/shovel/hoe/sword) with the item registry and pins the exact set of absent ids.

## Result

`schrabidium_pickaxe` is registered (creative tools tab, Russian name "Шрабидиевая кирка", recipe `data/hbm/recipes/schrabidium_pickaxe.json`).

Absent ids (snapshot in `KNOWN_ABSENT_TOOLS`):

- deliberately dropped: the deprecated `alloy_axe/hoe/pickaxe/shovel/sword` set;
- known gaps: `bismuth_axe`, `bismuth_pickaxe`, `chlorophyte_axe`, `chlorophyte_pickaxe`, `dnt_sword`, `mese_axe`, `shimmer_axe`, `volcanic_axe`, `volcanic_pickaxe`.

The client already carries renderer entries for the bismuth/chlorophyte/volcanic/mese tools, so their items are what is missing. The test fails if any other tool disappears, and also if one of the listed ids is registered without updating the snapshot.
