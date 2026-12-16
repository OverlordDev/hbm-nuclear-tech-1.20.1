package com.hbm.port.item.loot2;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Port of {@code com.hbm.items.tool.ItemMatch}: stack size 64. On a server right click the
 * faced neighbour position is checked with {@code mayUseItemAt}; if that position is air it
 * plays the flint-and-steel ignite sound (the 1.7.10 {@code fire.ignite} event) and places
 * fire, then consumes one match unless in creative mode. Like the original, clicking a
 * non-air target still consumes the match and returns success; client side returns success
 * without mutating anything.
 */
public class MatchstickItem extends Item {
    public MatchstickItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos target = context.getClickedPos().relative(context.getClickedFace());
        if (!context.getPlayer().mayUseItemAt(target, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (level.getBlockState(target).isAir()) {
            level.playSound(null, target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D,
                    SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0F,
                    level.random.nextFloat() * 0.4F + 0.8F);
            level.setBlockAndUpdate(target, Blocks.FIRE.defaultBlockState());
        }
        ItemStack stack = context.getItemInHand();
        if (!context.getPlayer().getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.CONSUME;
    }
}
