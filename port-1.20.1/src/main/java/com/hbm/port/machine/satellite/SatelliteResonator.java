package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteResonator}: the {@code XEN_RELAY} teleport,
 * including the original two enderman-portal sounds, the forced chunk load, the {@code y < 0}
 * surface resolution and the preserved yaw/pitch.
 *
 * <p>1.20.1 substitutions: {@code setPlayerLocation} is
 * {@link ServerPlayer#teleportTo(ServerLevel, double, double, double, float, float)} and
 * {@code mountEntity(null)} is {@link Player#stopRiding()}.</p>
 */
public class SatelliteResonator extends SatelliteBase {
    public SatelliteResonator() { super(4, "XEN_RELAY"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.XENIUM_RESONATOR));
        return info;
    }

    @Override
    public void onCoordAction(Level level, Player player, int x, int y, int z) {
        teleport(level, player, x, y, z);
    }

    /** The original {@code onCoordAction} body; true when a server player was teleported. */
    public static boolean teleport(Level level, Player player, int x, int y, int z) {
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)
                || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1F, 1F);
        player.stopRiding();
        level.getChunk(x >> 4, z >> 4);
        serverPlayer.teleportTo(serverLevel, x + 0.5D, targetY(level, x, y, z), z + 0.5D,
                player.getYRot(), player.getXRot());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1F, 1F);
        return true;
    }

    /** {@code if(y < 0) y = world.getHeightValue(x, z);}. */
    public static int targetY(Level level, int x, int y, int z) {
        return y < 0 ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) : y;
    }
}
