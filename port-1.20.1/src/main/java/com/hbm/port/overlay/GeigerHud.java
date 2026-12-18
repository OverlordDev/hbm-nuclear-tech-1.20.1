package com.hbm.port.overlay;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationRegistration;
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
 * Port of the geiger HUD half of {@code ModEventHandlerClient}: while a geiger counter is
 * carried, {@code RenderScreenOverlay.renderRadCounter} draws the 94x18 gauge at the bottom left
 * with the radiation bar, a per-second change indicator and the red delta text.
 *
 * <p>The original config offsets ({@code GEIGER_OFFSET_HORIZONTAL/VERTICAL}) default to zero and
 * are not exposed yet; the {@code customGeiger} armour suppression belongs to the unported armour
 * HUD systems. The offhand is checked in addition to the main inventory.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GeigerHud {
    /** {@code RenderScreenOverlay.misc}. */
    public static final ResourceLocation MISC =
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/misc/overlay_misc.png");
    /** Original bar length and full-scale reading. */
    public static final int LENGTH = 74;
    public static final int MAX_RAD = 1000;

    private static long lastSurvey;
    private static float prevResult;
    private static float lastResult;

    private GeigerHud() { }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !carriesGeiger(mc.player)) return;

        float in = EntityRadiation.getRadiation(mc.player);
        GuiGraphics graphics = event.getGuiGraphics();

        // The original samples once a second; the text shows the change, the bar the absolute value.
        float radiation = lastResult - prevResult;
        long now = System.currentTimeMillis();
        if (now >= lastSurvey + 1000L) {
            lastSurvey = now;
            prevResult = lastResult;
            lastResult = in;
        }

        int bar = (int) Math.min(in / MAX_RAD * LENGTH, LENGTH);
        int posX = 16;
        int posY = graphics.guiHeight() - 20;

        graphics.blit(MISC, posX, posY, 0, 0, 94, 18);
        graphics.blit(MISC, posX + 1, posY + 1, 1, 19, bar, 16);

        if (radiation >= 25) graphics.blit(MISC, posX + LENGTH + 2, posY - 18, 36, 36, 18, 18);
        else if (radiation >= 10) graphics.blit(MISC, posX + LENGTH + 2, posY - 18, 18, 36, 18, 18);
        else if (radiation >= 2.5) graphics.blit(MISC, posX + LENGTH + 2, posY - 18, 0, 36, 18, 18);

        String text = radiation > 1000 ? ">1000 RAD/s"
                : radiation >= 1 ? Math.round(radiation) + " RAD/s"
                : radiation > 0 ? "<1 RAD/s" : null;
        if (text != null) graphics.drawString(mc.font, text, posX, posY - 8, 0xFF0000);
    }

    /** {@code player.inventory.hasItem(ModItems.geiger_counter)}, plus the offhand. */
    public static boolean carriesGeiger(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(RadiationRegistration.GEIGER_COUNTER.get())) return true;
        }
        return player.getOffhandItem().is(RadiationRegistration.GEIGER_COUNTER.get());
    }
}
