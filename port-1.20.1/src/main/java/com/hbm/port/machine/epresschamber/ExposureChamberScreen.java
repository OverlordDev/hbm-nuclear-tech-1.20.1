package com.hbm.port.machine.epresschamber;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIMachineExposureChamber}: 176 x 186 {@code gui_exposure_chamber.png}, the 42 x 10
 * progress bar at (36, 39) from texture (192, 0), the 9 x 26 particle gauge at (26, 26) from
 * texture (192, 0) growing upwards, the 16 x 34 energy bar at (152, 18), the "consumption covered"
 * lamp at (156, 4) from texture (176, 34) and the title centred on x 70.
 */
public class ExposureChamberScreen extends AbstractContainerScreen<ExposureChamberMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_exposure_chamber.png");
    private static final int PROGRESS_X = 36;
    private static final int PROGRESS_Y = 39;
    private static final int PROGRESS_WIDTH = 42;
    private static final int PROGRESS_HEIGHT = 10;
    private static final int PARTICLE_X = 26;
    private static final int PARTICLE_Y = 26;
    private static final int PARTICLE_WIDTH = 9;
    private static final int PARTICLE_HEIGHT = 26;
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 34;
    private static final int LAMP_X = 156;
    private static final int LAMP_Y = 4;

    public ExposureChamberScreen(ExposureChamberMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = this.menu.progress() * PROGRESS_WIDTH / (this.menu.processTime() + 1);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y,
                    192, 0, progress, PROGRESS_HEIGHT);
        }

        int particles = this.menu.savedParticles() * PARTICLE_HEIGHT / ExposureChamberEntity.MAX_PARTICLES;
        if (particles > 0) {
            graphics.blit(TEXTURE, this.leftPos + PARTICLE_X, this.topPos + PARTICLE_Y + PARTICLE_HEIGHT - particles,
                    192, PARTICLE_HEIGHT - particles, PARTICLE_WIDTH, particles);
        }

        int power = (int) Math.min(POWER_HEIGHT, (long) POWER_HEIGHT * this.menu.power()
                / Math.max(1L, ExposureChamberEntity.MAX_POWER));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_HEIGHT - power, 16, power);
        }

        if (this.menu.consumption() <= this.menu.power()) {
            graphics.blit(TEXTURE, this.leftPos + LAMP_X, this.topPos + LAMP_Y, 176, 34, 9, 12);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        boolean tooltip = false;
        if (this.isHovering(PARTICLE_X, PARTICLE_Y, PARTICLE_WIDTH, PARTICLE_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.savedParticles() + " / " + ExposureChamberEntity.MAX_PARTICLES)), mouseX, mouseY);
            tooltip = true;
        }
        if (!tooltip && this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.power() + "/" + ExposureChamberEntity.MAX_POWER + " HE"),
                    Component.literal(this.menu.consumption() + " HE/t")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
