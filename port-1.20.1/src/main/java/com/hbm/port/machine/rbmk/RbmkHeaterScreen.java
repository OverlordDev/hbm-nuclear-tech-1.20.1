package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIRBMKHeater}: 176 x 186, feed gauge at (68, 24, 16, 58), output gauge at
 * (126, 24, 16, 58) and the two flow markers at (72, 72) and (130, 72).
 */
public class RbmkHeaterScreen extends AbstractContainerScreen<RbmkHeaterMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_rbmk_heater.png");
    private static final int TANK_BOTTOM = 82;
    private static final int TANK_HEIGHT = 58;

    public RbmkHeaterScreen(RbmkHeaterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        this.drawTank(graphics, 68, this.menu.feedFill(), this.menu.feedMax(), this.menu.feedType());
        this.drawTank(graphics, 126, this.menu.steamFill(), this.menu.steamMax(), this.menu.steamType());
        graphics.blit(TEXTURE, this.leftPos + 72, this.topPos + 72, 176, 0, 10, 10);
        graphics.blit(TEXTURE, this.leftPos + 130, this.topPos + 72, 186, 0, 10, 10);
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int max, int typeId) {
        int height = (int) Mth.clamp((long) fill * TANK_HEIGHT / Math.max(1, max), 0, TANK_HEIGHT);
        if (height <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + TANK_BOTTOM - height,
                this.leftPos + x + 16, this.topPos + TANK_BOTTOM, 0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(68, 24, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.renderTankTooltip(graphics, HbmFluids.fromId(this.menu.feedType()), this.menu.feedFill(), this.menu.feedMax(), mouseX, mouseY);
        } else if (this.isHovering(126, 24, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.renderTankTooltip(graphics, HbmFluids.fromId(this.menu.steamType()), this.menu.steamFill(), this.menu.steamMax(), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderTankTooltip(GuiGraphics graphics, HbmFluid fluid, int fill, int max, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(Component.literal(fluid.getName()),
                Component.literal(fill + "/" + max + " mB"), Component.literal("Pressure: 0")), mouseX, mouseY);
    }
}
