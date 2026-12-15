package com.hbm.port.energy.wiring;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WiringBlock extends BaseEntityBlock {
    protected static final DirectionProperty FACING = BlockStateProperties.FACING;
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 74);
    final int range;
    private final List<BlockPos> offsets = new ArrayList<>();

    protected WiringBlock(Properties properties, int range, int width, int depth, int height) {
        super(properties);
        this.range = range;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(part(), 0));
        offsets.add(BlockPos.ZERO);
        for (int y = 0; y < height; y++) for (int x = -width; x <= width; x++) for (int z = -depth; z <= depth; z++) {
            if (x != 0 || y != 0 || z != 0) offsets.add(new BlockPos(x, y, z));
        }
    }

    protected IntegerProperty part() { return PART; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, part()); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(part()) == 0 ? new WiringEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WiringRegistration.WIRE.get(), WiringEntity::serverTick);
    }

    private BlockPos offset(int index, Direction facing) {
        if (index >= offsets.size()) return BlockPos.ZERO;
        BlockPos p = offsets.get(index);
        return facing.getAxis() == Direction.Axis.X ? new BlockPos(p.getZ(), p.getY(), p.getX()) : p;
    }

    BlockPos core(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state.getValue(part()), state.getValue(FACING)));
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (offsets.size() == 1) return defaultBlockState().setValue(FACING, ctx.getClickedFace());
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos clicked = ctx.getClickedPos();
        BlockPos center = range == 20 ? clicked.relative(facing.getOpposite()) : clicked;
        Level level = ctx.getLevel();
        int start = 0;
        for (int i = 0; i < offsets.size(); i++) {
            BlockPos p = center.offset(offset(i, facing));
            if (p.equals(clicked)) start = i;
            else if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced()) return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(part(), start);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos center = core(state, pos);
        for (int i = 0; i < offsets.size(); i++) {
            BlockPos p = center.offset(offset(i, state.getValue(FACING)));
            if (!p.equals(pos)) level.setBlock(p, state.setValue(part(), i), UPDATE_ALL);
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        BlockPos center = core(state, pos);
        if (!level.isClientSide) {
            if (center.equals(pos)) {
                if (level.getBlockEntity(pos) instanceof WiringEntity entity) entity.disconnect();
                for (int i = 1; i < offsets.size(); i++) {
                    BlockPos p = center.offset(offset(i, state.getValue(FACING)));
                    if (level.getBlockState(p).equals(state.setValue(part(), i))) level.removeBlock(p, false);
                }
            } else if (level.getBlockState(center).equals(state.setValue(part(), 0))) level.removeBlock(center, false);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (offsets.size() > 1) return super.getShape(state, level, pos, context);
        Direction d = state.getValue(FACING);
        int x = d.getStepX(), y = d.getStepY(), z = d.getStepZ();
        return box(low(x), low(y), low(z), 16 - low(-x), 16 - low(-y), 16 - low(-z));
    }

    private int low(int step) { return step > 0 || (range == 100 && step < 0) ? 0 : 5; }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !(level.getBlockEntity(core(state, pos)) instanceof WiringEntity entity)) return InteractionResult.PASS;
        if (range == 0) {
            if (level.isClientSide) SeparatorScreen.open(entity);
        } else if (!entity.dye(player.getItemInHand(hand))) return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter world, List<Component> lines, TooltipFlag flag) {
        if (range == 0) return;
        lines.add(Component.literal("Connection Type: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(range == 20 ? "Quadruple" : "Single").withStyle(ChatFormatting.YELLOW)));
        lines.add(Component.literal("Connection Range: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(range + "m").withStyle(ChatFormatting.YELLOW)));
    }
}
