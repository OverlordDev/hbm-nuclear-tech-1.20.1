package com.hbm.port.item.loot2;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.items.tool.ItemMS}: stack size 1, full-3D, tooltip "Lost but not
 * forgotten". The original right click on {@code ModBlocks.ntm_dirt} removes that block and
 * drops three {@code ingot_u238m2} stacks (metas 1, 2, 3) with random offsets and a small
 * upward bounce. The port's {@code ntm_dirt} block is not registered (the block slice list
 * keeps it out), so the use-on branch is guarded by a registry lookup and never fires in this
 * worktree; the port's single flattened {@code ingot_u238m2} item stands in for the three
 * metadata variants if the block is ever ported.
 */
public class MysteryShovelItem extends Item {
    public MysteryShovelItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Lost but not forgotten"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        Block dirt = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "ntm_dirt"));
        BlockState state = level.getBlockState(pos);
        if (dirt == Blocks.AIR || !state.is(dirt)) return InteractionResult.PASS;

        level.removeBlock(pos, false);
        Item ingot = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "ingot_u238m2"));
        if (ingot != Blocks.AIR.asItem()) {
            for (int i = 0; i < 3; i++) {
                double x = pos.getX() + level.random.nextFloat() * 0.8F + 0.1F;
                double y = pos.getY() + level.random.nextFloat() * 0.8F + 0.1F;
                double z = pos.getZ() + level.random.nextFloat() * 0.8F + 0.1F;
                ItemEntity drop = new ItemEntity(level, x, y, z, new ItemStack(ingot));
                drop.setDeltaMovement(level.random.nextGaussian() * 0.05F,
                        level.random.nextGaussian() * 0.05F + 0.2F,
                        level.random.nextGaussian() * 0.05F);
                level.addFreshEntity(drop);
            }
        }
        return InteractionResult.CONSUME;
    }
}
