package com.hbm.port.recipe;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Crafting recipes that existed in the 1.7.10 {@code CraftingManager} but were missing in the port
 * and blocked the whole chain behind them: both empty bottles, the potato battery, the catalyst
 * matrix blank, power powder, the kerosene flame, the gas pellet, the balefire presto log, the
 * photovoltaic panel and the Watz cooler assembler recipe.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeGapsGameTests {
    private static Item hbm(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
    }

    private static ItemStack fluidContainer(String id, int fluid) {
        ItemStack stack = new ItemStack(hbm(id));
        CompoundTag tag = new CompoundTag();
        tag.putInt("Fluid", fluid);
        stack.setTag(tag);
        return stack;
    }

    private static TransientCraftingContainer grid() {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }

    private static ItemStack craft(GameTestHelper helper, String recipeId, TransientCraftingContainer grid) {
        var found = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", recipeId)).orElse(null);
        if (!(found instanceof CraftingRecipe recipe)) {
            helper.fail("Missing crafting recipe hbm:" + recipeId);
            return null;
        }
        if (!recipe.matches(grid, helper.getLevel())) {
            helper.fail("hbm:" + recipeId + " does not match its original ingredients");
            return null;
        }
        return recipe.assemble(grid, helper.getLevel().registryAccess());
    }

    private static boolean expect(GameTestHelper helper, ItemStack result, String id, int count) {
        if (result == null) return false;
        if (!result.is(hbm(id)) || result.getCount() != count) {
            helper.fail("Expected " + count + "x " + id + ", got " + result);
            return false;
        }
        return true;
    }

    private static void fill(TransientCraftingContainer grid, Item item, int... slots) {
        for (int slot : slots) grid.setItem(slot, new ItemStack(item));
    }

    @GameTest(template = "empty", batch = "recipegaps")
    public static void emptyBottlesCraftSixFromGlassPanes(GameTestHelper helper) {
        TransientCraftingContainer bomb = grid();
        fill(bomb, Items.GLASS_PANE, 1, 3, 5, 6, 7, 8);
        if (!expect(helper, craft(helper, "bottle_empty", bomb), "bottle_empty", 6)) return;
        TransientCraftingContainer tall = grid();
        fill(tall, Items.GLASS_PANE, 1, 3, 5, 6, 8);
        if (!expect(helper, craft(helper, "bottle2_empty", tall), "bottle2_empty", 6)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipegaps")
    public static void potatoBatteryComesChargedAndFeedsPotatos(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "battery_potato")).orElse(null);
        if (!(recipes instanceof CraftingRecipe recipe)) {
            helper.fail("Missing hbm:battery_potato");
            return;
        }
        var ingredients = recipe.getIngredients();
        if (ingredients.size() != 3 || !ingredients.get(0).test(new ItemStack(Items.POTATO))) {
            helper.fail("battery_potato must be a shapeless potato + two fine wires recipe");
            return;
        }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!result.is(hbm("battery_potato")) || result.getTag() == null || result.getTag().getLong("charge") != 1000L) {
            helper.fail("battery_potato must come fully charged (1000 HE), got " + result.getTag());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipegaps")
    public static void runeBlankPowerPowderAndPelletCraft(GameTestHelper helper) {
        TransientCraftingContainer blank = grid();
        fill(blank, hbm("powder_magic"), 0, 2, 6, 8);
        fill(blank, hbm("ingot_starmetal"), 1, 3, 5, 7);
        fill(blank, hbm("circuit_bismoid"), 4);
        if (!expect(helper, craft(helper, "rune_blank", blank), "rune_blank", 1)) return;
        TransientCraftingContainer power = grid();
        fill(power, Items.GLOWSTONE_DUST, 0);
        fill(power, hbm("powder_diamond"), 1);
        fill(power, hbm("powder_magnetized_tungsten"), 2);
        if (!expect(helper, craft(helper, "powder_power", power), "powder_power", 3)) return;
        TransientCraftingContainer pellet = grid();
        fill(pellet, Items.WATER_BUCKET, 0);
        fill(pellet, Items.GLOWSTONE_DUST, 1);
        fill(pellet, hbm("plate_steel"), 2);
        if (!expect(helper, craft(helper, "pellet_gas", pellet), "pellet_gas", 2)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipegaps")
    public static void prestoLogPhotoPanelAndKeroseneFlameCraft(GameTestHelper helper) {
        TransientCraftingContainer presto = grid();
        fill(presto, Items.PAPER, 1, 7);
        fill(presto, hbm("solid_fuel_bf"), 3, 5);
        fill(presto, Items.REDSTONE, 4);
        if (!expect(helper, craft(helper, "solid_fuel_presto_bf", presto), "solid_fuel_presto_bf", 1)) return;
        TransientCraftingContainer panel = grid();
        fill(panel, Items.GLASS_PANE, 1);
        fill(panel, hbm("plate_polymer"), 3, 5);
        fill(panel, hbm("billet_silicon"), 4);
        fill(panel, hbm("circuit_pcb"), 7);
        if (!expect(helper, craft(helper, "photo_panel", panel), "photo_panel", 1)) return;
        TransientCraftingContainer flame = grid();
        flame.setItem(1, fluidContainer("fluid_tank_full", 22));
        flame.setItem(3, fluidContainer("canister_full", 22));
        flame.setItem(4, new ItemStack(Items.IRON_INGOT));
        flame.setItem(5, fluidContainer("fluid_tank_full", 22));
        flame.setItem(7, fluidContainer("canister_full", 22));
        // iron must not stand in for steel
        var found = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "flame_conspiracy")).orElse(null);
        if (!(found instanceof CraftingRecipe recipe) || recipe.matches(flame, helper.getLevel())) {
            helper.fail("flame_conspiracy must demand a steel ingot");
            return;
        }
        flame.setItem(4, new ItemStack(hbm("ingot_steel")));
        if (!expect(helper, craft(helper, "flame_conspiracy", flame), "flame_conspiracy", 1)) return;
        flame.setItem(1, fluidContainer("fluid_tank_full", 3));
        if (recipe.matches(flame, helper.getLevel())) {
            helper.fail("flame_conspiracy must reject non-kerosene containers");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipegaps")
    public static void watzCoolerHasAnAssemblerRecipe(GameTestHelper helper) {
        for (AssemblyRecipe recipe : AssemblyRecipes.all(helper.getLevel())) {
            if (recipe.output().is(hbm("watz_cooler"))) {
                if (recipe.output().getCount() != 3 || recipe.inputCount() != 5 || recipe.duration() != 200) {
                    helper.fail("watz_cooler assembler recipe differs from the original (3 out, 5 inputs, 200 ticks)");
                    return;
                }
                helper.succeed();
                return;
            }
        }
        helper.fail("No assembler recipe produces hbm:watz_cooler");
    }
}
