package com.hbm.port.machine.icf;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.battery.BatteryFormat;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIICF}: the 248 x 222
 * {@code textures/gui/reactors/gui_icf.png} screen of the reactor.
 *
 * <p>The original draws the top 248 x 114 and the inventory area 176 x 108 at (36, 122). The three
 * tanks are the 16 x 70 columns at x 44, 188 and 224, the laser bar is the 16 x 70 sprite at
 * x 8 and the heat is the smooth gauge at (196, 98). The bar and gauge are redrawn from the same
 * texture and the fluid colours, without any TESR requirement.</p>
 */
public class IcfScreen extends AbstractContainerScreen<IcfMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_icf.png");
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 70;
    private static final int[] TANK_X = {44, 188, 224};

    public IcfScreen(IcfMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 222;
        this.inventoryLabelY = 129;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 44, 129, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, 248, 114);
        graphics.blit(TEXTURE, this.leftPos + 36, this.topPos + 122, 36, 122, 176, 108);

        for (int i = 0; i < 3; i++) this.drawTank(graphics, i);

        if (this.menu.maxLaser() > 0) {
            int height = (int) (this.menu.laser() * TANK_HEIGHT / this.menu.maxLaser());
            height = Math.max(0, Math.min(TANK_HEIGHT, height));
            if (height > 0) {
                graphics.blit(TEXTURE, this.leftPos + 8, this.topPos + 88 - height, 212, 192 - height, 16, height);
            }
        }

        this.drawGauge(graphics);
    }

    private void drawTank(GuiGraphics graphics, int index) {
        int fill = this.menu.tankFill(index);
        int capacity = this.menu.tankCapacity(index);
        if (fill <= 0) return;
        int height = Math.max(1, (int) Math.min(TANK_HEIGHT, (long) fill * TANK_HEIGHT / Math.max(1, capacity)));
        HbmFluid fluid = HbmFluids.fromId(this.menu.tankType(index));
        int color = 0xFF000000 | fluid.getColor();
        graphics.fill(this.leftPos + TANK_X[index], this.topPos + TANK_Y + TANK_HEIGHT - height,
                this.leftPos + TANK_X[index] + 16, this.topPos + TANK_Y + TANK_HEIGHT, color);
    }

    /** {@code GUIElements.drawSmoothGauge(guiLeft + 196, guiTop + 98, ..., 5, 2, 1, 0xFF00AF)}. */
    private void drawGauge(GuiGraphics graphics) {
        double ratio = Math.max(0D, Math.min(1D, (double) this.menu.heat() / (double) IcfReactorEntity.MAX_HEAT));
        int centerX = 196;
        int centerY = 98;
        double angle = Math.toRadians(-ratio * 270D - 45D);
        for (int step = 1; step <= 5; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 1, this.topPos + y + 1, 0xFF00FFAF);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        for (int i = 0; i < 3; i++) {
            if (this.isHovering(TANK_X[i], TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
                HbmFluid fluid = HbmFluids.fromId(this.menu.tankType(i));
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.translatable(fluid.getUnlocalizedName()),
                        Component.literal(this.menu.tankFill(i) + "/" + this.menu.tankCapacity(i) + " mB")), mouseX, mouseY);
                break;
            }
        }

        if (this.isHovering(8, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            String text = this.menu.maxLaser() <= 0 ? "OFFLINE"
                    : BatteryFormat.shortNumber(this.menu.laser()) + "TU/t - "
                            + (this.menu.laser() * 1000L / this.menu.maxLaser()) / 10D + "%";
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(text)), mouseX, mouseY);
        } else if (this.isHovering(187, 89, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    BatteryFormat.shortNumber(this.menu.heat()) + " / "
                            + BatteryFormat.shortNumber(IcfReactorEntity.MAX_HEAT) + "TU")), mouseX, mouseY);
        } else if (this.isHovering(44, 90, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Fluid identifier")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
