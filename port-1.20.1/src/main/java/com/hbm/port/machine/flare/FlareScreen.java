package com.hbm.port.machine.flare;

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
 * Port of {@code com.hbm.inventory.gui.GUIMachineGasFlare}: 176 x 203
 * {@code textures/gui/generators/gui_flare_stack.png}, the flow valve button at (79, 15) 35 x 10,
 * the ignition button at (79, 49) 35 x 14, the flame indicator at (88, 29) 18 x 18, the fluid gauge
 * at (35, 17) 16 x 52 and the energy bar at (143, 17) 16 x 52.
 *
 * <p>The original draws no title (that call is commented out in {@code GUIMachineGasFlare}), only
 * {@code container.inventory}; this screen does the same. The buttons send the two original
 * actions through the menu button channel instead of the 1.7.10 {@code NBTControlPacket}
 * ({@code "valve"} and {@code "dial"}).</p>
 */
public class FlareScreen extends AbstractContainerScreen<FlareMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/generators/gui_flare_stack.png");
    private static final int GAUGE_X = 35;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_WIDTH = 16;
    private static final int GAUGE_HEIGHT = 52;
    private static final int POWER_X = 143;

    public FlareScreen(FlareMenu menu, Inventory inventory, Component title) {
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

        int energy = (int) (this.menu.power() * 52L / FlareEntity.MAX_POWER);
        if (energy > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 69 - energy, 176, 94 - energy, 16, energy);
        }

        if (this.menu.isOn()) graphics.blit(TEXTURE, this.leftPos + 79, this.topPos + 15, 176, 0, 35, 10);
        if (this.menu.doesBurn()) graphics.blit(TEXTURE, this.leftPos + 79, this.topPos + 49, 176, 10, 35, 14);
        if (this.menu.burning()) graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 29, 176, 24, 18, 18);

        int fill = (int) Math.min(GAUGE_HEIGHT, Math.max(0L, (long) this.menu.tankFill() * GAUGE_HEIGHT / this.menu.tankCapacity()));
        if (fill > 0) {
            int color = HbmFluids.fromId(this.menu.tankTypeId()).getColor();
            graphics.fill(this.leftPos + GAUGE_X, this.topPos + GAUGE_Y + GAUGE_HEIGHT - fill,
                    this.leftPos + GAUGE_X + GAUGE_WIDTH, this.topPos + GAUGE_Y + GAUGE_HEIGHT, 0xFF000000 | color);
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.isHovering(89, 16, 16, 10, mouseX, mouseY)) return this.clickButton(FlareMenu.BUTTON_VALVE);
            if (this.isHovering(89, 50, 16, 14, mouseX, mouseY)) return this.clickButton(FlareMenu.BUTTON_IGNITION);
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

        if (this.isHovering(79, 16, 35, 10, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("flare.valve")), mouseX, mouseY);
        } else if (this.isHovering(79, 50, 35, 14, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("flare.ignition")), mouseX, mouseY);
        } else if (this.isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(POWER_X, 17, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + FlareEntity.MAX_POWER + " HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
