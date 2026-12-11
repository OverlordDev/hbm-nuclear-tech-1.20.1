package com.hbm.port.machine.condenser;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.MachineCondenser}: a single block container of
 * {@code Material.iron} with hardness 5 and blast resistance 10, textured with
 * {@code blocks/condenser.png} on every face.
 *
 * <p>The original has no GUI and does not override the right-click handler, so
 * {@link BaseEntityBlock}'s default {@code PASS} is kept and right-clicking does nothing. The
 * look-overlay hook is not ported because the port has no look-overlay system yet; this is
 * documented in the package notes.</p>
 */
public class CondenserBlock extends BaseEntityBlock {
    public CondenserBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CondenserEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CondenserRegistration.MACHINE_CONDENSER_ENTITY.get(), CondenserEntity::serverTick);
    }
}
