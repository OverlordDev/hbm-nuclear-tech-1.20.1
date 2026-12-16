package com.hbm.port.machine.welder;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineArcWelder}: 176 x 204
 * {@code textures/gui/processing/gui_arc_welder.png}, the 34 x 16 horizontal tank gauge at
 * (35, 63), the 16 x 52 energy bar at (152, 18), the 33 x 14 progress bar at (72, 37) and the
 * ready LED at (156, 4). The tank is drawn with the fluid atlas tiles (horizontal, orientation 1). The upgrade info panel
 * is not drawn because the port has no upgrade info provider.
 */
public class ArcWelderScreen extends AbstractContainerScreen<ArcWelderMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_arc_welder.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_WIDTH = 16;
    private static final int POWER_HEIGHT = 52;
    private static final int TANK_X = 35;
    private static final int TANK_Y = 63;
    private static final int TANK_WIDTH = 34;
    private static final int TANK_HEIGHT = 16;
    private static final int PROGRESS_X = 72;
    private static final int PROGRESS_Y = 37;
    private static final int PROGRESS_WIDTH = 33;
    private static final int PROGRESS_HEIGHT = 14;
    private static final int LED_X = 156;
    private static final int LED_Y = 4;

    public ArcWelderScreen(ArcWelderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        long maxPower = Math.max(1L, this.menu.maxPower());
        int power = (int) Math.min(POWER_HEIGHT, POWER_HEIGHT * this.menu.power() / maxPower);
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_HEIGHT - power, POWER_WIDTH, power);
        }

        int progress = this.menu.progress() * PROGRESS_WIDTH / Math.max(1, this.menu.processTime());
        progress = Math.min(PROGRESS_WIDTH, progress);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 192, 0, progress, PROGRESS_HEIGHT);
        }

        if (this.menu.power() >= this.menu.consumption()) {
            graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 176, 52, 9, 12);
        }

        FluidGuiRenderer.drawHorizontalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId()), this.menu.tankFill(),
                ArcWelderEntity.TANK_CAPACITY, this.leftPos + TANK_X, this.topPos + TANK_Y, TANK_WIDTH, TANK_HEIGHT);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.ARC_WELDER;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.ARC_WELDER;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            java.util.List<Component> lines = new ArrayList<>();
            for (String line : this.menu.upgradeInfoLines()) lines.add(Component.literal(line));
            graphics.renderComponentTooltip(this.font, lines, this.leftPos + panel.anchorX(), this.topPos + panel.anchorY());
        } else if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            HbmFluid fluid = HbmFluids.fromId(this.menu.tankTypeId());
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal(fluid.getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(POWER_X, POWER_Y, POWER_WIDTH, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE")), mouseX, mouseY);
        } else if (this.isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_WIDTH, PROGRESS_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal(this.menu.progress() + "/" + this.menu.processTime() + " ticks")
                            .withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
