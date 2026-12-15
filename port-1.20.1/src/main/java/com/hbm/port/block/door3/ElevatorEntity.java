package com.hbm.port.block.door3;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ElevatorEntity extends BlockEntity {
    int height, target;
    double extension, previous, destination;
    private int interpolation;
    boolean removing, visible;

    ElevatorEntity(BlockPos pos, BlockState state) { super(type(), pos, state); }

    public static BlockEntityType<ElevatorEntity> type() { return Door3Registration.ELEVATOR.get(); }
    public int height() { return height; }
    public boolean visible() { return visible; }
    public double extension(float partial) { return Mth.lerp(partial, previous, extension); }

    public void setExtension(int amount) {
        target = Mth.clamp(amount, 0, height);
        setChanged();
    }

    void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    void tick() {
        previous = extension;
        if (level.isClientSide) {
            extension = interpolation > 0 ? extension + (destination - extension) / interpolation-- : destination;
        } else {
            CargoElevator block = Door3Registration.LIFT.get();
            BlockPos below = worldPosition.below();
            ElevatorEntity lower = block.core(level, below, level.getBlockState(below));
            if (lower != null && lower.worldPosition.above(lower.height + 1).equals(worldPosition)) {
                block.merge(level, this, lower);
                return;
            }
            extension = Mth.clamp(extension + Mth.clamp(target - extension, -2D / 20, 2D / 20), 0, height);
            if (!visible || extension != previous) {
                visible = true;
                sync();
            }
        }
        if (extension == previous) return;
        double bottom = worldPosition.getY() + 1 + Math.min(previous, extension);
        double top = worldPosition.getY() + 1 + Math.max(previous, extension);
        int x = worldPosition.getX(), z = worldPosition.getZ();
        for (var rider : level.getEntities(null, new AABB(x - .99, bottom, z - .99, x + 1.99, Math.nextUp(top), z + 1.99))) {
            if (rider instanceof Player && !level.isClientSide) continue;
            double feet = rider.getBoundingBox().minY;
            if (feet < bottom || feet > top) continue;
            rider.move(MoverType.SELF, new Vec3(0, worldPosition.getY() + 1 + extension - feet, 0));
            rider.setOnGround(true);
            rider.move(MoverType.SELF, new Vec3(0, -.125, 0));
        }
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, height + 1, 2));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("height", height);
        tag.putInt("targetExtension", target);
        tag.putDouble("extension", extension);
        tag.putBoolean("visible", visible);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        height = tag.getInt("height");
        target = tag.getInt("targetExtension");
        visible = tag.getBoolean("visible");
        destination = tag.getDouble("extension");
        if (level != null && level.isClientSide) interpolation = destination > 0 && destination < height ? 3 : 0;
        else previous = extension = destination;
    }
}
