package com.hbm.port.machine.converters;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIFunnel}: the 176 x 168 {@code gui_funnel.png} with the
 * mode button at {@code (159, 73)} drawn from the {@code (176, mode * 10)} sprite.
 *
 * <p>A click sends {@link MachineFunnelMenu#BUTTON_CYCLE_MODE}; the hover box shows the original
 * mode wording: {@code "3x3 then 2x2"}, {@code "3x3 only"} and {@code "2x2 only"}.</p>
 */
public class MachineFunnelScreen extends AbstractContainerScreen<MachineFunnelMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_funnel.png");
    private static final int BUTTON_X = 159;
    private static final int BUTTON_Y = 73;
    private static final int BUTTON_SIZE = 10;

    public MachineFunnelScreen(MachineFunnelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        graphics.blit(TEXTURE, this.leftPos + BUTTON_X, this.topPos + BUTTON_Y,
                176, this.menu.mode() * BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Mode: " + modeName())),
                    mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private String modeName() {
        return switch (this.menu.mode()) {
            case MachineFunnelEntity.MODE_3x3 -> "3x3 only";
            case MachineFunnelEntity.MODE_2x2 -> "2x2 only";
            default -> "3x3 then 2x2";
        };
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isHovering(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE, mouseX, mouseY)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                    MachineFunnelMenu.BUTTON_CYCLE_MODE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
