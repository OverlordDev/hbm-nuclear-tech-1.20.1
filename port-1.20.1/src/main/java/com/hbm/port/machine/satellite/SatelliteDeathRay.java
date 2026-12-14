package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteDeathRay}: five minutes of charge, then a
 * {@link SatelliteDeathBlastEntity} that waits the original 60 ticks and spawns
 * {@code EntityNukeExplosionMK5.statFacNoRad(world, 40, x, y, z)} at the target's surface height.
 *
 * <p>The 1.7.10 class had no beam entity of its own; the visible beam was drawn by the client-side
 * {@code RenderDeathBlast} of {@code EntityDeathBlast}, and the mushroom cloud came from the
 * {@code AuxParticlePacketNT("muke")} packet. This slice has no custom entity renderer and no aux
 * particle packet, so the blast entity is invisible on the client; the server side (delay, sound,
 * explosion, block destruction, entity damage) is complete.</p>
 */
public class SatelliteDeathRay extends SatelliteBase {
    public static final String CMD_FIRE = "fire";
    public static final String CMD_CANFIRE = "canfire";

    public static final int CHARGE_TIME = 5 * 60 * 20;
    /** {@code EntityDeathBlast.maxAge}. */
    public static final int BLAST_DELAY = SatelliteDeathBlastEntity.MAX_AGE;
    /** {@code EntityNukeExplosionMK5.statFacNoRad(world, 40, ...)}. */
    public static final int BLAST_RADIUS = 40;

    public long lastShot;

    public SatelliteDeathRay() { super(3, "ORBITAL_FUN_PLATFORM_:)"); }

    @Override
    public List<Component> getInfo(Level level) {
        boolean canFire = this.canFire(level);
        int cooldown = (int) ((this.lastShot + CHARGE_TIME) - level.getGameTime());
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.DEATH_RAY));
        info.add(canFire ? Component.translatable("satellite.ready")
                : Component.translatable("satellite.cooldown", cooldown / 20 + "s"));
        return info;
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putLong("lastShot", this.lastShot);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.lastShot = tag.getLong("lastShot");
    }

    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_FIRE)) {
            this.deathBlast(level, this.targetX, this.targetZ);
            return;
        }
        if (command[0].equals(CMD_CANFIRE)) {
            this.tx = String.valueOf(this.canFire(level)).toUpperCase(Locale.US);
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
        if (level.isClientSide || !this.canFire(level)) return;

        this.lastShot = level.getGameTime();
        this.markDirty();

        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        SatelliteDeathBlastEntity blast = new SatelliteDeathBlastEntity(level);
        blast.setPos(x, y, z);
        level.addFreshEntity(blast);
    }
}
