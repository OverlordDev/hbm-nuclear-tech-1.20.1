package com.hbm.port.block.rad2;

import com.hbm.port.HbmPort;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client color for Balefire's original {@code colorMultiplier}:
 * {@code Color.HSBtoRGB(0, 0, 1 - meta / 30)}, i.e. a grayscale brightness from 1.0 at age 0 to
 * 0.5 at age 15. This is client-only and not exercised by the dedicated game-test server.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Rad2Client {
    private Rad2Client() { }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            float brightness = 1F - state.getValue(Balefire.AGE) / 30F;
            int rgb = Mth.hsvToRgb(0F, 0F, brightness);
            return 0xFF000000 | rgb;
        }, Rad2Registration.BALEFIRE.get());
    }
}
