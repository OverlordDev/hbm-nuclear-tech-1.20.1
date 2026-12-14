package com.hbm.port.block.reactorleft;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RtgFurnaceScreen extends AbstractContainerScreen<RtgFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/rtgfurnace.png");
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ReactorLeftRegistration.MENU.get(), RtgFurnaceScreen::new));
    }

    public RtgFurnaceScreen(RtgFurnaceMenu menu, Inventory inv, Component title) { super(menu, inv, title); }
    @Override protected void init() {
        super.init();
        titleLabelX = imageWidth / 2 - font.width(title) / 2;
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, 176, 166);
        if (menu.powered()) g.blit(TEXTURE, leftPos + 55, topPos + 35, 176, 0, 18, 16);
        g.blit(TEXTURE, leftPos + 79, topPos + 34, 176, 16, menu.scaledProgress() + 1, 17);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
    }
}
