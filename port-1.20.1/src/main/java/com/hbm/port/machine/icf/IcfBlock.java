package com.hbm.port.machine.icf;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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

/**
 * Port of {@code BlockICF} ({@code ModBlocks.icf_block}), the assembled laser array block.
 * Material.iron, hardness 5, resistance 10, {@code icf_block} texture and the {@code icf_block_port}
 * texture at metadata 1. It is a technical block: no creative entry and no drops. Breaking a block
 * restores the original {@code icf_laser_component} variant and marks the controller unassembled,
 * exactly like the original {@code breakBlock}.</p>
 */
public class IcfBlock extends BaseEntityBlock {
    /** The original metadata 1: an energy port cell. */
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public IcfBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PORT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PORT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IcfBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, IcfRegistration.ICF_BLOCK_ENTITY.get(), IcfBlockEntity::serverTick);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof IcfBlockEntity block) {
                BlockState original = block.original();
                BlockPos core = block.core();
                block.clearOriginal();
                if (level.getBlockEntity(core) instanceof IcfControllerEntity controller) controller.assembled = false;
                super.onRemove(state, level, pos, next, moving);
                if (original != null) level.setBlock(pos, original, 3);
                return;
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
