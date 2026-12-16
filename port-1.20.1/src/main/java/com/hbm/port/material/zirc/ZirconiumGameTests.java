package com.hbm.port.material.zirc;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the zirconium materials.
 *
 * <p>The conversion table is the exact 1.7.10 {@code MineralRecipes} behaviour:
 * {@code addMineralSet(nugget_zirconium, ingot_zirconium, block_zirconium)} adds ingot-to-nine
 * nuggets, nine-nuggets-to-ingot, block-to-nine-ingots and nine-ingots-to-block, and
 * {@code addBillet(billet_zirconium, ingot_zirconium, nugget_zirconium, ZR.nugget())} adds the
 * 6-nugget billet, the billet-to-6-nugget repayment, the 3-billet-to-2-ingot and
 * 2-ingot-to-3-billet recipes.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ZirconiumGameTests {
    @GameTest(template = "empty")
    public static void zirconiumItemsAndBlockAreRegistered(GameTestHelper helper) {
        for (String name : ZirconiumRegistration.ITEM_NAMES) {
            Item item = ZirconiumRegistration.item(name);
            if (item == null || item == Items.AIR || BuiltInRegistries.ITEM.get(id(name)) != item) {
                helper.fail("Missing zirconium item " + name);
                return;
            }
            if (item.getMaxStackSize() != 64) {
                helper.fail("Item " + name + " does not use the default stack size");
                return;
            }
        }
        for (String name : ZirconiumRegistration.BLOCK_NAMES) {
            Block block = ZirconiumRegistration.block(name);
            if (block == null || block == Blocks.AIR || BuiltInRegistries.BLOCK.get(id(name)) != block) {
                helper.fail("Missing zirconium block " + name);
                return;
            }
            if (block.asItem() == Items.AIR || BuiltInRegistries.ITEM.get(id(name)) != block.asItem()) {
                helper.fail("Block " + name + " has no matching block item");
                return;
            }
            if (block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 5.0F
                    || block.getExplosionResistance() != 30.0F
                    || block.getSoundType(block.defaultBlockState()) != SoundType.METAL) {
                helper.fail("Block " + name + " does not use the original hardness, resistance or sound");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zirconiumForgeTagsResolve(GameTestHelper helper) {
        Item ingot = ZirconiumRegistration.item("ingot_zirconium");
        Item nugget = ZirconiumRegistration.item("nugget_zirconium");
        Item powder = ZirconiumRegistration.item("powder_zirconium");
        Block block = ZirconiumRegistration.block("block_zirconium");
        if (!inItemTag(ingot, "ingots/zirconium") || !inItemTag(nugget, "nuggets/zirconium")
                || !inItemTag(powder, "dusts/zirconium") || !inItemTag(block.asItem(), "storage_blocks/zirconium")
                || !block.defaultBlockState().is(blockTag("storage_blocks/zirconium"))) {
            helper.fail("Missing forge tags for zirconium");
            return;
        }
        if (new ItemStack(HbmPort.INGOT_COPPER.get()).is(itemTag("ingots/zirconium"))
                || new ItemStack(HbmPort.NUGGET_LEAD.get()).is(itemTag("nuggets/zirconium"))) {
            helper.fail("A zirconium forge tag accepts an unrelated metal");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zirconiumBlockMiningTagsResolve(GameTestHelper helper) {
        Block block = ZirconiumRegistration.block("block_zirconium");
        if (block == null || !block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
                || !block.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)) {
            helper.fail("Block of zirconium is not pickaxe-mineable or beaconable");
            return;
        }
        if (!block.defaultBlockState().requiresCorrectToolForDrops()) {
            helper.fail("Block of zirconium does not require the correct tool");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zirconiumConversionRecipesAreExact(GameTestHelper helper) {
        checkShaped(helper, "block_zirconium", "ingot_zirconium", "block_zirconium", 1, 3, 3);
        checkShaped(helper, "ingot_zirconium_from_block_zirconium", "block_zirconium", "ingot_zirconium", 9, 1, 1);
        checkShaped(helper, "ingot_zirconium_from_nuggets", "nugget_zirconium", "ingot_zirconium", 1, 3, 3);
        checkShaped(helper, "nugget_zirconium_from_ingot", "ingot_zirconium", "nugget_zirconium", 9, 1, 1);
        checkShaped(helper, "billet_zirconium_from_nuggets", "nugget_zirconium", "billet_zirconium", 1, 3, 2);
        checkShaped(helper, "billet_zirconium_from_ingots", "ingot_zirconium", "billet_zirconium", 3, 2, 1);
        checkShapeless(helper, "nugget_zirconium_from_billet", "billet_zirconium", "nugget_zirconium", 6, 1);
        checkShapeless(helper, "ingot_zirconium_from_billets", "billet_zirconium", "ingot_zirconium", 2, 3);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zirconiumHasNoOreOrPlate(GameTestHelper helper) {
        String[] absent = {"ore_zirconium", "plate_zirconium"};
        for (String name : absent) {
            if (BuiltInRegistries.ITEM.get(id(name)) != Items.AIR || BuiltInRegistries.BLOCK.get(id(name)) != Blocks.AIR
                    || ZirconiumRegistration.item(name) != null || ZirconiumRegistration.block(name) != null) {
                helper.fail("Documented absent zirconium form is registered: " + name);
                return;
            }
        }
        // ore_depth_zirconium is registered by the ore-world slice, not by the zirconium
        // material slice, and is dropped by its own loot table.
        if (BuiltInRegistries.BLOCK.get(id("ore_depth_zirconium")) == Blocks.AIR
                || BuiltInRegistries.ITEM.get(id("ore_depth_zirconium")) == Items.AIR) {
            helper.fail("ore_depth_zirconium is not registered"); return;
        }
        // The ordinary ore_zirconium stays absent, so no recipe may reference it.
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            String path = recipe.getId().getPath();
            if (path.contains("ore_zirconium")) {
                helper.fail("Documented absent zirconium ore has a recipe: " + path);
                return;
            }
        }
        helper.succeed();
    }

    /**
     * A shaped recipe of {@code width}x{@code height} slots. The row-major fill has to match; a
     * fill transposed to {@code height}x{@code width} has to fail, which pins the pattern size.
     */
    private static void checkShaped(GameTestHelper helper, String recipeName, String ingredientName,
            String resultName, int resultCount, int width, int height) {
        CraftingRecipe recipe = crafting(helper, recipeName);
        Item ingredient = ZirconiumRegistration.item(ingredientName);
        Item result = ZirconiumRegistration.item(resultName);
        if (recipe == null || ingredient == null || result == null) {
            helper.fail("Recipe " + recipeName + " refers to an unregistered item");
            return;
        }
        if (recipe.getType() != RecipeType.CRAFTING || recipe.getIngredients().size() != width * height) {
            helper.fail("Recipe " + recipeName + " is not a " + width + "x" + height + " shaped recipe");
            return;
        }
        for (Ingredient input : recipe.getIngredients()) {
            if (!input.test(new ItemStack(ingredient))) {
                helper.fail("Recipe " + recipeName + " does not accept " + ingredientName);
                return;
            }
        }
        TransientCraftingContainer grid = grid(helper);
        fill(grid, ingredient, width, height);
        if (!recipe.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + recipeName + " does not match its original layout");
            return;
        }
        checkResult(helper, recipeName, recipe.assemble(grid, helper.getLevel().registryAccess()),
                new ItemStack(result, resultCount), resultCount);
        if (width == height) return;
        TransientCraftingContainer transposed = grid(helper);
        fill(transposed, ingredient, height, width);
        if (recipe.matches(transposed, helper.getLevel())) {
            helper.fail("Recipe " + recipeName + " also matches the transposed layout");
        }
    }

    /** A shapeless recipe of {@code count} ingredients: one more ingredient has to break it. */
    private static void checkShapeless(GameTestHelper helper, String recipeName, String ingredientName,
            String resultName, int resultCount, int count) {
        CraftingRecipe recipe = crafting(helper, recipeName);
        Item ingredient = ZirconiumRegistration.item(ingredientName);
        Item result = ZirconiumRegistration.item(resultName);
        if (recipe == null || ingredient == null || result == null) {
            helper.fail("Recipe " + recipeName + " refers to an unregistered item");
            return;
        }
        if (recipe.getType() != RecipeType.CRAFTING || recipe.getIngredients().size() != count) {
            helper.fail("Recipe " + recipeName + " is not a shapeless recipe of " + count);
            return;
        }
        TransientCraftingContainer grid = grid(helper);
        for (int i = 0; i < count; i++) grid.setItem(i, new ItemStack(ingredient));
        if (!recipe.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + recipeName + " does not match its original layout");
            return;
        }
        checkResult(helper, recipeName, recipe.assemble(grid, helper.getLevel().registryAccess()),
                new ItemStack(result, resultCount), resultCount);
        grid.setItem(count, new ItemStack(ingredient));
        if (recipe.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + recipeName + " accepted an extra ingredient");
        }
    }

    private static void checkResult(GameTestHelper helper, String recipeName, ItemStack actual, ItemStack expected,
            int expectedCount) {
        if (!ItemStack.isSameItemSameTags(actual, expected) || actual.getCount() != expectedCount) {
            helper.fail("Recipe " + recipeName + " has the wrong result");
        }
    }

    private static CraftingRecipe crafting(GameTestHelper helper, String recipeName) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(recipeName)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing conversion recipe " + recipeName);
            return null;
        }
        if (!(recipe instanceof CraftingRecipe craftingRecipe)) {
            helper.fail("Recipe " + recipeName + " is not a crafting recipe");
            return null;
        }
        return craftingRecipe;
    }

    private static void fill(TransientCraftingContainer grid, Item ingredient, int width, int height) {
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) grid.setItem(row * 3 + column, new ItemStack(ingredient));
        }
    }

    private static TransientCraftingContainer grid(GameTestHelper helper) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }

    private static boolean inItemTag(Item item, String path) {
        return item != null && new ItemStack(item).is(itemTag(path));
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation("forge", path));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
