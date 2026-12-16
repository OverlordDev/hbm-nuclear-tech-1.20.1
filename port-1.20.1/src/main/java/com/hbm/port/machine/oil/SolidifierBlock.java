package com.hbm.port.machine.oil;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.MachineSolidifier}. The block itself only differs from the
 * liquefactor by its tile entity; the shared multiblock behaviour lives in {@link OilMachineBlock}.
 */
public class SolidifierBlock extends OilMachineBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public SolidifierBlock(Properties properties) {
        super(properties);
    }

    @Override protected Block coreBlock() { return LiquefactorRegistration.MACHINE_SOLIDIFIER.get(); }
    @Override protected Block partBlock() { return LiquefactorRegistration.MACHINE_SOLIDIFIER_PART.get(); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolidifierEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, LiquefactorRegistration.MACHINE_SOLIDIFIER_ENTITY.get(), SolidifierEntity::serverTick);
    }
}
