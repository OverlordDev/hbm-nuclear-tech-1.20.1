package com.hbm.port.machine.autosawicf;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIICFPress}: the 176 x 179 {@code gui_icf_press.png}, the
 * 4 x 52 muon gauge at (28, 18..70) and the two 16 x 52 deuterium/tritium gauges at (44, 18) and
 * (152, 18). The original renders the fluid atlas; the port fills the gauges with the fluid colour
 * and shows the fill and type as a tooltip. The two slot hints of {@code drawScreen} are kept.
 */
public class IcfPressScreen extends AbstractContainerScreen<IcfPressMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_icf_press.png");
    private static final int TANK_Y = 18;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;
    private static final int LEFT_TANK_X = 44;
    private static final int RIGHT_TANK_X = 152;
    private static final int MUON_X = 28;
    private static final int MUON_Y = 70;
    private static final int MUON_WIDTH = 4;
    private static final int MUON_HEIGHT = 52;

    public IcfPressScreen(IcfPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 179;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int height = this.menu.muon() * MUON_HEIGHT / Math.max(1, this.menu.maxMuon());
        if (height > 0) {
            graphics.blit(TEXTURE, this.leftPos + MUON_X, this.topPos + MUON_Y - height,
                    176, MUON_HEIGHT - height, MUON_WIDTH, height);
        }

        drawGauge(graphics, LEFT_TANK_X, this.menu.tankFill(0), this.menu.tankType(0));
        drawGauge(graphics, RIGHT_TANK_X, this.menu.tankFill(1), this.menu.tankType(1));
    }

    private void drawGauge(GuiGraphics graphics, int x, int fill, int typeId) {
        int height = Math.min(TANK_HEIGHT, Math.max(0, fill * TANK_HEIGHT / Math.max(1, this.menu.tankCapacity())));
        if (height <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + TANK_Y + TANK_HEIGHT - height,
                this.leftPos + x + TANK_WIDTH, this.topPos + TANK_Y + TANK_HEIGHT, 0xFF000000 | (fluid.getColor() & 0xFFFFFF));
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(MUON_X, TANK_Y, MUON_WIDTH, MUON_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.muon() + "/" + this.menu.maxMuon() + " muons")), mouseX, mouseY);
        } else if (this.isHovering(LEFT_TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            renderTankTooltip(graphics, 0, mouseX, mouseY);
        } else if (this.isHovering(RIGHT_TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            renderTankTooltip(graphics, 1, mouseX, mouseY);
        } else if (this.isHovering(62, 54, 16, 16, mouseX, mouseY) && this.menu.getSlot(4).getItem().isEmpty()) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Item input: Top/Bottom")), mouseX, mouseY);
        } else if (this.isHovering(134, 54, 16, 16, mouseX, mouseY) && this.menu.getSlot(5).getItem().isEmpty()) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Item input: Sides")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderTankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.translatable(HbmFluids.fromId(this.menu.tankType(tank)).getUnlocalizedName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
    }
}
