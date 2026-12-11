package com.hbm.port.machine.diesel;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineDiesel}: 176 x 203
 * {@code textures/gui/generators/gui_diesel.png}, the fluid gauge at (35, 17) 16 x 52, the energy
 * bar at (141, 17) 16 x 52, the on/off switch at (79, 61) 35 x 14 and its click area at (89, 61)
 * 16 x 14, plus the running indicator at (89, 42) 16 x 16.
 *
 * <p>The original draws only {@code container.inventory} in the foreground, so this screen does
 * the same; the title still comes from the menu's {@code container.hbm.machineDiesel} display
 * name. The switch sends the original {@code turnOn} action through the menu button channel
 * instead of the 1.7.10 {@code NBTControlPacket}.</p>
 */
public class DieselScreen extends AbstractContainerScreen<DieselMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/generators/gui_diesel.png");
    private static final int TANK_X = 35;
    private static final int TANK_Y = 17;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;
    private static final int POWER_X = 141;

    public DieselScreen(DieselMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        long cap = this.menu.powerCap();
        int energy = cap <= 0L ? 0 : (int) Math.min(52L, this.menu.power() * 52L / cap);
        if (energy > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 69 - energy, 176, 52 - energy, 16, energy);
        }

        if (this.menu.isOn()) graphics.blit(TEXTURE, this.leftPos + 79, this.topPos + 61, 192, 16, 35, 14);
        if (this.menu.wasOn()) graphics.blit(TEXTURE, this.leftPos + 89, this.topPos + 42, 192, 0, 16, 16);

        int fill = (int) Math.min(TANK_HEIGHT, Math.max(0L, (long) this.menu.tankFill() * TANK_HEIGHT / Math.max(1, this.menu.tankCapacity())));
        if (fill > 0) {
            int color = HbmFluids.fromId(this.menu.tankTypeId()).getColor();
            graphics.fill(this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_HEIGHT - fill,
                    this.leftPos + TANK_X + TANK_WIDTH, this.topPos + TANK_Y + TANK_HEIGHT, 0xFF000000 | color);
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isHovering(89, 61, 16, 14, mouseX, mouseY)) {
            return this.clickButton(DieselMenu.BUTTON_TOGGLE);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickButton(int id) {
        if (this.minecraft == null || this.minecraft.gameMode == null) return false;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(POWER_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.powerCap() + " HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
