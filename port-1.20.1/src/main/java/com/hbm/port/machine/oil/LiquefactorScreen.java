package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUILiquefactor}: 176 x 204
 * {@code textures/gui/processing/gui_liquefactor.png}, the output gauge at (71, 36) 16 x 52, the
 * energy bar at (134, 18) 16 x 52, the progress arrow at (42, 17) 42 x 35 and the charge lamp at
 * (138, 4) 9 x 12.
 *
 * <p>The original renders the fluid texture atlas and the upgrade info panel; the port fills the
 * gauge with the fluid colour and omits the info panel because the upgrade manager has no GUI
 * representation in this port.</p>
 */
public class LiquefactorScreen extends AbstractContainerScreen<LiquefactorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_liquefactor.png");
    private static final int TANK_X = 71;
    private static final int TANK_Y = 36;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;
    private static final int POWER_X = 134;
    private static final int PROGRESS_WIDTH = 42;
    private static final int PROGRESS_HEIGHT = 35;

    public LiquefactorScreen(LiquefactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 0xC7C1A3, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) (this.menu.power() * TANK_HEIGHT / Math.max(1L, this.menu.maxPower()));
        if (energy > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 70 - energy, 176, TANK_HEIGHT - energy, 16, energy);
            graphics.blit(TEXTURE, this.leftPos + 138, this.topPos + 4, 176, 52, 9, 12);
        }

        int processTime = this.menu.processTime();
        int progress = processTime <= 0 ? 0 : Math.min(PROGRESS_WIDTH, this.menu.progress() * PROGRESS_WIDTH / processTime);
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + 42, this.topPos + 17, 192, 0, progress, PROGRESS_HEIGHT);

        int fill = (int) Math.min(TANK_HEIGHT, Math.max(0L, (long) this.menu.tankFill() * TANK_HEIGHT / Math.max(1, this.menu.tankCapacity())));
        if (fill > 0) {
            int color = HbmFluids.fromId(this.menu.tankTypeId()).getColor();
            graphics.fill(this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_HEIGHT - fill,
                    this.leftPos + TANK_X + TANK_WIDTH, this.topPos + TANK_Y + TANK_HEIGHT, 0xFF000000 | color);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(POWER_X, 18, 16, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
