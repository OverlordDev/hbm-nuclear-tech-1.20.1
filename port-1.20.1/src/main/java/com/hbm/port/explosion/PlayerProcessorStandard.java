package com.hbm.port.explosion;

import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * {@code PlayerProcessorStandard}: sends each affected server player its knockback packet, three
 * motion floats added on the client. The entity processors also push players server-side, exactly
 * as the original pushed motion in the processor and then sent the same packet.
 */
public class PlayerProcessorStandard implements IPlayerProcessor {
    @Override
    public void process(ExplosionVNT explosion, Level level, double x, double y, double z,
            Map<Player, Vec3> affectedPlayers) {
        if (affectedPlayers == null) return;
        for (Map.Entry<Player, Vec3> entry : affectedPlayers.entrySet()) {
            if (entry.getKey() instanceof ServerPlayer serverPlayer) {
                CombatNetwork.sendKnockback(serverPlayer, entry.getValue());
            }
        }
    }
}
