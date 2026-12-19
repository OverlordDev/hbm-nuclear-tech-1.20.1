package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only item colours for the duct item: layer 0 is the grey duct body, layer 1 the
 * fluid-tinted overlay, matching the two render passes of {@code ItemFluidDuct}. Kept in its own
 * {@link Dist#CLIENT} subscriber so the dedicated server never touches client colour classes.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FluidClientEvents {
    private FluidClientEvents() { }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 ? 0xFFFFFF : FluidDuctItem.getFluid(stack).getColor(), FluidRegistration.FLUID_DUCT_ITEM.get());
        // ItemFluidIDMulti.getColorFromItemStack: base layer white, overlay tinted by the primary fluid.
        event.register((stack, layer) -> layer == 0 ? 0xFFFFFF : ItemFluidIdentifier.getPrimary(stack).getColor(),
                BarrelRegistration.FLUID_IDENTIFIER.get());
    }
}
