package com.hbm.port.machine.epresschamber;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * One of the 172 invisible shells of the exposure chamber. {@code DX}/{@code DY}/{@code DZ} plus the
 * facing store the cell, the exact role of the original dummy metadata that
 * {@code BlockDummyable.findCore} walks back: the canonical cell is
 * {@code (dx - radiusX, dy, dz - radiusZ)} in the south frame and the rotation turns it into the
 * world offset from the core.
 *
 * <p>The original gives every shell a {@code TileEntityProxyCombo().inventory().power()}, so every
 * shell of the port carries an {@link ExposureChamberPartEntity} as well.</p>
 */
public class ExposureChamberPartBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, EPressChamberLayout.CHAMBER_RADIUS_X * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, EPressChamberLayout.CHAMBER_ABOVE);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, EPressChamberLayout.CHAMBER_RADIUS_Z * 2);

    public ExposureChamberPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(DX, EPressChamberLayout.CHAMBER_RADIUS_X)
                .setValue(DY, 0)
                .setValue(DZ, EPressChamberLayout.CHAMBER_RADIUS_Z));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DX, DY, DZ);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExposureChamberPartEntity(pos, state);
    }

    /** The canonical cell of this shell in the south frame. */
    public static BlockPos cell(BlockState state) {
        return new BlockPos(state.getValue(DX) - EPressChamberLayout.CHAMBER_RADIUS_X,
                state.getValue(DY),
                state.getValue(DZ) - EPressChamberLayout.CHAMBER_RADIUS_Z);
    }

    /** The core position of this shell, from its own state only. */
    public static BlockPos coreOf(BlockPos pos, BlockState state) {
        BlockPos offset = EPressChamberShape.rotate(cell(state), state.getValue(FACING));
        return pos.offset(-offset.getX(), -offset.getY(), -offset.getZ());
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = coreOf(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof ExposureChamberEntity chamber) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) NetworkHooks.openScreen(serverPlayer, chamber, core);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            ExposureChamberBlock.dismantle(level, coreOf(pos, state), state.getValue(FACING), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
