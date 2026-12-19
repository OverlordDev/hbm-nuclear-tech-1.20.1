package com.hbm.port.weapon;

import com.hbm.port.HbmPort;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Sedna HUD layer the port used to lack: the per-gun custom crosshair of
 * {@code ItemGunBaseNT.renderHUD} ({@code RenderScreenOverlay.renderCustomCrosshairs}) and the
 * ammo counter of {@code HUDComponentAmmoCounter}, both drawn from
 * {@code textures/misc/overlay_misc.png}. The B92 charge bar is an addition, since the original
 * reads the charge only from the unported weapon model animation.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GunHudOverlay {
    /** {@code RenderScreenOverlay.misc}, shared with the geiger HUD. */
    private static final ResourceLocation MISC =
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/misc/overlay_misc.png");

    /** {@code ItemGunBaseNT.renderHUD} on the CROSSHAIRS element: vanilla crosshair off, custom one on. */
    @SubscribeEvent
    public static void renderCrosshair(RenderGuiOverlayEvent.Pre event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;
        ItemStack mainHand = player.getMainHandItem();
        if (!(mainHand.getItem() instanceof ItemGunBase gun)) return;

        GunConfig config = gun.getConfig(mainHand, 0);
        event.setCanceled(true);
        if (config.getHideCrosshair(mainHand) && ItemGunBase.getIsAiming(mainHand)) return;
        Crosshair crosshair = Crosshair.byName(config.getCrosshair(mainHand));
        if (crosshair == Crosshair.NONE) return;

        GuiGraphics graphics = event.getGuiGraphics();
        graphics.blit(MISC, (graphics.guiWidth() - crosshair.size) / 2,
                (graphics.guiHeight() - crosshair.size) / 2,
                crosshair.x, crosshair.y, crosshair.size, crosshair.size);
    }

    @SubscribeEvent
    public static void renderHotbarOverlays(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;
        GuiGraphics graphics = event.getGuiGraphics();

        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() instanceof ItemGunBase gun) {
            drawAmmoCounter(graphics, minecraft, player, gun, mainHand);
        }
        if (mainHand.getItem() instanceof ItemGunB92) {
            drawBar(graphics, minecraft, ItemGunB92.getEnergy(mainHand), ItemGunB92.MAX_CHARGE,
                    "B92 " + ItemGunB92.getEnergy(mainHand) + " / " + ItemGunB92.MAX_CHARGE, 0xFF3AA9FF);
        } else if (mainHand.getItem() instanceof GunB92CellItem) {
            drawBar(graphics, minecraft, GunB92CellItem.getPower(mainHand), GunB92CellItem.CAPACITY,
                    "Cell " + GunB92CellItem.getPower(mainHand) + " / " + GunB92CellItem.CAPACITY, 0xFF9F5AFF);
        }
    }

    /** {@code HUDComponentAmmoCounter}: ammo icon plus "amount / capacity" above the hotbar, right side. */
    private static void drawAmmoCounter(GuiGraphics graphics, Minecraft minecraft, Player player,
            ItemGunBase gun, ItemStack stack) {
        GunConfig config = gun.getConfig(stack, 0);
        Receiver[] receivers = config.getReceivers(stack);
        if (receivers.length == 0) return;
        IMagazine magazine = receivers[0].getMagazine(stack);
        if (magazine == null) return;

        int amount = magazine.getAmount(stack, player.getInventory());
        String capacity = magazine.isInfinite(stack) ? "\u221e" : String.valueOf(magazine.getCapacity(stack));
        BulletConfig bullet = magazine.getType(stack, player.getInventory());
        Item icon = bullet == null ? null : bullet.getAmmoItem();

        int pX = graphics.guiWidth() / 2 + 62 + 36;
        int pZ = graphics.guiHeight() - 18;
        graphics.drawString(minecraft.font, amount + " / " + capacity, pX + 17, pZ + 6, 0xFFFFFF, false);
        if (icon != null) graphics.renderItem(new ItemStack(icon), pX, pZ);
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
