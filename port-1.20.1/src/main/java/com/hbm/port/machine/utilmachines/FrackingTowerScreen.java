package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import com.hbm.port.api.fluid.HbmFluid;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineOilWell} for the fracking tower: 184 x 190
 * {@code gui_well.png}, the 16 x 34 energy bar at (8, 22), the status lamp at (50, 19), the oil gauge
 * at (76, 22), the gas gauge at (112, 22) and the third 6 x 32 fracking-solution gauge at (54, 45).
 *
 * <p>The original renders the fluid atlas; the port draws the atlas tiles. The
 * upgrade info panel and the third-tank cover are not needed here: the tower always has three tanks
 * and the port has no upgrade-manager panel.</p>
 */
public class FrackingTowerScreen extends AbstractContainerScreen<FrackingTowerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_well.png");
    private static final int OIL_X = 76;
    private static final int GAS_X = 112;
    private static final int TANK_Y = 22;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;
    private static final int SOLUTION_X = 54;
    private static final int SOLUTION_Y = 45;
    private static final int SOLUTION_WIDTH = 6;
    private static final int SOLUTION_HEIGHT = 32;

    public FrackingTowerScreen(FrackingTowerMenu menu, Inventory inventory, Component title) {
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

        int energy = (int) (this.menu.power() * 34L / FrackingTowerEntity.MAX_POWER);
        if (energy > 0) {
            graphics.fill(this.leftPos + 8, this.topPos + 56 - energy, this.leftPos + 24, this.topPos + 56, 0xFFB00000);
        }

        int indicator = this.menu.indicator();
        if (indicator != 0) {
            graphics.blit(TEXTURE, this.leftPos + 50, this.topPos + 19, 184 + (indicator - 1) * 14, 34, 14, 14);
        }

        drawGauge(graphics, OIL_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, this.menu.oilFill(), HbmFluids.OIL);
        drawGauge(graphics, GAS_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, this.menu.gasFill(), HbmFluids.GAS);
        drawGauge(graphics, SOLUTION_X, SOLUTION_Y, SOLUTION_WIDTH, SOLUTION_HEIGHT, this.menu.solutionFill(), HbmFluids.FRACKSOL);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.OIL_WELL;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    private void drawGauge(GuiGraphics graphics, int x, int y, int width, int height, int fill, HbmFluid fluid) {
        FluidGuiRenderer.drawVerticalTank(graphics, fluid, fill, this.menu.tankCapacity(),
                this.leftPos + x, this.topPos + y, width, height);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.OIL_WELL;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, panel.lines(), mouseX, mouseY);
        } else if (this.isHovering(8, 22, 16, 34, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + FrackingTowerEntity.MAX_POWER + " HE")), mouseX, mouseY);
        } else if (this.isHovering(OIL_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable(HbmFluids.OIL.getUnlocalizedName()),
                    Component.literal(this.menu.oilFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(GAS_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable(HbmFluids.GAS.getUnlocalizedName()),
                    Component.literal(this.menu.gasFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(SOLUTION_X, SOLUTION_Y, SOLUTION_WIDTH, SOLUTION_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable(HbmFluids.FRACKSOL.getUnlocalizedName()),
                    Component.literal(this.menu.solutionFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
