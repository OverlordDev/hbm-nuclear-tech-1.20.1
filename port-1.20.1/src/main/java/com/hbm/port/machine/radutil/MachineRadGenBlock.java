package com.hbm.port.machine.radutil;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineRadGen}, collapsed to its core block.
 *
 * <p>The original is a 6 x 3 x 3 {@code BlockDummyable} with the core at placement offset 2 and
 * three power-port proxies. This slice uses a single static cube with the original
 * {@code machine_radgen} texture, hardness 5, resistance 10 and the same GUI; the port keeps the
 * machine's original id, item, energy and inventory behaviour. The shell and proxy layout is not
 * modelled, so power connects directly on all six sides. Documented in
 * {@code merge/radutil/NOTES.md}.</p>
 */
public class MachineRadGenBlock extends BaseEntityBlock {
    public MachineRadGenBlock(Properties properties) {
        super(properties);
    }

    /** The original {@code tile.machine_radgen.name} key. */
    @Override public String getDescriptionId() { return "tile.machine_radgen.name"; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RadGenEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, RadUtilRegistration.RADGEN_ENTITY.get(), RadGenEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RadGenEntity radgen) player.openMenu(radgen);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof RadGenEntity radgen) Containers.dropContents(level, pos, radgen);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
