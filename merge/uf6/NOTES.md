# Yellowcake -> UF6 / PUF6 port (Minecraft 1.20.1 / Forge 47.4.29)

Ported from `com.hbm.inventory.recipes.ChemicalPlantRecipes` (the `chem.yellowcake`,
`chem.uf6` and `chem.puf6` entries at the start of `NUCLEAR PROCESSING`),
`com.hbm.items.ModItems.powder_yellowcake`, `com.hbm.inventory.fluid.Fluids.UF6/PUF6`,
the `item.powder_yellowcake.name` / `hbmfluid.uf6` / `hbmfluid.puf6` language keys and
`assets/hbm/textures/items/powder_yellowcake.png`.

## Files

Java, package `com.hbm.port.material.uf6`:

- `Uf6Registration` - the `powder_yellowcake` deferred item and the creative-tab entry.
- `Uf6RegistrationHook` - temporary mod-bus subscriber that self-registers the slice
  because `HbmPort` is owned by the merge step and was not edited.
- `Uf6GameTests` - five contract tests (item, fluids, recipes, one full operation, skip
  probes).

Other Java:

- `com.hbm.port.api.fluid.HbmFluids` - appended `UF6` (id 30) and `PUF6` (id 31) with
  the original colour, temperature and traits; the id list in the class Javadoc was
  extended.
- `com.hbm.port.machine.chemical.ChemicalPlantRecipes` - the three names left
  `SKIPPED_NAMES` (75 -> 72 entries); the list order is otherwise unchanged.
- `com.hbm.port.machine.chemical.ChemicalPlantGameTests` - recipe count 7 -> 10, skip
  list 75 -> 72 and the class Javadoc were updated. No assertion was weakened.

Resources:

- `data/hbm/recipes/chemical_plant/chem_yellowcake.json`
- `data/hbm/recipes/chemical_plant/chem_uf6.json`
- `data/hbm/recipes/chemical_plant/chem_puf6.json`
- `assets/hbm/textures/item/powder_yellowcake.png` - byte-for-byte copy of the original
  16 x 16 RGBA texture (308 bytes), moved from the 1.7.10 `textures/items` directory.
- `assets/hbm/models/item/powder_yellowcake.json` - standard `minecraft:item/generated`
  model, like the other ported powders (they had no model in the source tree either).
- `merge/uf6/lang_<code>.json` - ten locale fragments.
- `merge/uf6/TEST_OUTPUT.txt` - tail of the verification run.
- `port-1.20.1/uf6_test_run.log` - full `build runGameTestServer` log.
- `port-1.20.1/build_uf6_lang.py` - generator for the locale fragments, script-relative
  paths, UTF-8 without BOM.

## Registration

`Uf6Registration.register(IEventBus)` registers the deferred item register and is
idempotent. `HbmPort` was not edited, so `Uf6RegistrationHook` is an
`@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)` class initialised by Forge during mod
construction, before any registry event; its static initializer calls
`Uf6Registration.register(FMLJavaModLoadingContext.get().getModEventBus())`.

Merge step: add `Uf6Registration.register(modBus);` to the `HbmPort` constructor and delete
`Uf6RegistrationHook.java`; the guard makes the extra call harmless.

Item id `hbm:powder_yellowcake`, plain `Item` (the original had no behaviour), default
64 stack size, description key `item.hbm.powder_yellowcake`; original `MainRegistry.partsTab`
maps to the 1.20.1 `INGREDIENTS` tab.

## Transferred values

Fluids (`new FluidType(name, color, p, f, r, EnumSymbol.RADIATION)` with no `setTemp`,
so both keep `FluidType.ROOM_TEMPERATURE = 20`). The original p/f/r ints and the radiation
symbol are not stored by the port's `HbmFluid`, which only carries the acid flag; the trait
data below is what consumers read.

| fluid | id | colour | temperature | traits |
| --- | --- | --- | --- | --- |
| `UF6` | 30 | `0xD1CEBE` | 20 | `GASEOUS`, `FT_VentRadiation(0.2F)`, `FT_Corrosive(15)` |
| `PUF6` | 31 | `0x4C4C4C` | 20 | `GASEOUS`, `FT_VentRadiation(0.1F)`, `FT_Corrosive(15)` |

Ids are appended after `COOLANT_HOT` (29), so every earlier id stays stable.

Chemical plant recipes (`GenericRecipe.setup(duration, power)`; all fluid pressures are 0,
the `FluidStack` default; item output chance is the default 1.0):

