package com.hbm.port.material.oreworld;

import com.hbm.port.block.fluids3.Fluids3Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import javax.annotation.Nullable;

/**
 * Port of {@code com.hbm.blocks.generic.BlockFissure} for {@code ore_volcano}: the geothermal
 * vent block. Unbreakable with 1,000,000 resistance, light level 15 (the original
 * {@code setLightLevel(1F)}) and random ticks that replace a replaceable block above with
 * {@code rad_lava_block} when the original metadata was non-zero ("crater") or
 * {@code volcanic_lava_block} otherwise. The metadata is carried as the boolean {@link #CRATER}
 * property. The original two-pass multipass renderer (bedrock base plus animated
 * {@code molten_overlay}) has no 1.20 cube-model equivalent; the block model layers the same
 * overlay over bedrock, and the item uses the block model.
 */
public class FissureBlock extends BaseEntityBlock {
    public static final BooleanProperty CRATER = BooleanProperty.create("crater");

    public FissureBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CRATER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CRATER);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FissureEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, OreWorldRegistration.FISSURE_ENTITY.get(), FissureEntity::serverTick);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        if (level.getBlockState(above).canBeReplaced()) {
            boolean crater = state.getValue(CRATER);
            Block lava = crater ? Fluids3Registration.Kind.RAD_LAVA.block.get()
                    : Fluids3Registration.Kind.VOLCANIC_LAVA.block.get();
            level.setBlockAndUpdate(above, lava.defaultBlockState());
        }
    }
}
