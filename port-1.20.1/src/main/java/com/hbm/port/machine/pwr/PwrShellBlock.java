package com.hbm.port.machine.pwr;

import java.util.HashSet;
import java.util.Set;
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
 * Port of {@code BlockPWR}/{@code pwr_block}: the assembled reactor shell. While a reactor is
 * assembled every casing, structural and fuel block is replaced by this hidden block, which
 * remembers the original block and the controller position in its block entity. Breaking any
 * shell block restores the original block and marks the controller as unassembled, exactly like
 * the original {@code breakBlock}.
 *
 * <p>{@link #PORT} is the original metadata 1: port cells are the only shell cells that hook up
 * to the fluid and item network. {@code pwr_block} has no item and no loot table.</p>
 */
public class PwrShellBlock extends BaseEntityBlock {
    public static final BooleanProperty PORT = BooleanProperty.create("port");
    private static final ThreadLocal<Set<BlockPos>> RESTORING = ThreadLocal.withInitial(HashSet::new);

    public PwrShellBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PORT, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PORT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PwrShellEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, PwrRegistration.PWR_BLOCK_ENTITY.get(), PwrShellEntity::serverTick);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) restore(level, pos);
        super.onRemove(state, level, pos, next, moving);
    }

    /**
     * Restores the original block stored at {@code pos} and clears the controller's assembled
     * flag. Called by the shell's own break and by the 20-tick validity check of
     * {@link PwrShellEntity}; the guard makes the nested {@code setBlock} harmless.
     */
    public static void restore(Level level, BlockPos pos) {
        Set<BlockPos> active = RESTORING.get();
        if (!active.add(pos.immutable())) return;
        try {
            if (!(level.getBlockEntity(pos) instanceof PwrShellEntity shell)) return;
            Block original = shell.getOriginalBlock();
            BlockPos core = shell.getCorePos();
            if (original == null || original == PwrRegistration.PWR_BLOCK.get()) {
                level.removeBlock(pos, false);
                return;
            }
            level.setBlock(pos, original.defaultBlockState(), Block.UPDATE_ALL);
            if (core != null && level.hasChunkAt(core)
                    && level.getBlockEntity(core) instanceof PwrControllerEntity controller) {
                controller.assembled = false;
                controller.setChanged();
            }
        } finally {
            active.remove(pos);
            if (active.isEmpty()) RESTORING.remove();
        }
    }
}
