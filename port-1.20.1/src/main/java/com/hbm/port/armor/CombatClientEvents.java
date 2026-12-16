package com.hbm.port.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.block.machines4.TableScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only adapters for {@link ArmorModEvents}: the tooltip handler (LSHIFT or the armor
 * table screen expands the mod list, as in the original client handler) and the worn-mod render
 * dispatch. The original fired {@code modRender} from {@code RenderPlayerEvent.SetArmorModel},
 * which 1.20.1 no longer has; the port dispatches from {@code Post} instead, and the M65 model
 * body itself remains unported.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CombatClientEvents {
    private CombatClientEvents() { }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        boolean expanded = Screen.hasShiftDown()
                || Minecraft.getInstance().screen instanceof TableScreen;
        ArmorModEvents.applyTooltip(event, expanded);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        if (event.getEntity() == null) return;
        for (ItemStack armor : event.getEntity().getArmorSlots()) {
            if (armor == null || armor.isEmpty() || !ArmorModHandler.hasMods(armor)) continue;
            for (ItemStack mod : ArmorModHandler.pryMods(armor)) {
                if (mod != null && mod.getItem() instanceof ArmorModItem armorMod) {
                    armorMod.modRender(event, armor);
                }
            }
        }
    }
}
