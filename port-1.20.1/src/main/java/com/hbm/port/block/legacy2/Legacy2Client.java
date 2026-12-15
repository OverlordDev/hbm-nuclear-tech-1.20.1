package com.hbm.port.block.legacy2;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client bindings of the legacy2 slice: the two legacy blast furnace screens and the extension mesh renderer. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Legacy2Client {
    private Legacy2Client() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Legacy2Registration.DIFURNACE_MENU.get(), LegacyDiFurnaceScreen::new);
            MenuScreens.register(Legacy2Registration.DIFURNACE_RTG_MENU.get(), LegacyDiFurnaceRtgScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Legacy2Registration.DIFURNACE_EXTENSION_ENTITY.get(), context -> new LegacyDiFurnaceExtensionRenderer());
    }
}
