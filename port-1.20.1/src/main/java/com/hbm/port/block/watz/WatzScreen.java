package com.hbm.port.block.watz;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WatzScreen extends AbstractContainerScreen<WatzMenu> {
    private static final ResourceLocation GUI = new ResourceLocation("hbm", "textures/gui/reactors/gui_watz.png");
    private static final HbmFluid[] FLUIDS = {HbmFluids.COOLANT, HbmFluids.COOLANT_HOT, HbmFluids.WATZ};

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(WatzRegistration.MENU.get(), WatzScreen::new));
    }

    WatzScreen(WatzMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 229;
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        float col = Mth.clamp(1 - (float) Math.log(menu.value(4) / 100_000D + 1) * .4F, 0, 1);
        g.setColor(1, col, col, 1);
        g.blit(GUI, x, y, 0, 0, 131, 122);
        g.setColor(1, 1, 1, 1);
        g.blit(GUI, x + 131, y, 131, 0, 36, 122);
        g.blit(GUI, x, y + 130, 0, 130, 176, 99);
        g.blit(GUI, x + 126, y + 31, 176, 31, 9, 60);
        g.blit(GUI, x + 105, y + 96, 185, 26, 30, 26);
        g.blit(GUI, x + 9, y + 96, 184, 0, 26, 26);
        if (menu.on()) g.blit(GUI, x + 147, y + 8, 176, 0, 8, 8);
        if (menu.locked()) g.blit(GUI, x + 142, y + 70, 210, 0, 18, 18);
        double angle = Math.toRadians(-270 * (1 - col) - 45);
        for (int i = 0; i <= 5; i++) {
            int px = x + 22 + (int) Math.round(i * Math.sin(angle)), py = y + 109 + (int) Math.round(i * Math.cos(angle));
            g.fill(px, py, px + 1, py + 1, 0xFF7F0000);
        }
        for (int i = 0; i < 3; i++) {
            int h = (int) (43L * menu.value(i) / Math.max(1, menu.value(3)));
            g.fill(x + 143 + 6 * i, y + 69 - h, x + 147 + 6 * i, y + 69, 0xFF000000 | FLUIDS[i].getColor());
        }
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, playerInventoryTitle, 8, 136, 4210752, false);
        g.pose().pushPose();
        g.pose().scale(.8F, .8F, 1);
        String flux = String.format(Locale.US, "%,.1f", menu.flux());
        g.drawString(font, flux, 201 - font.width(flux), 133, 0x00FF00, false);
        g.pose().popPose();
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        if (isHovering(13, 100, 18, 18, x, y)) g.renderTooltip(font, Component.literal(String.format(Locale.US, "%,d TU", menu.value(4))), x, y);
        if (isHovering(142, 70, 18, 18, x, y)) g.renderTooltip(font, Component.literal((menu.locked() ? "Unlock" : "Lock") + " pellet IO configuration"), x, y);
        for (int i = 0; i < 3; i++) {
            if (isHovering(142 + 6 * i, 23, 6, 45, x, y)) {
                g.renderTooltip(font, Component.literal(FLUIDS[i].getName() + " " + menu.value(i) + " / " + menu.value(3) + " mB"), x, y);
            }
        }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (isHovering(142, 70, 18, 18, x, y)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
}
