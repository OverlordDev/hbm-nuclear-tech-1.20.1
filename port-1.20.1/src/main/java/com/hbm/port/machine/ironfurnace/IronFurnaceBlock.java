package com.hbm.port.machine.ironfurnace;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

public class IronFurnaceBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public IronFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, LIT); }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!IronFurnaceLayout.canPlace(context.getLevel(), context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new IronFurnaceEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, IronFurnaceRegistration.IRON_FURNACE_ENTITY.get(), IronFurnaceEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) createParts(level, pos, state.getValue(FACING));
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        Direction back = facing.getOpposite();
        Direction side = facing.getClockWise();
        for (BlockPos pos : IronFurnaceLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockPos delta = pos.subtract(core);
            BlockState part = IronFurnaceRegistration.IRON_FURNACE_PART.get().defaultBlockState()
                    .setValue(IronFurnacePartBlock.FACING, facing)
                    .setValue(IronFurnacePartBlock.DX, IronFurnaceLayout.along(delta, back))
                    .setValue(IronFurnacePartBlock.DY, delta.getY())
                    .setValue(IronFurnacePartBlock.DZ, IronFurnaceLayout.along(delta, side));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof IronFurnaceEntity furnace) player.openMenu(furnace);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof IronFurnaceEntity furnace) Containers.dropContents(level, pos, furnace);
            if (!level.isClientSide) dismantle(level, pos, state.getValue(FACING), false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every part of the structure; a guard keeps the nested core removal from recursing. */
    public static void dismantle(Level level, BlockPos core, Direction facing, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(IronFurnaceRegistration.IRON_FURNACE.get())) level.destroyBlock(core, true);
            for (BlockPos pos : IronFurnaceLayout.occupiedPositions(core, facing)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(IronFurnaceRegistration.IRON_FURNACE_PART.get()) && IronFurnacePartBlock.core(pos, state).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
