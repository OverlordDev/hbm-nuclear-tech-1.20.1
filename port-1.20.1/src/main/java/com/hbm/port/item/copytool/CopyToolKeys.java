package com.hbm.port.item.copytool;

import com.hbm.port.HbmPort;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side copy-tool key state: the port of {@code HbmPlayerProps} entries
 * {@code TOOL_ALT} (left Alt, cycles the copied entry) and {@code TOOL_CTRL} (left Control,
 * recursive pipe paste). The client reports the held state through
 * {@link CopyToolNetwork}; absent entries read as not pressed, exactly like a fresh
 * {@code HbmPlayerProps}.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CopyToolKeys {
    private static final byte ALT = 1;
    private static final byte CTRL = 2;
    private static final Map<UUID, Byte> STATE = new ConcurrentHashMap<>();

    private CopyToolKeys() { }

    public static void set(Player player, boolean alt, boolean ctrl) {
        byte state = (byte) ((alt ? ALT : 0) | (ctrl ? CTRL : 0));
        if (state == 0) STATE.remove(player.getUUID());
        else STATE.put(player.getUUID(), state);
    }

    public static boolean isAltDown(@Nullable Player player) {
        return player != null && (STATE.getOrDefault(player.getUUID(), (byte) 0) & ALT) != 0;
    }

    public static boolean isCtrlDown(@Nullable Player player) {
        return player != null && (STATE.getOrDefault(player.getUUID(), (byte) 0) & CTRL) != 0;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATE.remove(event.getEntity().getUUID());
    }
}
