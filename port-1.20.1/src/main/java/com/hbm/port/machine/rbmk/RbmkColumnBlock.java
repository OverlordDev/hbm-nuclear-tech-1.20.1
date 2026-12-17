package com.hbm.port.machine.rbmk;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the passive RBMK column blocks ({@code RBMKBlank}, {@code RBMKModerator},
 * {@code RBMKAbsorber}, {@code RBMKReflector}). All original columns share hardness 3,
 * resistance 30 and the iron material; the multiblock shell and lids are collapsed into this
 * single block in stage 1.
 */
public class RbmkColumnBlock extends Block implements EntityBlock, com.hbm.port.material.tool.special.ISpecialToolable {
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;

    public RbmkColumnBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory) {
        super(properties);
        this.factory = factory;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.factory.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (tickLevel instanceof ServerLevel server) RbmkSimulation.get(server).serverTick();
        };
    }

    /** {@code RBMKBase.breakBlock}: the cover panel falls off as an item unless a meltdown is wrecking the reactor. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && RbmkColumnEntity.dropLids
                && level.getBlockEntity(pos) instanceof RbmkColumnEntity column && column.lid != RbmkColumnEntity.LID_NONE) {
            Block.popResource(level, pos, RbmkColumnEntity.lidStack(column.lid));
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** {@code RBMKBase.onScrew}: a screwdriver pries the cover panel off and hands it back. */
    @Override
    public boolean onToolUse(Level level, net.minecraft.world.entity.player.Player player, BlockPos pos,
            net.minecraft.core.Direction side, float hitX, float hitY, float hitZ,
            com.hbm.port.material.tool.special.SpecialToolType tool) {
        if (tool != com.hbm.port.material.tool.special.SpecialToolType.SCREWDRIVER) return false;
        if (!(level.getBlockEntity(pos) instanceof RbmkColumnEntity column)) return false;
        if (!column.isLidRemovable() || column.lid == RbmkColumnEntity.LID_NONE) return false;
        if (!level.isClientSide) {
            Block.popResource(level, pos, RbmkColumnEntity.lidStack(column.lid));
            column.setLid(RbmkColumnEntity.LID_NONE);
        }
        return true;
    }
}
