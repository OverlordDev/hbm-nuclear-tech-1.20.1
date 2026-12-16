package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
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
 * Port of {@code com.hbm.inventory.gui.GUIMachineCyclotron}: the original 190 x 215
 * {@code textures/gui/machine/gui_cyclotron.png}, the 63 px energy bar at (168, 18), the 34 x 34
 * progress bar at (48, 27), the activity LED at (172, 4) and the three horizontal gauges at
 * (11, 81) 34 x 7, (11, 90) 34 x 7 and (107, 81) 34 x 16 (original bottom edges 88/97/97).
 *
 * <p>The original draws the fluid atlas inside the gauges; the port draws the atlas tiles
 * (horizontal, orientation 1), like the chemical plant screen. The upgrade info panel is not drawn because the upgrade info
 * provider is not ported.</p>
 */
public class CyclotronScreen extends AbstractContainerScreen<CyclotronMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_cyclotron.png");
    private static final int POWER_X = 168;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 63;
    private static final int PROGRESS_X = 48;
    private static final int PROGRESS_Y = 27;
    private static final int PROGRESS_WIDTH = 34;
    private static final int PROGRESS_HEIGHT = 34;
    private static final int LED_X = 172;
    private static final int LED_Y = 4;

    public CyclotronScreen(CyclotronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 190;
        this.imageHeight = 215;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 79 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 15, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) Math.min(POWER_HEIGHT, this.menu.maxPower() <= 0 ? 0
                : POWER_HEIGHT * this.menu.power() / this.menu.maxPower());
        if (power > 0) {
            int v = Math.max(0, 62 - power);
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    190, v, 16, power);
        }

        int progress = Math.min(PROGRESS_WIDTH, this.menu.progressPermille() * PROGRESS_WIDTH / 1000);
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 206, 0, progress, PROGRESS_HEIGHT);
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 190, 63, 9, 12);

        this.drawTank(graphics, 0, 11, 81, 34, 7);
        this.drawTank(graphics, 1, 11, 90, 34, 7);
        this.drawTank(graphics, 2, 107, 81, 34, 16);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.CYCLOTRON;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    /** Coloured gauge fill; the original stretches the fluid atlas over the same rectangle. */
    private void drawTank(GuiGraphics graphics, int tank, int x, int y, int width, int height) {
        FluidGuiRenderer.drawHorizontalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId(tank)), this.menu.tankFill(tank),
                this.menu.tankCapacity(tank), this.leftPos + x, this.topPos + y, width, height);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.CYCLOTRON;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, panel.lines(), mouseX, mouseY);
        } else if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
        } else {
            this.tankTooltip(graphics, 0, 11, 81, 34, 7, mouseX, mouseY);
            this.tankTooltip(graphics, 1, 11, 90, 34, 7, mouseX, mouseY);
            this.tankTooltip(graphics, 2, 107, 81, 34, 16, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int x, int y, int width, int height, int mouseX, int mouseY) {
        if (!this.isHovering(x, y, width, height, mouseX, mouseY)) return;
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
