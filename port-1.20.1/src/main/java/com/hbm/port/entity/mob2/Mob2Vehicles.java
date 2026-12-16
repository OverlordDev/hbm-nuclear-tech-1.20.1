package com.hbm.port.entity.mob2;

import com.hbm.port.weapon.BulletConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Spawns the vehicle payload of the three EQUESTRIAN bullet impacts at the hit location. */
public final class Mob2Vehicles {
    private Mob2Vehicles() { }

    public static Entity equestrianImpact(Level level, BulletConfig.ImpactEffect effect, Vec3 hit) {
        Entity spawned = null;
        switch (effect) {
            case EQUESTRIAN_BOXCAR -> {
                EntityBoxcar boxcar = new EntityBoxcar(Mob2Registration.BOXCAR.get(), level);
                boxcar.setPos(hit.x, hit.y + 50.0D, hit.z);
                level.addFreshEntity(boxcar);
                spawned = boxcar;
                Mob2Hooks.tryPlay(level, "alarm.trainHorn", hit.x, hit.y + 50.0D, hit.z, 100.0F, 1.0F);
            }
            case EQUESTRIAN_TORPEDO -> {
                EntityTorpedo torpedo = new EntityTorpedo(Mob2Registration.TORPEDO.get(), level);
                torpedo.setPos(hit.x, hit.y + 50.0D, hit.z);
                level.addFreshEntity(torpedo);
                spawned = torpedo;
            }
            case EQUESTRIAN_BOAT -> {
                EntityDuchessGambit boat = new EntityDuchessGambit(Mob2Registration.DUCHESS_GAMBIT.get(), level);
                boat.setPos(hit.x, hit.y + 50.0D, hit.z);
                level.addFreshEntity(boat);
                spawned = boat;
                Mob2Hooks.tryPlay(level, "weapon.boat", hit.x, hit.y + 50.0D, hit.z, 100.0F, 1.0F);
            }
            default -> { }
        }
        return spawned;
    }
}
