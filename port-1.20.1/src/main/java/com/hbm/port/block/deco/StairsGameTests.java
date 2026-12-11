package com.hbm.port.block.deco;

import com.hbm.port.HbmPort;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class StairsGameTests {
    private static final String[] STAIRS = {
            "concrete_smooth_stairs", "concrete_stairs", "brick_concrete_stairs",
            "brick_concrete_mossy_stairs", "brick_concrete_cracked_stairs",
            "brick_concrete_broken_stairs", "reinforced_stone_stairs"};

    @GameTest(template = "empty")
    public static void stairsExistAndCraft(GameTestHelper helper) {
        for (String name : STAIRS) {
            Block block = StairsRegistration.block(name);
            if (!(block instanceof StairBlock)) {
                helper.fail("Missing stair block " + name);
                return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Missing pickaxe tag for " + name);
                return;
            }
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
            if (recipe == null) {
                helper.fail("Missing stair recipe " + name);
                return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!(result.getItem() instanceof BlockItem item) || item.getBlock() != block || result.getCount() != 4) {
                helper.fail("Incorrect stair recipe result for " + name);
                return;
            }
        }
        helper.succeed();
    }
}
