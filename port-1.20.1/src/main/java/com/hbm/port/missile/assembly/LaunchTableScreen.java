package com.hbm.port.missile.assembly;

import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineLaunchTable}: 176 x 222, the original
 * {@code gui_launch_table.png}, the 34 x 6 power bar at 134,113, the 16 x 52 solid fuel bar at
 * 152,36..88, the two 16 x 34 tank gauges at 116/134,36..70, the three state markers at 121/139/157
 * y 23 and the three pad size buttons at 7/25/43 y 98.
 *
 * <p>Omitted, all listed in {@code merge/launchtable/NOTES.md}: the original rotated 3D missile
 * preview (the multipart renderer is not ported; the missile item icon is drawn in the same centre)
 * and the two static info panels at {@code guiLeft - 16} whose mouseover texts are hardcoded
 * English strings in the original.</p>
 */
public class LaunchTableScreen extends AbstractContainerScreen<LaunchTableMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_launch_table.png");

    public LaunchTableScreen(LaunchTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) (this.menu.power() * 34L / LaunchTableEntity.MAX_POWER);
        if (power > 0) graphics.blit(TEXTURE, this.leftPos + 134, this.topPos + 113, 176, 96, power, 6);

        int solid = this.menu.solid() * 52 / LaunchTableEntity.MAX_SOLID;
        if (solid > 0) graphics.blit(TEXTURE, this.leftPos + 152, this.topPos + 88 - solid, 176, 96 - solid, 16, solid);

        if (this.menu.missileValid()) graphics.blit(TEXTURE, this.leftPos + 25, this.topPos + 35, 176, 26, 18, 18);
        if (this.menu.designatorReady()) graphics.blit(TEXTURE, this.leftPos + 25, this.topPos + 71, 176, 26, 18, 18);

        drawState(graphics, 121, this.menu.liquidState());
        drawState(graphics, 139, this.menu.oxidizerState());
        drawState(graphics, 157, this.menu.solidState());

        switch (this.menu.padSize()) {
            case SIZE_10 -> graphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 98, 176, 8, 18, 18);
            case SIZE_15 -> graphics.blit(TEXTURE, this.leftPos + 25, this.topPos + 98, 194, 8, 18, 18);
            case SIZE_20 -> graphics.blit(TEXTURE, this.leftPos + 43, this.topPos + 98, 212, 8, 18, 18);
            default -> { }
        }

        this.drawTank(graphics, 116, this.menu.fuelFill(), this.menu.fuelColor());
        this.drawTank(graphics, 134, this.menu.oxidizerFill(), this.menu.oxidizerColor());

        ItemStack preview = this.menu.getSlot(LaunchTableEntity.SLOT_MISSILE).getItem();
        if (!preview.isEmpty()) graphics.renderItem(preview, this.leftPos + 80, this.topPos + 106);
    }

    /** Original {@code liquidState() == 1 ? 176,0 : 182,0} 6 x 8 marker. */
    private void drawState(GuiGraphics graphics, int x, int state) {
        if (state == 1) graphics.blit(TEXTURE, this.leftPos + x, this.topPos + 23, 176, 0, 6, 8);
        if (state == 0) graphics.blit(TEXTURE, this.leftPos + x, this.topPos + 23, 182, 0, 6, 8);
    }

    /** The original {@code FluidTank.renderTank} gauge, drawn as the fluid colour instead. */
    private void drawTank(GuiGraphics graphics, int x, int fill, int color) {
        int height = 34;
        int amount = fill * height / LaunchTableEntity.TANK_CAPACITY;
        if (amount <= 0) return;
        graphics.fill(this.leftPos + x + 1, this.topPos + 70 - amount, this.leftPos + x + 15,
                this.topPos + 70, 0xFF000000 | color);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /** The three original pad size buttons, each sending {@code PartSize.ordinal()}. */
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(7, 98, 18, 18, mouseX, mouseY)) return clickPadSize(PartSize.SIZE_10);
            if (isHovering(25, 98, 18, 18, mouseX, mouseY)) return clickPadSize(PartSize.SIZE_15);
            if (isHovering(43, 98, 18, 18, mouseX, mouseY)) return clickPadSize(PartSize.SIZE_20);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickPadSize(PartSize size) {
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(this.menu.containerId, size.ordinal()));
            return true;
        }
        return false;
    }
}
