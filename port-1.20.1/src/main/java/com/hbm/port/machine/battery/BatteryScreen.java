package com.hbm.port.machine.battery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineBattery}: the 176 x 166 {@code gui_battery.png},
 * the 52 x 52 power bar at (62, 17), the two 18 x 18 mode buttons at (133, 16) and (133, 52) and
 * the 16 x 16 priority button at (152, 35).
 *
 * <p>The original drew the bar from the texture's right-hand column; the port keeps that sprite
 * layout. The title is drawn with the original {@code " (N HE)"} suffix.</p>
 */
public class BatteryScreen extends AbstractContainerScreen<BatteryMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_battery.png");
    private static final int BAR_X = 62;
    private static final int BAR_Y = 17;
    private static final int BAR_W = 52;
    private static final int BAR_H = 52;

    public BatteryScreen(BatteryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String name = this.title.getString() + " (" + this.menu.power() + " HE)";
        graphics.drawString(this.font, name, this.imageWidth / 2 - this.font.width(name) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        long max = this.menu.maxPower();
        if (this.menu.power() > 0 && max > 0) {
            int height = (int) Math.min(BAR_H, this.menu.power() * BAR_H / max);
            if (height > 0) {
                graphics.blit(TEXTURE, this.leftPos + BAR_X, this.topPos + BAR_Y + BAR_H - height,
                        176, BAR_H - height, BAR_W, height);
            }
        }

        int low = Math.max(0, Math.min(3, this.menu.redLow()));
        graphics.blit(TEXTURE, this.leftPos + 133, this.topPos + 16, 176, 52 + low * 18, 18, 18);
        int high = Math.max(0, Math.min(3, this.menu.redHigh()));
        graphics.blit(TEXTURE, this.leftPos + 133, this.topPos + 52, 176, 52 + high * 18, 18, 18);
        int priority = Math.max(0, Math.min(4, this.menu.priority()));
        graphics.blit(TEXTURE, this.leftPos + 152, this.topPos + 35, 194, 52 + priority * 16 - 16, 16, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(BAR_X, BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            long delta = this.menu.delta();
            String deltaText = BatteryFormat.shortNumber(Math.abs(delta)) + "HE/s";
            ChatFormatting colour = delta > 0 ? ChatFormatting.GREEN : delta < 0 ? ChatFormatting.RED : ChatFormatting.YELLOW;
            String prefix = delta > 0 ? "+" : delta < 0 ? "-" : "+";
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(BatteryFormat.shortNumber(this.menu.power()) + "/"
                            + BatteryFormat.shortNumber(this.menu.maxPower()) + "HE"),
                    Component.literal(prefix + deltaText).withStyle(colour)), mouseX, mouseY);
        }
        if (this.isHovering(152, 35, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, priorityTooltip(this.menu.priority()), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    static List<Component> priorityTooltip(int ordinal) {
        String key = switch (ordinal) {
            case 1 -> "low";
            case 3 -> "high";
            default -> "normal";
        };
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("battery.priority." + key));
        lines.add(Component.translatable("battery.priority.recommended"));
        for (String line : Component.translatable("battery.priority." + key + ".desc").getString().split("\n")) {
            lines.add(Component.literal(line));
        }
        return lines;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (clicked(mouseX, mouseY, 133, 16, 18, 18)) return button(0);
            if (clicked(mouseX, mouseY, 133, 52, 18, 18)) return button(1);
            if (clicked(mouseX, mouseY, 152, 35, 16, 16)) return button(2);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clicked(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= this.leftPos + x && mouseX < this.leftPos + x + w
                && mouseY >= this.topPos + y && mouseY < this.topPos + y + h;
    }

    private boolean button(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
        return true;
    }
}
