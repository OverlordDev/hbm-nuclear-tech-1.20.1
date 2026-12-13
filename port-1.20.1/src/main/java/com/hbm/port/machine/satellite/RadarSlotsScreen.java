package com.hbm.port.machine.satellite;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineRadarNTSlots}: 176 x 184
 * {@code textures/gui/machine/gui_radar_link.png}, the power bar at (8, 64) 160 x 16 from sprite
 * (0, 185) and the "switch view" button at (5, 5) 8 x 8.
 *
 * <p>The original switched GUIs by closing the server menu and opening the other one; the port
 * sends the same intent as menu button 7, which the server turns into the map view.</p>
 */
public class RadarSlotsScreen extends AbstractContainerScreen<RadarMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_radar_link.png");

    public RadarSlotsScreen(RadarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int bar = (int) (this.menu.power() * 160L / this.menu.maxPower());
        if (bar > 0) graphics.blit(TEXTURE, this.leftPos + 8, this.topPos + 64, 0, 185, bar, 16);

        if (this.menu.power() > 0) graphics.fill(this.leftPos + 5, this.topPos + 5, this.leftPos + 13, this.topPos + 13, 0xFF00FF00);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isHovering(5, 5, 8, 8, mouseX, mouseY) && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, RadarMenu.BUTTON_TOGGLE_VIEW);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(8, 64, 160, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + "HE")), mouseX, mouseY);
        } else if (this.isHovering(5, 5, 8, 8, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("radar.toggleGui")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
