package com.hbm.port.machine.zirnox;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIReactorZirnox}: 230 x 251
 * {@code textures/gui/reactors/gui_zirnox.png}. The 24 rod slots keep the original alternating
 * 7-row layout, the two fluid slots sit at (154, 122)/(172, 122), and the five gauges keep their
 * original positions and tooltip boxes: steam (154, 56) and water (154, 74) as horizontal 52 x 16
 * bars, CO2 as a dial at (162, 112) with its 18 x 18 tooltip box at (153, 103), temperature at
 * (198, 14) and pressure at (198, 34). The control switch is the 16 x 16 icon at (157, 26), the
 * vent wheel the 36 x 36 icon at (189, 103).
 *
 * <p>The original draws the rod-slot activity overlays and the switch sprite from the right edge
 * of the texture while the reactor is on; those blits are reproduced. The title is the menu's
 * {@code container.hbm.reactorZirnox} display name; the screen itself draws only
 * {@code container.inventory}, exactly like the original foreground layer.</p>
 */
public class ZirnoxScreen extends AbstractContainerScreen<ZirnoxMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_zirnox.png");
    private static final int STEAM_X = 154;
    private static final int STEAM_Y = 56;
    private static final int WATER_Y = 74;
    private static final int TANK_WIDTH = 52;
    private static final int TANK_HEIGHT = 16;
    private static final int CO2_CENTER_X = 162;
    private static final int CO2_CENTER_Y = 112;
    private static final int HEAT_CENTER_X = 198;
    private static final int HEAT_CENTER_Y = 14;
    private static final int PRESSURE_CENTER_Y = 34;

    public ZirnoxScreen(ZirnoxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 251;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, 35, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        this.drawTankBar(graphics, STEAM_X, STEAM_Y, this.menu.steamFill(), this.menu.steamCapacity(), this.menu.steamTypeId());
        this.drawTankBar(graphics, STEAM_X, WATER_Y, this.menu.waterFill(), this.menu.waterCapacity(), this.menu.waterTypeId());
        this.drawNeedle(graphics, CO2_CENTER_X, CO2_CENTER_Y, (double) this.menu.carbonDioxideFill() / this.menu.carbonDioxideCapacity(), 0xFF7F0000);
        this.drawNeedle(graphics, HEAT_CENTER_X, HEAT_CENTER_Y, (double) this.menu.heat() / ZirnoxEntity.MAX_HEAT, 0xFF7F0000);
        this.drawNeedle(graphics, HEAT_CENTER_X, PRESSURE_CENTER_Y, (double) this.menu.pressure() / ZirnoxEntity.MAX_PRESSURE, 0xFF7F0000);

        if (this.menu.isOn()) {
            for (int x = 0; x < 4; x++) {
                for (int y = 0; y < 4; y++) graphics.blit(TEXTURE, this.leftPos + 9 + 36 * x, this.topPos + 9 + 36 * y, 230, 16, 18, 18);
            }
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) graphics.blit(TEXTURE, this.leftPos + 27 + 36 * x, this.topPos + 27 + 36 * y, 230, 16, 18, 18);
            }
            graphics.blit(TEXTURE, this.leftPos + 156, this.topPos + 6, 230, 34, 18, 18);
            graphics.blit(TEXTURE, this.leftPos + 157, this.topPos + 26, 230, 0, 16, 16);
        }

        this.drawInfoIcon(graphics, 36, 0xFF3AA0C8, "i");
        this.drawInfoIcon(graphics, 52, 0xFFC89A3A, "i");
        if (this.menu.waterFill() <= 0) this.drawInfoIcon(graphics, 68, 0xFFC83A3A, "!");
        if (this.menu.carbonDioxideFill() <= 4000) this.drawInfoIcon(graphics, 84, 0xFFC83A3A, "!");
    }

    private void drawTankBar(GuiGraphics graphics, int x, int y, int fill, int capacity, int typeId) {
        int width = (int) Math.min(TANK_WIDTH, Math.max(0L, (long) fill * TANK_WIDTH / Math.max(1, capacity)));
        if (width <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + width, this.topPos + y + TANK_HEIGHT, 0xFF000000 | fluid.getColor());
    }

    /** The original {@code GUIElements.drawSmoothGauge} needle, drawn as a one-pixel line. */
    private void drawNeedle(GuiGraphics graphics, int centerX, int centerY, double progress, int color) {
        double angle = Math.toRadians(-Mth.clamp(progress, 0.0D, 1.0D) * 270.0D - 45.0D);
        for (int step = 1; step <= 6; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 1, this.topPos + y + 1, color);
        }
        graphics.fill(this.leftPos + centerX - 1, this.topPos + centerY - 1, this.leftPos + centerX + 2, this.topPos + centerY + 2, color);
    }

    private void drawInfoIcon(GuiGraphics graphics, int y, int color, String glyph) {
        int x = this.leftPos - 16;
        int top = this.topPos + y;
        graphics.fill(x, top, x + 16, top + 16, 0xAA000000 | color);
        graphics.drawString(this.font, glyph, x + 6, top + 4, 0xFFFFFFFF, false);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.isHovering(157, 26, 16, 16, mouseX, mouseY)) return this.clickButton(ZirnoxMenu.BUTTON_CONTROL);
            if (this.isHovering(189, 103, 36, 36, mouseX, mouseY)) return this.clickButton(ZirnoxMenu.BUTTON_VENT);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickButton(int id) {
        if (this.minecraft == null || this.minecraft.gameMode == null) return false;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        if (id == ZirnoxMenu.BUTTON_CONTROL) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, this.menu.isOn() ? 0.75F : 1.0F));
        } else {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.5F));
        }
        return true;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(STEAM_X, STEAM_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            this.fluidTooltip(graphics, mouseX, mouseY, this.menu.steamTypeId(), this.menu.steamFill(), this.menu.steamCapacity());
        } else if (this.isHovering(STEAM_X, WATER_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            this.fluidTooltip(graphics, mouseX, mouseY, this.menu.waterTypeId(), this.menu.waterFill(), this.menu.waterCapacity());
        } else if (this.isHovering(153, 103, 18, 18, mouseX, mouseY)) {
            this.fluidTooltip(graphics, mouseX, mouseY, this.menu.carbonDioxideTypeId(), this.menu.carbonDioxideFill(), this.menu.carbonDioxideCapacity());
        } else if (this.isHovering(189, 5, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Temperature:"),
                    Component.literal("   " + this.menu.temperatureCelsius() + "\u00B0C")), mouseX, mouseY);
        } else if (this.isHovering(189, 25, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Pressure:"),
                    Component.literal("   " + this.menu.pressureBar() + " bar")), mouseX, mouseY);
        } else if (this.isHovering(157, 26, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(this.menu.isOn() ? "Reactor is on" : "Reactor is off"),
                    Component.literal(this.menu.isRedstonePowered() ? "Redstone signal locks the switch" : "Click to toggle")), mouseX, mouseY);
        } else if (this.isHovering(189, 103, 36, 36, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Vent 1,000 mB CO2")), mouseX, mouseY);
        } else if (this.isHovering(-16, 36, 16, 16, mouseX, mouseY)) {
            this.infoTooltip(graphics, mouseX, mouseY, "desc.gui.zirnox.coolant");
        } else if (this.isHovering(-16, 52, 16, 16, mouseX, mouseY)) {
            this.infoTooltip(graphics, mouseX, mouseY, "desc.gui.zirnox.pressure");
        } else if (this.menu.waterFill() <= 0 && this.isHovering(-16, 68, 16, 16, mouseX, mouseY)) {
            this.infoTooltip(graphics, mouseX, mouseY, "desc.gui.zirnox.warning1");
        } else if (this.menu.carbonDioxideFill() < 4000 && this.isHovering(-16, 84, 16, 16, mouseX, mouseY)) {
            this.infoTooltip(graphics, mouseX, mouseY, "desc.gui.zirnox.warning2");
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void fluidTooltip(GuiGraphics graphics, int mouseX, int mouseY, int typeId, int fill, int capacity) {
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.renderComponentTooltip(this.font, List.of(
                Component.translatable(fluid.getUnlocalizedName()),
                Component.literal(fill + "/" + capacity + " mB")), mouseX, mouseY);
    }

    private void infoTooltip(GuiGraphics graphics, int mouseX, int mouseY, String key) {
        String text = Component.translatable(key).getString();
        List<Component> lines = new ArrayList<>();
        for (String line : text.split("\\$")) lines.add(Component.literal(line));
        graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }
}
