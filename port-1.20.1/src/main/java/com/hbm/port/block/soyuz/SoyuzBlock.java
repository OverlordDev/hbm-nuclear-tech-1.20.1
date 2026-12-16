package com.hbm.port.block.soyuz;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.network.NetworkHooks;

class SoyuzBlock extends BaseEntityBlock {
    static final class Capsule extends SoyuzBlock {
        static final BooleanProperty RUSTED = BooleanProperty.create("rusted");

        Capsule() {
            super(Layout.CAPSULE);
            registerDefaultState(defaultBlockState().setValue(RUSTED, false));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(RUSTED);
        }
    }

    static final BooleanProperty PART = BooleanProperty.create("part");
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    final Layout layout;

    SoyuzBlock(Layout layout) {
        super(SoyuzRegistration.properties().noOcclusion());
        this.layout = layout;
        registerDefaultState(defaultBlockState().setValue(PART, false).setValue(FACING, Direction.SOUTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return layout == Layout.CORE ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) ? new PadPart(pos, state) : SoyuzInventory.create(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(PART) || layout == Layout.CAPSULE) return null;
        return createTickerHelper(type, SoyuzRegistration.TILE.get(), (l, p, s, be) -> be.tick());
    }

    private BlockPos center(BlockPos p, Direction dir) {
        return layout == Layout.LEGACY ? p.above(4) : p.relative(dir, -layout.offset);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction dir = layout == Layout.LEGACY ? Direction.EAST : ctx.getHorizontalDirection().getOpposite();
        Level level = ctx.getLevel();
        BlockPos p = ctx.getClickedPos();
        for (BlockPos q : layout.cells(center(p, dir), dir, true)) {
            if (!level.isInWorldBounds(q) || (!q.equals(p) && !level.getBlockState(q).canBeReplaced())) return null;
        }
        return defaultBlockState().setValue(FACING, dir).setValue(PART, layout.boxes.length != 0);
    }

    @Override public void setPlacedBy(Level level, BlockPos p, BlockState state, LivingEntity player, ItemStack stack) {
        if (level.isClientSide || !state.getValue(PART)) return;
        Direction dir = state.getValue(FACING);
        if (layout == Layout.LEGACY) level.removeBlock(p, false);
        form(level, center(p, dir), dir);
    }

    void form(Level level, BlockPos core, Direction dir) {
        BlockState state = defaultBlockState().setValue(FACING, dir);
        level.setBlock(core, state, UPDATE_ALL);
        for (BlockPos q : layout.cells(core, dir)) {
            if (q.equals(core)) continue;
            level.setBlock(q, state.setValue(PART, true), UPDATE_CLIENTS);
            if (level.getBlockEntity(q) instanceof PadPart part) part.bind(core);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || layout == Layout.CORE) return InteractionResult.PASS;
        if (!level.isClientSide) com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
        if (player instanceof ServerPlayer sp) {
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof PadPart part) be = part.owner();
            if (be instanceof SoyuzInventory machine) NetworkHooks.openScreen(sp, machine, buf -> buf.writeEnum(layout));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos p, BlockState next, boolean moving) {
        if (next.is(this)) return;
        BlockEntity be = level.getBlockEntity(p);
        super.onRemove(state, level, p, next, moving);
        if (level.isClientSide) return;
        if (be instanceof PadPart part && part.core != null && level.getBlockState(part.core).is(this)) {
            level.destroyBlock(part.core, true);
        } else if (be instanceof SoyuzInventory inventory) {
            Containers.dropContents(level, p, inventory);
            level.updateNeighbourForOutputSignal(p, this);
            for (BlockPos q : layout.cells(p, state.getValue(FACING))) {
                if (level.getBlockEntity(q) instanceof PadPart part && p.equals(part.core)) level.removeBlock(q, false);
            }
        }
    }
}
