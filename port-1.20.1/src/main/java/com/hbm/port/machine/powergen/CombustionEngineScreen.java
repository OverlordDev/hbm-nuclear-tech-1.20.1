package com.hbm.port.machine.powergen;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUICombustionEngine}: 176 x 203
 * {@code textures/gui/generators/gui_combustion.png}, the ignition button at (79, 13) 35 x 15, the
 * throttle slider at (79, 38) 4 x 8 over a 32-pixel track, the piston indicator at (80, 51) 25 x 12,
 * the fluid gauge at (35, 17) 16 x 52 and the energy bar at (143, 16) 16 x 53.
 *
 * <p>The original draws no title, only {@code container.inventory}; this screen does the same. The
 * ignition button and the throttle slider send the original two actions through the menu button
 * channel instead of the 1.7.10 {@code NBTControlPacket} ({@code "turnOn"} and
 * {@code "setting"}). The tooltips keep the original formulas and formatting: the throttle readout
 * is {@code setting * 2 / 10 mB/t}, the power readout is the original
 * {@code setting * 0.2 * energy / 1,000 * efficiency} in HE/t and HE/s.</p>
 */
public class CombustionEngineScreen extends AbstractContainerScreen<CombustionEngineMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/generators/gui_combustion.png");
    private static final int GAUGE_X = 35;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_WIDTH = 16;
    private static final int GAUGE_HEIGHT = 52;
    private static final int POWER_X = 143;
    private static final int POWER_Y = 16;
    private static final int TRACK_X = 79;
    private static final int TRACK_Y = 38;
    private static final int TRACK_WIDTH = 32;

    private int setting;
    private boolean mouseLocked;

    public CombustionEngineScreen(CombustionEngineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
        this.setting = menu.setting();
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int piston = this.menu.piston();
        if (piston >= 0) {
            graphics.blit(TEXTURE, this.leftPos + 80, this.topPos + 51, 176, 52 + piston * 12, 25, 12);
        }

        graphics.blit(TEXTURE, this.leftPos + TRACK_X + (this.setting * TRACK_WIDTH / CombustionEngineEntity.MAX_THROTTLE),
                this.topPos + TRACK_Y, 192, 15, 4, 8);

        if (this.menu.isOn()) graphics.blit(TEXTURE, this.leftPos + 79, this.topPos + 13, 192, 0, 35, 15);

        long power = this.menu.power();
        int energy = (int) (power * 53L / CombustionEngineEntity.MAX_POWER);
        if (energy > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 69 - energy, 176, 52 - energy, 16, energy);

        int fill = (int) Math.min(GAUGE_HEIGHT, Math.max(0L, (long) this.menu.tankFill() * GAUGE_HEIGHT / this.menu.tankCapacity()));
        if (fill > 0) {
            int color = HbmFluids.fromId(this.menu.tankTypeId()).getColor();
            graphics.fill(this.leftPos + GAUGE_X, this.topPos + GAUGE_Y + GAUGE_HEIGHT - fill,
                    this.leftPos + GAUGE_X + GAUGE_WIDTH, this.topPos + GAUGE_Y + GAUGE_HEIGHT, 0xFF000000 | color);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.setting = this.menu.setting();

        if (this.isHovering(POWER_X, POWER_Y, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(String.format(Locale.US, "%,d", this.menu.power()) + "/"
                            + String.format(Locale.US, "%,d", CombustionEngineEntity.MAX_POWER) + " HE")), mouseX, mouseY);
        } else if (this.isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(TRACK_X, TRACK_Y, 36, 8, mouseX, mouseY) || this.mouseLocked) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal((this.setting * 2) / 10D + "mB/t")), mouseX, mouseY);
        } else if (this.isHovering(79, 50, 35, 14, mouseX, mouseY) && this.menu.piston() >= 0) {
            double he = this.hePerTick();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(String.format(Locale.US, "%,d", (int) he) + " HE/t"),
                    Component.literal(String.format(Locale.US, "%,d", (int) (he * 20)) + " HE/s")), mouseX, mouseY);
        } else if (this.isHovering(79, 13, 35, 15, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Ignition")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    /** The original tooltip formula, using the synced tank type and piston. */
    private double hePerTick() {
        return this.menu.setting() * 0.2D * this.menu.energyOfTank() / 1_000D * this.menu.pistonEfficiency();
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.isHovering(89, 13, 16, 14, mouseX, mouseY)) return this.clickButton(CombustionEngineMenu.BUTTON_TOGGLE);
            if (this.isHovering(TRACK_X, TRACK_Y, 36, 8, mouseX, mouseY)) {
                this.mouseLocked = true;
                this.dragThrottle(mouseX);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.mouseLocked) {
            this.dragThrottle(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.mouseLocked = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void dragThrottle(double mouseX) {
        int value = (int) ((mouseX - this.leftPos - 81) * CombustionEngineEntity.MAX_THROTTLE / TRACK_WIDTH);
        value = Mth.clamp(value, 0, CombustionEngineEntity.MAX_THROTTLE);
        if (this.setting == value) return;
        this.setting = value;
        this.clickButton(CombustionEngineMenu.BUTTON_THROTTLE_BASE + value);
    }

    private boolean clickButton(int id) {
        if (this.minecraft == null || this.minecraft.gameMode == null) return false;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }
}
