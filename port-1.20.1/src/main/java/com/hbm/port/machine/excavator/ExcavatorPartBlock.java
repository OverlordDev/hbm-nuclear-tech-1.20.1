package com.hbm.port.machine.excavator;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the 261 invisible shells of the excavator, the 1.20 equivalent of the original dummy cells
 * of {@code BlockDummyable} (which render nothing, {@code getRenderType() == -1}). The state stores
 * the cell offset from the core, biased by three on each axis, so the core can be resolved without
 * knowing the placement facing.
 *
 * <p>Only the four {@code getPorts()} cells carry a block entity; the original upgrades exactly
 * those with {@code makeExtra} to a {@code TileEntityProxyCombo().power().fluid()}.</p>
 */
public class ExcavatorPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, ExcavatorLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, ExcavatorLayout.BELOW + ExcavatorLayout.ABOVE);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, ExcavatorLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public ExcavatorPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, ExcavatorLayout.RADIUS)
                .setValue(DY, ExcavatorLayout.BELOW).setValue(DZ, ExcavatorLayout.RADIUS)
                .setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new ExcavatorPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(ExcavatorLayout.RADIUS - state.getValue(DX),
                ExcavatorLayout.BELOW - state.getValue(DY),
                ExcavatorLayout.RADIUS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(ExcavatorRegistration.MACHINE_EXCAVATOR.get())) {
            return InteractionResult.PASS;
        }
        return ExcavatorBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) ExcavatorBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
