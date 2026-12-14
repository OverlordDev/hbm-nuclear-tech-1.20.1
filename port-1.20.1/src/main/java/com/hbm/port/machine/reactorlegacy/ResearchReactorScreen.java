package com.hbm.port.machine.reactorlegacy;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIReactorResearch}: 176 x 222
 * {@code textures/gui/reactors/gui_research_reactor.png}. The twelve rod slots, the
 * {@code GuiTextField} at (8, 99) (33 x 16), the apply button at (44, 97) (11 x 20), the three
 * seven-segment displays at (14, 25) / (12, 63) / (5, 101), the low-level rod markers and both
 * information panels keep their original coordinates.
 *
 * <p>The original seven-segment {@code NumberDisplay} (vertical 5, horizontal 4, thickness 1,
 * padding 3) is reproduced as filled rectangles, right-aligned in its digit length. The control
 * value displayed is the text field value, exactly like the original.</p>
 */
public class ResearchReactorScreen extends AbstractContainerScreen<ResearchReactorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_research_reactor.png");
    private static final int GREEN = 0x08FF00;
    private static final List<Component> INFO_FLUX = List.of(
            Component.literal("The reactor has to be submerged"),
            Component.literal("in water on its sides to cool."),
            Component.literal("The neutron flux is provided to"),
            Component.literal("adjacent breeding reactors."));
    private static final List<Component> INFO_FUEL = List.of(
            Component.literal("This reactor is fueled with plate fuel."),
            Component.literal("The reaction needs a neutron source to start."));

    private EditBox field;
    private int timer;

    public ResearchReactorScreen(ResearchReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void init() {
        super.init();
        this.field = new EditBox(this.font, this.leftPos + 8, this.topPos + 99, 33, 16, Component.empty());
        this.field.setMaxLength(3);
        this.field.setBordered(false);
        this.field.setValue(Integer.toString((int) Math.round(this.menu.level() * 100D)));
        this.addRenderableWidget(this.field);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 121 - this.font.width(this.title) / 2, 6, 15066597, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        graphics.drawString(this.font, "Flux", 6, 13, 15066597, false);
        graphics.drawString(this.font, "Heat", 6, 51, 15066597, false);
        graphics.drawString(this.font, "Control", 6, 89, 15066597, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.level() <= 0.5D) {
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    graphics.blit(TEXTURE, this.leftPos + 81 + 36 * x, this.topPos + 26 + 36 * y, 176, 0, 8, 8);
                }
            }
            for (int x = 0; x < 2; x++) {
                for (int y = 0; y < 2; y++) {
                    graphics.blit(TEXTURE, this.leftPos + 99 + 36 * x, this.topPos + 44 + 36 * y, 176, 0, 8, 8);
                }
            }
        }

        if (this.timer > 0) {
            graphics.blit(TEXTURE, this.leftPos + 44, this.topPos + 97, 176, 8, 11, 20);
            this.timer--;
        }

        this.drawNumber(graphics, 14, 25, 4, this.menu.flux());
        this.drawNumber(graphics, 12, 63, 3, this.menu.temperatureCelsius());
        this.drawNumber(graphics, 5, 101, 3, this.controlValue());

        this.drawInfoPanel(graphics, -14, 23);
        this.drawInfoPanel(graphics, -14, 61);
    }

    /** The value the original {@code displays[2]} draws: the clamped text field, or 0. */
    private int controlValue() {
        Integer value = this.parseField();
        return value == null ? 0 : value;
    }

    /** {@code NumberUtils.isNumber} + the original clamp to 0..100 and int cast; null if invalid. */
    private Integer parseField() {
        if (this.field == null) return null;
        try {
            double value = Double.parseDouble(this.field.getValue().trim());
            return (int) Math.max(0D, Math.min(100D, value));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(-14, 23, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, INFO_FLUX, mouseX, mouseY);
        } else if (this.isHovering(-14, 61, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, INFO_FUEL, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (this.field != null && this.field.mouseClicked(mouseX, mouseY, button)) handled = true;
        if (button == 0 && this.isHovering(44, 97, 11, 20, mouseX, mouseY)) {
            this.apply();
            handled = true;
        }
        return handled;
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.field != null && this.field.isFocused() && keyCode != 256) {
            this.field.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean charTyped(char character, int modifiers) {
        if (this.field != null && this.field.isFocused() && this.field.charTyped(character, modifiers)) return true;
        return super.charTyped(character, modifiers);
    }

    /** The original apply block: clamp to 0..100, send the level, blink the button for 15 frames. */
    private void apply() {
        Integer parsed = this.parseField();
        if (parsed == null) return;
        int percent = parsed;
        if (this.field != null) this.field.setValue(Integer.toString(percent));
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, percent);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.5F));
        }
        this.timer = 15;
    }

    private void drawInfoPanel(GuiGraphics graphics, int x, int y) {
        int left = this.leftPos + x;
        int top = this.topPos + y;
        graphics.fill(left, top, left + 16, top + 16, 0xFF3A6E9E);
        graphics.drawString(this.font, "i", left + 6, top + 4, 0xFFFFFFFF, false);
    }

    /// SEVEN-SEGMENT DISPLAY (NumberDisplay) ///

    private void drawNumber(GuiGraphics graphics, int x, int y, int digits, int value) {
        String text = Integer.toString(value);
        int gap = digits - text.length();
        for (int i = 0; i < text.length(); i++) {
            this.drawChar(graphics, x + 9 * (i + gap), y, text.charAt(i));
        }
    }

    private void drawChar(GuiGraphics graphics, int x, int y, char character) {
        switch (character) {
            case '1' -> { vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 1, 1); }
            case '2' -> { horizontal(graphics, x, y, 0); vertical(graphics, x, y, 1, 0); horizontal(graphics, x, y, 1); vertical(graphics, x, y, 0, 1); horizontal(graphics, x, y, 2); }
            case '3' -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 1); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 1, 1); }
            case '4' -> { vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 1, 1); horizontal(graphics, x, y, 1); }
            case '5' -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 1); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 1, 1); }
            case '6' -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 1); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 0, 1); vertical(graphics, x, y, 1, 1); }
            case '7' -> { horizontal(graphics, x, y, 0); vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 1, 1); }
            case '8' -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 1); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 0, 1); vertical(graphics, x, y, 1, 1); }
            case '9' -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 1); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 1, 1); }
            case '0' -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 0, 1); vertical(graphics, x, y, 1, 0); vertical(graphics, x, y, 1, 1); }
            case '-' -> horizontal(graphics, x, y, 1);
            default -> { horizontal(graphics, x, y, 0); horizontal(graphics, x, y, 1); horizontal(graphics, x, y, 2); vertical(graphics, x, y, 0, 0); vertical(graphics, x, y, 0, 1); }
        }
    }

    private void horizontal(GuiGraphics graphics, int x, int y, int position) {
        this.segment(graphics, x + 1, y + position * 6, 4, 1);
    }

    private void vertical(GuiGraphics graphics, int x, int y, int column, int row) {
        this.segment(graphics, x + column * 5, y + row * 6 + 1, 1, 5);
    }

    private void segment(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + width, this.topPos + y + height, GREEN);
    }
}
