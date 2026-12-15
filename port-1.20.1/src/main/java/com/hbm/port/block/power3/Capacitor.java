package com.hbm.port.block.power3;

import com.hbm.port.api.energy.IEnergyConnector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

class Capacitor extends DirectionalBlock {
    // MachineCapacitor discards the constructor argument. No HE endpoint exists in this revision.
    final long nominal;

    Capacitor(long nominal) {
        super(Power3Registration.properties().noOcclusion());
        this.nominal = nominal;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    static final class Bus extends DirectionalBlock implements EntityBlock {
        Bus() { super(Power3Registration.properties()); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var player = context.getPlayer();
            var pos = context.getClickedPos();
            Direction facing = context.getHorizontalDirection().getOpposite();
            if (player != null && Math.abs(player.getX() - pos.getX()) < 2 && Math.abs(player.getZ() - pos.getZ()) < 2) {
                if (player.getEyeY() - pos.getY() > 2) facing = Direction.UP;
                if (pos.getY() > player.getEyeY()) facing = Direction.DOWN;
            }
            return defaultBlockState().setValue(FACING, facing);
        }

        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Connector(pos, state); }
    }

    static final class Connector extends BlockEntity implements IEnergyConnector {
        Connector(BlockPos pos, BlockState state) { super(Power3Registration.CONNECTOR.get(), pos, state); }
        @Override public boolean canConnect(Direction side) { return side == getBlockState().getValue(FACING); }
    }
}
