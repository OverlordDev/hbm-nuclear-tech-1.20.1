package com.hbm.port.entity.train.client;

import com.hbm.port.entity.train.TrainCargoTramMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUITrainCargoTram}: 176x204 {@code gui_cargo_tram.png} with the power bar at (152,18). */
public class TrainCargoTramScreen extends AbstractContainerScreen<TrainCargoTramMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("hbm", "textures/gui/vehicles/gui_cargo_tram.png");

    public TrainCargoTramScreen(TrainCargoTramMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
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
        int power = this.menu.train.getPower();
        int maxPower = Math.max(1, this.menu.train.getMaxPower());
        int i = power * 53 / maxPower;
        if (i > 0) {
            graphics.blit(TEXTURE, this.leftPos + 152, this.topPos + 70 - i, 176, 52 - i, 16, i);
        }
        if (power > this.menu.train.getPowerConsumption()) {
            graphics.blit(TEXTURE, this.leftPos + 156, this.topPos + 4, 176, 52, 9, 12);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(152, 18, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.train.getPower() + "/" + this.menu.train.getMaxPower() + "HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
