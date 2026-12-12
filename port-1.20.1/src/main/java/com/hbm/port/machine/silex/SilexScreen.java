package com.hbm.port.machine.silex;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.fel.FelWavelength;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUISILEX}: 176 x 222
 * {@code textures/gui/processing/gui_silex.png}. The 52 x 7 tank gauge at (8, 42), the 69 x 43
 * progress bar at (45, 82), the 16 x 52 input-buffer column at (26, 72) and the void button at
 * (10, 92) keep the original coordinates.
 *
 * <p>The original animated sine wave of the current wavelength is not reproduced; the wavelength
 * name is still drawn at the original position. Tank and buffer bars are colour fills because the
 * port's tanks are colour based, like the other ported machine screens.</p>
 */
public class SilexScreen extends AbstractContainerScreen<SilexMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_silex.png");
    private static final int TANK_X = 8;
    private static final int TANK_Y = 42;
    private static final int TANK_WIDTH = 52;
    private static final int PROGRESS_X = 45;
    private static final int PROGRESS_Y = 82;
    private static final int PROGRESS_WIDTH = 69;
    private static final int PROGRESS_HEIGHT = 43;
    private static final int BUFFER_X = 26;
    private static final int BUFFER_BOTTOM = 124;
    private static final int BUFFER_HEIGHT = 52;
    private static final int VOID_X = 10;
    private static final int VOID_Y = 92;

    public SilexScreen(SilexMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2 - 54, 8, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);

        int ordinal = this.menu.modeOrdinal();
        if (ordinal > 0) {
            FelWavelength mode = FelWavelength.values()[Math.floorMod(ordinal, FelWavelength.values().length)];
            Component name = mode.displayName();
            graphics.drawString(this.font, name, 100 + (32 - this.font.width(name) / 2), 16, mode.guiColor, false);
        }
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        HbmFluid fluid = this.menu.tankType();
        int tankFill = this.menu.tankFill() * TANK_WIDTH / Math.max(this.menu.tankCapacity(), 1);
        if (tankFill > 0) {
            graphics.fill(this.leftPos + TANK_X, this.topPos + TANK_Y,
                    this.leftPos + TANK_X + tankFill, this.topPos + TANK_Y + 7, 0xFF000000 | fluid.getColor());
        }

        int progress = this.menu.progress() * PROGRESS_WIDTH / Math.max(this.menu.maxProgress(), 1);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 176, 0, progress, PROGRESS_HEIGHT);
        }

        int buffer = this.menu.currentFill() * BUFFER_HEIGHT / Math.max(this.menu.currentCapacity(), 1);
        if (buffer > 0) {
            int color = this.menu.currentKind() == 2
                    ? 0xFF000000 | com.hbm.port.api.fluid.HbmFluids.fromId(this.menu.currentId()).getColor()
                    : 0xFFB0B0B0;
            graphics.fill(this.leftPos + BUFFER_X, this.topPos + BUFFER_BOTTOM - buffer,
                    this.leftPos + BUFFER_X + 16, this.topPos + BUFFER_BOTTOM, color);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, 7, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable(this.menu.tankType().getUnlocalizedName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(BUFFER_X, BUFFER_BOTTOM - BUFFER_HEIGHT, 16, BUFFER_HEIGHT, mouseX, mouseY)) {
            Component name = this.menu.currentName();
            if (name != null) {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.literal(this.menu.currentFill() + "/" + this.menu.currentCapacity() + "mB"),
                        name), mouseX, mouseY);
            }
        } else if (this.isHovering(VOID_X, VOID_Y, 12, 12, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal("Void contents"), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.minecraft != null && this.minecraft.gameMode != null
                && this.isHovering(VOID_X, VOID_Y, 12, 12, mouseX, mouseY)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.get(), 1F, 1F);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
