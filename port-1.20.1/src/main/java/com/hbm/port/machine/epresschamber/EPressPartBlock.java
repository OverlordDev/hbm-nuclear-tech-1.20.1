package com.hbm.port.machine.epresschamber;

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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * One of the two invisible shells above the electric press. {@code DY} is the distance above the
 * core, exactly the original dummy metadata that {@code findCore} walks back.
 *
 * <p>The original gives these cells a {@code TileEntityProxyCombo(true, false, false)}, i.e. an
 * inventory-only proxy; {@link EPressPartEntity} forwards the item capability to the core.</p>
 */
public class EPressPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DY = IntegerProperty.create("dy", 1, EPressChamberLayout.EPRESS_PART_COUNT);

    public EPressPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DY, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DY);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new EPressPartEntity(pos, state); }

    public static BlockPos coreOf(BlockPos pos, BlockState state) { return pos.below(state.getValue(DY)); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = coreOf(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof EPressEntity press) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) NetworkHooks.openScreen(serverPlayer, press, core);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) EPressBlock.dismantle(level, coreOf(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }
}
