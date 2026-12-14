package com.hbm.port.machine.deuterium;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIBarrel} for the big tank: the original 176 x 166 texture, the mode button at
 * (151, 34) and the 34 x 52 gauge at (71, 17). The gauge is a colour fill rather than the 1.7.10
 * fluid atlas, like the other ported barrel screens.
 */
public class BigAssTankScreen extends AbstractContainerScreen<BigAssTankMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_barrel.png");

    public BigAssTankScreen(BigAssTankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int mode = Math.max(0, Math.min(BigAssTankEntity.MODES - 1, this.menu.mode()));
        graphics.blit(TEXTURE, this.leftPos + 151, this.topPos + 34, 176, mode * 18, 18, 18);

        int capacity = Math.max(1, this.menu.capacity());
        int height = Math.round(Math.max(0, Math.min(capacity, this.menu.fill())) * 52F / capacity);
        if (height > 0) graphics.fill(this.leftPos + 71, this.topPos + 69 - height, this.leftPos + 105, this.topPos + 69, 0xFF000000 | this.menu.color());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(71, 17, 34, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.fluidId()).getName()),
                    Component.literal(this.menu.fill() + "/" + this.menu.capacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= this.leftPos + 151 && mouseX < this.leftPos + 169
                && mouseY >= this.topPos + 34 && mouseY < this.topPos + 52) {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
