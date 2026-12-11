package com.hbm.port;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaterialGameTests {
    @GameTest(template = "empty")
    public static void metalRecipesAndBlocks(GameTestHelper helper) {
        String[] metals = {"copper", "red_copper", "steel", "lead", "aluminium", "titanium", "tungsten"};
        TagKey<Block> beaconBase = TagKey.create(Registries.BLOCK, new ResourceLocation("minecraft", "beacon_base_blocks"));
        for (String metal : metals) {
            var ingot = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "ingot_" + metal));
            var powder = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "powder_" + metal));
            var block = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "block_" + metal));
            checkRecipe(helper, "ingot_" + metal + "_from_smelting", new ItemStack(powder), new ItemStack(ingot));
            checkRecipe(helper, "block_" + metal, new ItemStack(ingot), new ItemStack(block));
            checkRecipe(helper, "ingot_" + metal + "_from_block", new ItemStack(block), new ItemStack(ingot, 9));
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE) || !block.defaultBlockState().is(beaconBase)) {
                helper.fail("Missing mining or beacon tag for " + metal);
            }
        }
        helper.succeed();
    }

    private static void checkRecipe(GameTestHelper helper, String name, ItemStack ingredient, ItemStack expected) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + name));
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!ItemStack.isSameItemSameTags(result, expected) || result.getCount() != expected.getCount()
                || recipe.getIngredients().stream().anyMatch(input -> !input.test(ingredient))) {
            helper.fail("Incorrect recipe " + name);
        }
    }
}
