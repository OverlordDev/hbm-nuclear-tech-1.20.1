package com.hbm.port.entity.fx;

import com.hbm.port.nuke.NukeEffects;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityTomBlast}: the per-tick {@link ExplosionTom} spiral driver. The speed
 * budget starts at 1 and grows by one each tick; every tick it runs {@code speed} column updates,
 * damages entities in {@code destructionRange * 2}, plays the original explosion/thunder sounds
 * and marks {@link TomSaveData} when the crater finishes. NBT keys (age, destructionRange, speed,
 * did, exp_*) are the original ones.
 */
public class TomBlastEntity extends Entity {
    public int age;
    public int destructionRange;
    public ExplosionTom exp;
    public int speed = 1;
    public boolean did;

    private int forcedChunkX = Integer.MIN_VALUE;
    private int forcedChunkZ = Integer.MIN_VALUE;

    public TomBlastEntity(EntityType<? extends TomBlastEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public TomBlastEntity(Level level) {
        this(FxEntityRegistration.TOM_BLAST.get(), level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (this.level() instanceof ServerLevel server) {
            int cx = Math.floorDiv((int) Math.floor(this.getX()), 16);
            int cz = Math.floorDiv((int) Math.floor(this.getZ()), 16);
            if (this.forcedChunkX == Integer.MIN_VALUE) {
                this.forcedChunkX = cx;
                this.forcedChunkZ = cz;
                server.setChunkForced(cx, cz, true);
            }
        }

        if (!this.did) {
            this.exp = new ExplosionTom((int) this.getX(), (int) this.getY(), (int) this.getZ(),
                    this.level(), this.destructionRange);
            this.did = true;
        }

        this.speed++;
        boolean finished = false;
        for (int i = 0; i < this.speed && !finished; i++) {
            finished = this.exp.update();
        }
        if (finished) {
            if (this.level() instanceof ServerLevel server) {
                TomSaveData data = TomSaveData.get(server);
                data.impact = true;
                data.fire = 1F;
                data.setDirty();
            }
            this.releaseChunk();
            this.discard();
        }

        if (this.random.nextInt(5) == 0) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.BLOCKS,
                    10000F, 0.8F + this.random.nextFloat() * 0.2F);
        }
        if (!finished) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER,
                    net.minecraft.sounds.SoundSource.WEATHER, 10000F, 0.8F + this.random.nextFloat() * 0.2F);
            NukeEffects.dealDamage(this.level(), this.getX(), this.getY(), this.getZ(), this.destructionRange * 2D);
        }
        this.age++;
    }

    private void releaseChunk() {
        if (this.forcedChunkX != Integer.MIN_VALUE && this.level() instanceof ServerLevel server) {
            server.setChunkForced(this.forcedChunkX, this.forcedChunkZ, false);
            this.forcedChunkX = Integer.MIN_VALUE;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        this.releaseChunk();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("age", this.age);
        tag.putInt("destructionRange", this.destructionRange);
        tag.putInt("speed", this.speed);
        tag.putBoolean("did", this.did);
        if (this.exp != null) this.exp.saveToNbt(tag, "exp_");
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.age = tag.getInt("age");
        this.destructionRange = tag.getInt("destructionRange");
        this.speed = tag.getInt("speed");
        this.did = tag.getBoolean("did");
        if (this.level() != null) {
            this.exp = new ExplosionTom((int) this.getX(), (int) this.getY(), (int) this.getZ(),
                    this.level(), this.destructionRange);
            this.exp.readFromNbt(tag, "exp_");
        }
        this.did = true;
    }

    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
