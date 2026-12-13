package com.hbm.port.missile;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The manual designator screen, replacing {@code GUIScreenDesignator} + its GUI texture with two
 * edit boxes and a button, like the launch pad screen of this slice.
 *
 * <p>Opening it is client-only; the values are sent to the server by
 * {@link DesignatorTargetMessage} and the server writes the item tag. The screen reads its
 * initial values from the stack it was opened with.</p>
 */
public class DesignatorScreen extends Screen {
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_DARK = 0xFF8B8B8B;

    private final ItemStack stack;
    private EditBox targetX;
    private EditBox targetZ;

    private DesignatorScreen(ItemStack stack) {
        super(Component.translatable("gui.hbm.missile.designator"));
        this.stack = stack;
    }

    /** Client entry point; called through {@code DistExecutor} from the manual designator item. */
    public static void open(ItemStack stack) {
        net.minecraft.client.Minecraft.getInstance().setScreen(new DesignatorScreen(stack));
    }

    @Override
    protected void init() {
        super.init();
        int left = (this.width - 176) / 2;
        int top = (this.height - 96) / 2;

        this.targetX = new EditBox(this.font, left + 46, top + 24, 60, 14, Component.translatable("gui.hbm.missile.target_x"));
        this.targetX.setMaxLength(9);
        this.targetX.setFilter(text -> text.isEmpty() || text.matches("-?\\d{0,8}"));
        this.targetX.setValue(Integer.toString(this.stack.hasTag() ? this.stack.getTag().getInt("xCoord") : 0));
        this.addRenderableWidget(this.targetX);

        this.targetZ = new EditBox(this.font, left + 46, top + 44, 60, 14, Component.translatable("gui.hbm.missile.target_z"));
        this.targetZ.setMaxLength(9);
        this.targetZ.setFilter(text -> text.isEmpty() || text.matches("-?\\d{0,8}"));
        this.targetZ.setValue(Integer.toString(this.stack.hasTag() ? this.stack.getTag().getInt("zCoord") : 0));
        this.addRenderableWidget(this.targetZ);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.hbm.missile.set_target"), button -> this.send())
                .bounds(left + 116, top + 33, 44, 16).build());
    }

    private void send() {
        int x = parseInt(this.targetX.getValue(), 0);
        int z = parseInt(this.targetZ.getValue(), 0);
        MissileNetwork.sendToServer(new DesignatorTargetMessage(x, z));
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = (this.width - 176) / 2;
        int top = (this.height - 96) / 2;
        graphics.fill(left, top, left + 176, top + 96, PANEL);
        graphics.fill(left + 4, top + 4, left + 172, top + 92, PANEL_DARK);
        graphics.drawString(this.font, this.title, left + 88 - this.font.width(this.title) / 2, top + 8, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.missile.target_x"), left + 16, top + 28, 4210752, false);
        graphics.drawString(this.font, Component.translatable("gui.hbm.missile.target_z"), left + 16, top + 48, 4210752, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
