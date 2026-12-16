package com.hbm.port.machine.shredder;

import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIMachineShredder}: 176 x 233, the original power gauge at (8, 18) with height
 * 88, the progress bar at (63, 89) and the two 18 x 18 blade state icons at (43, 71) and (79, 71).
 * The original red warning icon/tooltip is not drawn (the port omits the shared gui_utility panel);
 * the power tooltip is kept.
 */
public class ShredderScreen extends AbstractContainerScreen<ShredderMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_shredder.png");

    public ShredderScreen(ShredderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 233;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Original title origin: 106 - width / 2.
        graphics.drawString(font, title, 106 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (menu.power() > 0) {
            int height = (int) (menu.power() * 88L / ShredderEntity.MAX_POWER);
            if (height > 0) graphics.blit(TEXTURE, leftPos + 8, topPos + 106 - height, 176, 160 - height, 16, height);
        }

        int progress = menu.progress() * 34 / menu.maxProgress();
        graphics.blit(TEXTURE, leftPos + 63, topPos + 89, 176, 54, progress + 1, 18);

        int left = menu.gearLeft();
        if (left > 0) graphics.blit(TEXTURE, leftPos + 43, topPos + 71, 176, (left - 1) * 18, 18, 18);
        int right = menu.gearRight();
        if (right > 0) graphics.blit(TEXTURE, leftPos + 79, topPos + 71, 194, (right - 1) * 18, 18, 18);
        boolean flag = left == 0 || left == 3 || right == 0 || right == 3;
        if (flag) {
            UpgradePanelSpec.Panel panel = UpgradePanelSpec.SHREDDER_WARNING;
            GuiInfoPanels.draw(graphics, leftPos + panel.iconX(), topPos + panel.iconY(), panel.type());
        }
    }

    private boolean bladeError() {
        int left = menu.gearLeft(), right = menu.gearRight();
        return left == 0 || left == 3 || right == 0 || right == 3;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.SHREDDER_WARNING;
        if (bladeError() && isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, panel.lines(), leftPos + panel.anchorX(), topPos + panel.anchorY());
        } else if (isHovering(8, 18, 16, 88, mouseX, mouseY)) {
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
