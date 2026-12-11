package com.hbm.port.fluid.container;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only item colours for the filled container items.
 *
 * <p>{@code ItemFluidTank} rendered two passes: the grey body and an overlay tinted with
 * {@code FluidType.getColor()}, white when the colour is negative. The port keeps the same model
 * layers (layer 0 is the base texture, layer 1 the overlay) and registers the same tint through
 * {@link RegisterColorHandlersEvent.Item}. Empty containers have no overlay layer and therefore no
 * colour handler.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ContainerClientEvents {
    private ContainerClientEvents() { }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        register(event, ContainerRegistration.FLUID_TANK_FULL);
        register(event, ContainerRegistration.FLUID_TANK_LEAD_FULL);
        register(event, ContainerRegistration.FLUID_BARREL_FULL);
        register(event, ContainerRegistration.FLUID_PACK_FULL);
        register(event, ContainerRegistration.FLUID_CANISTER_FULL);
        register(event, ContainerRegistration.GAS_FULL_ITEM);
    }

    private static void register(RegisterColorHandlersEvent.Item event, Item item) {
        if (item == null) return;
        event.register((stack, layer) -> layer == 0 ? 0xFFFFFF : tint(FluidContainerItem.getFluid(stack)), item);
    }

    private static int tint(HbmFluid fluid) {
        int color = fluid.getColor();
        return color < 0 ? 0xFFFFFF : color & 0xFFFFFF;
    }
}
