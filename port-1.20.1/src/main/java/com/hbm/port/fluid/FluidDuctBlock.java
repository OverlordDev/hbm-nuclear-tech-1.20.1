package com.hbm.port.fluid;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.network.FluidDuctBase} / {@code FluidDuctStandard} for
 * {@code fluid_duct_neo}.
 *
 * <p>Deviation: the original computes a dynamic bounding box and an ISBRH model whose arms grow
 * into every side that accepts the current fluid. Dynamic duct geometry is not ported at this
 * stage; the block uses the 5.5/16 core cube and a static cutout model with the {@code pipe_neo}
 * texture. Connectivity, node lifecycle and transfer are unaffected.</p>
 *
 * <p>The original's right-click interaction with a fluid identifier is not ported because the
 * identifier item is out of scope; a duct's type is set by the item that placed it and by
 * {@link FluidDuctEntity#setFluidType}.</p>
 */
public class FluidDuctBlock extends BaseEntityBlock {
    private static final double MIN = 5.5D / 16D;
    private static final double MAX = 10.5D / 16D;
    private static final VoxelShape CORE = Shapes.box(MIN, MIN, MIN, MAX, MAX, MAX);

    public FluidDuctBlock(Properties properties) {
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
        return new FluidDuctEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FluidRegistration.FLUID_DUCT_ENTITY.get(), FluidDuctEntity::serverTick);
    }

    /** {@code FluidDuctStandard.getPickBlock}: the dropped/cloned stack keeps the duct's fluid. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof FluidDuctEntity duct) return FluidDuctItem.create(duct.getFluidType());
        return super.getCloneItemStack(state, target, level, pos, player);
    }
}
