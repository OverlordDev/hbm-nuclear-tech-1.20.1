package com.hbm.port.entity.train.client;

import com.hbm.port.entity.train.TrainCargoTramTrailerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUITrainCargoTramTrailer}: 176x222 {@code gui_cargo_tram_trailer.png}. */
public class TrainCargoTramTrailerScreen extends AbstractContainerScreen<TrainCargoTramTrailerMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("hbm", "textures/gui/vehicles/gui_cargo_tram_trailer.png");

    public TrainCargoTramTrailerScreen(TrainCargoTramTrailerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }
}
