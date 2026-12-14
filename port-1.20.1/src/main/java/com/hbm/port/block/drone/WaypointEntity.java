package com.hbm.port.block.drone;

import com.hbm.port.block.drone.DroneRegistration.Role;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

class WaypointEntity extends DroneNode {
    int height = 5;

    WaypointEntity(Role role, BlockPos pos, BlockState state) { super(role, pos, state); }

    @Override public BlockPos getPoint() { return worldPosition.relative(getBlockState().getValue(DroneWaypoint.FACING), height); }

    void addHeight(int delta) {
        height = Mth.clamp(height + delta, 1, 15);
        sync();
    }

    void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("height", height);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("height")) height = tag.getInt("height");
    }

    static final class Transport extends WaypointEntity implements DroneLinkable {
        BlockPos next = new BlockPos(-1, -1, -1);

        Transport(BlockPos pos, BlockState state) { super(Role.TRANSPORT, pos, state); }

        @Override public void setNextTarget(int x, int y, int z) {
            next = new BlockPos(x, y, z);
            sync();
        }

        Vec3 targetFor(AABB bounds, Vec3 motion) {
            return next.getY() != -1 && motion.length() < 0.05 && bounds.intersects(new AABB(getPoint()))
                    ? Vec3.atBottomCenterOf(next) : null;
        }

        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putIntArray("pos", new int[] {next.getX(), next.getY(), next.getZ()});
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            int[] p = tag.getIntArray("pos");
            if (p.length == 3) next = new BlockPos(p[0], p[1], p[2]);
        }
    }
}
