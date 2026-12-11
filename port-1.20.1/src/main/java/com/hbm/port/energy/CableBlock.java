package com.hbm.port.energy;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.network.BlockCable} for {@code red_cable}.
 *
 * <p>Deviation: the original computes a dynamic bounding box from {@code Library.canConnect} for
 * its ISBRH cable renderer, i.e. arms grow into every side that accepts a connection. Dynamic
 * cable geometry is not ported at this stage; the block always uses the 5.5/16 core cube and a
 * static cutout model. Behaviour (node creation, connectivity, transfer) is unaffected.</p>
 */
public class CableBlock extends BaseEntityBlock {
    private static final double MIN = 5.5D / 16D;
    private static final double MAX = 10.5D / 16D;
    private static final VoxelShape CORE = Shapes.box(MIN, MIN, MIN, MAX, MAX, MAX);

    public CableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CORE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CORE;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, EnergyRegistration.RED_CABLE_ENTITY.get(), CableEntity::serverTick);
    }
}
