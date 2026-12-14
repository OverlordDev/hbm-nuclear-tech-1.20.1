package com.hbm.port.material.armor.powered;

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
 * Client half of the original {@code HbmKeybinds} jetpack keys. 1.7.10 mapped
 * {@code EnumKeybind.JETPACK} to {@code keyBindJump} and {@code TOGGLE_JETPACK} to C; the jump
 * half needs no new binding, the toggle keeps the original C key and the original
 * {@code hbm.key.toggleBack} / {@code hbm.key} language keys.
 *
 * <p>The client sends only the boolean input and the toggle request; {@link PoweredArmorHandler}
 * applies the authoritative motion and drain on the server, while the same physics runs locally
 * for prediction.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PoweredArmorClient {
    private static final KeyMapping TOGGLE_JETPACK = new KeyMapping("hbm.key.toggleBack",
            GLFW.GLFW_KEY_C, "hbm.key");
    private static boolean lastJump;

    static {
        MinecraftForge.EVENT_BUS.addListener(PoweredArmorClient::onClientTick);
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_JETPACK);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        boolean jump = minecraft.options.keyJump.isDown();
        if (jump != lastJump) {
            lastJump = jump;
            PoweredArmorNetwork.sendInput(jump);
        }
        while (TOGGLE_JETPACK.consumeClick()) PoweredArmorNetwork.sendToggle();
        PoweredArmorHandler.applyFlight(minecraft.player,
                jump && PoweredArmorHandler.isJetpackEnabled(minecraft.player));
        PoweredArmorHandler.tickExtras(minecraft.player);
    }

    private PoweredArmorClient() { }
}
