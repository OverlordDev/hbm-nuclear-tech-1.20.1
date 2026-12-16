package com.hbm.port.item.miscitems;

import com.hbm.port.HbmPort;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.item.Item;

/** Client-only registrations for miscitems1: toolbox screen and chemical dye overlay tinting. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MiscItemsClientSetup {
    private MiscItemsClientSetup() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(MiscItemsRegistration.TOOLBOX_MENU.get(), ToolboxScreen::new));
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        for (ChemicalDyeType type : ChemicalDyeType.values()) {
            Item item = MiscItemsRegistration.item(type.itemId());
            if (item != null) {
                event.register((stack, tintIndex) -> tintIndex == 1 ? type.color : 0xFFFFFF, item);
            }
        }
    }
}
