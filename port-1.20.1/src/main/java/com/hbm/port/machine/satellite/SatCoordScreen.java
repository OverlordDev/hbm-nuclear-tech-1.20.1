package com.hbm.port.machine.satellite;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIScreenSatCoord}: 176 x 126
 * {@code textures/gui/satellites/gui_sat_coord.png}, the three number fields at (66, 21),
 * (66, 56) and (66, 92) and the send button at (133, 52) 18 x 18.
 *
 * <p>The original drew a focused-field frame at (61, 16/52/88) 54 x 18 and a "connected" marker at
 * (120, 17/25); the port keeps the texture and the field layout, sends the same
 * {@code x}/{@code y}/{@code z} action and closes on success.</p>
 */
public class SatCoordScreen extends Screen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/satellites/gui_sat_coord.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 126;

    private final ItemStack stack;
    private EditBox xField;
    private EditBox yField;
    private EditBox zField;

    private SatCoordScreen(ItemStack stack) {
        super(Component.translatable("item.hbm.sat_coord"));
        this.stack = stack;
    }

    /** Client entry point, called through {@code DistExecutor} from {@link SatCoordItem}. */
    public static void open(ItemStack stack) {
        net.minecraft.client.Minecraft.getInstance().setScreen(new SatCoordScreen(stack));
    }

    @Override
    protected void init() {
        super.init();
        int left = (this.width - WIDTH) / 2;
        int top = (this.height - HEIGHT) / 2;

        this.xField = this.field(left + 66, top + 21);
        this.yField = this.field(left + 66, top + 56);
        this.zField = this.field(left + 66, top + 92);
        this.addRenderableWidget(this.xField);
        this.addRenderableWidget(this.yField);
        this.addRenderableWidget(this.zField);

        this.addRenderableWidget(Button.builder(Component.literal(">"), button -> this.send())
                .bounds(left + 133, top + 52, 18, 18).build());
    }

    private EditBox field(int x, int y) {
        EditBox box = new EditBox(this.font, x, y, 48, 12, Component.literal(""));
        box.setMaxLength(8);
        box.setFilter(text -> text.isEmpty() || text.matches("-?\\d{0,7}"));
        box.setTextColor(0xFFFFFF);
        return box;
    }

    private void send() {
        int x = parseInt(this.xField.getValue(), 0);
        int z = parseInt(this.zField.getValue(), 0);
        boolean hasY = !this.yField.getValue().isEmpty() && !this.yField.getValue().equals("-");
        int y = hasY ? parseInt(this.yField.getValue(), 0) : -1;
        SatelliteNetwork.sendToServer(new SatelliteCoordsMessage(x, y, z, hasY));
        this.onClose();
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
        int left = (this.width - WIDTH) / 2;
        int top = (this.height - HEIGHT) / 2;
        graphics.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT);
        if (this.xField.isFocused()) graphics.blit(TEXTURE, left + 61, top + 16, 0, 126, 54, 18);
        if (this.yField.isFocused()) graphics.blit(TEXTURE, left + 61, top + 52, 0, 126, 54, 18);
        if (this.zField.isFocused()) graphics.blit(TEXTURE, left + 61, top + 88, 0, 126, 54, 18);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
