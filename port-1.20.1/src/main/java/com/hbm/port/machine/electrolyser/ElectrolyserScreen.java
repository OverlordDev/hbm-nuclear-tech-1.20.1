package com.hbm.port.machine.electrolyser;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIElectrolyserFluid}: 210 x 204
 * {@code textures/gui/processing/gui_electrolyser_fluid.png}, the water gauge at (42, 18) 16 x 52,
 * the hydrogen and oxygen gauges at (96, 18) and (116, 18), the 20,000,000 HE bar at (186, 18)
 * 16 x 89 and the 41 px progress arrow at (62, 26).
 *
 * <p>Like the other ported machine screens, the tanks are filled with the fluid colour instead of
 * the original fluid atlas, and the original power/progress sprites are blitted from the right
 * edge of the same texture.</p>
 */
public class ElectrolyserScreen extends AbstractContainerScreen<ElectrolyserMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_electrolyser_fluid.png");
    private static final int[] TANK_X = {42, 96, 116};
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 52;
    private static final int POWER_X = 186;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 89;
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 26;
    private static final int PROGRESS_HEIGHT = 41;

    public ElectrolyserScreen(ElectrolyserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 210;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - 16 - this.font.width(this.title) / 2, 7, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int powerBar = (int) Math.min(POWER_HEIGHT, this.menu.power() * POWER_HEIGHT / ElectrolyserEntity.MAX_POWER);
        if (powerBar > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - powerBar,
                    210, POWER_HEIGHT - powerBar, 16, powerBar);
        }
        if (this.menu.powerOk()) {
            graphics.blit(TEXTURE, this.leftPos + 190, this.topPos + 4, 226, 40, 9, 12);
        }

        int progress = Math.min(PROGRESS_HEIGHT, this.menu.progressFluid() * PROGRESS_HEIGHT / this.menu.processFluidTime());
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 226, 0, 12, progress);
        }

        for (int i = 0; i < TANK_X.length; i++) {
            drawTank(graphics, TANK_X[i], TANK_Y, TANK_HEIGHT, this.menu.tankFill(i), this.menu.tankTypeId(i));
        }
    }

    private void drawTank(GuiGraphics graphics, int x, int y, int height, int fill, int typeId) {
        int bar = (int) Math.min(height, Math.max(0L, (long) fill * height / ElectrolyserEntity.TANK_CAPACITY));
        if (bar <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y + height - bar, this.leftPos + x + 16, this.topPos + y + height,
                0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        for (int i = 0; i < TANK_X.length; i++) {
            if (this.isHovering(TANK_X[i], TANK_Y - 1, 16, TANK_HEIGHT, mouseX, mouseY)) {
                this.tankTooltip(graphics, i, mouseX, mouseY);
                break;
            }
        }
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + ElectrolyserEntity.MAX_POWER + " HE"),
                    Component.literal(this.menu.usageFluid() + " HE/t")), mouseX, mouseY);
        }
        if (this.isHovering(PROGRESS_X, PROGRESS_Y, 12, PROGRESS_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.progressFluid() + "/" + this.menu.processFluidTime() + " ticks")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
