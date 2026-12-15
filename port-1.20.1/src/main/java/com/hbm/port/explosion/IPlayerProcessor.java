package com.hbm.port.explosion;

import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** {@code com.hbm.explosion.vanillant.interfaces.IPlayerProcessor}. */
public interface IPlayerProcessor {
    void process(ExplosionVNT explosion, Level level, double x, double y, double z, Map<Player, Vec3> affectedPlayers);
}
