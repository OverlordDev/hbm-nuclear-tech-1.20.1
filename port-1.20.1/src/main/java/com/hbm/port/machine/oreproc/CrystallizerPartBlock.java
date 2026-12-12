package com.hbm.port.machine.oreproc;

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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible dummy of the crystallizer. The state stores the world offset from the core (x and z
 * biased by one, y 0..5), so the core can be resolved without knowing the facing. The original
 * {@code TileEntityProxyCombo} upgrade of the four corner cells is not needed in the port because
 * the core itself exposes the energy and fluid networks.
 */
public class CrystallizerPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 5);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2);

    public CrystallizerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 0).setValue(DZ, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return null; }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(1 - state.getValue(DX), -state.getValue(DY), 1 - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(OreProcRegistration.MACHINE_CRYSTALLIZER.get())) return InteractionResult.PASS;
        return CrystallizerBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) CrystallizerBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
