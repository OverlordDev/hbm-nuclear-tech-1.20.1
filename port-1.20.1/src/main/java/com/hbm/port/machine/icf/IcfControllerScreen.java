package com.hbm.port.machine.icf;

import com.hbm.port.machine.battery.BatteryFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Read-only status screen of the ICF laser controller (see {@link IcfControllerMenu}). The
 * original controller had no GUI or texture, so the port uses the vanilla 176 x 166 generic panel
 * and shows the synced original values: assembly state, stored/capacity power with a power bar,
 * the setup() component counts, port count and laser length.
 */
public final class IcfControllerScreen extends AbstractContainerScreen<IcfControllerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/gui/container/generic_54.png");

    public IcfControllerScreen(IcfControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        long max = Math.max(1L, this.menu.maxPower());
        int width = (int) Math.max(0L, Math.min(158L, this.menu.power() * 158L / max));
        graphics.fill(this.leftPos + 8, this.topPos + 58, this.leftPos + 168, this.topPos + 68, 0xFF404040);
        if (width > 0) {
            graphics.fill(this.leftPos + 9, this.topPos + 59, this.leftPos + 9 + width - 1, this.topPos + 67, 0xFF00AF00);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, 4210752, false);
        graphics.drawString(this.font, Component.translatable(this.menu.assembled()
                ? "gui.hbm.icf_controller.assembled" : "gui.hbm.icf_controller.not_assembled"), 8, 20, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.icf_controller.power",
                BatteryFormat.shortNumber(this.menu.power()), BatteryFormat.shortNumber(this.menu.maxPower())), 8, 32, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.icf_controller.counts",
                this.menu.cellCount(), this.menu.emitterCount(), this.menu.capacitorCount(), this.menu.turbochargerCount()), 8, 44, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.icf_controller.ports", this.menu.portCount()), 8, 70, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.icf_controller.laser_length", this.menu.laserLength()), 8, 82, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 4210752, false);
    }
}
