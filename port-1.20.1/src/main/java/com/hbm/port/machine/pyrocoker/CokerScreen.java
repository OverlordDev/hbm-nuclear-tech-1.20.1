package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineCoker}: 176 x 204
 * {@code textures/gui/processing/gui_coker.png}, the 16,000 mB oil gauge at (35, 18) 16 x 52, the
 * 8,000 mB byproduct gauge at (125, 18) 16 x 52, the 53 x 5 progress bar at (61, 46) and the 52 x 5
 * heat bar at (61, 55). The title is centred like the original and uses its 0xC7C1A3 colour.
 *
 * <p>The original renders the fluid atlas inside the gauges; the port fills them with the tank's
 * fluid colour, like the other ported machine screens.</p>
 */
public class CokerScreen extends AbstractContainerScreen<CokerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_coker.png");
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 52;
    private static final int INPUT_X = 35;
    private static final int OUTPUT_X = 125;
    private static final int BAR_X = 61;
    private static final int PROGRESS_Y = 46;
    private static final int HEAT_Y = 55;
    private static final int BAR_WIDTH = 53;
    private static final int BAR_HEIGHT = 5;
    private static final int TITLE_COLOUR = 0xC7C1A3;

    public CokerScreen(CokerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, TITLE_COLOUR, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = this.menu.progress() * BAR_WIDTH / CokerEntity.PROCESS_TIME;
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + BAR_X, this.topPos + PROGRESS_Y, 176, 0, progress, BAR_HEIGHT);

        int heat = this.menu.heat() * TANK_HEIGHT / CokerEntity.MAX_HEAT;
        if (heat > 0) graphics.blit(TEXTURE, this.leftPos + BAR_X, this.topPos + HEAT_Y, 176, BAR_HEIGHT, heat, BAR_HEIGHT);

        drawTank(graphics, INPUT_X, this.menu.tankFill(0), this.menu.tankTypeId(0), this.menu.tankCapacity(0));
        drawTank(graphics, OUTPUT_X, this.menu.tankFill(1), this.menu.tankTypeId(1), this.menu.tankCapacity(1));
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int typeId, int capacity) {
        int bar = Math.min(TANK_HEIGHT, Math.max(0, fill * TANK_HEIGHT / Math.max(1, capacity)));
        if (bar <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + TANK_Y + TANK_HEIGHT - bar, this.leftPos + x + 16,
                this.topPos + TANK_Y + TANK_HEIGHT, 0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(INPUT_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 0, mouseX, mouseY);
        } else if (this.isHovering(OUTPUT_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 1, mouseX, mouseY);
        } else if (this.isHovering(BAR_X, PROGRESS_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", this.menu.progress()) + " / "
                            + String.format(Locale.US, "%,d", this.menu.processTime()) + "TU")), mouseX, mouseY);
        } else if (this.isHovering(BAR_X, HEAT_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", this.menu.heat()) + " / "
                            + String.format(Locale.US, "%,d", this.menu.maxHeat()) + "TU")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
