package com.hbm.port.missile;

import net.minecraft.client.gui.GuiGraphics;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUILaunchPadLarge} without a GUI texture: the panel, slots, power bar and two
 * tank gauges are drawn directly, keeping the original 176 x 236 layout and slot coordinates.
 *
 * <p>The original read its target from the designator item in slot 1 and had no editable fields;
 * this port adds the two target coordinate boxes and a "set" button that sends
 * {@link PadTargetMessage}. The status text ("Not ready" / "Loading..." / "Ready") keeps the
 * original strings through new lang keys because the original hardcoded them in English.</p>
 */
public class LaunchPadScreen extends AbstractContainerScreen<LaunchPadMenu> {
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_DARK = 0xFF8B8B8B;
    private static final int SLOT = 0xFF373737;

    private EditBox targetX;
    private EditBox targetZ;

    public LaunchPadScreen(LaunchPadMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 236;
        this.inventoryLabelY = 142;
    }

    @Override
    protected void init() {
        super.init();
        this.targetX = new EditBox(this.font, this.leftPos + 46, this.topPos + 18, 44, 12,
                Component.translatable("gui.hbm.missile.target_x"));
        this.targetX.setMaxLength(9);
        this.targetX.setFilter(text -> text.isEmpty() || text.matches("-?\\d{0,8}"));
        this.targetX.setValue(Integer.toString(this.menu.targetX()));
        this.addRenderableWidget(this.targetX);

        this.targetZ = new EditBox(this.font, this.leftPos + 46, this.topPos + 32, 44, 12,
                Component.translatable("gui.hbm.missile.target_z"));
        this.targetZ.setMaxLength(9);
        this.targetZ.setFilter(text -> text.isEmpty() || text.matches("-?\\d{0,8}"));
        this.targetZ.setValue(Integer.toString(this.menu.targetZ()));
        this.addRenderableWidget(this.targetZ);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.hbm.missile.set_target"), button -> this.sendTarget())
                .bounds(this.leftPos + 96, this.topPos + 18, 38, 14).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.hbm.missile.set_target"), button -> this.sendTarget())
                .bounds(this.leftPos + 96, this.topPos + 32, 38, 14).build());
    }

    private void sendTarget() {
        int x = parseInt(this.targetX.getValue(), this.menu.targetX());
        int z = parseInt(this.targetZ.getValue(), this.menu.targetZ());
        MissileNetwork.sendToServer(new PadTargetMessage(x, z));
        this.targetX.setValue(Integer.toString(x));
        this.targetZ.setValue(Integer.toString(z));
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, PANEL);
        graphics.fill(this.leftPos + 4, this.topPos + 4, this.leftPos + this.imageWidth - 4, this.topPos + 136, PANEL_DARK);
        for (int[] slot : SLOT_POSITIONS) {
            graphics.fill(this.leftPos + slot[0] - 1, this.topPos + slot[1] - 1,
                    this.leftPos + slot[0] + 17, this.topPos + slot[1] + 17, SLOT);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int x = 8 + col * 18, y = 154 + row * 18;
                graphics.fill(this.leftPos + x - 1, this.topPos + y - 1,
                        this.leftPos + x + 17, this.topPos + y + 17, SLOT);
            }
        }
        for (int col = 0; col < 9; col++) {
            int x = 8 + col * 18, y = 212;
            graphics.fill(this.leftPos + x - 1, this.topPos + y - 1,
                    this.leftPos + x + 17, this.topPos + y + 17, SLOT);
        }

        this.drawBar(graphics, 107, 36, 16, 52, this.menu.power(), this.menu.maxPower(), 0xFFB0B0B0);
        this.drawTankBar(graphics, 125, 36, this.menu.fuelFill(), this.menu.fuelCapacity(), this.menu.fuelTypeId());
        this.drawTankBar(graphics, 143, 36, this.menu.oxidizerFill(), this.menu.oxidizerCapacity(), this.menu.oxidizerTypeId());

        int fuel = this.menu.fuelState();
        int oxidizer = this.menu.oxidizerState();
        if (fuel != 0) graphics.fill(this.leftPos + 130, this.topPos + 23, this.leftPos + 136, this.topPos + 31,
                fuel > 0 ? 0xFF00C000 : 0xFFFF4040);
        if (oxidizer != 0) graphics.fill(this.leftPos + 148, this.topPos + 23, this.leftPos + 154, this.topPos + 31,
                oxidizer > 0 ? 0xFF00C000 : 0xFFFF4040);
    }

    private void drawTankBar(GuiGraphics graphics, int x, int y, int fill, int capacity, int typeId) {
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 16, this.topPos + y + 52, 0xFF202020);
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(typeId), fill, capacity, this.leftPos + x, this.topPos + y, 16, 52);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int height, long fill, long capacity, int color) {
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + width, this.topPos + y + height, 0xFF202020);
        int amount = capacity <= 0L ? 0 : (int) Math.min(height, Math.max(0L, fill * height / capacity));
        if (amount > 0) {
            graphics.fill(this.leftPos + x, this.topPos + y + height - amount,
                    this.leftPos + x + width, this.topPos + y + height, 0xFF000000 | color);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component title = this.title;
        graphics.drawString(this.font, title, this.imageWidth / 2 - this.font.width(title) / 2, 5, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.missile.target_x"), 28, 20, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.missile.target_z"), 28, 34, 4210752, false);

        Component status = Component.translatable(switch (this.menu.state()) {
            case LaunchPadEntity.STATE_READY -> "gui.hbm.missile.state.ready";
            case LaunchPadEntity.STATE_LOADING -> "gui.hbm.missile.state.loading";
            default -> "gui.hbm.missile.state.missing";
        });
        int color = switch (this.menu.state()) {
            case LaunchPadEntity.STATE_READY -> 0x00C000;
            case LaunchPadEntity.STATE_LOADING -> 0xFF8000;
            default -> 0xFF0000;
        };
        graphics.drawString(this.font, status, 34, 118, color, false);
        graphics.drawString(this.font, Component.literal(this.menu.power() + " / " + this.menu.maxPower() + " HE"),
                26, 130, 4210752, false);
    }

    private static final int[][] SLOT_POSITIONS = {
            {26, 36}, {26, 72}, {107, 90}, {125, 90}, {125, 108}, {143, 90}, {143, 108}};
}
