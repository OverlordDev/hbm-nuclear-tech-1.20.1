package com.hbm.port.machine.satellite;

import com.hbm.port.armor.DamageResistanceHandler.DamageClass;
import com.hbm.port.explosion.BlockAllocatorStandard;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatellitePrecisionLaser}: a five second charge and a
 * targeted strike within 1,000 blocks. The 1.7.10 {@code EntityOrbitalLaser} existed only as a
 * five-tick container that called {@code ExplosionVNT.explode()} in the same statement that spawned
 * it, so the port calls the explosion directly.
 *
 * <p>Explosion values are the original {@code EntityOrbitalLaser.explode()} wiring, run through
 * the ported {@link ExplosionVNT}: size 5, standard block allocator and processor (drop chance
 * {@code 1 / size}), {@code EntityProcessorCrossSmooth(1, 1_000F)} with
 * {@code setupPiercing(50F, 0.5F)} and the {@code LASER} damage class feeding the ported armor
 * DT/DR pipeline, and weapon SFX {@code ExplosionEffectWeapon(15, 3.5F, 1.25F)}.</p>
 */
public class SatellitePrecisionLaser extends SatelliteBase {
    public static final String CMD_FIRE = "fire";
    public static final String CMD_CANFIRE = "canfire";
    public static final String CMD_SETENTITYTARGET = "setentitytarget";

    public static final int MAX_TARGET_RANGE = 1_000;
    public static final int CHARGE_TIME = 5 * 20;
    /** {@code new ExplosionVNT(world, x, y, z, 5F)}. */
    public static final float BLAST_SIZE = 5F;
    /** {@code new EntityProcessorCrossSmooth(1, 1_000F)}. */
    public static final double NODE_DIST = 1D;
    public static final float FIXED_DAMAGE = 1_000F;
    /** {@code setupPiercing(50F, 0.5F)}: fed into the armor DT/DR pipeline by the cross-smooth processor. */
    public static final float PIERCE_DT = 50F;
    public static final float PIERCE_DR = 0.5F;

    public long lastShot;
    public int targetedEntity = -1;

    public SatellitePrecisionLaser() { super(9, "ORBITAL_TATOO_REMOVER"); }

    @Override
    public List<Component> getInfo(Level level) {
        boolean canFire = this.canFire(level);
        int cooldown = (int) ((this.lastShot + CHARGE_TIME) - level.getGameTime());
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.PRECISION_LASER));
        info.add(canFire ? Component.translatable("satellite.ready")
                : Component.translatable("satellite.cooldown", cooldown / 20 + "s"));
        return info;
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putLong("lastShot", this.lastShot);
        tag.putInt("targetedEntity", this.targetedEntity);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.lastShot = tag.getLong("lastShot");
        this.targetedEntity = tag.getInt("targetedEntity");
    }

    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_FIRE)) {
            if (this.targetedEntity != -1) {
                Entity entity = level.getEntity(this.targetedEntity);
                this.targetedEntity = -1;

                if (entity != null && !entity.isRemoved()) {
                    int x = (int) Math.floor(entity.getX());
                    int z = (int) Math.floor(entity.getZ());
                    double dX = x - this.targetX;
                    double dZ = z - this.targetZ;

                    if (dX * dX + dZ * dZ <= MAX_TARGET_RANGE * MAX_TARGET_RANGE) {
                        /* The original minor offset for damage variation and the ExVNT workaround. */
                        double offX = level.random.nextDouble() * 0.05D - 0.025D;
                        double offY = level.random.nextDouble() * 0.05D - 0.025D;
                        double offZ = level.random.nextDouble() * 0.05D - 0.025D;
                        this.deathBlast(level, entity.getX() + offX, entity.getY() + offY, entity.getZ() + offZ);
                        return;
                    }
                }
            }
            this.deathBlast(level, this.targetX, this.targetZ);
            return;
        }
        if (command[0].equals(CMD_CANFIRE)) {
            this.tx = String.valueOf(this.canFire(level)).toUpperCase(Locale.US);
            return;
        }
        if (command[0].equals(CMD_SETENTITYTARGET) && command.length == 2) {
            try {
                this.targetedEntity = Integer.parseInt(command[1].trim());
            } catch (RuntimeException exception) {
                this.targetedEntity = -1;
            }
        }
    }

    @Override
    public void onCoordAction(Level level, Player player, int x, int y, int z) {
        this.setTarget(x, z);
        this.deathBlast(level, this.targetX, this.targetZ);
    }

    public boolean canFire(Level level) {
        return this.lastShot + CHARGE_TIME < level.getGameTime();
    }

    public void deathBlast(Level level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        this.deathBlast(level, x + 0.5D, y, z + 0.5D);
    }

    public void deathBlast(Level level, double x, double y, double z) {
        if (level.isClientSide || !this.canFire(level)) return;

        this.lastShot = level.getGameTime();
        this.markDirty();

        ExplosionVNT vnt = new ExplosionVNT(level, x, y, z, BLAST_SIZE);
        vnt.setBlockAllocator(new BlockAllocatorStandard());
        vnt.setBlockProcessor(new BlockProcessorStandard());
        vnt.setEntityProcessor(new EntityProcessorCrossSmooth(NODE_DIST, FIXED_DAMAGE)
                .setupPiercing(PIERCE_DT, PIERCE_DR).setDamageClass(DamageClass.LASER));
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.setSFX(new ExplosionEffectWeapon(15, 3.5F, 1.25F));
        vnt.explode();
    }
}
