package com.hbm.port.block.watz;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class WatzBlock extends BaseEntityBlock {
    static final List<BlockPos> CELLS = cells();
    static final IntegerProperty CELL = IntegerProperty.create("cell", 0, CELLS.size() - 1);

    private static List<BlockPos> cells() {
        List<BlockPos> positions = new ArrayList<>();
        positions.add(BlockPos.ZERO);
        for (int y = 0; y <= 2; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (Math.abs(x) + Math.abs(z) <= 4 && (x != 0 || y != 0 || z != 0)) positions.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(positions);
    }

    WatzBlock() {
        super(WatzRegistration.metal().noOcclusion());
        registerDefaultState(defaultBlockState().setValue(CELL, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(CELL); }
    @Override public RenderShape getRenderShape(BlockState state) { return state.getValue(CELL) == 0 ? RenderShape.MODEL : RenderShape.INVISIBLE; }
    static BlockPos core(BlockPos pos, BlockState state) { return pos.subtract(CELLS.get(state.getValue(CELL))); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(CELL) == 0) return new WatzEntity(pos, state);
        BlockPos d = CELLS.get(state.getValue(CELL));
        int r2 = d.getX() * d.getX() + d.getZ() * d.getZ();
        return d.getY() != 1 && (r2 == 0 || r2 == 4) ? new WatzPort(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WatzRegistration.CORE.get(), WatzEntity::tick);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos center = context.getClickedPos().relative(context.getHorizontalDirection(), 3);
        Level level = context.getLevel();
        for (BlockPos offset : CELLS) {
            BlockPos p = center.offset(offset);
            if (!level.isInWorldBounds(p) || !level.getBlockState(p).canBeReplaced()) return null;
        }
        return defaultBlockState().setValue(CELL, CELLS.indexOf(context.getClickedPos().subtract(center)));
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) form(level, core(pos, state));
    }

    static void form(Level level, BlockPos center) {
        BlockState state = WatzRegistration.WATZ.get().defaultBlockState();
        for (int i = 0; i < CELLS.size(); i++) level.setBlockAndUpdate(center.offset(CELLS.get(i)), state.setValue(CELL, i));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(core(pos, state)) instanceof WatzEntity entity) player.openMenu(entity);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        if (!level.isClientSide) {
            BlockPos center = core(pos, state);
            if (pos.equals(center)) {
                if (level.getBlockEntity(pos) instanceof WatzEntity entity) Containers.dropContents(level, pos, entity);
                popResource(level, pos, new ItemStack(WatzRegistration.END.get(), 48));
                for (int i = 0; i < 3; i++) popResource(level, pos, new ItemStack(WatzRegistration.BOLT.get(), 64));
                popResource(level, pos, new ItemStack(WatzRegistration.ELEMENT.get(), 36));
                popResource(level, pos, new ItemStack(WatzRegistration.COOLER.get(), 26));
                popResource(level, pos, new ItemStack(WatzRegistration.STRUCT.get()));
                for (BlockPos offset : CELLS) {
                    BlockPos p = center.offset(offset);
                    BlockState part = level.getBlockState(p);
                    if (part.is(this) && core(p, part).equals(center)) level.removeBlock(p, false);
                }
            } else if (level.getBlockState(center).is(this) && level.getBlockState(center).getValue(CELL) == 0) {
                level.removeBlock(center, false);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
