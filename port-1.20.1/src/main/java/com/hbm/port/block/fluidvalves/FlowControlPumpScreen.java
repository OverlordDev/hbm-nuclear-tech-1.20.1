package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Port of {@code com.hbm.inventory.gui.GUIPump}: a plain {@link Screen} without texture (the
 * original only calls {@code drawDefaultBackground} and draws its labels). Layout from the
 * original source:
 *
 * <ul>
 *   <li>capacity text field at {@code width/2 - 150, 100}, 90 x 20, max 5 characters, initial text
 *       {@code "" + pump.bufferSize};</li>
 *   <li>pressure button at {@code width/2 - 50, 100}, 90 x 20, label "{n} PU", increments and
 *       wraps from 5 to 0, plays {@code gui.button.press};</li>
 *   <li>priority button at {@code width/2 + 50, 100}, 90 x 20, label = enum name, increments and
 *       wraps over {@link ConnectionPriority}, plays {@code gui.button.press};</li>
 *   <li>labels "Throughput:" / "(max. 10,000mB)" / "Pressure:" / "Priority:" at y 80 / 90 in
 *       colour 0xA0A0A0.</li>
 * </ul>
 *
 * On close the original {@code onGuiClosed} always sends pressure and priority and sends capacity
 * only when {@code Integer.parseInt} succeeds; this screen sends the same
 * {@link FlowControlPumpConfig}. Escape and the inventory key close the screen through
 * {@link Screen}'s default handling.
 */
public class FlowControlPumpScreen extends Screen {
    private static final int LABEL_COLOR = 0xA0A0A0;
    private final BlockPos pos;
    private EditBox capacityField;
    private Button pressureButton;
    private Button priorityButton;
    private final int initialBuffer;
    private final int initialPressure;
    private final int initialPriority;
    private int pressure;
    private int priority;

    public static void open(BlockPos pos, FlowControlPumpEntity pump) {
        Minecraft.getInstance().setScreen(new FlowControlPumpScreen(pos, pump.bufferSize,
                pump.tank.getPressure(), pump.priority.ordinal()));
    }

    public FlowControlPumpScreen(BlockPos pos, int bufferSize, int pressure, int priorityOrdinal) {
        super(Component.literal("Flow Control Pump"));
        this.pos = pos;
        this.initialBuffer = bufferSize;
        this.initialPressure = pressure;
        this.initialPriority = priorityOrdinal;
        this.pressure = pressure;
        this.priority = priorityOrdinal;
    }

    @Override protected void init() {
        String value = this.capacityField == null ? Integer.toString(this.initialBuffer) : this.capacityField.getValue();
        this.capacityField = this.addRenderableWidget(new EditBox(this.font, this.width / 2 - 150, 100, 90, 20, Component.literal("Throughput:")));
        this.capacityField.setMaxLength(5);
        this.capacityField.setValue(value);

        this.pressureButton = this.addRenderableWidget(Button.builder(Component.literal(this.pressure + " PU"), button -> {
            this.pressure++;
            if (this.pressure > 5) this.pressure = 0;
            button.setMessage(Component.literal(this.pressure + " PU"));
            this.playPress();
        }).bounds(this.width / 2 - 50, 100, 90, 20).build());

        this.priorityButton = this.addRenderableWidget(Button.builder(Component.literal(priorityName(this.priority)), button -> {
            this.priority++;
            if (this.priority >= ConnectionPriority.values().length) this.priority = 0;
            button.setMessage(Component.literal(priorityName(this.priority)));
            this.playPress();
        }).bounds(this.width / 2 + 50, 100, 90, 20).build());
    }

    static String priorityName(int ordinal) {
        ConnectionPriority[] values = ConnectionPriority.values();
        return values[Math.abs(ordinal % values.length)].name();
    }

    private void playPress() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawString(this.font, "Throughput:", this.width / 2 - 150, 80, LABEL_COLOR);
        graphics.drawString(this.font, "(max. 10,000mB)", this.width / 2 - 150, 90, LABEL_COLOR);
        graphics.drawString(this.font, "Pressure:", this.width / 2 - 50, 80, LABEL_COLOR);
        graphics.drawString(this.font, "Priority:", this.width / 2 + 50, 80, LABEL_COLOR);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public void removed() {
        if (this.capacityField == null) return;
        boolean hasCapacity = false;
        int capacity = 0;
        try {
            capacity = Integer.parseInt(this.capacityField.getValue());
            hasCapacity = true;
        } catch (NumberFormatException ignored) { }
        new FlowControlPumpConfig(this.pos, hasCapacity, capacity, this.pressure, this.priority).send();
    }

    public int pressure() { return this.pressure; }
    public int priority() { return this.priority; }
    public int initialPressure() { return this.initialPressure; }
    public int initialPriority() { return this.initialPriority; }

    @Override public boolean isPauseScreen() {
        return false;
    }
}
