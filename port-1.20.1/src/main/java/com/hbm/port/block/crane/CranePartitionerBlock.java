package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.IConveyorBelt;
import com.hbm.port.block.conveyor.IConveyorItem;
import com.hbm.port.block.conveyor.IConveyorPackage;
import com.hbm.port.block.conveyor.IEnterableBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.blocks.network.CranePartitioner} (the original "Acidizer Input
 * Partitioner"): material iron, hardness 5, resistance 10, horizontal placement. It is a belt
 * travelling along its facing (items enter from the facing side, packages never) and an
 * enterable block that queues entering stacks; its drained batches spawn on top of it.
 */
public class CranePartitionerBlock extends CraneBlock implements IConveyorBelt, IEnterableBlock {
    public CranePartitionerBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CranePartitionerEntity(pos, state);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.NORTH : Direction.fromYRot(player.getYRot()).getOpposite();
        if (!facing.getAxis().isHorizontal()) facing = Direction.NORTH;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_PARTITIONER_ENTITY.get(), CraneBlockEntity::tick);
    }

    /** {@code CranePartitioner.getTravelDirection}: the block orientation itself. */
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        return level.getBlockState(pos).getValue(FACING);
    }

    @Override public boolean canItemStay(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        return true;
    }

    @Override public Vec3 getTravelLocation(BlockGetter level, BlockPos pos, Vec3 itemPos, double speed) {
        Direction dir = this.getTravelDirection(level, pos, itemPos);
        Vec3 snap = this.getClosestSnappingPosition(level, pos, itemPos);
        double destX = snap.x - dir.getStepX() * speed;
        double destY = snap.y - dir.getStepY() * speed;
        double destZ = snap.z - dir.getStepZ() * speed;
        double motionX = destX - itemPos.x;
        double motionY = destY - itemPos.y;
        double motionZ = destZ - itemPos.z;
        double len = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
        if (len < 1.0E-7D) return itemPos;
        return new Vec3(itemPos.x + motionX / len * speed, itemPos.y + motionY / len * speed,
                itemPos.z + motionZ / len * speed);
    }

    @Override public Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        Direction dir = this.getTravelDirection(level, pos, itemPos);
        double x = Mth.clamp(itemPos.x, pos.getX(), pos.getX() + 1.0D);
        double z = Mth.clamp(itemPos.z, pos.getZ(), pos.getZ() + 1.0D);
        double posX = pos.getX() + 0.5D;
        double posZ = pos.getZ() + 0.5D;
        if (dir.getStepX() != 0) posX = x;
        if (dir.getStepZ() != 0) posZ = z;
        return new Vec3(posX, pos.getY() + 0.25D, posZ);
    }

    @Override public boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        return this.getTravelDirection(level, pos, null) == dir;
    }

    @Override public void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        if (entity == null || entity.getItemStack().isEmpty()) return;
        if (level.getBlockEntity(pos) instanceof CranePartitionerEntity partitioner) {
            partitioner.enterItemStack(entity.getItemStack());
        }
    }

    @Override public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        return false;
    }

    @Override public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) { }
}
