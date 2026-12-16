package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIRadiolysis}: 230 x 166, the energy bar at (8, 17)
 * 16 x 34, the 8 x 52 input gauge at (61, 17) and the two 12 x 16 output gauges at (87, 17) and
 * (87, 53). The original three info panels on the left (description type 10, heat type 2, pellet
 * list type 3, all at {@code guiLeft - 16}) are drawn from {@code gui_utility.png} with the
 * original {@code desc.gui.*} tooltip lines; the gauges use the fluid atlas tiles.
 */
public class RadiolysisScreen extends AbstractContainerScreen<RadiolysisMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_radiolysis.png");
    private static final int POWER_X = 8;
    private static final int POWER_Y = 17;
    private static final int POWER_HEIGHT = 34;
    private static final int POWER_SOURCE_Y = 0;
    private static final int INPUT_TANK_X = 61;
    private static final int INPUT_TANK_Y = 17;
    private static final int INPUT_TANK_WIDTH = 8;
    private static final int INPUT_TANK_HEIGHT = 52;
    private static final int OUTPUT_TANK_X = 87;
    private static final int OUTPUT_TANK_WIDTH = 12;
    private static final int OUTPUT_TANK_HEIGHT = 16;
    private static final int[] OUTPUT_TANK_Y = {17, 53};

    public RadiolysisScreen(RadiolysisMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 88 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) Math.min(POWER_HEIGHT, (long) POWER_HEIGHT * this.menu.power() / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    240, POWER_SOURCE_Y + POWER_HEIGHT - power, 16, power);
        }

        this.drawTank(graphics, 0, INPUT_TANK_X, INPUT_TANK_Y, INPUT_TANK_WIDTH, INPUT_TANK_HEIGHT);
        for (int tank = 0; tank < 2; tank++) {
            this.drawTank(graphics, tank + 1, OUTPUT_TANK_X, OUTPUT_TANK_Y[tank], OUTPUT_TANK_WIDTH, OUTPUT_TANK_HEIGHT);
        }

        GuiInfoPanels.draw(graphics, this.leftPos - 16, this.topPos + 16, 10);
        GuiInfoPanels.draw(graphics, this.leftPos - 16, this.topPos + 16 + 18, 2);
        GuiInfoPanels.draw(graphics, this.leftPos - 16, this.topPos + 16 + 36, 3);
    }

    private void drawTank(GuiGraphics graphics, int tank, int x, int y, int width, int height) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId(tank)),
                this.menu.tankFill(tank), RadiolysisEntity.TANK_CAPACITY,
                this.leftPos + x, this.topPos + y, width, height);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        boolean tooltip = false;
        if (this.isHovering(INPUT_TANK_X, INPUT_TANK_Y, INPUT_TANK_WIDTH, INPUT_TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 0, mouseX, mouseY);
            tooltip = true;
        }
        for (int tank = 0; tank < 2 && !tooltip; tank++) {
            if (this.isHovering(OUTPUT_TANK_X, OUTPUT_TANK_Y[tank], OUTPUT_TANK_WIDTH, OUTPUT_TANK_HEIGHT, mouseX, mouseY)) {
                this.tankTooltip(graphics, tank + 1, mouseX, mouseY);
                tooltip = true;
            }
        }
        if (!tooltip && this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"),
                    Component.translatable("desc.gui.rtg.heat", this.menu.heat())), mouseX, mouseY);
        }
        if (this.isHovering(-16, 16, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("desc.gui.radiolysis.desc")), mouseX, mouseY);
        } else if (this.isHovering(-16, 16 + 18, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("desc.gui.rtg.heat", this.menu.heat())), mouseX, mouseY);
        } else if (this.isHovering(-16, 16 + 36, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, RadiolysisEntity.pelletInfoLines(), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
