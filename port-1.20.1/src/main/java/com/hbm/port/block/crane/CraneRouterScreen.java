package com.hbm.port.block.crane;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUICraneRouter}: 256 x 93 plus the 176 x 108 player panel at (39, 93); the six
 * mode buttons are drawn at (7 + j * 222, 16 + k * 26) from the (238, 93 + mode * 18) strip.
 */
public class CraneRouterScreen extends AbstractContainerScreen<CraneRouterMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_crane_router.png");
    private static final String[] MODE_NAMES = {"OFF", "WHITELIST", "BLACKLIST", "WILDCARD"};
    private static final String[] MODE_HINTS = {"", "Route if filter matches", "Route if filter doesn't match",
            "Route if no other route is valid"};

    public CraneRouterScreen(CraneRouterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 201;
        this.inventoryLabelX = 8 + 39;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 5, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, 256, 93);
        graphics.blit(TEXTURE, this.leftPos + 39, this.topPos + 93, 39, 93, 176, 108);
        for (int panel = 0; panel < 2; panel++) {
            for (int row = 0; row < 3; row++) {
                int mode = this.menu.mode(panel * 3 + row);
                graphics.blit(TEXTURE, this.leftPos + 7 + panel * 222, this.topPos + 16 + row * 26,
                        238, 93 + mode * 18, 18, 18);
            }
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int panel = 0; panel < 2; panel++) {
            for (int row = 0; row < 3; row++) {
                if (this.isHovering(7 + panel * 222, 16 + row * 26, 18, 18, mouseX, mouseY)) {
                    int mode = this.menu.mode(panel * 3 + row);
                    graphics.renderComponentTooltip(this.font, mode == 0 ? List.of(Component.literal(MODE_NAMES[0]))
                            : List.of(Component.literal(MODE_NAMES[mode]), Component.literal(MODE_HINTS[mode])), mouseX, mouseY);
                }
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            for (int panel = 0; panel < 2; panel++) {
                for (int row = 0; row < 3; row++) {
                    double x = mouseX - this.leftPos - (7 + panel * 222);
                    double y = mouseY - this.topPos - (16 + row * 26);
                    if (x >= 0 && x < 18 && y >= 0 && y < 18) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, panel * 3 + row);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
