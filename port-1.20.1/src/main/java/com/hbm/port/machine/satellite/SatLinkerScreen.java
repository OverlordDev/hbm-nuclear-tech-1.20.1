package com.hbm.port.machine.satellite;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineSatLinker}: 176 x 186
 * {@code textures/gui/machine/gui_sat_linker.png}, the title centred at the panel middle and the
 * two original info icons at (12, 28) and (12, 44) for {@code desc.gui.satlinker.chip} and
 * {@code desc.gui.satlinker.random}.
 */
public class SatLinkerScreen extends AbstractContainerScreen<SatLinkerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_sat_linker.png");

    public SatLinkerScreen(SatLinkerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        graphics.fill(this.leftPos + 12, this.topPos + 28, this.leftPos + 28, this.topPos + 44, 0xFF404040);
        graphics.drawString(this.font, "?", this.leftPos + 16, this.topPos + 32, 0xFFFFFF, false);
        graphics.fill(this.leftPos + 12, this.topPos + 44, this.leftPos + 28, this.topPos + 60, 0xFF404040);
        graphics.drawString(this.font, "?", this.leftPos + 16, this.topPos + 48, 0xFFFFFF, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(12, 28, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("desc.gui.satlinker.chip")), mouseX, mouseY);
        } else if (this.isHovering(12, 44, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("desc.gui.satlinker.random")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
