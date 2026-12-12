package com.hbm.port.machine.fel;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIFEL}: 203 x 169
 * {@code textures/gui/machine/gui_fel.png}, the 16 x 113 power bar at (182, 27), the 29 x 17
 * on/off button at (142, 41) and the original {@code ERR.}/{@code LIVE} status line.
 *
 * <p>The original draws the beam as two horizontal lines through the GUI; the port draws the
 * segment between the crystal and the bar in the wavelength's GUI colour while the machine is
 * live. The animated visible-light colour of the original is replaced by a fixed green.</p>
 */
public class FelScreen extends AbstractContainerScreen<FelMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_fel.png");
    private static final int POWER_X = 182;
    private static final int POWER_Y = 27;
    private static final int POWER_HEIGHT = 113;
    private static final int BUTTON_X = 142;
    private static final int BUTTON_Y = 41;

    public FelScreen(FelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 203;
        this.imageHeight = 169;
        this.inventoryLabelY = this.imageHeight - 98;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 90 + this.imageWidth / 2 - this.font.width(this.title) / 2, 7, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        if (this.menu.isOn()) {
            String status = this.menu.missingValidSilex() ? "ERR." : "LIVE";
            int color = this.menu.missingValidSilex() ? 0xFF0000 : 0x00FF00;
            graphics.drawString(this.font, status, 54 + this.imageWidth / 2 - this.font.width(status) / 2, 9, color, false);
        }
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.isOn()) graphics.blit(TEXTURE, this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, 203, 0, 29, 17);

        long power = this.menu.power();
        if (power > 0) {
            int height = (int) (power * POWER_HEIGHT / FelEntity.MAX_POWER);
            if (height > 0) {
                graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - height,
                        203, 17 + POWER_HEIGHT - height, 16, height);
            }
        }

        FelWavelength mode = this.menu.mode();
        boolean live = this.menu.isOn() && mode != FelWavelength.NULL
                && this.menu.power() >= this.menu.powerRequirement();
        if (live) {
            int color = 0xFF000000 | (mode == FelWavelength.VISIBLE ? 0x33FF55 : mode.guiColor);
            graphics.fill(this.leftPos + 113, this.topPos + 31, this.leftPos + 135, this.topPos + 32, color);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(shortNumber(this.menu.power()) + "/"
                    + shortNumber(this.menu.maxPower()) + "HE"), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.minecraft != null && this.minecraft.gameMode != null
                && this.isHovering(BUTTON_X, BUTTON_Y, 29, 17, mouseX, mouseY)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 2);
            this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.get(), 1F, 1F);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** BobMathUtil.getShortNumber, used by the original electricity tooltip. */
    private static String shortNumber(long value) {
        double result;
        String suffix;
        long absolute = Math.abs(value);
        if (absolute >= 1.0E18D) { result = value / 1.0E18D; suffix = "E"; }
        else if (absolute >= 1.0E15D) { result = value / 1.0E15D; suffix = "P"; }
        else if (absolute >= 1.0E12D) { result = value / 1.0E12D; suffix = "T"; }
        else if (absolute >= 1.0E9D) { result = value / 1.0E9D; suffix = "G"; }
        else if (absolute >= 1.0E6D) { result = value / 1.0E6D; suffix = "M"; }
        else if (absolute >= 1.0E3D) { result = value / 1.0E3D; suffix = "k"; }
        else return Long.toString(value);
        result = result <= -100.0D ? Math.round(result * 10.0D) / 10.0D : Math.round(result * 100.0D) / 100.0D;
        return result + suffix;
    }
}
