package com.hbm.port.material;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the niobium, tantalum and bismuth materials and the gold plate/powder.
 *
 * <p>The conversion table is the exact 1.7.10 {@code MineralRecipes} semantics: the 1-to-9 helpers
 * decompress one item into nine, the 9-to-1 helpers compress nine into one, {@code addMineralSet}
 * additionally pairs block and ingot, and {@code addBillet} adds the 6-nugget billet, the
 * billet-to-6-nugget repayment, the 3-billet-to-2-ingot and 2-ingot-to-3-billet recipes. Only
 * bismuth has a billet in the original.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExtraMaterialsGameTests {
    private static final String[][] MATERIALS = {
            {"niobium", "niobium"}, {"tantalium", "tantalum"}, {"bismuth", "bismuth"}};

    @GameTest(template = "empty")
    public static void extraMaterialsAreRegistered(GameTestHelper helper) {
        for (String name : ExtraMaterialsRegistration.ITEM_NAMES) {
            Item item = ExtraMaterialsRegistration.item(name);
            if (item == null || item == Items.AIR || BuiltInRegistries.ITEM.get(id(name)) != item) {
                helper.fail("Missing extra material item " + name);
                return;
            }
            if (item.getMaxStackSize() != 64) {
                helper.fail("Item " + name + " does not use the default stack size");
                return;
            }
        }
        for (String name : ExtraMaterialsRegistration.BLOCK_NAMES) {
            Block block = ExtraMaterialsRegistration.block(name);
            if (block == null || block == Blocks.AIR || BuiltInRegistries.BLOCK.get(id(name)) != block) {
                helper.fail("Missing extra material block " + name);
                return;
            }
            if (block.asItem() == Items.AIR || BuiltInRegistries.ITEM.get(id(name)) != block.asItem()) {
                helper.fail("Block " + name + " has no matching block item");
                return;
            }
            float resistance = name.equals("block_bismuth") ? 90.0F : 50.0F;
            if (block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 5.0F
                    || block.getExplosionResistance() != resistance
                    || block.getSoundType(block.defaultBlockState()) != SoundType.METAL) {
                helper.fail("Block " + name + " does not use the original hardness, resistance or sound");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extraMaterialForgeTagsResolve(GameTestHelper helper) {
        for (String[] material : MATERIALS) {
            Item ingot = ExtraMaterialsRegistration.item("ingot_" + material[0]);
            Item nugget = ExtraMaterialsRegistration.item("nugget_" + material[0]);
            Item powder = ExtraMaterialsRegistration.item("powder_" + material[0]);
            Block block = ExtraMaterialsRegistration.block("block_" + material[0]);
            if (!inItemTag(ingot, "ingots/" + material[1]) || !inItemTag(nugget, "nuggets/" + material[1])
                    || !inItemTag(powder, "dusts/" + material[1]) || !inItemTag(block.asItem(), "storage_blocks/" + material[1])
                    || !block.defaultBlockState().is(blockTag("storage_blocks/" + material[1]))) {
                helper.fail("Missing forge tags for " + material[0]);
                return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
                    || !block.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)) {
                helper.fail("Missing pickaxe or beacon tags for " + material[0]);
                return;
            }
        }
        if (!inItemTag(ExtraMaterialsRegistration.item("plate_gold"), "plates/gold")
                || !inItemTag(ExtraMaterialsRegistration.item("powder_gold"), "dusts/gold")) {
            helper.fail("Missing gold plate or gold dust tags");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extraMaterialConversionRecipes(GameTestHelper helper) {
        for (String[] material : MATERIALS) {
            String ingot = "ingot_" + material[0];
            String nugget = "nugget_" + material[0];
            String block = "block_" + material[0];
            checkConversion(helper, "block_" + material[0], ingot, 9, block, 1);
            checkConversion(helper, "ingot_" + material[0] + "_from_block_" + material[0], block, 1, ingot, 9);
            checkConversion(helper, "ingot_" + material[0] + "_from_nuggets", nugget, 9, ingot, 1);
            checkConversion(helper, "nugget_" + material[0] + "_from_ingot", ingot, 1, nugget, 9);
        }
        checkConversion(helper, "billet_bismuth_from_nuggets", "nugget_bismuth", 6, "billet_bismuth", 1);
        checkConversion(helper, "nugget_bismuth_from_billet", "billet_bismuth", 1, "nugget_bismuth", 6);
        checkConversion(helper, "billet_bismuth_from_ingots", "ingot_bismuth", 2, "billet_bismuth", 3);
        checkConversion(helper, "ingot_bismuth_from_billets", "billet_bismuth", 3, "ingot_bismuth", 2);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void documentedMissingMaterialsStayAbsent(GameTestHelper helper) {
        String[] absent = {
                "plate_niobium", "billet_niobium", "ore_niobium",
                "plate_tantalium", "billet_tantalium", "ore_tantalium", "ore_bismuth"};
        for (String name : absent) {
            if (ExtraMaterialsRegistration.item(name) != null || BuiltInRegistries.ITEM.get(id(name)) != Items.AIR) {
                helper.fail("Documented absent material is registered: " + name);
                return;
            }
            for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
                if (!result.isEmpty() && BuiltInRegistries.ITEM.getKey(result.getItem()).equals(id(name))) {
                    helper.fail("Documented absent material has a recipe: " + name);
                    return;
                }
            }
        }
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() == RecipeType.CRAFTING
                    && recipe.getResultItem(helper.getLevel().registryAccess())
                            .is(ExtraMaterialsRegistration.item("plate_gold"))) {
                helper.fail("The default 1.7.10 config has no crafting-table recipe for plate_gold");
                return;
            }
        }
        helper.succeed();
    }

    private static void checkConversion(GameTestHelper helper, String recipeName, String ingredientName,
            int ingredientCount, String resultName, int resultCount) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(recipeName)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing conversion recipe " + recipeName);
            return;
        }
        Item ingredient = ExtraMaterialsRegistration.item(ingredientName);
        Item result = ExtraMaterialsRegistration.item(resultName);
        if (ingredient == null || result == null) {
            helper.fail("Conversion recipe " + recipeName + " refers to an unregistered item");
            return;
        }
        ItemStack expected = new ItemStack(result, resultCount);
        ItemStack actual = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!ItemStack.isSameItemSameTags(actual, expected) || actual.getCount() != resultCount) {
            helper.fail("Conversion recipe " + recipeName + " has the wrong result");
            return;
        }
        if (recipe.getIngredients().size() != ingredientCount) {
            helper.fail("Conversion recipe " + recipeName + " uses " + recipe.getIngredients().size()
                    + " slots instead of " + ingredientCount);
            return;
        }
        for (Ingredient input : recipe.getIngredients()) {
            if (!input.test(new ItemStack(ingredient))) {
                helper.fail("Conversion recipe " + recipeName + " does not accept " + ingredientName);
                return;
            }
        }
    }

    private static boolean inItemTag(Item item, String path) {
        return item != null && new ItemStack(item).is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", path)));
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation("forge", path));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
