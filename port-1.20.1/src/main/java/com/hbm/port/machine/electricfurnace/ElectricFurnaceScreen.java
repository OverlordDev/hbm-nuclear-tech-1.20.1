package com.hbm.port.machine.electricfurnace;

import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIMachineElectricFurnace}; coordinates and texture layout are unchanged. */
public class ElectricFurnaceScreen extends AbstractContainerScreen<ElectricFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_electric_furnace.png");

    public ElectricFurnaceScreen(ElectricFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Original title origin: 70 - width / 2, not imageWidth / 2.
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, imageHeight - 96 + 2, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        // Original only draws the power bar when hasPower() (power >= consumption).
        if (menu.power() >= menu.consumption()) {
            int p = (int) (menu.power() * 34L / ElectricFurnaceEntity.MAX_POWER);
            if (p > 0) graphics.blit(TEXTURE, leftPos + 152, topPos + 52 - p, 176, 64 - p, 16, p);
        }

        if (menu.lit()) {
            graphics.blit(TEXTURE, leftPos + 45, topPos + 20, 192, 12, 18, 16);
            graphics.blit(TEXTURE, leftPos + 46, topPos + 47, 192, 28, 18, 16);
        }

        int p = menu.progress() * 28 / menu.maxProgress();
        if (p > 0) graphics.blit(TEXTURE, leftPos + 43, topPos + 36, 176, 0, p, 12);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.ELECTRIC_FURNACE;
        GuiInfoPanels.draw(graphics, leftPos + panel.iconX(), topPos + panel.iconY(), panel.type());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.ELECTRIC_FURNACE;
        if (isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, panel.lines(), mouseX, mouseY);
        } else if (isHovering(152, 18, 16, 34, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(menu.power() + "/" + menu.maxPower() + " HE"), mouseX, mouseY);
        }
    }
}
