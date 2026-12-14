package com.hbm.port.energy.wiring;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SeparatorScreen extends Screen {
    private final WiringEntity entity;
    private EditBox limit;
    private ConnectionPriority priority;

    static void open(WiringEntity entity) { Minecraft.getInstance().setScreen(new SeparatorScreen(entity)); }

    private SeparatorScreen(WiringEntity entity) {
        super(entity.getBlockState().getBlock().getName());
        this.entity = entity;
        priority = entity.separator.priority;
    }

    @Override protected void init() {
        String value = limit == null ? Long.toString(entity.separator.configured) : limit.getValue();
        limit = addRenderableWidget(new EditBox(font, width / 2 - 150, 100, 90, 20, Component.literal("Throughput:")));
        limit.setMaxLength(11);
        limit.setValue(value);
        addRenderableWidget(Button.builder(Component.literal(priority.name()), button -> {
            ConnectionPriority[] values = ConnectionPriority.values();
            priority = values[(priority.ordinal() + 1) % values.length];
            button.setMessage(Component.literal(priority.name()));
        }).bounds(width / 2 + 20, 100, 90, 20).build());
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        g.drawString(font, "Throughput:", width / 2 - 150, 80, 0xA0A0A0);
        g.drawString(font, "(max. 10,000,000,000 HE)", width / 2 - 150, 90, 0xA0A0A0);
        g.drawString(font, "Priority:", width / 2 + 20, 80, 0xA0A0A0);
        super.render(g, x, y, partial);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (super.keyPressed(key, scan, modifiers)) return true;
        if (!minecraft.options.keyInventory.matches(key, scan)) return false;
        onClose();
        return true;
    }

    @Override public void removed() {
        long value = entity.separator.configured;
        try { value = Long.parseLong(limit.getValue()); } catch (NumberFormatException ignored) { }
        new SeparatorConfig(entity.getBlockPos(), value, priority).send();
    }

    @Override public boolean isPauseScreen() { return false; }
}
