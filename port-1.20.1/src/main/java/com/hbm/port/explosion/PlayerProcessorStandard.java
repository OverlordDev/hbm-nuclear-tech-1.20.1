package com.hbm.port.explosion;

import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * {@code PlayerProcessorStandard}: the original sent each affected player a knockback packet.
 * In 1.20.1 the processors already push players server-side (which syncs), so this is a no-op
 * kept for wiring parity; the map is retained on the explosion for inspection.
 */
public class PlayerProcessorStandard implements IPlayerProcessor {
    @Override
    public void process(ExplosionVNT explosion, Level level, double x, double y, double z,
            Map<Player, Vec3> affectedPlayers) {
    }
}
