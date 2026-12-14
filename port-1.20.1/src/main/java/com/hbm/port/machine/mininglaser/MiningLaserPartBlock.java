package com.hbm.port.machine.mininglaser;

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
 * Invisible dummy of the mining laser. The state stores the core-relative offset biased by one, so
 * the core resolves without any facing property. Only the five {@code makeExtra} cells carry a
 * non-zero {@code PORT} value and a block entity, like the original
 * {@code createNewTileEntity(meta)} split between {@code TileEntityProxyEnergy} and
 * {@code TileEntityProxyCombo().inventory().fluid()}.
 */
public class MiningLaserPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 2);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2);
    /** 0 = plain shell, 1 = energy proxy, 2 = inventory/fluid proxy. */
    public static final IntegerProperty PORT = IntegerProperty.create("port", 0, 2);

    public MiningLaserPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 1).setValue(DZ, 1).setValue(PORT, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) == 0 ? null : new MiningLaserPartEntity(pos, state);
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(1 - state.getValue(DX), 1 - state.getValue(DY), 1 - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(MiningLaserRegistration.MACHINE_MINING_LASER.get())) return InteractionResult.PASS;
        return MiningLaserBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) MiningLaserBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
