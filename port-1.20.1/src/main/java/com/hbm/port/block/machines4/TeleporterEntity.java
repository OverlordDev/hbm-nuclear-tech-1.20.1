package com.hbm.port.block.machines4;

import com.hbm.port.api.energy.IEnergyReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

final class TeleporterEntity extends BlockEntity implements IEnergyReceiver {
    static final long COST = 1_000_000;
    private long power;
    BlockPos target = new BlockPos(-1, -1, -1);
    ResourceKey<Level> dimension = Level.OVERWORLD;

    TeleporterEntity(BlockPos pos, BlockState state) { super(Machines4Registration.ENTITY.get(), pos, state); }
    @Override public boolean isLoaded() { return level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
    @Override public long getMaxPower() { return 1_500_000; }
    @Override public long getPower() { return power; }
    @Override public void setPower(long value) {
        if (power == value) return;
        power = value;
        sync();
    }

    void link(BlockPos pos, ResourceKey<Level> key) {
        target = pos;
        dimension = key;
        sync();
    }

    private void sync() {
        setChanged();
        if (level instanceof ServerLevel server) server.getChunkSource().blockChanged(worldPosition);
    }

    static void writeDimension(CompoundTag tag, ResourceKey<Level> key) {
        if (key == Level.OVERWORLD || key == Level.NETHER || key == Level.END) {
            tag.putInt("dim", key == Level.NETHER ? -1 : key == Level.END ? 1 : 0);
        } else tag.putString("dim", key.location().toString());
    }

    static ResourceKey<Level> readDimension(CompoundTag tag) {
        if (tag.contains("dim", CompoundTag.TAG_STRING)) return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("dim")));
        return switch (tag.getInt("dim")) {
            case -1 -> Level.NETHER;
            case 1 -> Level.END;
            default -> Level.OVERWORLD;
        };
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", power);
        tag.putInt("x1", target.getX());
        tag.putInt("y1", target.getY());
        tag.putInt("z1", target.getZ());
        writeDimension(tag, dimension);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        power = tag.getLong("power");
        target = new BlockPos(tag.getInt("x1"), tag.getInt("y1"), tag.getInt("z1"));
        dimension = readDimension(tag);
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    static void tick(Level level, BlockPos pos, BlockState state, TeleporterEntity pad) {
        if (pad.target.getY() == -1 || pad.power < COST) return;
        if (level.isClientSide) {
            level.addParticle(new DustParticleOptions(new Vector3f(0.4F, 0.8F, 1), 1),
                    pos.getX() + 0.5 + level.random.nextGaussian() * 0.25, pos.getY() + 1 + level.random.nextDouble() * 2,
                    pos.getZ() + 0.5 + level.random.nextGaussian() * 0.25, 0, 0, 0);
            return;
        }
        ServerLevel dest = level.getServer().getLevel(pad.dimension);
        if (dest == null) return;
        AABB area = new AABB(0.25, 0, 0.25, 0.75, 2, 0.75).move(pos);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, area)) {
            if (pad.power < COST) break;
            BlockPos end = pad.target;
            dest.getChunkAt(end);
            double x = end.getX() + 0.5, y = end.getY() + 1.5, z = end.getZ() + 0.5;
            if (entity.teleportTo(dest, x, y, z, java.util.Set.of(), entity.getYRot(), entity.getXRot())) {
                level.playSound(null, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1, 1);
                dest.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1, 1);
                pad.setPower(pad.power - COST);
            }
        }
    }
}
