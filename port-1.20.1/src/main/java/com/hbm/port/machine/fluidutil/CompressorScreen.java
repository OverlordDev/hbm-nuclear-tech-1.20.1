package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUICompressor}: 176 x 204
 * {@code textures/gui/processing/gui_compressor.png}. The two 16 x 52 tank gauges are at (17, 18)
 * and (107, 18), the energy gauge at (152, 18), the five pressure buttons at
 * {@code (43 + pressure * 11, 46)}, the ready lamp at (156, 4), the progress bar at (42, 26) with
 * a 55 px span, and the pressure rail at {@code (43 + pressure * 11, 46)}.
 *
 * <p>The pressure buttons send the original {@code compression} value through the menu button
 * channel instead of the 1.7.10 {@code NBTControlPacket}.</p>
 */
public class CompressorScreen extends AbstractContainerScreen<CompressorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_compressor.png");
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;
    private static final int TANK_TOP = 18;
    private static final int TANK_BOTTOM = 70;

    public CompressorScreen(CompressorMenu menu, Inventory inventory, Component title) {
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

        if (this.menu.power() >= this.menu.powerRequirement()) {
            graphics.blit(TEXTURE, this.leftPos + 156, this.topPos + 4, 176, 52, 9, 12);
        }

        graphics.blit(TEXTURE, this.leftPos + 43 + this.menu.tankPressure(0) * 11, this.topPos + 46,
                193, 18, 8, 124);

        int progress = this.menu.progress() * 55 / this.menu.processTime();
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + 42, this.topPos + 26, 192, 0, progress, 17);

        long power = this.menu.power();
        int energy = (int) Math.min(52L, power * 52L / Math.max(1L, this.menu.maxPower()));
        if (energy > 0) graphics.blit(TEXTURE, this.leftPos + 152, this.topPos + 70 - energy, 176, 52 - energy, 16, energy);

        this.drawTank(graphics, 17, this.menu.tankFill(0), this.menu.tankTypeId(0));
        this.drawTank(graphics, 107, this.menu.tankFill(1), this.menu.tankTypeId(1));
    }

    /** The original {@code renderTank}: a bottom-up coloured column. */
    private void drawTank(GuiGraphics graphics, int x, int fill, int typeId) {
        int height = fill * TANK_HEIGHT / Math.max(1, this.menu.tankCapacity());
        if (height <= 0) return;
        int color = 0xFF000000 | HbmFluids.fromId(typeId).getColor();
        int top = this.topPos + TANK_BOTTOM - height;
        graphics.fill(this.leftPos + x, top, this.leftPos + x + TANK_WIDTH, this.topPos + TANK_BOTTOM, color);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int j = 0; j < 5; j++) {
                if (this.isHovering(43 + j * 11, 46, 8, 14, mouseX, mouseY)) {
                    return this.clickButton(j);
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickButton(int id) {
        if (this.minecraft == null || this.minecraft.gameMode == null) return false;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(17, TANK_TOP, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, mouseX, mouseY, 0);
        } else if (this.isHovering(107, TANK_TOP, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, mouseX, mouseY, 1);
        } else if (this.isHovering(152, TANK_TOP, 16, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE")), mouseX, mouseY);
        } else {
            for (int j = 0; j < 5; j++) {
                if (this.isHovering(43 + j * 11, 46, 8, 14, mouseX, mouseY)) {
                    graphics.renderComponentTooltip(this.font,
                            List.of(Component.literal(j + " PU -> " + (j + 1) + " PU")), mouseX, mouseY);
                    break;
                }
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int mouseX, int mouseY, int index) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(index)).getName() + " (" + this.menu.tankPressure(index) + " PU)"),
                Component.literal(this.menu.tankFill(index) + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
    }
}
