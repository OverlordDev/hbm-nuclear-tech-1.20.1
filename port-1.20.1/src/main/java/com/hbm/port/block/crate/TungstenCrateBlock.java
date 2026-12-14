package com.hbm.port.block.crate;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Port of the tungsten branch of {@code BlockStorageCrate}: 27 slots, metal, hardness 7.5,
 * resistance 300. The original overloaded block metadata as hot/cold (0/1) for heating and never
 * exposed a facing texture, so the port state carries only the {@code hot} property.
 */
final class TungstenCrateBlock extends BlockStorageCrate {
    static final BooleanProperty HOT = BooleanProperty.create("hot");

    TungstenCrateBlock(Properties properties) {
        super(properties, 27);
        registerDefaultState(defaultBlockState().setValue(HOT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HOT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TungstenCrateEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> ticker(BlockEntityType<A> type,
            BlockEntityType<E> expected, BlockEntityTicker<? super E> ticker) {
        return expected == type ? (BlockEntityTicker<A>) ticker : null;
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        BlockEntityTicker<TungstenCrateEntity> ticker = level.isClientSide
                ? (l, p, s, e) -> e.clientParticles()
                : (l, p, s, e) -> e.serverTick();
        return ticker(type, Crate2Registration.TUNGSTEN_ENTITY.get(), ticker);
    }
}
