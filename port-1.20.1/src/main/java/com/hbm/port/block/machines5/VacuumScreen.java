package com.hbm.port.block.machines5;

import com.hbm.port.client.gui.FluidGuiRenderer;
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

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VacuumScreen extends AbstractContainerScreen<VacuumMenu> {
    private static final ResourceLocation GUI = new ResourceLocation("hbm", "textures/gui/processing/gui_vacuum_distill.png");
    private static final int[] X = {44, 80, 98, 116, 134};

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(Machines5Registration.MENU.get(), VacuumScreen::new));
    }

    VacuumScreen(VacuumMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 238;
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, title, 88 - font.width(title) / 2, 5, 0xffffff, false);
        g.drawString(font, playerInventoryTitle, 8, 144, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        var m = menu.machine;
        g.blit(GUI, leftPos, topPos, 0, 0, 176, 238);
        int j = (int) (m.getPower() * 54 / m.getMaxPower());
        g.blit(GUI, leftPos + 26, topPos + 70 - j, 176, 52 - j, 16, j);
        for (int i = 0; i < X.length; i++) {
            var tank = m.tanks[i];
            FluidGuiRenderer.drawVerticalTank(g, tank.getTankType(), tank.getFill(), tank.getMaxFill(),
                    leftPos + X[i], topPos + 18, 16, 52);
        }
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        var m = menu.machine;
        if (isHovering(26, 18, 16, 52, x, y)) g.renderTooltip(font, Component.literal(m.getPower() + "/" + m.getMaxPower() + " HE"), x, y);
        for (int i = 0; i < X.length; i++) if (isHovering(X[i], 18, 16, 52, x, y)) {
            var tank = m.tanks[i];
            g.renderTooltip(font, Component.translatable(tank.getTankType().getUnlocalizedName())
                    .append(": " + tank.getFill() + "/" + tank.getMaxFill() + " mB"), x, y);
        }
    }
}
