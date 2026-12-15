package com.hbm.port.block.drone;

import com.hbm.port.block.drone.DroneRegistration.Role;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

class DroneDock extends BaseEntityBlock {
    final Role role;

    DroneDock(Role role) {
        super(properties(role));
        this.role = role;
    }

    private static Properties properties(Role role) {
        Properties p = Properties.of().strength(0.1F, 10F).sound(SoundType.STONE);
        return role.title == null ? p.noCollission().noOcclusion() : p.requiresCorrectToolForDrops();
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public DroneNode newBlockEntity(BlockPos pos, BlockState state) { return role.create(pos, state); }

    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return role == Role.TRANSPORT
                ? createTickerHelper(type, role.entity.get(), WaypointEntity.Transport::transportTick)
                : createTickerHelper(type, role.entity.get(), DroneNode::tick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof DockEntity dock)) return InteractionResult.PASS;
        player.openMenu(dock);
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof DockEntity dock) {
            var random = level.random;
            for (int i = dock.getContainerSize() - 9; i < dock.getContainerSize(); i++) {
                ItemStack stack = dock.getItem(i);
                if (stack.isEmpty()) continue;
                double x = pos.getX() + random.nextFloat() * 0.8F + 0.1F;
                double y = pos.getY() + random.nextFloat() * 0.8F + 0.1F;
                double z = pos.getZ() + random.nextFloat() * 0.8F + 0.1F;
                while (!stack.isEmpty()) {
                    ItemEntity item = new ItemEntity(level, x, y, z, stack.split(random.nextInt(21) + 10));
                    item.setDeltaMovement(random.nextGaussian() * 0.05F, random.nextGaussian() * 0.05F + 0.2F, random.nextGaussian() * 0.05F);
                    level.addFreshEntity(item);
                }
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
