package com.hbm.port.block.dfc;

import com.hbm.port.block.dfc.DfcRegistration.Role;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

class DfcBlock extends BaseEntityBlock {
    final Role role;

    DfcBlock(Role role) {
        super(Properties.of().strength(5, 10).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
        this.role = role;
    }

    static final class Component extends DfcBlock {
        Component(Role role) { super(role); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.FACING);
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockPos pos = context.getClickedPos();
            Player player = context.getPlayer();
            Direction dir = context.getHorizontalDirection().getOpposite();
            if (player != null && Math.abs(player.getX() - pos.getX()) < 2 && Math.abs(player.getZ() - pos.getZ()) < 2) {
                if (player.getEyeY() - pos.getY() > 2) dir = Direction.UP;
                else if (player.getEyeY() < pos.getY()) dir = Direction.DOWN;
            }
            return defaultBlockState().setValue(BlockStateProperties.FACING, dir);
        }
    }

    @Override public RenderShape getRenderShape(BlockState state) { return role == Role.CORE ? RenderShape.INVISIBLE : RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return role.type.get().create(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, role.type.get(), (world, pos, s, entity) -> entity.serverTick());
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof DfcEntity entity) {
            NetworkHooks.openScreen(server, entity, buf -> buf.writeEnum(role));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (role == Role.CORE && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof DfcCore core) {
            Containers.dropContents(level, pos, core.inventory);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
