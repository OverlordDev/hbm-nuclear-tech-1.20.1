package com.hbm.port.machine.reactorlegacy;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineReactorBreeding}: 176 x 166
 * {@code textures/gui/processing/gui_breeder.png}, the 70 x 20 progress bar at (53, 32), the flux
 * counter centred on (88, 21) in the original green, and the three-line information panel at the
 * left edge.
 */
public class BreedingReactorScreen extends AbstractContainerScreen<BreedingReactorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_breeder.png");
    /** The original {@code drawCustomInfoStat} strings, including its "recieve" spelling. */
    private static final List<Component> INFO = List.of(
            Component.literal("The reactor has to recieve"),
            Component.literal("neutron flux from adjacent"),
            Component.literal("research reactors to breed."));

    public BreedingReactorScreen(BreedingReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        String flux = Integer.toString(this.menu.flux());
        graphics.drawString(this.font, flux, 88 - this.font.width(flux) / 2, 21, 0x08FF00, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        graphics.blit(TEXTURE, this.leftPos + 53, this.topPos + 32, 176, 0, this.menu.progressScaled(70), 20);
        this.drawInfoIcon(graphics);
    }

    private void drawInfoIcon(GuiGraphics graphics) {
        int x = this.leftPos - 16;
        int y = this.topPos + 16;
        graphics.fill(x, y, x + 16, y + 16, 0xFF3A6E9E);
        graphics.drawString(this.font, "i", x + 6, y + 4, 0xFFFFFFFF, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(-16, 16, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, INFO, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
