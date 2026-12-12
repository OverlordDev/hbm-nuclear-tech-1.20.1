package com.hbm.port.machine.foundry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** One block of the crucible shell; delegates use and pouring to the core. */
public class CruciblePartBlock extends Block implements FoundryAcceptor {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 1);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2);

    public CruciblePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 0).setValue(DZ, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(DX, DY, DZ); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(1 - state.getValue(DX), -state.getValue(DY), 1 - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(FoundryRegistration.MACHINE_CRUCIBLE)) return InteractionResult.PASS;
        return CrucibleBlock.useCore(level, core, player, hand);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) CrucibleBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }

    @Nullable private CrucibleEntity crucible(Level level, BlockPos pos, BlockState state) {
        BlockPos core = core(pos, state);
        return level.hasChunkAt(core) && level.getBlockEntity(core) instanceof CrucibleEntity crucible ? crucible : null;
    }

    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        CrucibleEntity crucible = crucible(level, pos, level.getBlockState(pos));
        return crucible != null && crucible.canAcceptPartialPour(level, pos, hitX, hitY, hitZ, side, stack);
    }

    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        CrucibleEntity crucible = crucible(level, pos, level.getBlockState(pos));
        return crucible != null ? crucible.pour(level, pos, hitX, hitY, hitZ, side, stack) : stack;
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return false; }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return null; }
}
