package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIPyroOven}: 176 x 204
 * {@code textures/gui/processing/gui_pyrooven.png}, the 24,000 mB input gauge at (8, 18) 16 x 52,
 * the 24,000 mB output gauge at (116, 18) 16 x 52, the 10,000,000 HE bar at (152, 18) 16 x 52 and
 * the 27 x 12 progress bar at (57, 47). The title is drawn at {@code xSize / 2 - width / 2 - 18},
 * exactly like the original.
 *
 * <p>The original renders the fluid texture atlas inside the gauges; the port draws the atlas
 * tiles. The upgrade info panel at (108, 76) is not ported because the port has no
 * {@code IUpgradeInfoProvider} GUI.</p>
 */
public class PyroOvenScreen extends AbstractContainerScreen<PyroOvenMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_pyrooven.png");
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 52;
    private static final int INPUT_X = 8;
    private static final int OUTPUT_X = 116;
    private static final int POWER_X = 152;
    private static final int PROGRESS_X = 57;
    private static final int PROGRESS_Y = 47;
    private static final int PROGRESS_WIDTH = 27;
    private static final int PROGRESS_HEIGHT = 12;

    public PyroOvenScreen(PyroOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2 - 18, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        long power = this.menu.power();
        if (power > 0) {
            int bar = (int) Math.min(TANK_HEIGHT, power * TANK_HEIGHT / PyroOvenEntity.MAX_POWER);
            if (bar > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + TANK_Y + TANK_HEIGHT - bar,
                    176, 64 - bar, 16, bar);
        }

        int progress = this.menu.progress() * PROGRESS_WIDTH / 1_000;
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 176, 0, progress, PROGRESS_HEIGHT);

        drawTank(graphics, INPUT_X, this.menu.tankFill(0), this.menu.tankTypeId(0));
        drawTank(graphics, OUTPUT_X, this.menu.tankFill(1), this.menu.tankTypeId(1));
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.PYRO_OVEN;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int typeId) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(typeId), fill, PyroOvenEntity.TANK_CAPACITY,
                this.leftPos + x, this.topPos + TANK_Y, 16, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.PYRO_OVEN;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            for (String line : this.menu.upgradeInfoLines()) lines.add(Component.literal(line));
            graphics.renderComponentTooltip(this.font, lines, this.leftPos + panel.anchorX(), this.topPos + panel.anchorY());
        } else if (this.isHovering(INPUT_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 0, mouseX, mouseY);
        } else if (this.isHovering(OUTPUT_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 1, mouseX, mouseY);
        } else if (this.isHovering(POWER_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + PyroOvenEntity.MAX_POWER + " HE")), mouseX, mouseY);
        } else if (this.isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_WIDTH, PROGRESS_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal((this.menu.progress() / 10) + "%")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
