package com.hbm.port.machine.rbmk;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code RBMKRod} (fuel channel) and its moderated variant. The original inserts a
 * held fuel rod into the column and otherwise opens the rod GUI; stage 1 keeps the insertion
 * and defers the GUI. Breaking the block drops the inserted rod with its burn state.
 *
 * <p>The ReaSim channels ({@code rbmk_rod_reasim} and {@code rbmk_rod_reasim_mod}) use the same
 * block behaviour with {@link RbmkRodReaSimEntity} behind it.</p>
 */
public class RbmkRodBlock extends RbmkColumnBlock {
    public final boolean moderated;
    public final boolean reaSim;

    public RbmkRodBlock(Properties properties, boolean moderated) {
        this(properties, moderated, false);
    }

    public RbmkRodBlock(Properties properties, boolean moderated, boolean reaSim) {
        super(properties, reaSim
                ? (pos, state) -> new RbmkRodReaSimEntity(pos, state)
                : RbmkRodEntity::new);
        this.moderated = moderated;
        this.reaSim = reaSim;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof RbmkRodEntity rod)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (!rod.getRod().isEmpty() || !(held.getItem() instanceof RbmkFuelRodItem)) return InteractionResult.PASS;

        ItemStack inserted = held.copy();
        inserted.setCount(1);
        rod.setRod(inserted);
        if (!player.getAbilities().instabuild) held.shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!level.isClientSide && blockEntity instanceof RbmkRodEntity rod && !rod.getRod().isEmpty()) {
            Block.popResource(level, pos, rod.getRod().copy());
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }
}
