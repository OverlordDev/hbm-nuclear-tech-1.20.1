package com.hbm.port.machine.foundry;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-side wiring: GUI, mold sub-type model predicate and the liquid scrap tint. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FoundryClient {
    private FoundryClient() { }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(FoundryRegistration.CRUCIBLE_MENU, CrucibleScreen::new);
            ItemProperties.register(FoundryRegistration.MOLD, new ResourceLocation(HbmPort.MOD_ID, "mold"),
                    (stack, level, entity, seed) -> stack.getDamageValue() / 100.0F);
        });
    }

    @SubscribeEvent public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            if (stack.hasTag() && stack.getTag().getBoolean("liquid")) {
                MoltenStack mats = ItemScraps.getMats(stack);
                if (mats != null) return mats.material.moltenColor();
            }
            return 0xFFFFFF;
        }, FoundryRegistration.SCRAPS);
    }
}
