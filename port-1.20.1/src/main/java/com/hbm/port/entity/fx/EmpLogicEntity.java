package com.hbm.port.entity.fx;

import com.hbm.port.api.energy.IEnergyHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/**
 * Port of {@code EntityEMP} ({@code entity_emp_logic}): on its first tick collects every energy
 * block entity in a radius 100 sphere (port {@code IEnergyHandler} or Forge energy capability) and
 * then zeroes them every tick for {@code 10 * 60 * 20} ticks.
 */
public class EmpLogicEntity extends Entity {
    public static final int RADIUS = 100;
    public static final int LIFE = 10 * 60 * 20;

    List<BlockPos> machines;
    int life = LIFE;

    public EmpLogicEntity(EntityType<? extends EmpLogicEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.machines == null) this.allocate();
        else this.shock();
        if (this.tickCount > this.life) this.discard();
    }

    private void allocate() {
        this.machines = new ArrayList<>();
        int radius = RADIUS;
        int cx = (int) this.getX(), cy = (int) this.getY(), cz = (int) this.getZ();
        int r2 = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            int x2 = x * x;
            for (int y = -radius; y <= radius; y++) {
                int y2 = x2 + y * y;
                if (y2 > r2) continue;
                for (int z = -radius; z <= radius; z++) {
                    if (y2 + z * z > r2) continue;
                    BlockPos pos = new BlockPos(cx + x, cy + y, cz + z);
                    if (!this.level().isInWorldBounds(pos)) continue;
                    BlockState state = this.level().getBlockState(pos);
                    if (!state.hasBlockEntity()) continue;
                    BlockEntity be = this.level().getBlockEntity(pos);
                    if (be == null) continue;
                    if (be instanceof IEnergyHandler || be.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
                        this.machines.add(pos.immutable());
                    }
                }
            }
        }
    }

    private void shock() {
        for (BlockPos pos : this.machines) {
            BlockEntity be = this.level().getBlockEntity(pos);
            if (be == null) continue;
            boolean flag = false;
            if (be instanceof IEnergyHandler handler) {
                handler.setPower(0);
                flag = true;
            }
            var energy = be.getCapability(ForgeCapabilities.ENERGY);
            if (energy.isPresent()) {
                var storage = energy.resolve().get();
                int stored = storage.extractEnergy(Integer.MAX_VALUE, false);
                if (stored > 0) storage.extractEnergy(Integer.MAX_VALUE, false);
                flag = true;
            }
            if (flag && this.random.nextInt(20) == 0 && this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, 3, 0.2D, 0.2D, 0.2D, 0D);
            }
        }
    }

    /** Test/diagnostic access to the collected machine list. */
    public List<BlockPos> machines() { return this.machines == null ? List.of() : this.machines; }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
