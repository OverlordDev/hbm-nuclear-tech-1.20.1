package com.hbm.port.machine.storage;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIMachineFluidTank}: the 176 x 166 {@code gui_tank.png} layout, the 34 x 52
 * level gauge at (71, 17) and the single 18 x 18 mode button at (151, 34), whose sprite is
 * selected from the texture's x = 176 column by the current mode.
 *
 * <p>The original draws the fluid texture atlas and the hazard label of the fluid; the port uses
 * a flat tint fill and puts the fluid name under the gauge and in the hover tooltip. All values
 * come from the split {@code ContainerData} words, so the 256,000 mB range is exact.</p>
 */
public class MachineFluidTankScreen extends AbstractContainerScreen<MachineFluidTankMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_tank.png");
    private static final int GAUGE_X = 71;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_WIDTH = 34;
    private static final int GAUGE_HEIGHT = 52;

    public MachineFluidTankScreen(MachineFluidTankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);

        String name = HbmFluids.fromId(this.menu.fluidId()).getName();
        String label = this.font.plainSubstrByWidth(name, GAUGE_WIDTH);
        graphics.drawString(this.font, label, this.imageWidth / 2 - this.font.width(label) / 2, 73, 0x404040, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int mode = Math.max(0, Math.min(MachineFluidTankEntity.MODES - 1, this.menu.mode()));
        graphics.blit(TEXTURE, this.leftPos + 151, this.topPos + 34, 176, mode * 18, 18, 18);

        int capacity = Math.max(1, this.menu.capacity());
        int height = Math.round(Math.max(0, Math.min(capacity, this.menu.fill())) * (float) GAUGE_HEIGHT / capacity);
        if (height > 0) {
            int top = this.topPos + GAUGE_Y + GAUGE_HEIGHT - height;
            graphics.fill(this.leftPos + GAUGE_X, top, this.leftPos + GAUGE_X + GAUGE_WIDTH, this.topPos + GAUGE_Y + GAUGE_HEIGHT, 0xFF000000 | this.menu.color());
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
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
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                        (this.menu.mode() + 1) % MachineFluidTankEntity.MODES);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
