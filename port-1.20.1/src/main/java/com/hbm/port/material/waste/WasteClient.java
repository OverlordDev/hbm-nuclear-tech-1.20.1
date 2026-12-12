package com.hbm.port.material.waste;

import com.hbm.port.HbmPort;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side {@code ItemColor} for the hot {@code ItemDepletedFuel} variants. The original
 * {@code getColorFromItemStack} returned {@code 0xFFBFA5} for metadata 1 and white otherwise; the
 * port registers the metadata 1 items separately, so only those need the tint. Kept in its own
 * {@link Dist#CLIENT} subscriber so the dedicated server never touches client colour classes.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WasteClient {
    private WasteClient() { }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> DepletedFuelItem.HOT_TINT, WasteRegistration.hotItems());
    }
}
