package com.hbm.port.machine.workshop;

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
 * Port of {@code com.hbm.inventory.gui.GUIMachineSolderingStation}: 176 x 204
 * {@code textures/gui/processing/gui_soldering_station.png}, the 16 x 52 energy bar at (152, 18),
 * the 33 x 14 progress bar at (72, 28), the 34 x 16 tank gauge at (35, 63) and the ready LED at
 * (156, 4). The original draws the tank from its own sprite sheet and the collision toggle at
 * (5, 66); the port draws the fluid atlas tiles for the gauge and a small ON/OFF indicator for
 * the toggle, which has no control packet in this slice.
 */
public class SolderingStationScreen extends AbstractContainerScreen<SolderingStationMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_soldering_station.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_WIDTH = 16;
    private static final int POWER_HEIGHT = 52;
    private static final int TANK_X = 35;
    private static final int TANK_Y = 63;
    private static final int TANK_WIDTH = 34;
    private static final int TANK_HEIGHT = 16;
    private static final int PROGRESS_X = 72;
    private static final int PROGRESS_Y = 28;
    private static final int PROGRESS_WIDTH = 33;
    private static final int PROGRESS_HEIGHT = 14;
    private static final int LED_X = 156;
    private static final int LED_Y = 4;
    private static final int COLLISION_X = 5;
    private static final int COLLISION_Y = 66;
    private static final int COLLISION_SIZE = 10;

    public SolderingStationScreen(SolderingStationMenu menu, Inventory inventory, Component title) {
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

        int progress = this.menu.progress() * PROGRESS_WIDTH / this.menu.processTime();
        progress = Math.min(PROGRESS_WIDTH, progress);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 192, 0, progress, PROGRESS_HEIGHT);
        }

        if (this.menu.power() >= this.menu.consumption()) {
            graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 176, 52, 9, 12);
        }

        FluidGuiRenderer.drawHorizontalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId()), this.menu.tankFill(),
                this.menu.tankCapacity(), this.leftPos + TANK_X, this.topPos + TANK_Y, TANK_WIDTH, TANK_HEIGHT);

        if (this.menu.collisionPrevention()) {
            graphics.blit(TEXTURE, this.leftPos + COLLISION_X, this.topPos + COLLISION_Y, 192, 14, COLLISION_SIZE, COLLISION_SIZE);
        }
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.SOLDERING_STATION;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.SOLDERING_STATION;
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
        } else if (this.isHovering(COLLISION_X, COLLISION_Y, COLLISION_SIZE, COLLISION_SIZE, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, java.util.List.of(
                    Component.literal("Recipe Collision Prevention: " + (this.menu.collisionPrevention() ? "ON" : "OFF"))
                            .withStyle(this.menu.collisionPrevention() ? ChatFormatting.GREEN : ChatFormatting.RED),
                    Component.literal("Prevents no-fluid recipes from being processed").withStyle(ChatFormatting.GRAY),
                    Component.literal("when fluid is present.").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
