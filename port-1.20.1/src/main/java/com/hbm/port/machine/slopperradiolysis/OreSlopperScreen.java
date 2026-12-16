package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIOreSlopper}: 176 x 204, the water gauge at (26, 18)
 * 16 x 52, the slop gauge at (116, 18) 16 x 52, the energy bar at (8, 18) 16 x 52, the 34 x 35
 * progress bar rising from (62, 17) and the small "has power" LED at (12, 4). Tank gauges use the
 * fluid atlas tiles.
 */
public class OreSlopperScreen extends AbstractContainerScreen<OreSlopperMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_ore_slopper.png");
    private static final int POWER_X = 8;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 52;
    private static final int POWER_SOURCE_Y = 34;
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_BOTTOM = 52;
    private static final int PROGRESS_MAX = 34;
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 52;
    private static final int[] TANK_X = {26, 116};

    public OreSlopperScreen(OreSlopperMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2 - 9, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = Math.min(PROGRESS_MAX, this.menu.progressPermille() * PROGRESS_MAX / 1_000);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_BOTTOM - progress,
                    176, PROGRESS_MAX - progress, 34, progress);
        }

        int power = (int) Math.min(POWER_HEIGHT, (long) POWER_HEIGHT * this.menu.power() / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_SOURCE_Y + POWER_HEIGHT - power, 16, power);
        }

        if (this.menu.power() >= this.menu.consumption()) {
            graphics.blit(TEXTURE, this.leftPos + 12, this.topPos + 4, 202, 34, 9, 12);
        }

        for (int tank = 0; tank < 2; tank++) this.drawTank(graphics, tank, TANK_X[tank]);
    }

    private void drawTank(GuiGraphics graphics, int tank, int x) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId(tank)),
                this.menu.tankFill(tank), OreSlopperEntity.TANK_CAPACITY,
                this.leftPos + x, this.topPos + TANK_Y, 16, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        boolean tooltip = false;
        for (int tank = 0; tank < 2 && !tooltip; tank++) {
            if (this.isHovering(TANK_X[tank], TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                        Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
                tooltip = true;
            }
        }
        if (!tooltip && this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
