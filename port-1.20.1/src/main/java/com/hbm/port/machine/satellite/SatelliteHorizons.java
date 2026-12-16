package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteHorizons}, the one-shot Gerald payload.
 *
 * <p>Original quirks kept on purpose: the NBT handlers write and read only the {@code used} flag and
 * never call {@code super}, so a reloaded Horizons satellite loses its target and positional data
 * exactly like the 1.7.10 class did. The payload entity {@code EntityTom} (and its
 * {@code EntityTomBlast} / {@code EntityCloudTom}) is not part of this slice, so {@link #theHorizons}
 * consumes the one-shot flag, marks the orbit data dirty and broadcasts the original red chat line,
 * but spawns no payload. The two {@code triggerAchievement} calls of {@code onOrbit} and
 * {@code theHorizons} have no counterpart because the port has no achievement registry.</p>
 */
public class SatelliteHorizons extends SatelliteBase {
    public static final String CMD_FIRE = "fire";
    public static final String CMD_CANFIRE = "settarget";

    public boolean used;

    public SatelliteHorizons() { super(8, "PAYLOAD_UNKNOWN"); }

    @Override public boolean isTrackable() { return false; }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(Component.translatable(SatelliteRegistration.SAT_GERALD.get().getDescriptionId()));
        info.add(Component.translatable(this.used ? "satellite.spent" : "satellite.ready"));
        return info;
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        tag.putBoolean("used", this.used);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        this.used = tag.getBoolean("used");
    }

    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_FIRE)) {
            this.theHorizons(level, this.targetX, this.targetZ);
            return;
        }
        if (command[0].equals(CMD_CANFIRE)) {
            this.tx = String.valueOf(!this.used).toUpperCase(Locale.US);
        }
    }

    @Override
    public void onCoordAction(Level level, Player player, int x, int y, int z) {
        this.setTarget(x, z);
        this.theHorizons(level, x, z);
    }

    public void theHorizons(Level level, int x, int z) {
        if (this.used) return;

        this.used = true;
        SatelliteSavedData.get(level).setDirty();

        if (!level.isClientSide) {
            com.hbm.port.entity.fx.TomEntity tom = new com.hbm.port.entity.fx.TomEntity(
                    com.hbm.port.entity.fx.FxEntityRegistration.TOM.get(), level);
            tom.setPos(x + 0.5D, 600D, z + 0.5D);
            if (level instanceof net.minecraft.server.level.ServerLevel server) {
                server.getChunk(x >> 4, z >> 4);
            }
            level.addFreshEntity(tom);
        }

        if (!level.isClientSide && level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("Horizons has been activated.").withStyle(ChatFormatting.RED), false);
        }
    }
}
