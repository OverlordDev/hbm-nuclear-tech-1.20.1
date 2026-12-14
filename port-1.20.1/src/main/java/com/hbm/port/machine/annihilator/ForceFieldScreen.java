package com.hbm.port.machine.annihilator;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIForceField}: the original 176 x 168
 * {@code textures/gui/gui_field.png}, the 16 x 52 energy bar at (8, 17), the 16 x 52 health bar at
 * (62, 17) and the 18 x 18 on/off button at (142, 34).
 */
public class ForceFieldScreen extends AbstractContainerScreen<ForceFieldMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_field.png");
    private static final int POWER_X = 8;
    private static final int POWER_Y = 17;
    private static final int HEALTH_X = 62;
    private static final int HEALTH_Y = 17;
    private static final int BAR_WIDTH = 16;
    private static final int BAR_HEIGHT = 52;
    private static final int BUTTON_X = 142;
    private static final int BUTTON_Y = 34;
    private static final int BUTTON_SIZE = 18;

    public ForceFieldScreen(ForceFieldMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = this.menu.maxPower() <= 0L ? 0
                : (int) Math.min(BAR_HEIGHT, this.menu.power() * BAR_HEIGHT / this.menu.maxPower());
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + BAR_HEIGHT - power,
                    176, BAR_HEIGHT - power, BAR_WIDTH, power);
        }

        int health = this.menu.maxHealth() <= 0 ? 0
                : Math.min(BAR_HEIGHT, this.menu.health() * BAR_HEIGHT / this.menu.maxHealth());
        if (health > 0) {
            graphics.blit(TEXTURE, this.leftPos + HEALTH_X, this.topPos + HEALTH_Y + BAR_HEIGHT - health,
                    192, BAR_HEIGHT - health, BAR_WIDTH, health);
        }

        if (this.menu.isOn()) {
            graphics.blit(TEXTURE, this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, 176, 52, BUTTON_SIZE, BUTTON_SIZE);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(POWER_X, POWER_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
        } else if (this.isHovering(HEALTH_X, HEALTH_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.health() + " / " + this.menu.maxHealth() + "HP"), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isHovering(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE, mouseX, mouseY)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, ForceFieldMenu.BUTTON_TOGGLE);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
