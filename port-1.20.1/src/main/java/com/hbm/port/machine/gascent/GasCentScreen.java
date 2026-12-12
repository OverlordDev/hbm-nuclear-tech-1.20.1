package com.hbm.port.machine.gascent;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.gascent.GasCentrifugeRecipes.PseudoFluidType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineGasCent}: 206 x 204
 * {@code textures/gui/processing/gui_centrifuge_gas.png}. The 2 x 2 output grid, the battery,
 * identifier and upgrade slots keep the original coordinates; the gauges are the two 6 x 52 input
 * pseudo columns at x 16/32, the two output columns at x 138/154, the 16 x 52 power bar at
 * (182, 17) and the 36 x 13 progress bar at (70, 35). The two info panels at the left edge keep
 * their original boxes and the {@code desc.gui.gasCent.*} texts split on {@code $}.
 *
 * <p>The original fills all four pseudo columns with the <em>UF6 tank's</em> fluid texture; with
 * the port's colour-based tanks the same source is used, so the columns are tinted by the real
 * tank type. The high-speed name colouring of the original tooltips is reproduced, including its
 * inverted condition: a high-speed input is dark red while the machine runs at the normal 150
 * ticks and gold once the upgrade brings it to 80.</p>
 */
public class GasCentScreen extends AbstractContainerScreen<GasCentMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_centrifuge_gas.png");
    private static final int TANK_WIDTH = 6;
    private static final int TANK_HEIGHT = 52;
    private static final int POWER_X = 182;
    private static final int POWER_Y = 17;
    private static final int INFO_X = -12;

    public GasCentScreen(GasCentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 206;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        long power = this.menu.power();
        if (power > 0) {
            int height = (int) (power * TANK_HEIGHT / GasCentEntity.MAX_POWER);
            if (height > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 69 - height, 206, TANK_HEIGHT - height, 16, height);
        }

        int progress = this.menu.progress();
        if (progress > 0) {
            int width = progress * 36 / this.menu.maxProgress();
            if (width > 0) graphics.blit(TEXTURE, this.leftPos + 70, this.topPos + 35, 206, 52, width, 13);
        }

        HbmFluid tint = HbmFluids.fromId(this.menu.tankTypeId());
        int color = 0xFF000000 | tint.getColor();
        this.drawTank(graphics, 16, 16, this.menu.inputFill(), this.menu.inputCapacity(), color);
        this.drawTank(graphics, 32, 16, this.menu.inputFill(), this.menu.inputCapacity(), color);
        this.drawTank(graphics, 138, 16, this.menu.outputFill(), this.menu.outputCapacity(), color);
        this.drawTank(graphics, 154, 16, this.menu.outputFill(), this.menu.outputCapacity(), color);

        this.drawInfoIcon(graphics, 16);
        this.drawInfoIcon(graphics, 32);
    }

    /** The original {@code renderTank}: bottom-up fill inside a 6 x 52 column. */
    private void drawTank(GuiGraphics graphics, int x, int y, int fill, int capacity, int color) {
        int height = fill * TANK_HEIGHT / Math.max(1, capacity);
        if (height <= 0) return;
        int top = this.topPos + y + TANK_HEIGHT - height;
        graphics.fill(this.leftPos + x, top, this.leftPos + x + TANK_WIDTH, top + height, color);
    }

    private void drawInfoIcon(GuiGraphics graphics, int y) {
        int x = this.leftPos + INFO_X;
        int top = this.topPos + y;
        graphics.fill(x, top, x + 16, top + 16, 0xAA000000 | 0x3AA0C8);
        graphics.drawString(this.font, "i", x + 6, top + 4, 0xFFFFFFFF, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(15, 15, 24, 55, mouseX, mouseY)) {
            this.pseudoTooltip(graphics, mouseX, mouseY, this.menu.inputType(), this.menu.inputFill(), this.menu.inputCapacity(), true);
        } else if (this.isHovering(137, 15, 25, 55, mouseX, mouseY)) {
            this.pseudoTooltip(graphics, mouseX, mouseY, this.menu.outputType(), this.menu.outputFill(), this.menu.outputCapacity(), false);
        } else if (this.isHovering(POWER_X, POWER_Y, 16, 52, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(shortNumber(this.menu.power()) + "/"
                    + shortNumber(this.menu.maxPower()) + "HE"), mouseX, mouseY);
        } else if (this.isHovering(INFO_X, 16, 16, 16, mouseX, mouseY)) {
            this.infoTooltip(graphics, mouseX, mouseY, "desc.gui.gasCent.enrichment");
        } else if (this.isHovering(INFO_X, 32, 16, 16, mouseX, mouseY)) {
            this.infoTooltip(graphics, mouseX, mouseY, "desc.gui.gasCent.output");
        }

        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void pseudoTooltip(GuiGraphics graphics, int mouseX, int mouseY, PseudoFluidType type, int fill, int capacity, boolean input) {
        Component name = type.getDisplayName();
        if (type.getIfHighSpeed()) {
            boolean upgraded = this.menu.processingSpeed() > GasCentEntity.PROCESSING_SPEED_UPGRADED;
            name = name.copy().withStyle(input && !upgraded ? ChatFormatting.DARK_RED : ChatFormatting.GOLD);
        }
        graphics.renderComponentTooltip(this.font, List.of(name, Component.literal(fill + " / " + capacity + " mB")), mouseX, mouseY);
    }

    private void infoTooltip(GuiGraphics graphics, int mouseX, int mouseY, String key) {
        List<Component> lines = new ArrayList<>();
        for (String line : Component.translatable(key).getString().split("\\$")) lines.add(Component.literal(line));
        graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    /** BobMathUtil.getShortNumber, used by the original electricity tooltip. */
    private static String shortNumber(long value) {
        double result;
        String suffix;
        long absolute = Math.abs(value);
        if (absolute >= 1.0E18D) { result = value / 1.0E18D; suffix = "E"; }
        else if (absolute >= 1.0E15D) { result = value / 1.0E15D; suffix = "P"; }
        else if (absolute >= 1.0E12D) { result = value / 1.0E12D; suffix = "T"; }
        else if (absolute >= 1.0E9D) { result = value / 1.0E9D; suffix = "G"; }
        else if (absolute >= 1.0E6D) { result = value / 1.0E6D; suffix = "M"; }
        else if (absolute >= 1.0E3D) { result = value / 1.0E3D; suffix = "k"; }
        else return Long.toString(value);
        result = result <= -100.0D ? Math.round(result * 10.0D) / 10.0D : Math.round(result * 100.0D) / 100.0D;
        return result + suffix;
    }
}
