package com.hbm.port.machine.gascent;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible dummy of the gas centrifuge, the 1.20 counterpart of the metadata-6..11 dummy blocks.
 * The state stores the height above the core (1..3); every cell carries a {@link GasCentPartEntity},
 * exactly like the original {@code createNewTileEntity} returns a
 * {@code TileEntityProxyCombo(false, true, true)} for every dummy.
 */
public class GasCentPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DY = IntegerProperty.create("dy", 1, GasCentLayout.HEIGHT);
    /** Original second bounding box {@code (-0.4375, 1, -0.4375) .. (0.4375, 4, 0.4375)}. */
    private static final VoxelShape SHAPE = Shapes.box(0.0625D, 0D, 0.0625D, 0.9375D, 1D, 0.9375D);

    public GasCentPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DY, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DY);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasCentPartEntity(pos, state);
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(DY));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof GasCentEntity gasCent) {
            if (!level.isClientSide) player.openMenu(gasCent);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) GasCentBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }
}
