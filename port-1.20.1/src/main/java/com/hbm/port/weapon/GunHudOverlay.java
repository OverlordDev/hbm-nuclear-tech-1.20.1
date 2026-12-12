package com.hbm.port.weapon;

import com.hbm.port.HbmPort;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Minimal replacement for the Sedna HUD component layer, which the port does not include. The
 * original B92 had no HUD at all (its charge could only be read from the weapon model animation,
 * which is not ported), so the charge bar and counter below are an addition required to make the
 * charge mechanic readable. Everything else stays server-authoritative.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GunHudOverlay {
    @SubscribeEvent
    public static void renderChargeBar(RenderGuiOverlayEvent.Post event) {
        ResourceLocation overlay = event.getOverlay().id();
        if (!overlay.equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;

        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() instanceof ItemGunB92) {
            drawBar(event.getGuiGraphics(), minecraft, ItemGunB92.getEnergy(mainHand), ItemGunB92.MAX_CHARGE,
                    "B92 " + ItemGunB92.getEnergy(mainHand) + " / " + ItemGunB92.MAX_CHARGE, 0xFF3AA9FF);
        } else if (mainHand.getItem() instanceof GunB92CellItem) {
            drawBar(event.getGuiGraphics(), minecraft, GunB92CellItem.getPower(mainHand), GunB92CellItem.CAPACITY,
                    "Cell " + GunB92CellItem.getPower(mainHand) + " / " + GunB92CellItem.CAPACITY, 0xFF9F5AFF);
        }
    }

    private static void drawBar(GuiGraphics graphics, Minecraft minecraft, int amount, int capacity, String label, int color) {
        int width = 72;
        int height = 6;
        int x = graphics.guiWidth() / 2 - width / 2;
        int y = graphics.guiHeight() - 58;
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0x90000000);
        int segments = Math.min(capacity, width - 2);
        for (int i = 0; i < segments; i++) {
            int left = x + 1 + i * (width - 2) / segments;
            int right = x + 1 + (i + 1) * (width - 2) / segments - 1;
            graphics.fill(left, y, right, y + height, i < amount ? color : 0xFF202020);
        }
        graphics.drawString(minecraft.font, label, x, y - 10, color, true);
    }

    private GunHudOverlay() { }
}
