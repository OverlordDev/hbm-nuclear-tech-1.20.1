package com.hbm.port.machine.fluidutil;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.network.NetworkHooks;

/**
 * Invisible shell cell shared by all four fluid utility multiblocks. The state stores the cell's
 * offset from the core (DX/DZ biased by three, DY unprefixed), so the core can be found without
 * the facing direction. Only port cells carry a block entity, exactly the cells the original
 * {@code makeExtra} upgraded to a {@code TileEntityProxyCombo}.
 */
public class FluidUtilPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, FluidUtilParts.OFFSET_BIAS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, FluidUtilParts.MAX_DY);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, FluidUtilParts.OFFSET_BIAS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public FluidUtilPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, FluidUtilParts.OFFSET_BIAS).setValue(DY, 0)
                .setValue(DZ, FluidUtilParts.OFFSET_BIAS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new FluidUtilPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(FluidUtilParts.OFFSET_BIAS - state.getValue(DX), -state.getValue(DY),
                FluidUtilParts.OFFSET_BIAS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        BlockEntity be = level.getBlockEntity(core);
        if (be instanceof CompressorEntity compressor) {
            if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
            if (player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, compressor, core);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) FluidUtilParts.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
