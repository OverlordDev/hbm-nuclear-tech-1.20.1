package com.hbm.port.item.armorfood;

import com.hbm.port.HbmPort;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only item colours for the sixteen flattened crayons: layer 1 (the original
 * {@code crayon_overlay.png} pass) is tinted with the {@code EnumChemDye} colour of the colour
 * name, layer 0 stays untinted, exactly like {@code ItemCrayon.getColorFromItemStack}.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ArmorFoodClient {
    private ArmorFoodClient() { }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        for (Map.Entry<String, Integer> entry : ArmorFoodRegistration.CRAYON_COLORS.entrySet()) {
            Item item = ArmorFoodRegistration.item(entry.getKey());
            int color = entry.getValue();
            if (item != null) event.register((stack, layer) -> layer == 1 ? color : 0xFFFFFF, item);
        }
    }
}
