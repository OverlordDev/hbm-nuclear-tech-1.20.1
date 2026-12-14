package com.hbm.port.machine.satellite;

import com.hbm.port.nuke.NukeExplosion;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.entity.logic.EntityDeathBlast}: an invisible 60-tick delay entity that
 * then spawns {@code EntityNukeExplosionMK5.statFacNoRad(world, 40, x, y, z)} and plays the original
 * {@code hbm:weapon.mukeExplosion} at volume 25 and pitch 0.9.
 *
 * <p>The original client renderer ({@code RenderDeathBlast}, the sky beam) and the
 * {@code AuxParticlePacketNT("muke")} cloud are not part of this slice, so the entity renders
 * nothing; the explosion emitter particle stands in for the missing cloud packet. NBT is empty in
 * the original and stays empty.</p>
 */
public class SatelliteDeathBlastEntity extends Entity {
    public static final int MAX_AGE = 60;
    /** {@code EntityNukeExplosionMK5.statFacNoRad(world, 40, x, y, z)}. */
    public static final int BLAST_RADIUS = 40;

    private static final SoundEvent MUKE_EXPLOSION =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm:weapon.mukeexplosion"));

    /** The original {@code ticksExisted}: incremented here because only the level ticker bumps {@code tickCount}. */
    public int age;

    public SatelliteDeathBlastEntity(EntityType<? extends SatelliteDeathBlastEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public SatelliteDeathBlastEntity(Level level) {
        this(SatelliteFxRegistration.DEATH_BLAST.get(), level);
    }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || ++this.age < MAX_AGE) return;

        this.discard();
        this.level().addFreshEntity(NukeExplosion.statFacNoRad(this.level(), BLAST_RADIUS,
                this.getX(), this.getY(), this.getZ()));
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), MUKE_EXPLOSION,
                SoundSource.BLOCKS, 25F, 0.9F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 0.5D,
                    this.getZ(), 1, 0D, 0D, 0D, 0D);
        }
    }

    @Override public boolean isPickable() { return false; }
}
