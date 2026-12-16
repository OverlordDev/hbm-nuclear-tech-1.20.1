package com.hbm.port.machine.oil;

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
 * Port of {@code GUIMachineOilWell}, shared with the pumpjack in the original: 184 x 190
 * {@code gui_well.png}, oil gauge at (76, 22) 16 x 52, gas gauge at (112, 22) 16 x 52, energy bar
 * at (8, 22) 16 x 34, status lamp at (50, 19) and the third-tank cover at (48, 44).
 *
 * <p>The original renders the fluid texture atlas and the upgrade info panel; the port fills the
 * gauges with the fluid colour and omits the info panel because the upgrade manager is not ported.
 * The status lamp uses the original texture sprites at x = 184 + (indicator - 1) * 14.</p>
 */
public class PumpjackScreen extends AbstractContainerScreen<PumpjackMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_well.png");
    private static final int OIL_X = 76;
    private static final int GAS_X = 112;
    private static final int TANK_Y = 22;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;

    public PumpjackScreen(PumpjackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 184;
        this.imageHeight = 190;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 126 - this.font.width(this.title) / 2, 10, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 12, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) (this.menu.power() * 34L / PumpjackEntity.MAX_POWER);
        if (energy > 0) {
            graphics.fill(this.leftPos + 8, this.topPos + 56 - energy, this.leftPos + 24, this.topPos + 56, 0xFFB00000);
        }

        int indicator = this.menu.indicator();
        if (indicator != 0) {
            graphics.blit(TEXTURE, this.leftPos + 50, this.topPos + 19, 184 + (indicator - 1) * 14, 34, 14, 14);
        }

        // The original covers the unused third tank column when tanks.length < 3.
        graphics.blit(TEXTURE, this.leftPos + 48, this.topPos + 44, 200, 0, 18, 34);

        drawTank(graphics, OIL_X, this.menu.oilFill(), this.menu.oilCapacity(), HbmFluids.OIL);
        drawTank(graphics, GAS_X, this.menu.gasFill(), this.menu.gasCapacity(), HbmFluids.GAS);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.OIL_WELL;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int capacity, HbmFluid fluid) {
        FluidGuiRenderer.drawVerticalTank(graphics, fluid, fill, capacity,
                this.leftPos + x, this.topPos + TANK_Y, TANK_WIDTH, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.OIL_WELL;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, panel.lines(), mouseX, mouseY);
        } else if (this.isHovering(8, 22, 16, 34, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + PumpjackEntity.MAX_POWER + " HE")), mouseX, mouseY);
        } else if (this.isHovering(OIL_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal("OIL"), Component.literal(this.menu.oilFill() + "/" + this.menu.oilCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(GAS_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal("GAS"), Component.literal(this.menu.gasFill() + "/" + this.menu.gasCapacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
