package com.hbm.port.item.miscitems;

import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorModHandler;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Port of the obsidian-cladding branch of {@code ModEventHandler.onItemToss}. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MiscItemsEvents {
    private MiscItemsEvents() { }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        ItemEntity entityItem = event.getEntity();
        ItemStack yeet = entityItem.getItem();
        if (yeet.getItem() instanceof ArmorItem && ArmorModHandler.hasMods(yeet)) {
            ItemStack[] mods = ArmorModHandler.pryMods(yeet);
            ItemStack cladding = mods[ArmorModHandler.cladding];
            if (cladding != null && cladding.getItem() instanceof ObsidianCladdingItem) {
                entityItem.setInvulnerable(true);
            }
        }
    }
}
