package com.hbm.port.machine.battery;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIBatterySocket}: 176 x 181 {@code gui_battery_socket.png},
 * the 34 x 52 gauge at (62, 17), the two mode buttons at (106, 16)/(106, 52) and the priority
 * button at (125, 35).
 */
public class BatterySocketScreen extends AbstractContainerScreen<BatterySocketMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_battery_socket.png");
    private static final int GAUGE_X = 62;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_W = 34;
    private static final int GAUGE_H = 52;

    public BatterySocketScreen(BatterySocketMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 181;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.hasBattery()) {
            long power = this.menu.power();
            long max = Math.max(this.menu.maxPower(), 1L);
            if (power > Long.MAX_VALUE / 100L) {
                power /= 100L;
                max = Math.max(max / 100L, 1L);
            }
            int height = (int) Math.min(GAUGE_H, power * GAUGE_H / max);
            if (height > 0) {
                graphics.blit(TEXTURE, this.leftPos + GAUGE_X, this.topPos + GAUGE_Y + GAUGE_H - height,
                        176, GAUGE_H - height, GAUGE_W, height);
            }
        }

        int low = Math.max(0, Math.min(3, this.menu.redLow()));
        graphics.blit(TEXTURE, this.leftPos + 106, this.topPos + 16, 176, 52 + low * 18, 18, 18);
        int high = Math.max(0, Math.min(3, this.menu.redHigh()));
        graphics.blit(TEXTURE, this.leftPos + 106, this.topPos + 52, 176, 52 + high * 18, 18, 18);
        int priority = Math.max(0, Math.min(4, this.menu.priority()));
        graphics.blit(TEXTURE, this.leftPos + 125, this.topPos + 35, 194, 52 + priority * 16 - 16, 16, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.menu.hasBattery() && this.isHovering(GAUGE_X, GAUGE_Y, GAUGE_W, GAUGE_H, mouseX, mouseY)) {
            long delta = this.menu.delta();
            String deltaText = BatteryFormat.shortNumber(Math.abs(delta)) + "HE/s";
            ChatFormatting colour = delta > 0 ? ChatFormatting.GREEN : delta < 0 ? ChatFormatting.RED : ChatFormatting.YELLOW;
            String prefix = delta > 0 ? "+" : delta < 0 ? "-" : "+";
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(BatteryFormat.shortNumber(this.menu.power()) + "/"
                            + BatteryFormat.shortNumber(this.menu.maxPower()) + "HE"),
                    Component.literal(prefix + deltaText).withStyle(colour)), mouseX, mouseY);
        }
        if (this.isHovering(125, 35, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, BatteryScreen.priorityTooltip(this.menu.priority()), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (clicked(mouseX, mouseY, 106, 16, 18, 18)) return click(0);
            if (clicked(mouseX, mouseY, 106, 52, 18, 18)) return click(1);
            if (clicked(mouseX, mouseY, 125, 35, 16, 16)) return click(2);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clicked(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= this.leftPos + x && mouseX < this.leftPos + x + w
                && mouseY >= this.topPos + y && mouseY < this.topPos + y + h;
    }

    private boolean click(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
        return true;
    }
}
