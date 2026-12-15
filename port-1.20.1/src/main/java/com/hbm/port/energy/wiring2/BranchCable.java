package com.hbm.port.energy.wiring2;

import com.hbm.port.api.energy.IEnergyConnector;
import com.hbm.port.energy.IEnergyProxy;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BranchCable extends DistributionBlock {
    static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 4);
    BranchCable(Properties properties) { super(properties); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SIZE); }

    @Override public ItemStack getCloneItemStack(BlockState state, HitResult hit, BlockGetter world, BlockPos pos, Player player) {
        return state.is(Wiring2Registration.BOX.get()) ? Wiring2Registration.box(state.getValue(SIZE), 1) : new ItemStack(this);
    }

    static EnumSet<Direction> connections(BlockGetter level, BlockPos pos) {
        EnumSet<Direction> sides = EnumSet.noneOf(Direction.class);
        for (Direction dir : Direction.values()) {
            BlockEntity tile = level.getBlockEntity(pos.relative(dir));
            IEnergyConnector other = tile instanceof IEnergyProxy proxy ? proxy.getEnergyHandler()
                    : tile instanceof IEnergyConnector connector ? connector : null;
            if (other != null && other.canConnect(dir.getOpposite())) sides.add(dir);
        }
        return sides;
    }

    static double inset(BlockState state) {
        return state.is(Wiring2Registration.BOX.get()) ? 2 + state.getValue(SIZE) : 5.5;
    }

    static VoxelShape bounds(double min, EnumSet<Direction> sides) {
        double max = 16 - min;
        return box(sides.contains(Direction.WEST) ? 0 : min, sides.contains(Direction.DOWN) ? 0 : min,
                sides.contains(Direction.NORTH) ? 0 : min, sides.contains(Direction.EAST) ? 16 : max,
                sides.contains(Direction.UP) ? 16 : max, sides.contains(Direction.SOUTH) ? 16 : max);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        EnumSet<Direction> sides = connections(level, pos);
        if (state.is(Wiring2Registration.BOX.get()) && sides.size() == 1) sides.add(sides.iterator().next().getOpposite());
        return bounds(inset(state), sides);
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.is(Wiring2Registration.CLASSIC.get())) return getShape(state, level, pos, context);
        EnumSet<Direction> sides = connections(level, pos);
        double min = inset(state);
        if (sides.size() == 1) sides.add(sides.iterator().next().getOpposite());
        VoxelShape result = bounds(min, EnumSet.noneOf(Direction.class));
        for (Direction dir : sides) result = Shapes.or(result, bounds(min, EnumSet.of(dir)));
        return result;
    }
}
