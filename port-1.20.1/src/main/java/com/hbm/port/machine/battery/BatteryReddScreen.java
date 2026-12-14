package com.hbm.port.machine.battery;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIBatteryREDD}: 176 x 181 {@code gui_battery_redd.png},
 * the mode buttons at (133, 16)/(133, 52) and the priority button at (152, 35).
 *
 * <p>The original had no gauge; it drew the exact {@code BigInteger} power and delta at 0.5 scale
 * in the upper right. The port keeps that layout; the values travel as the low 64 bits of the
 * number, which is exact for every value a world can realistically hold.</p>
 */
public class BatteryReddScreen extends AbstractContainerScreen<BatteryReddMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_battery_redd.png");

    public BatteryReddScreen(BatteryReddMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 181;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);

        graphics.pose().pushPose();
        graphics.pose().scale(0.5F, 0.5F, 1F);
        String label = String.format(Locale.US, "%,d", this.menu.power()) + " HE";
        graphics.drawString(this.font, label, 242 - this.font.width(label), 45, 0x00FF00, false);
        long delta = this.menu.delta();
        String deltaText = String.format(Locale.US, "%,d", delta) + " HE/s";
        int colour = delta > 0 ? 0x00FF00 : delta < 0 ? 0xFF0000 : 0xFFFF00;
        String prefix = delta > 0 ? "+" : delta < 0 ? "" : "+";
        graphics.drawString(this.font, prefix + deltaText, 242 - this.font.width(prefix + deltaText), 65, colour, false);
        graphics.pose().popPose();
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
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
        if (this.isHovering(152, 35, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, BatteryScreen.priorityTooltip(this.menu.priority()), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (clicked(mouseX, mouseY, 133, 16, 18, 18)) return click(0);
            if (clicked(mouseX, mouseY, 133, 52, 18, 18)) return click(1);
            if (clicked(mouseX, mouseY, 152, 35, 16, 16)) return click(2);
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
