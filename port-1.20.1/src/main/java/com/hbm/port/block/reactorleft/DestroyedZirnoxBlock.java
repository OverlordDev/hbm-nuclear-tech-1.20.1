package com.hbm.port.block.reactorleft;

import com.hbm.port.machine.zirnox.ZirnoxLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.registries.ForgeRegistries;

public final class DestroyedZirnoxBlock extends BaseEntityBlock {
    static final IntegerProperty CELL = IntegerProperty.create("cell", 0, 49);
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final List<BlockPos> OFFSETS = new ArrayList<>();
    static {
        OFFSETS.add(BlockPos.ZERO);
        for (BlockPos p : BlockPos.betweenClosed(-2, 0, -2, 2, 1, 2))
            if (!p.equals(BlockPos.ZERO)) OFFSETS.add(p.immutable());
    }

    DestroyedZirnoxBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(CELL, 0).setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(CELL, FACING); }
    @Override public RenderShape getRenderShape(BlockState state) { return state.getValue(CELL) == 0 ? RenderShape.MODEL : RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(CELL) == 0 ? new DestroyedZirnoxEntity(pos, state) : null;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ReactorLeftRegistration.WRECK_ENTITY.get(), DestroyedZirnoxEntity::tick);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos core = ZirnoxLayout.coreFromAnchor(ctx.getClickedPos(), facing);
        Level level = ctx.getLevel();
        for (BlockPos offset : OFFSETS) {
            BlockPos p = core.offset(offset);
            if (level.isOutsideBuildHeight(p) || !level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p)
                    || !p.equals(ctx.getClickedPos()) && !level.getBlockState(p).canBeReplaced()) return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(CELL, OFFSETS.indexOf(ctx.getClickedPos().subtract(core)));
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) build(level, pos.subtract(OFFSETS.get(state.getValue(CELL))), state.getValue(FACING));
    }

    public void build(Level level, BlockPos core, Direction facing) {
        BlockState state = defaultBlockState().setValue(FACING, facing);
        for (int i = 0; i < OFFSETS.size(); i++) level.setBlock(core.offset(OFFSETS.get(i)), state.setValue(CELL, i), 3);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        super.onRemove(state, level, pos, next, moving);
        if (level.isClientSide) return;
        int cell = state.getValue(CELL);
        if (cell != 0) {
            BlockPos core = pos.subtract(OFFSETS.get(cell));
            BlockState center = level.getBlockState(core);
            if (center.is(this) && center.getValue(CELL) == 0) level.removeBlock(core, false);
            return;
        }
        for (int i = 1; i < OFFSETS.size(); i++) {
            BlockPos p = pos.offset(OFFSETS.get(i));
            BlockState part = level.getBlockState(p);
            if (part.is(this) && part.getValue(CELL) == i) level.removeBlock(p, false);
        }
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel server && !old.is(this)) {
            if (server.random.nextInt(4) == 0) DestroyedZirnoxEntity.flame(server, pos);
            level.scheduleTick(pos, this, 100 + level.random.nextInt(20));
        }
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        BlockState cover = level.getBlockState(above);
        if (cover.isAir()) {
            if (random.nextInt(10) == 0) emitGas(level, above);
        } else {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(cover.getBlock());
            if (id != null && id.getNamespace().equals("hbm") && (id.getPath().equals("foam_layer") || id.getPath().equals("block_foam"))
                    && random.nextInt(25) == 0 && level.getBlockEntity(pos.subtract(OFFSETS.get(state.getValue(CELL)))) instanceof DestroyedZirnoxEntity core)
                core.extinguish();
        }
        if (random.nextInt(10) == 0 && level.isEmptyBlock(above)) emitGas(level, above);
    }

    private static void emitGas(Level level, BlockPos pos) {
        Block gas = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "gas_meltdown"));
        if (gas != null && !gas.defaultBlockState().isAir()) level.setBlockAndUpdate(pos, gas.defaultBlockState());
    }
}
