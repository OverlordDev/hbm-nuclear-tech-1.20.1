package com.hbm.port.machine.flare;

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
 * Invisible shell of the flare stack; 107 of them fill the 3 x 12 x 3 tower around the core.
 *
 * <p>The state stores the cell's offset from the core (DX/DZ biased by one, DY unprefixed), so the
 * core can be found without the facing direction. Only the four {@code getAllPorts} cells carry a
 * block entity ({@code PORT = true}), exactly the cells the original {@code makeExtra} upgraded to
 * {@code TileEntityProxyCombo}; all other shells have no block entity and cannot connect.</p>
 */
public class FlarePartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, FlareLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, FlareLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, FlareLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public FlarePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, FlareLayout.RADIUS).setValue(DY, 0)
                .setValue(DZ, FlareLayout.RADIUS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new FlarePartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(FlareLayout.RADIUS - state.getValue(DX), -state.getValue(DY), FlareLayout.RADIUS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(FlareRegistration.MACHINE_FLARE.get())) return InteractionResult.PASS;
        return FlareBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) FlareBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
