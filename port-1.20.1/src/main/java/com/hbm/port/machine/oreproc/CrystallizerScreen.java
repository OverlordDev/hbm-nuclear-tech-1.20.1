package com.hbm.port.machine.oreproc;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUICrystallizer}: 176 x 204
 * {@code textures/gui/processing/gui_crystallizer_alt.png}, the 16 x 52 power bar at (152, 18),
 * the 28 x 12 progress bar at (80, 47) and the 16 x 52 acid gauge at (35, 18).
 */
public class CrystallizerScreen extends AbstractContainerScreen<CrystallizerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_crystallizer_alt.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 52;
    private static final int PROGRESS_X = 80;
    private static final int PROGRESS_Y = 47;
    private static final int PROGRESS_WIDTH = 28;
    private static final int TANK_X = 35;
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 52;

    public CrystallizerScreen(CrystallizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int powerBar = (int) Math.min(POWER_HEIGHT, this.menu.power() * POWER_HEIGHT / this.menu.maxPower());
        if (powerBar > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - powerBar,
                    176, 64 - powerBar, 16, powerBar);
        }

        int progress = Math.min(PROGRESS_WIDTH, this.menu.progress() * PROGRESS_WIDTH / this.menu.duration());
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 176, 0, progress, 12);
        }

        drawTank(graphics);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.CRYSTALLIZER;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    private void drawTank(GuiGraphics graphics) {
        FluidGuiRenderer.drawVerticalTank(graphics, this.menu.tankType(), this.menu.tankFill(), this.menu.tankCapacity(),
                this.leftPos + TANK_X, this.topPos + TANK_Y, 16, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.CRYSTALLIZER;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, panel.lines(),
                    this.leftPos + panel.anchorX(), this.topPos + panel.anchorY());
        } else if (this.isHovering(TANK_X, TANK_Y - 1, 16, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.tankType().getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        }
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE")), mouseX, mouseY);
        }
        if (this.isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_WIDTH, 12, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.progress() + "/" + this.menu.duration() + " ticks")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
