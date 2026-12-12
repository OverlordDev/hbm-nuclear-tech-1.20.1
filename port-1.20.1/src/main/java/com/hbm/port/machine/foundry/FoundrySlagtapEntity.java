package com.hbm.port.machine.foundry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code TileEntityFoundrySlagtap}: a fifteen-block downward pour that fills
 * {@link SlagBlock}s, creating one in a replaceable hit block or above it.
 */
public class FoundrySlagtapEntity extends FoundryOutletEntity {
    public FoundrySlagtapEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.FOUNDRY_SLAGTAP_ENTITY, pos, state);
    }

    @Nullable @Override public BlockHitResult clip(Level level) {
        return FoundryUtil.clipDown(level, worldPosition.getX() + 0.5, worldPosition.getY() - 0.125,
                worldPosition.getZ() + 0.5, 14.75D);
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        if (filter != null && (filter != stack.material ^ invertFilter)) return false;
        if (isClosed()) return false;
        Direction facing = getBlockState().getValue(FoundryOutletBlock.FACING);
        if (side != facing.getOpposite()) return false;
        return clip(level) != null;
    }

    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        if (stack == null || stack.material == null || stack.amount <= 0) return null;
        BlockHitResult hit = clip(level);
        if (hit == null) return null;
        BlockPos target = hit.getBlockPos();
        BlockState state = level.getBlockState(target);
        boolean didFlow = false;

        if (state.is(FoundryRegistration.SLAG) && level.getBlockEntity(target) instanceof SlagEntity slag
                && slag.material == stack.material) {
            int transfer = Math.min(SlagEntity.MAX_AMOUNT - slag.amount, stack.amount);
            slag.amount += transfer;
            stack.amount -= transfer;
            didFlow = transfer > 0;
            slag.updateFill();
        } else if (state.canBeReplaced()) {
            didFlow |= placeSlag(level, target, stack);
        }

        BlockPos above = target.above();
        if (stack.amount > 0 && level.getBlockState(above).canBeReplaced()) {
            didFlow |= placeSlag(level, above, stack);
        }

        return stack.amount <= 0 ? null : stack;
    }

    private static boolean placeSlag(Level level, BlockPos pos, MoltenStack stack) {
        level.setBlock(pos, FoundryRegistration.SLAG.defaultBlockState(), 3);
        if (!(level.getBlockEntity(pos) instanceof SlagEntity slag)) return false;
        slag.material = stack.material;
        int transfer = Math.min(SlagEntity.MAX_AMOUNT, stack.amount);
        slag.amount = transfer;
        stack.amount -= transfer;
        slag.updateFill();
        return transfer > 0;
    }
}
