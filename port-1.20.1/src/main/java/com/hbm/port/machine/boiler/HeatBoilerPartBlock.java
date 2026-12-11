package com.hbm.port.machine.boiler;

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
 * Invisible shell of the heat boiler; 35 of them fill the 3 x 4 x 3 volume around the core.
 *
 * <p>The state stores the part's world offset from the core (DX/DZ biased by 1, DY the vertical
 * offset), so the core can be found without knowing the facing direction. Only the three original
 * port positions carry a block entity ({@code PORT = true}), which is the counterpart of the
 * original {@code TileEntityProxyCombo().fluid()} made by {@code makeExtra}. The other shells have
 * no block entity, so a duct cannot subscribe through them, exactly like the original.</p>
 */
public class HeatBoilerPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, HeatBoilerLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, HeatBoilerLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, HeatBoilerLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public HeatBoilerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 0).setValue(DZ, 1).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new HeatBoilerPortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(HeatBoilerLayout.RADIUS - state.getValue(DX), -state.getValue(DY), HeatBoilerLayout.RADIUS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(core) instanceof HeatBoilerEntity boiler)) return InteractionResult.PASS;
        return HeatBoilerBlock.useBoiler(level, player, hand, boiler);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) HeatBoilerBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
