package com.hbm.port.machine.fusion;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIFusionKlystron}: 194 x 200 {@code textures/gui/reactors/gui_fusion_klystron.png}.
 * The power bar (8, 18, 16 x 52), the compressed air tank (76, 71), the three state LEDs
 * (160/170/180, 71) and the output target text field (84, 22, 102 x 12) keep their original
 * positions. The field sends the target on every edit, like the original
 * {@code NBTControlPacket}.
 */
public class FusionKlystronScreen extends AbstractContainerScreen<FusionKlystronMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_fusion_klystron.png");
    private EditBox field;

    public FusionKlystronScreen(FusionKlystronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 194;
        this.imageHeight = 200;
        this.inventoryLabelY = this.imageHeight - 93;
    }

    @Override
    protected void init() {
        super.init();
        this.field = new EditBox(this.font, this.leftPos + 84, this.topPos + 22, 102, 12, Component.empty());
        this.field.setMaxLength(9);
        this.field.setBordered(false);
        this.field.setTextColor(0x00FF00);
        this.field.setTextColorUneditable(0x008000);
        this.field.setValue(Long.toString(this.menu.outputTarget()));
        this.addRenderableWidget(this.field);
    }

    private void applyField() {
        if (this.minecraft == null || this.minecraft.player == null) return;
        long value;
        try {
            value = Long.parseLong(this.field.getValue().isEmpty() ? "0" : this.field.getValue());
        } catch (NumberFormatException exception) {
            return;
        }
        FusionControlNetwork.setOutput(this.menu.pos(), value);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 115 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 35, this.inventoryLabelY, 4210752, false);

        String result = "= " + String.format(Locale.US, "%,d", this.menu.outputTarget()) + " KyU"
                + (this.menu.outputTarget() >= FusionKlystronEntity.MAX_OUTPUT ? " (max)" : "");
        graphics.drawString(this.font, result, 183 - this.font.width(result), 40, 0x00FF00, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) Mth.clamp(this.menu.power() * 52L / Math.max(1L, this.menu.maxPower()), 0L, 52L);
        if (energy > 0) graphics.blit(TEXTURE, this.leftPos + 8, this.topPos + 70 - energy, 194, 52 - energy, 16, energy);

        double outputGauge = this.menu.outputTarget() <= 0 ? 0D : (double) this.menu.output() / (double) this.menu.outputTarget();
        double airGauge = (double) this.menu.airFill() / Math.max(1, this.menu.airCapacity());
        double powerGauge = FusionTorusEntity.getSpeedScaled(this.menu.maxPower(), this.menu.power());
        drawNeedle(graphics, 52, 80, outputGauge);
        drawNeedle(graphics, 88, 80, airGauge);
        drawNeedle(graphics, 124, 80, powerGauge);

        led(graphics, 160, powerGauge >= 0.5D && this.menu.output() > 0, powerGauge > 0);
        led(graphics, 170, airGauge >= 0.5D && this.menu.output() > 0, airGauge > 0);
        led(graphics, 180, this.menu.output() >= this.menu.outputTarget() && this.menu.output() > 0, this.menu.output() > 0);
    }

    private void led(GuiGraphics graphics, int x, boolean lit, boolean on) {
        if (lit) graphics.blit(TEXTURE, this.leftPos + x, this.topPos + 71, 210, 8, 8, 8);
        else if (on) graphics.blit(TEXTURE, this.leftPos + x, this.topPos + 71, 210, 0, 8, 8);
    }

    /** The original {@code GUIElements.drawSmoothGauge} needle (tip 5, back 2, side 1, colour 0xA00000). */
    private void drawNeedle(GuiGraphics graphics, int centerX, int centerY, double progress) {
        double clamped = Math.max(0D, Math.min(1D, progress));
        double angle = Math.toRadians(-clamped * 270D - 45D);
        for (int step = 1; step <= 5; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 1, this.topPos + y + 1, 0xFFA00000);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(8, 18, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", this.menu.power()) + " / "
                            + String.format(Locale.US, "%,d", this.menu.maxPower()) + " HE")), mouseX, mouseY);
        } else if (this.isHovering(76, 71, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.airFill() + " / " + this.menu.airCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(43, 71, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.output() + " / " + this.menu.outputTarget() + " KyU")), mouseX, mouseY);
        } else if (this.isHovering(115, 71, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.output() + "HE / " + this.menu.outputTarget() + "HE")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.field.keyPressed(keyCode, scanCode, modifiers)) {
            this.applyField();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
