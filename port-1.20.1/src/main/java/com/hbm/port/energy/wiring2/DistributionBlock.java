package com.hbm.port.energy.wiring2;

import com.hbm.port.energy.CableEntity;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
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
import net.minecraft.world.phys.BlockHitResult;

class DistributionBlock extends BaseEntityBlock {
    DistributionBlock(Properties properties) { super(properties); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return DistributionEntity.create(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Wiring2Registration.CABLE.get(), CableEntity::serverTick);
    }

    static final class Gauge extends DistributionBlock {
        Gauge(Properties properties) { super(properties); }
        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(BlockStateProperties.FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Direction facing = ctx.getHorizontalDirection().getOpposite();
            Player player = ctx.getPlayer();
            BlockPos pos = ctx.getClickedPos();
            if (player != null && Math.abs(player.getX() - pos.getX()) < 2 && Math.abs(player.getZ() - pos.getZ()) < 2) {
                double eye = player.getEyeY() - pos.getY();
                if (eye > 2) facing = Direction.UP;
                else if (eye < 0) facing = Direction.DOWN;
            }
            return defaultBlockState().setValue(BlockStateProperties.FACING, facing);
        }
    }

    static final class Paint extends DistributionBlock implements ISpecialToolable {
        static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");
        Paint(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(HIDDEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HIDDEN); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(player.getItemInHand(hand).getItem() instanceof BlockItem item)
                    || !(level.getBlockEntity(pos) instanceof DistributionEntity cable)
                    || cable.paint != null || !cable.allowed(item.getBlock())) return InteractionResult.PASS;
            if (!level.isClientSide) cable.setPaint(item.getBlock());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
            if (tool == SpecialToolType.DEFUSER) {
                if (!level.isClientSide) level.setBlockAndUpdate(pos, level.getBlockState(pos).cycle(HIDDEN));
                return true;
            }
            if (tool != SpecialToolType.SCREWDRIVER || !(level.getBlockEntity(pos) instanceof DistributionEntity cable)
                    || cable.paint == null) return false;
            if (!level.isClientSide) cable.setPaint(null);
            return true;
        }
    }
}
