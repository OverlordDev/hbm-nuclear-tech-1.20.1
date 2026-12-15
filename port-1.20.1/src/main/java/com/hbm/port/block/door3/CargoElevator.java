package com.hbm.port.block.door3;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CargoElevator extends Block implements EntityBlock {
    private static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, 8);
    private static final BooleanProperty BASE = BooleanProperty.create("base");

    CargoElevator() {
        super(Properties.of().strength(5, 10).noOcclusion().dynamicShape().pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(COLUMN, 4).setValue(BASE, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLUMN, BASE);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(BASE) && state.getValue(COLUMN) == 4 ? new ElevatorEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == Door3Registration.ELEVATOR.get() ? (l, p, s, be) -> ((ElevatorEntity) be).tick() : null;
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    private static Iterable<BlockPos> layer(BlockPos center) {
        return BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1));
    }

    private static boolean fits(Level level, BlockPos center) {
        for (BlockPos p : layer(center)) {
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced()) return false;
        }
        return true;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var dir = ctx.getHorizontalDirection();
        return fits(ctx.getLevel(), ctx.getClickedPos().relative(dir))
                ? defaultBlockState().setValue(COLUMN, 4 - dir.getStepX() - 3 * dir.getStepZ()) : null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) fill(level, center(pos, state), true);
    }

    private void fill(Level level, BlockPos center, boolean base) {
        int column = 0;
        for (BlockPos p : layer(center)) level.setBlockAndUpdate(p, defaultBlockState().setValue(BASE, base).setValue(COLUMN, column++));
    }

    private static BlockPos center(BlockPos pos, BlockState state) {
        int column = state.getValue(COLUMN);
        return pos.offset(1 - column % 3, 0, 1 - column / 3);
    }

    ElevatorEntity core(BlockGetter level, BlockPos pos, BlockState state) {
        if (!state.is(this)) return null;
        BlockPos p = center(pos, state);
        while (!state.getValue(BASE)) {
            p = p.below();
            state = level.getBlockState(p);
            if (!state.is(this) || state.getValue(COLUMN) != 4) return null;
        }
        return level.getBlockEntity(p) instanceof ElevatorEntity lift ? lift : null;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ElevatorEntity lift = core(level, pos, state);
        if (lift == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(asItem())) {
            BlockPos next = lift.getBlockPos().above(lift.height + 1);
            if (fits(level, next)) {
                fill(level, next, false);
                lift.height++;
                lift.sync();
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
        } else lift.setExtension(lift.target == 0 ? lift.height : 0);
        return InteractionResult.CONSUME;
    }

    void merge(Level level, ElevatorEntity upper, ElevatorEntity lower) {
        lower.height += upper.height + 1;
        for (BlockPos p : layer(upper.getBlockPos())) level.setBlockAndUpdate(p, level.getBlockState(p).setValue(BASE, false));
        level.removeBlockEntity(upper.getBlockPos());
        lower.sync();
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        ElevatorEntity lift = core(level, pos, state);
        if (!level.isClientSide && lift != null && !lift.removing) {
            lift.removing = true;
            BlockPos base = lift.getBlockPos();
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, lift.height, 1))) {
                if (level.getBlockState(p).is(this)) level.removeBlock(p, false);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    // Keep the core available to Forge's harvest callback until the layer count has been read.
    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean harvest, FluidState fluid) {
        return harvest && !level.isClientSide || super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }

    @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        level.removeBlock(pos, false);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        ElevatorEntity lift = origin == null ? null : core(params.getLevel(), BlockPos.containing(origin), state);
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        if (lift == null || drops.isEmpty()) return drops;
        drops.clear();
        for (int count = lift.height + 1; count > 0; count -= 64) drops.add(new ItemStack(this, Math.min(64, count)));
        return drops;
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int column = state.getValue(COLUMN);
        double x = column % 3 == 0 ? 0 : .75, z = column / 3 == 0 ? 0 : .75;
        VoxelShape guides = column == 4 || column % 2 != 0 ? Shapes.empty() : Shapes.box(x, 0, z, x + .25, 1, z + .25);
        ElevatorEntity lift = core(level, pos, state);
        if (lift == null) return guides;
        double top = lift.getBlockPos().getY() - pos.getY() + 1 + lift.extension;
        if (top <= 0 || top >= 1.25) return guides;
        return Shapes.or(guides, Shapes.box(0, Math.max(0, top - .25), 0, 1, Math.min(1, top), 1));
    }
}
