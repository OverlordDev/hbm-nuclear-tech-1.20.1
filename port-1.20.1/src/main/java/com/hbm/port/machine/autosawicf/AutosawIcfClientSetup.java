package com.hbm.port.machine.autosawicf;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only wiring of the slice: the {@code GUIICFPress} screen for the pellet maker and the
 * two-layer tint of {@code ItemICFPellet} ({@code getColorFromItemStack(pass 0)} averaged both fuel
 * colours; pass 1 was plain white, which the untinted top layer reproduces).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AutosawIcfClientSetup {
    private AutosawIcfClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(AutosawIcfRegistration.ICF_PRESS_MENU.get(), IcfPressScreen::new));
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? IcfPelletItem.fuelColor(stack) : 0xFFFFFF,
                AutosawIcfRegistration.ICF_PELLET.get());
    }
}