| recipe | duration | power | item inputs | fluid inputs | outputs |
| --- | --- | --- | --- | --- | --- |
| `chem.yellowcake` | 250 t | 500 HE/t | 2 x `hbm:billet_uranium` (`U.billet`), 2 x `forge:dusts/sulfur` (`S.dust` -> `hbm:sulfur`) | 500 mB `PEROXIDE` | 1 x `hbm:powder_yellowcake` |
| `chem.uf6` | 100 t | 500 HE/t | 1 x `hbm:powder_yellowcake`, 4 x `forge:dusts/fluorite` (`F.dust` -> `hbm:fluorite`) | 1000 mB `WATER` | 2 x `hbm:sulfur`, 1200 mB `UF6` |
| `chem.puf6` | 200 t | 500 HE/t | 1 x `forge:dusts/plutonium` (`PU.dust` -> `hbm:powder_plutonium`), 3 x `forge:dusts/fluorite` | 1000 mB `WATER` | 900 mB `PUF6` |

Every ingredient resolves in the loaded tag set: `forge:dusts/sulfur` contains only
`hbm:sulfur`, `forge:dusts/fluorite` only `hbm:fluorite`, `forge:dusts/plutonium` only
`hbm:powder_plutonium`; `hbm:billet_uranium` is the explicit item (`U.billet` has no 1.20.1
billet tag). The game test asserts all five inputs are accepted and that the sulfur tag
rejects uranium powder.

## Skip list

`chem.yellowcake`, `chem.uf6` and `chem.puf6` were removed from
`ChemicalPlantRecipes.SKIPPED_NAMES`: 75 -> 72 entries. The existing
`skippedRecipesAreAbsent` test still walks all 72 remaining names, checks the loaded count
(now 10) and checks that `hbm:chemical_plant/chem_nitricacid` does not exist. The new
`portedAndSkippedProbesStayCorrect` test additionally checks that the three new names are not
on the list, that their three ids are in the recipe manager, and that the neighbouring skipped
probes `chem.sas3`, `chem.balefire`, `chem.dhc` and the unported `SAS3` fluid stay absent.

## Tests

Five new tests, all `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
`template = "empty"`:

1. `yellowcakeKeepsOriginalItemProperties` - registered id, `item.hbm.powder_yellowcake`,
   64 stack size, texture and item model resources present, registration object identity.
2. `uf6AndPuf6KeepOriginalTraits` - ids 30/31, names, colours, room temperature, not acid,
   `GASEOUS` and not `LIQUID`, `FT_VentRadiation` 0.2/0.1, `FT_Corrosive(15)`,
   `hbmfluid.uf6`/`hbmfluid.puf6` keys, name/id lookup.
3. `uf6RecipesKeepOriginalValues` - loaded count 10, all three recipe ids, every item input
   count and ingredient, every fluid amount and pressure, every output count/amount, duration
   and power, no blueprint pool, and that the three names are off the skip list.
4. `uf6RecipeCompletesWithOriginalEnergy` - a placed chemical plant runs `chem.uf6` for the
   full 100 ticks: consumes the yellowcake, the 4 fluorite and 1000 mB water, produces
   2 sulfur + 1200 mB `UF6`, costs exactly 50,000 HE, leaves unused output tanks `NONE`, ends
   at progress 0 with `didProcess`.
5. `portedAndSkippedProbesStayCorrect` - skip list size and the probe checks above.

The `empty` template is the 3 x 3 x 3 all-air structure; the core is placed at relative
(1, 0, 1) facing north so the original footprint (core at the bottom centre, two blocks above,
radius 1) exactly fills it.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `562 tests are now running!`, `562 GAME TESTS COMPLETE`,
`All 562 required tests passed :)`, `BUILD SUCCESSFUL in 1m 24s` (5 executed, 1 from cache).
562 = the previous 557 plus the five tests above. The tail is in `merge/uf6/TEST_OUTPUT.txt`.

## Deviations and scope notes

- `HbmPort` was not edited, per the task; the temporary `Uf6RegistrationHook` is the only
  registration path until the merge step adds the explicit call.
- Only the internal `com.hbm.port.api.fluid.HbmFluids` table was extended. The Forge fluid
  layer (`com.hbm.port.fluid.HbmFluids`) only carries the blast furnace's AIRBLAST/FLUE and
  needs a still/flowing pair plus textures and a block; the chemical plant and its six tanks
  use the internal UNINOS types, so no Forge registration is needed for this slice.
- `chem.uf6`'s original `setIcon(ModItems.fluid_icon, Fluids.UF6.getID())` has no equivalent:
  the port's `ChemicalPlantRecipe` has no icon field and the GUI shows the selected tank, so
  nothing was invented.
- The original recipe constructor uses the ore dictionary; the JSON uses the ported Forge
  dust tags for the same items, and an explicit item id for the billet because no billet tag
  exists.
- The original fluid container colours (`CD_Gastank`/canister data) belong to the unported
  container layer; no container item was added.
- No existing lang JSON was edited. The fragments carry the original values from the ten
  `.lang` files (en_US fallback was not needed; every locale had all three keys).
