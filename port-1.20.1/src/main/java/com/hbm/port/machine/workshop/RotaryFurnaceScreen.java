package com.hbm.port.machine.workshop;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineRotaryFurnace}: 176 x 186
 * {@code textures/gui/processing/gui_rotary_furnace.png}, the 33 x 10 progress bar at (63, 30),
 * the 14 x 14 burn bar at (26, 55..69), the 16 x 52 molten output gauge at (98, 18), the 52 x 16
 * input tank at (8, 52) and the two 16 x 52 steam tanks at (134, 18) and (152, 18). The output
 * gauge uses the original {@code moltenColor} tint.
 */
public class RotaryFurnaceScreen extends AbstractContainerScreen<RotaryFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_rotary_furnace.png");
    private static final int PROGRESS_X = 63;
    private static final int PROGRESS_Y = 30;
    private static final int PROGRESS_WIDTH = 33;
    private static final int PROGRESS_HEIGHT = 10;
    private static final int BURN_X = 26;
    private static final int BURN_BOTTOM = 69;
    private static final int BURN_WIDTH = 14;
    private static final int BURN_HEIGHT = 14;
    private static final int OUTPUT_X = 98;
    private static final int OUTPUT_Y = 18;
    private static final int OUTPUT_WIDTH = 16;
    private static final int OUTPUT_HEIGHT = 52;
    private static final int INPUT_X = 8;
    private static final int INPUT_Y = 36;
    private static final int INPUT_WIDTH = 52;
    private static final int INPUT_HEIGHT = 16;
    private static final int STEAM_X = 134;
    private static final int STEAM_Y = 18;
    private static final int SPENT_X = 152;
    private static final int TANK_WIDTH = 16;

    public RotaryFurnaceScreen(RotaryFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 61 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = Math.min(PROGRESS_WIDTH, this.menu.progressPermille() * PROGRESS_WIDTH / 1_000);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 176, 0, progress, PROGRESS_HEIGHT);
        }

        if (this.menu.maxBurnTime() > 0) {
            int burn = this.menu.burnTime() * BURN_HEIGHT / this.menu.maxBurnTime();
            if (burn > 0) {
                graphics.blit(TEXTURE, this.leftPos + BURN_X, this.topPos + BURN_BOTTOM - burn, 176, BURN_HEIGHT - burn,
                        BURN_WIDTH, burn);
            }
        }

        RotaryMaterial material = this.menu.outputMaterial();
        if (material != null && this.menu.outputAmount() > 0) {
            int amount = Math.min(OUTPUT_HEIGHT, this.menu.outputAmount() * OUTPUT_HEIGHT / this.menu.maxOutput());
            if (amount > 0) {
                graphics.fill(this.leftPos + OUTPUT_X, this.topPos + OUTPUT_Y + OUTPUT_HEIGHT - amount,
                        this.leftPos + OUTPUT_X + OUTPUT_WIDTH, this.topPos + OUTPUT_Y + OUTPUT_HEIGHT,
                        0xC0000000 | material.moltenColor());
            }
        }

        drawHorizontalTank(graphics, INPUT_X, INPUT_Y, INPUT_WIDTH, INPUT_HEIGHT, this.menu.inputFill(), this.menu.inputCapacity(), this.menu.inputTypeId());
        drawVerticalTank(graphics, STEAM_X, this.menu.steamFill(), this.menu.steamCapacity(), HbmFluids.STEAM);
        drawVerticalTank(graphics, SPENT_X, this.menu.spentFill(), this.menu.spentCapacity(), HbmFluids.SPENTSTEAM);
    }

    private void drawHorizontalTank(GuiGraphics graphics, int x, int y, int width, int height, int fill, int capacity, int typeId) {
        int filled = (int) Math.min(width, (long) width * fill / capacity);
        if (filled <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + filled, this.topPos + y + height,
                0xFF000000 | fluid.getColor());
    }

    private void drawVerticalTank(GuiGraphics graphics, int x, int fill, int capacity, HbmFluid fluid) {
        int filled = (int) Math.min(52, (long) 52 * fill / capacity);
        if (filled <= 0) return;
        graphics.fill(this.leftPos + x, this.topPos + 18 + 52 - filled, this.leftPos + x + TANK_WIDTH,
                this.topPos + 18 + 52, 0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(OUTPUT_X, OUTPUT_Y, OUTPUT_WIDTH, OUTPUT_HEIGHT, mouseX, mouseY)) {
            RotaryMaterial material = this.menu.outputMaterial();
            if (material == null) {
                graphics.renderComponentTooltip(this.font, java.util.List.of(
                        Component.literal("Empty").withStyle(ChatFormatting.RED)), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, java.util.List.of(
                        Component.literal(material.displayName() + ": " + RotaryMaterial.format(this.menu.outputAmount()))
                                .withStyle(ChatFormatting.YELLOW),
                        Component.literal(this.menu.outputAmount() + "/" + this.menu.maxOutput() + " units")
                                .withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            }
        } else if (this.isHovering(INPUT_X, INPUT_Y, INPUT_WIDTH, INPUT_HEIGHT, mouseX, mouseY)) {
            HbmFluid fluid = HbmFluids.fromId(this.menu.inputTypeId());
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal(fluid.getName()),
                    Component.literal(this.menu.inputFill() + "/" + this.menu.inputCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(STEAM_X, STEAM_Y, TANK_WIDTH, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal("Steam"),
                    Component.literal(this.menu.steamFill() + "/" + this.menu.steamCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(SPENT_X, STEAM_Y, TANK_WIDTH, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal("Spent Steam"),
                    Component.literal(this.menu.spentFill() + "/" + this.menu.spentCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_WIDTH, PROGRESS_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal(this.menu.progressPermille() + "/1000").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
