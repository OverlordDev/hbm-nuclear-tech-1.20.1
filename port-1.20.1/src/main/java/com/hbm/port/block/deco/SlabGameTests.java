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
import net.minecraft.world.level.block.SlabBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SlabGameTests {
    private static final String[] SLABS = {
            "concrete_smooth_slab", "concrete_tile_slab", "brick_concrete_slab",
            "brick_concrete_mossy_slab", "brick_concrete_cracked_slab",
            "brick_concrete_broken_slab", "reinforced_stone_slab"};

    @GameTest(template = "empty")
    public static void slabsExistAndCraft(GameTestHelper helper) {
        for (String name : SLABS) {
            Block block = SlabRegistration.block(name);
            if (!(block instanceof SlabBlock)) {
                helper.fail("Missing slab block " + name);
                return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Missing pickaxe tag for " + name);
                return;
            }
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
            if (recipe == null) {
                helper.fail("Missing slab recipe " + name);
                return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!(result.getItem() instanceof BlockItem item) || item.getBlock() != block || result.getCount() != 6) {
                helper.fail("Incorrect slab recipe result for " + name);
                return;
            }
        }
        helper.succeed();
    }
}
