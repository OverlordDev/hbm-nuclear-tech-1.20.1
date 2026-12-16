package com.hbm.port.machine.centrifuge;

import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIMachineCentrifuge}: 182 x 189, power bar and four progress tubes. */
public class CentrifugeScreen extends AbstractContainerScreen<CentrifugeMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_centrifuge.png");

    public CentrifugeScreen(CentrifugeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 182;
        this.imageHeight = 189;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Original title origin: xSize / 2 + 36 / 2 - width / 2.
        graphics.drawString(font, title, 109 - font.width(title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(font, playerInventoryTitle, 11, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (menu.power() > 0) {
            int height = (int) (menu.power() * 37L / CentrifugeEntity.MAX_POWER);
            if (height > 0) graphics.blit(TEXTURE, leftPos + 8, topPos + 55 - height, 182, 37 - height, 16, height);
        }

        if (menu.progress() > 0) {
            int p = menu.progress() * 145 / menu.maxProgress();
            for (int i = 0; i < 4; i++) {
                int h = Math.min(p, 36);
                graphics.blit(TEXTURE, leftPos + 72 + i * 20, topPos + 57 - h, 182, 73 - h, 12, h);
                p -= h;
                if (p <= 0) break;
            }
        }
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.CENTRIFUGE;
        GuiInfoPanels.draw(graphics, leftPos + panel.iconX(), topPos + panel.iconY(), panel.type());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.CENTRIFUGE;
        if (isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, panel.lines(), mouseX, mouseY);
        } else if (isHovering(8, 18, 16, 37, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(shortNumber(menu.power()) + "/" + shortNumber(menu.maxPower()) + "HE"), mouseX, mouseY);
        }
    }

    /** BobMathUtil.getShortNumber, used by the original electricity tooltip. */
    private static String shortNumber(long value) {
        double result;
        String suffix;
        long absolute = Math.abs(value);
        if (absolute >= 1.0E18D) { result = value / 1.0E18D; suffix = "E"; }
        else if (absolute >= 1.0E15D) { result = value / 1.0E15D; suffix = "P"; }
        else if (absolute >= 1.0E12D) { result = value / 1.0E12D; suffix = "T"; }
        else if (absolute >= 1.0E9D) { result = value / 1.0E9D; suffix = "G"; }
        else if (absolute >= 1.0E6D) { result = value / 1.0E6D; suffix = "M"; }
        else if (absolute >= 1.0E3D) { result = value / 1.0E3D; suffix = "k"; }
        else return Long.toString(value);
        result = result <= -100.0D ? Math.round(result * 10.0D) / 10.0D : Math.round(result * 100.0D) / 100.0D;
        return result + suffix;
    }
}
