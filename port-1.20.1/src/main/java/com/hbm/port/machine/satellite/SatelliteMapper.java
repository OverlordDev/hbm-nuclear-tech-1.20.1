package com.hbm.port.machine.satellite;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.pollution.PollutionData;
import com.hbm.port.pollution.PollutionHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteMapper}: chunk load state, soot at the
 * target and the 250 block player search.
 *
 * <p>1.20.1 substitutions: {@code chunkProvider.chunkExists} is {@link Level#hasChunk},
 * {@code getHeightValue} is the {@code MOTION_BLOCKING} heightmap (the same first-air-above-terrain
 * value), and {@code getCommandSenderName} is {@link Player#getScoreboardName}.</p>
 */
public class SatelliteMapper extends SatelliteBase {
    public static final String CMD_TARGET_LOADED = "targetloaded";
    public static final String CMD_GETSMOG = "getsmog";
    public static final String CMD_SPOT_PLAYER = "spotplayers";
    public static final String CMD_FIND_PLAYER = "findplayer";

    public static final int SPOT_PLAYER_MAX_RANGE = 250;

    public SatelliteMapper() { super(0, "NOT_A_SPY_SATELLITE_:)"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.SPY));
        return info;
    }

    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_TARGET_LOADED)) {
            this.tx = String.valueOf(level.hasChunk(this.targetX >> 4, this.targetZ >> 4)).toUpperCase(Locale.US);
            return;
        }

        if (command[0].equals(CMD_GETSMOG)) {
            PollutionData data = PollutionHandler.getPollutionData(level, this.targetX, 255, this.targetZ);
            if (data != null) this.tx = "" + (int) Math.ceil(data.pollution[PollutionType.SOOT.ordinal()]);
            return;
        }

        if (command[0].equals(CMD_SPOT_PLAYER)) {
            List<String> names = new ArrayList<>();
            for (Player player : level.players()) {
                int x = (int) Math.floor(player.getX());
                int z = (int) Math.floor(player.getZ());
                double dX = x - this.targetX;
                double dZ = z - this.targetZ;
                if (dX * dX + dZ * dZ <= (double) SPOT_PLAYER_MAX_RANGE * SPOT_PLAYER_MAX_RANGE) {
                    int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    if (height < player.getY() + 2D) names.add(player.getScoreboardName());
                }
            }
            this.tx = names.isEmpty() ? "NONE" : String.join(";", names);
            return;
        }

        if (command[0].equals(CMD_FIND_PLAYER) && command.length == 2) {
            String lookingFor = command[1].toLowerCase(Locale.US);
            for (Player player : level.players()) {
                int x = (int) Math.floor(player.getX());
                int z = (int) Math.floor(player.getZ());
                double dX = x - this.targetX;
                double dZ = z - this.targetZ;
                if (dX * dX + dZ * dZ <= (double) SPOT_PLAYER_MAX_RANGE * SPOT_PLAYER_MAX_RANGE
                        && player.getScoreboardName().toLowerCase(Locale.US).equals(lookingFor)) {
                    int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    if (height < player.getY() + 2D) {
                        this.tx = x + ";" + z;
                        return;
                    }
                }
            }
            this.tx = "NOT FOUND";
        }
    }
}
