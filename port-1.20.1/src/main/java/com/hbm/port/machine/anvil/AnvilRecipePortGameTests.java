package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.condenser.CondenserRegistration;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.oven.OvenRegistration;
import com.hbm.port.material.Components;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.parts.PartsRegistration;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Covers the second anvil recipe batch: the material conversions, the ported machine recipes and the
 * recycling entries that {@link AnvilRecipes} used to omit. Every expectation is taken verbatim from
 * {@code com.hbm.inventory.recipes.anvil.AnvilRecipes}.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnvilRecipePortGameTests {
    /** 11 pre-existing construction recipes (6 machines and 5 stamps) plus 23 from the two batches, the parts2 gold wire recipe, the deuterium extractor and the 35 recipeunblock1 rows (13 ingot->plate, depth DNT, arc welder, substation, chimney, 2 vitrified barrel rows, lunar plate, doomsday missile, RBMK storage recycling, 20 siren tracks). */
    private static final int TOTAL_CONSTRUCTION = 158;

    private static final List<Expected> SINGLE_OUTPUT = List.of(
            // AnvilRecipes 143-150: ingot to plate, tier 3, preferred plate of the tag.
            new Expected(Components.PLATE_IRON.get(), 1, 3, OverlayType.SMITHING, ing(Items.IRON_INGOT, 1)),
            new Expected(HbmPort.PLATE_COPPER.get(), 1, 3, OverlayType.SMITHING, ing(HbmPort.INGOT_COPPER.get(), 1)),
            new Expected(HbmPort.PLATE_STEEL.get(), 1, 3, OverlayType.SMITHING, ing(HbmPort.INGOT_STEEL.get(), 1)),
            new Expected(HbmPort.PLATE_LEAD.get(), 1, 3, OverlayType.SMITHING, ing(HbmPort.INGOT_LEAD.get(), 1)),
            new Expected(HbmPort.PLATE_TITANIUM.get(), 1, 3, OverlayType.SMITHING, ing(HbmPort.INGOT_TITANIUM.get(), 1)),
            new Expected(HbmPort.PLATE_ALUMINIUM.get(), 1, 3, OverlayType.SMITHING, ing(HbmPort.INGOT_ALUMINIUM.get(), 1)),
            // The gold plate joined the original loop as soon as GOLD.plate() had an ore dictionary entry.
            new Expected(ExtraMaterialsRegistration.item("plate_gold"), 1, 3, OverlayType.SMITHING, ing(Items.GOLD_INGOT, 1)),
            // AnvilRecipes 152-156: one ingot to eight fine wires, tier 4.
            new Expected(PartsRegistration.item("wire_fine_copper"), 8, 4, OverlayType.SMITHING, ing(HbmPort.INGOT_COPPER.get(), 1)),
            new Expected(PartsRegistration.item("wire_fine_red_copper"), 8, 4, OverlayType.SMITHING, ing(HbmPort.INGOT_RED_COPPER.get(), 1)),
            new Expected(PartsRegistration.item("wire_fine_steel"), 8, 4, OverlayType.SMITHING, ing(HbmPort.INGOT_STEEL.get(), 1)),
            new Expected(PartsRegistration.item("wire_fine_lead"), 8, 4, OverlayType.SMITHING, ing(HbmPort.INGOT_LEAD.get(), 1)),
            new Expected(PartsRegistration.item("wire_fine_aluminium"), 8, 4, OverlayType.SMITHING, ing(HbmPort.INGOT_ALUMINIUM.get(), 1)),
            new Expected(PartsRegistration.item("wire_fine_tungsten"), 8, 4, OverlayType.SMITHING, ing(HbmPort.INGOT_TUNGSTEN.get(), 1)),
            // AnvilRecipes 158: coal dust to coal, tier 3.
            new Expected(Items.COAL, 1, 3, OverlayType.SMITHING, ing(HbmPort.POWDER_COAL.get(), 1)),
            // AnvilRecipes 202-204: two copper coils to one ring coil, tier 1, construction overlay.
            new Expected(PartsRegistration.item("coil_copper_torus"), 1, 1, OverlayType.CONSTRUCTION,
                    ing(PartsRegistration.item("coil_copper"), 2)),
            // AnvilRecipes 209-211: motor, tier 1.
            new Expected(PartsRegistration.item("motor"), 2, 1, OverlayType.CONSTRUCTION,
                    ing(Components.PLATE_IRON.get(), 2), ing(PartsRegistration.item("coil_copper"), 1),
                    ing(PartsRegistration.item("coil_copper_torus"), 1)),
            // AnvilRecipes 234-240: assembly machine, tier 2, vacuum tube variant of the default config.
            new Expected(AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get(), 1, 2, OverlayType.CONSTRUCTION,
                    ing(HbmPort.INGOT_STEEL.get(), 8), ing(HbmPort.PLATE_COPPER.get(), 4),
                    ing(PartsRegistration.item("motor"), 2),
                    ing(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 4)),
            // AnvilRecipes 373-378: heat boiler, tier 2.
            new Expected(BoilerRegistration.MACHINE_BOILER_ITEM.get(), 1, 2, OverlayType.CONSTRUCTION,
                    ing(HbmPort.INGOT_STEEL.get(), 4), ing(HbmPort.PLATE_COPPER.get(), 16),
                    ing(Components.PLATE_POLYMER.get(), 8)),
            // AnvilRecipes 530-532: bismuth plate, tier 4.
            new Expected(ExtraMaterialsRegistration.item("plate_bismuth"), 1, 4, OverlayType.CONSTRUCTION,
                    ing(ExtraMaterialsRegistration.item("nugget_bismuth"), 2),
                    ing(NuclearMaterials.item("billet_u238"), 2), ing(ExtraMaterialsRegistration.item("powder_niobium"), 1))
    );

    @GameTest(template = "empty")
    public static void portedConstructionRecipesMatchTheOriginal(GameTestHelper helper) {
        for (Expected expected : SINGLE_OUTPUT) {
            if (!checkSingle(helper, expected)) return;
        }
        helper.succeed();
    }

    private static boolean checkSingle(GameTestHelper helper, Expected expected) {
        AnvilConstructionRecipe recipe = null;
        for (AnvilConstructionRecipe candidate : AnvilRecipes.getConstruction()) {
            if (candidate.output.size() == 1 && candidate.output.get(0).stack.is(expected.output())
                    && candidate.output.get(0).stack.getCount() == expected.count()) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null) {
            helper.fail("Missing construction recipe for " + name(expected.output()) + " x" + expected.count());
            return false;
        }
        if (recipe.tierLower != expected.tier() || recipe.tierUpper != -1) {
            helper.fail("Wrong tier for " + name(expected.output()) + ": " + recipe.tierLower);
            return false;
        }
        if (recipe.getOverlay() != expected.overlay()) {
            helper.fail("Wrong overlay for " + name(expected.output()) + ": " + recipe.getOverlay());
            return false;
        }
        if (recipe.input.size() != expected.input().length) {
            helper.fail("Wrong ingredient count for " + name(expected.output()) + ": " + recipe.input.size());
            return false;
        }
        boolean[] claimed = new boolean[recipe.input.size()];
        for (Ingredient ingredient : expected.input()) {
            if (!claim(recipe, claimed, ingredient)) {
                helper.fail("Wrong ingredient " + name(ingredient.item()) + " x" + ingredient.count()
                        + " for " + name(expected.output()));
                return false;
            }
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void portedRecyclingRecipesMatchTheOriginal(GameTestHelper helper) {
        // AnvilRecipes 661-675 and 707-722.
        if (!checkRecycling(helper, FireboxRegistration.FIREBOX_ITEM.get(), new Output(HbmPort.PLATE_STEEL.get(), 8),
                new Output(HbmPort.INGOT_COPPER.get(), 6))) return;
        if (!checkRecycling(helper, OvenRegistration.HEATER_OVEN_ITEM.get(), new Output(HbmPort.INGOT_FIREBRICK.get(), 16),
                new Output(HbmPort.INGOT_COPPER.get(), 8))) return;
        if (!checkRecycling(helper, Components.GEAR_LARGE_STEEL.get(), new Output(HbmPort.PLATE_STEEL.get(), 8),
                new Output(HbmPort.INGOT_TITANIUM.get(), 1))) return;
        if (!checkRecycling(helper, Components.GEAR_LARGE.get(), new Output(Components.PLATE_IRON.get(), 8),
                new Output(HbmPort.INGOT_COPPER.get(), 1))) return;
        helper.succeed();
    }

    private static boolean checkRecycling(GameTestHelper helper, Item input, Output... outputs) {
        AnvilConstructionRecipe recipe = null;
        for (AnvilConstructionRecipe candidate : AnvilRecipes.getConstruction()) {
            if (candidate.input.size() == 1 && candidate.output.size() == outputs.length && candidate.getOverlay() == OverlayType.RECYCLING
                    && candidate.input.get(0).stacksize == 1 && candidate.input.get(0).matches(new ItemStack(input))) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null) {
            helper.fail("Missing recycling recipe for " + name(input));
            return false;
        }
        if (recipe.tierLower != 2) {
            helper.fail("Wrong tier for the " + name(input) + " recycling recipe: " + recipe.tierLower);
            return false;
        }
        if (recipe.input.get(0).stacksize != 1 || !recipe.input.get(0).matches(new ItemStack(input))) {
            helper.fail("Recycling recipe for " + name(input) + " does not consume exactly one item");
            return false;
        }
        boolean[] claimed = new boolean[recipe.output.size()];
        for (Output output : outputs) {
            boolean found = false;
            for (int i = 0; i < recipe.output.size(); i++) {
                AnvilOutput candidate = recipe.output.get(i);
                if (!claimed[i] && candidate.stack.is(output.item()) && candidate.stack.getCount() == output.count()
                        && candidate.chance == 1.0F) {
                    claimed[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                helper.fail("Wrong recycling output " + name(output.item()) + " x" + output.count() + " for " + name(input));
                return false;
            }
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void skippedRecipesStayAbsent(GameTestHelper helper) {
        // The quartz, lapis, diamond and emerald dust conversions joined in the recipes2b
        // slice (the powder items exist directly); each must be registered exactly once.
        for (Item item : new Item[] {Items.QUARTZ, Items.LAPIS_LAZULI, Items.DIAMOND, Items.EMERALD}) {
            int found = 0;
            for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
                if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(item)
                        && recipe.output.get(0).stack.getCount() == 1) {
                    found++;
                }
            }
            if (found != 1) {
                helper.fail("Expected exactly one dust conversion recipe for " + name(item) + ", found " + found);
                return;
            }
        }
        // The original never defines a construction recipe for the condenser; it only uses it as an
        // ingredient of the two cooling tower recipes whose outputs are not ported.
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(CondenserRegistration.MACHINE_CONDENSER_ITEM.get())) {
                helper.fail("The condenser has no original construction recipe and must stay absent");
                return;
            }
        }
        if (AnvilRecipes.getConstruction().size() != TOTAL_CONSTRUCTION) {
            helper.fail("Expected " + TOTAL_CONSTRUCTION + " construction recipes, found " + AnvilRecipes.getConstruction().size());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void representativeRecipesCraftThroughAnvilLogic(GameTestHelper helper) {
        // Motor: iron plates x2, copper coil, ring coil -> motor x2 on a tier 1 anvil.
        int motor = indexOf(PartsRegistration.item("motor"), 2);
        Player smith = player(helper, new ItemStack(Components.PLATE_IRON.get(), 2),
                new ItemStack(PartsRegistration.item("coil_copper")), new ItemStack(PartsRegistration.item("coil_copper_torus")));
        if (!AnvilCrafting.craft(smith, 1, motor, 0)) {
            helper.fail("Motor construction failed with all ingredients present");
            return;
        }
        if (count(smith, Components.PLATE_IRON.get()) != 0 || count(smith, PartsRegistration.item("coil_copper")) != 0
                || count(smith, PartsRegistration.item("coil_copper_torus")) != 0
                || count(smith, PartsRegistration.item("motor")) != 2) {
            helper.fail("Motor construction did not consume or output the original amounts");
            return;
        }

        // Boiler: steel x4, copper plates x16, polymer plates x8 -> boiler on a tier 2 anvil.
        int boiler = indexOf(BoilerRegistration.MACHINE_BOILER_ITEM.get(), 1);
        Player engineer = player(helper, new ItemStack(HbmPort.INGOT_STEEL.get(), 4),
                new ItemStack(HbmPort.PLATE_COPPER.get(), 16), new ItemStack(Components.PLATE_POLYMER.get(), 8));
        if (!AnvilCrafting.craft(engineer, 2, boiler, 0)) {
            helper.fail("Boiler construction failed with all ingredients present");
            return;
        }
        if (count(engineer, HbmPort.INGOT_STEEL.get()) != 0 || count(engineer, HbmPort.PLATE_COPPER.get()) != 0
                || count(engineer, Components.PLATE_POLYMER.get()) != 0
                || count(engineer, BoilerRegistration.MACHINE_BOILER_ITEM.get()) != 1) {
            helper.fail("Boiler construction did not consume or output the original amounts");
            return;
        }

        // Recycling: one steel large gear returns eight steel plates and one titanium ingot.
        int gears = indexOfRecycling(Components.GEAR_LARGE_STEEL.get());
        Player recycler = player(helper, new ItemStack(Components.GEAR_LARGE_STEEL.get()));
        if (!AnvilCrafting.craft(recycler, 2, gears, 0)
                || count(recycler, Components.GEAR_LARGE_STEEL.get()) != 0
                || count(recycler, HbmPort.PLATE_STEEL.get()) != 8
                || count(recycler, HbmPort.INGOT_TITANIUM.get()) != 1) {
            helper.fail("Large gear recycling did not match the original outputs");
            return;
        }

        // A missing ingredient must leave the inventory untouched and craft nothing.
        int plates = indexOf(Components.PLATE_IRON.get(), 1);
        Player missing = player(helper, new ItemStack(HbmPort.INGOT_STEEL.get(), 1));
        if (AnvilCrafting.craft(missing, 3, plates, 0) || count(missing, HbmPort.INGOT_STEEL.get()) != 1
                || count(missing, Components.PLATE_IRON.get()) != 0) {
            helper.fail("A construction craft succeeded or consumed the input without its ingredient");
            return;
        }
        helper.succeed();
    }

    private static int indexOf(Item output, int count) {
        List<AnvilConstructionRecipe> recipes = AnvilRecipes.getConstruction();
        for (int i = 0; i < recipes.size(); i++) {
            AnvilConstructionRecipe recipe = recipes.get(i);
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(output)
                    && recipe.output.get(0).stack.getCount() == count) return i;
        }
        return -1;
    }

    private static int indexOfRecycling(Item input) {
        List<AnvilConstructionRecipe> recipes = AnvilRecipes.getConstruction();
        for (int i = 0; i < recipes.size(); i++) {
            AnvilConstructionRecipe recipe = recipes.get(i);
            if (recipe.getOverlay() == OverlayType.RECYCLING && recipe.input.size() == 1
                    && recipe.input.get(0).matches(new ItemStack(input))) return i;
        }
        return -1;
    }

    private static Player player(GameTestHelper helper, ItemStack... stacks) {
        Player player = helper.makeMockPlayer();
        for (ItemStack stack : stacks) player.getInventory().add(stack.copy());
        return player;
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static boolean claim(AnvilConstructionRecipe recipe, boolean[] claimed, Ingredient expected) {
        for (int i = 0; i < claimed.length; i++) {
            if (claimed[i]) continue;
            AnvilIngredient input = recipe.input.get(i);
            if (input.stacksize == expected.count() && input.matches(new ItemStack(expected.item()))) {
                claimed[i] = true;
                return true;
            }
        }
        return false;
    }

    private static String name(Item item) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(item));
    }

    private static Ingredient ing(Item item, int count) {
        return new Ingredient(item, count);
    }

    private record Ingredient(Item item, int count) { }

    private record Output(Item item, int count) { }

    private record Expected(Item output, int count, int tier, OverlayType overlay, Ingredient... input) { }
}

