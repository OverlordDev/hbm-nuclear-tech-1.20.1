package com.hbm.port.machine.epresschamber;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIMachineEPress}: 176 x 186 {@code gui_electric_press.png}, the 16 x 34 energy
 * bar at (152, 18), the press head animation at (18, 33) taken from the 18 x 16 sprite at texture
 * (192, 0) and the title centred on x 89. The tooltip that {@code GuiInfoContainer} shows for the
 * energy bar is kept as the plain "power / max HE" line.
 */
public class EPressScreen extends AbstractContainerScreen<EPressMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_electric_press.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 34;
    private static final int PRESS_X = 18;
    private static final int PRESS_Y = 33;

    public EPressScreen(EPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 89 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) Math.min(POWER_HEIGHT, (long) POWER_HEIGHT * this.menu.power()
                / Math.max(1L, EPressEntity.MAX_POWER));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_HEIGHT - power, 16, power);
        }

        int press = (int) (this.menu.renderPress() * 16.0D / EPressEntity.MAX_PRESS);
        if (press > 0) {
            graphics.blit(TEXTURE, this.leftPos + PRESS_X, this.topPos + PRESS_Y, 192, 0, 18, press);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + EPressEntity.MAX_POWER + " HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
