package com.hbm.port.overlay;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server side of the original {@code PlayerInformPacket} / {@code RenderInfoSystem} HUD:
 * a component, a slot id and a display duration. The id constants are the original
 * {@code ServerProxy.ID_*} values (shown: only the ones this port sends), and the
 * pollution detector's literal ids 100/101/102 from {@code ItemPollutionDetector}.
 */
public final class InformHud {
    public static final int ID_DUCK = 0;
    public static final int ID_FILTER = 1;
    public static final int ID_COMPASS = 2;
    public static final int ID_CABLE = 3;
    public static final int ID_DRONE = 4;
    public static final int ID_JETPACK = 5;
    public static final int ID_MAGNET = 6;
    public static final int ID_HUD = 7;
    public static final int ID_DETONATOR = 8;
    public static final int ID_FLUID_ID = 9;
    public static final int ID_FAN_MODE = 10;
    public static final int ID_TOOLABILITY = 11;
    public static final int ID_GAS_HAZARD = 12;
    public static final int ID_WRENCH = 13;
    public static final int ID_POLLUTION_SOOT = 100;
    public static final int ID_POLLUTION_POISON = 101;
    public static final int ID_POLLUTION_HEAVYMETAL = 102;

    /** Original gas-hazard display time ({@code PlayerInformPacket(..., ID_GAS_HAZARD, 3000)}). */
    public static final int GAS_HAZARD_MILLIS = 3000;
    /** Original pollution-detector display time. */
    public static final int POLLUTION_MILLIS = 4000;

    private InformHud() { }

    /** The original red gas line: {@code info.asbestos} / {@code info.coaldust} in red. */
    public static Component asbestosLine() {
        return Component.translatable("info.asbestos").withStyle(ChatFormatting.RED);
    }

    public static Component coalDustLine() {
        return Component.translatable("info.coaldust").withStyle(ChatFormatting.RED);
    }

    /** Send one inform entry; a no-op until the channel is registered (early-boot safety). */
    public static void send(ServerPlayer player, Component text, int id, int millis) {
        if (player == null || text == null || !InformNetwork.isRegistered()) return;
        InformNetwork.send(player, new InformMessage(text, id, millis));
    }

    public static void sendAsbestos(ServerPlayer player) {
        send(player, asbestosLine(), ID_GAS_HAZARD, GAS_HAZARD_MILLIS);
    }

    public static void sendCoalDust(ServerPlayer player) {
        send(player, coalDustLine(), ID_GAS_HAZARD, GAS_HAZARD_MILLIS);
    }
}
