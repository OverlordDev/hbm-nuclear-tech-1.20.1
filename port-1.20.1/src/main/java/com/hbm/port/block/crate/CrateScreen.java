package com.hbm.port.block.crate;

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

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CrateScreen extends AbstractContainerScreen<CrateMenu> {
    private final ResourceLocation texture;
    private final ResourceLocation hotTexture;
    private final boolean tungsten;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(CrateRegistration.MENU.get(), CrateScreen::new));
    }

    private CrateScreen(CrateMenu menu, Inventory player, Component title) {
        super(menu, player, title);
        boolean desh = menu.size == 104;
        tungsten = menu.size == 27;
        imageWidth = desh ? 248 : 176;
        boolean safe = menu.size == 15;
        imageHeight = desh ? 256 : tungsten || safe ? 168 : 186;
        inventoryLabelX = desh ? 44 : 8;
        inventoryLabelY = desh ? 163 : tungsten || safe ? 74 : 92;
        String base = "textures/gui/storage/gui_crate_" + (desh ? "desh" : tungsten ? "tungsten" : "iron");
        texture = new ResourceLocation("hbm", safe ? "textures/gui/storage/gui_safe.png" : base + ".png");
        hotTexture = tungsten ? new ResourceLocation("hbm", base + "_hot.png") : texture;
    }

    @Override protected void init() {
        super.init();
        titleLabelX = imageWidth / 2 - font.width(title) / 2;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int x, int y) {
        graphics.blit(tungsten && menu.isHot() ? hotTexture : texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override public void render(GuiGraphics graphics, int x, int y, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, x, y, partialTick);
        renderTooltip(graphics, x, y);
    }
}
