package com.hbm.port.material.tool.advanced;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.TierSortingRegistry;

/**
 * A pickaxe of the original {@code EnumToolType.MINER}: it digs everything a pickaxe and a shovel dig
 * (stone, metal, glass, earth, sand, clay and snow) but not wood, with the harvest level of its tier.
 */
public class MinerPickaxeItem extends AdvancedPickaxeItem {
    public MinerPickaxeItem(Tier tier, float attackDamageModifier, float attackSpeedModifier, double movement) {
        super(tier, attackDamageModifier, attackSpeedModifier, movement);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL) && TierSortingRegistry.isCorrectTierForDrops(getTier(), state)) {
            return true;
        }
        return super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return getTier().getSpeed();
        return super.getDestroySpeed(stack, state);
    }
}
