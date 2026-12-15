package com.hbm.port.item.copytool;

import com.hbm.port.HbmPort;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client half of the original {@code HbmKeybinds.copyToolAlt} (left Alt, {@code KEY_LMENU}) and
 * {@code copyToolCtrl} (left Control, {@code KEY_LCONTROL}). Held-state changes are reported to
 * the server through {@link CopyToolNetwork}, which replays the original
 * {@code HbmPlayerProps.setKeyPressed} state the settings tool polls.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CopyToolClient {
    private static final KeyMapping COPY_ALT = new KeyMapping("hbm.key.copyToolAlt",
            GLFW.GLFW_KEY_LEFT_ALT, "hbm.key");
    private static final KeyMapping COPY_CTRL = new KeyMapping("hbm.key.copyToolCtrl",
            GLFW.GLFW_KEY_LEFT_CONTROL, "hbm.key");
    private static boolean lastAlt;
    private static boolean lastCtrl;

    static {
        MinecraftForge.EVENT_BUS.addListener(CopyToolClient::onClientTick);
    }

    private CopyToolClient() { }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(COPY_ALT);
        event.register(COPY_CTRL);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (Minecraft.getInstance().player == null) return;
        boolean alt = COPY_ALT.isDown();
        boolean ctrl = COPY_CTRL.isDown();
        if (alt != lastAlt || ctrl != lastCtrl) {
            lastAlt = alt;
            lastCtrl = ctrl;
            CopyToolNetwork.sendKeyState(alt, ctrl);
        }
    }
}
