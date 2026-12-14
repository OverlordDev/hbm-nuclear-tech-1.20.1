package com.hbm.port.machine.keyforgemisc;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMicrowave}: the original 176 x 168
 * {@code textures/gui/processing/gui_microwave.png}, the 16 x 34 power bar at (8, 51) drawn from
 * the bottom, the 23-pixel progress bar at (104, 34) and the 4 x 34 speed bar at (62, 60). The
 * two 18 x 18 buttons at (43, 25) and (43, 43) send menu buttons 0 and 1.
 */
public class MicrowaveScreen extends AbstractContainerScreen<MicrowaveMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_microwave.png");

    public MicrowaveScreen(MicrowaveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.inventoryLabelY = 74;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 88 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) (this.menu.power() * 34L / MicrowaveEntity.MAX_POWER);
        if (power > 0) graphics.blit(TEXTURE, this.leftPos + 8, this.topPos + 51 - power, 176, 34 - power, 16, power);

        int progress = Math.min(this.menu.time() * 23 / MicrowaveEntity.MAX_TIME, 22);
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + 104, this.topPos + 34, 192, 0, progress, 16);

        int speed = this.menu.speed() * 34 / MicrowaveEntity.MAX_SPEED;
        if (speed > 0) graphics.blit(TEXTURE, this.leftPos + 62, this.topPos + 60 - speed, 214, 34 - speed, 4, speed);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (this.isHovering(8, 17, 16, 34, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(format(this.menu.power()) + " / "
                    + format(MicrowaveEntity.MAX_POWER) + " HE"), mouseX, mouseY);
        }
    }

    /** The original plus and minus buttons; they replace {@code AuxButtonPacket}. */
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            if (this.isHovering(43, 25, 18, 18, mouseX, mouseY)) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                return true;
            }
            if (this.isHovering(43, 43, 18, 18, mouseX, mouseY)) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static String format(long value) { return String.format(Locale.US, "%,d", value); }
}
