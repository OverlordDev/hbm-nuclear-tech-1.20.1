package com.hbm.port.block.legacy2;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIDiFurnace}: the original 176 x 166
 * {@code textures/gui/guidifurnace.png}. Fuel bar: 16 wide, 52 high, texture source (201, 53 - i1)
 * at (44, 70 - i1) with {@code i1 = fuel * 52 / 12800}. Progress: texture (176, 14), size
 * (progress * 24 / 400 + 1, 17) at (101, 35). Active flame icon: (176, 0) 14 x 14 at (63, 37)
 * when the furnace has fuel and can process or has progress. Hovering slots 0..2 with an empty
 * cursor shows the accepted input side, as the original did.
 */
public class LegacyDiFurnaceScreen extends AbstractContainerScreen<LegacyDiFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/guidifurnace.png");
    private static final int[][] SLOT_POS = {{80, 18}, {80, 54}, {8, 36}};

    public LegacyDiFurnaceScreen(LegacyDiFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.fuel() > 0) {
            int fuel = this.menu.fuel() * 52 / LegacyDiFurnaceEntity.MAX_FUEL;
            if (fuel > 0) graphics.blit(TEXTURE, this.leftPos + 44, this.topPos + 70 - fuel, 201, 53 - fuel, 16, fuel);
        }
        int progress = this.menu.progress() * 24 / LegacyDiFurnaceEntity.PROCESSING_SPEED;
        graphics.blit(TEXTURE, this.leftPos + 101, this.topPos + 35, 176, 14, progress + 1, 17);
        if (this.menu.fuel() > 0 && (this.menu.canProcessNow() || progress > 0)) {
            graphics.blit(TEXTURE, this.leftPos + 63, this.topPos + 37, 176, 0, 14, 14);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (!this.menu.getCarried().isEmpty()) return;
        for (int i = 0; i < 3; i++) {
            if (this.isHovering(SLOT_POS[i][0], SLOT_POS[i][1], 16, 16, mouseX, mouseY)) {
                int side = i == 0 ? this.menu.sideUpper() : i == 1 ? this.menu.sideLower() : this.menu.sideFuel();
                String name = Direction.from3DDataValue(side).name().toUpperCase(java.util.Locale.ROOT);
                graphics.renderTooltip(this.font, Component.literal(ChatFormatting.YELLOW + "Accepts items from: " + name), mouseX, mouseY);
                return;
            }
        }
    }
}
