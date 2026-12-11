package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.awt.Color;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineRefinery}: 182 x 240
 * {@code textures/gui/processing/gui_refinery.png}, the 64,000 mB input gauge at (12, 17) 16 x 70,
 * the four 24,000 mB fraction gauges at (64, 35)/(82, 35)/(100, 35)/(118, 35) 16 x 52, the energy
 * bar at (158, 18) 16 x 88 and the four pipe overlays at (30, 30)/(30, 26)/(30, 22)/(30, 18).
 *
 * <p>The original renders the fluid texture atlas inside the gauges; the port fills them with the
 * tank's fluid colour, like the other ported machine screens. The pipes are the original sprites,
 * tinted with the colour of the fraction that runs through them, or untinted when the input is
 * empty (the original's {@code recipe == null} branch).</p>
 */
public class RefineryScreen extends AbstractContainerScreen<RefineryMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_refinery.png");
    private static final int INPUT_X = 12;
    private static final int INPUT_Y = 18;
    private static final int INPUT_HEIGHT = 70;
    private static final int OUTPUT_Y = 36;
    private static final int OUTPUT_HEIGHT = 52;
    private static final int POWER_X = 158;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 88;
    private static final int[] OUTPUT_X = {64, 82, 100, 118};

    public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 182;
        this.imageHeight = 240;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 91 - 18 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 11, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) this.menu.power();
        if (energy > 0) {
            int bar = Math.min(POWER_HEIGHT, energy * POWER_HEIGHT / (int) RefineryEntity.MAX_POWER);
            if (bar > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - bar,
                    182, POWER_HEIGHT - bar, 16, bar);
        }

        this.drawPipes(graphics);

        drawTank(graphics, INPUT_X, INPUT_Y, INPUT_HEIGHT, this.menu.tankFill(0), this.menu.tankCapacity(0), this.menu.tankTypeId(0));
        for (int i = 0; i < OUTPUT_X.length; i++) {
            drawTank(graphics, OUTPUT_X[i], OUTPUT_Y, OUTPUT_HEIGHT, this.menu.tankFill(i + 1), this.menu.tankCapacity(i + 1),
                    this.menu.tankTypeId(i + 1));
        }
    }

    /** The four decorative pipes from the original {@code drawGuiContainerBackgroundLayer}. */
    private void drawPipes(GuiGraphics graphics) {
        int[][] pipes = {{30, 30, 0, 248, 43, 4}, {30, 26, 0, 240, 61, 8}, {30, 22, 61, 240, 79, 12}, {30, 18, 140, 240, 97, 16}};
        boolean tint = this.menu.tankTypeId(0) != HbmFluids.NONE.getId();
        for (int i = 0; i < pipes.length; i++) {
            if (tint) {
                Color color = new Color(HbmFluids.fromId(this.menu.tankTypeId(i + 1)).getColor());
                graphics.setColor(color.getRed() / 255F, color.getGreen() / 255F, color.getBlue() / 255F, 1F);
            }
            graphics.blit(TEXTURE, this.leftPos + pipes[i][0], this.topPos + pipes[i][1], pipes[i][2], pipes[i][3], pipes[i][4], pipes[i][5]);
        }
        graphics.setColor(1F, 1F, 1F, 1F);
    }

    private void drawTank(GuiGraphics graphics, int x, int y, int height, int fill, int capacity, int typeId) {
        int bar = (int) Math.min(height, Math.max(0L, (long) fill * height / Math.max(1, capacity)));
        if (bar <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y + height - bar, this.leftPos + x + 16, this.topPos + y + height,
                0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(INPUT_X, INPUT_Y - 1, 16, INPUT_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 0, mouseX, mouseY);
        } else {
            for (int i = 0; i < OUTPUT_X.length; i++) {
                if (this.isHovering(OUTPUT_X[i], OUTPUT_Y - 1, 16, OUTPUT_HEIGHT, mouseX, mouseY)) {
                    this.tankTooltip(graphics, i + 1, mouseX, mouseY);
                    break;
                }
            }
        }
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + RefineryEntity.MAX_POWER + " HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
