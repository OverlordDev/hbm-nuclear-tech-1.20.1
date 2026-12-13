package com.hbm.port.machine.rbmk;

import com.hbm.port.machine.rbmk.RbmkControlAutoEntity.RBMKFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.util.Mth;

/**
 * Port of {@code GUIRBMKControl} and {@code GUIRBMKControlAuto} in one screen: the manual
 * ReaSim control exposes the original single extraction target, the automatic control exposes
 * the original four numbers (level at max heat, level at min heat, max heat, min heat) and the
 * three interpolation buttons. Values keep the original GUI clamps (percent 0..100, heat
 * 0..9999) and are written through {@link RbmkControlAutoNetwork}, so the server stays
 * authoritative.
 */
public class RbmkControlScreen extends AbstractContainerScreen<RbmkControlMenu> {
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 186;

    private CompoundTag state = new CompoundTag();
    private EditBox[] fields = new EditBox[0];
    private final BlockPos pos;

    public RbmkControlScreen(RbmkControlMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.pos = menu.pos();
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    /** Entry point of the sync packet; ignores packets for another screen. */
    public static void acceptSync(BlockPos pos, CompoundTag tag) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof RbmkControlScreen screen && screen.pos.equals(pos)) screen.apply(tag);
    }

    private void apply(CompoundTag tag) {
        this.state = tag;
        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        boolean auto = this.state.getBoolean("auto");

        if (auto) {
            this.fields = new EditBox[4];
            this.fields[0] = this.field(this.leftPos + 30, this.topPos + 27, 100, (int) this.state.getDouble("levelUpper"));
            this.fields[1] = this.field(this.leftPos + 30, this.topPos + 38, 100, (int) this.state.getDouble("levelLower"));
            this.fields[2] = this.field(this.leftPos + 30, this.topPos + 49, 9999, (int) this.state.getDouble("heatUpper"));
            this.fields[3] = this.field(this.leftPos + 30, this.topPos + 60, 9999, (int) this.state.getDouble("heatLower"));

            RBMKFunction function = RBMKFunction.values()[Mth.clamp(this.state.getInt("function"), 0,
                    RBMKFunction.values().length - 1)];
            for (int k = 0; k < RBMKFunction.values().length; k++) {
                RBMKFunction value = RBMKFunction.values()[k];
                this.addRenderableWidget(Button.builder(Component.literal(shortName(value)),
                        button -> this.sendFunction(value.ordinal()))
                        .bounds(this.leftPos + 61, this.topPos + 48 + k * 11, 22, 10).build());
            }
            this.addRenderableWidget(Button.builder(Component.literal("Apply"), button -> this.sendAuto())
                    .bounds(this.leftPos + 28, this.topPos + 70, 55, 12).build());
            this.addRenderableWidget(Button.builder(Component.literal("Function: " + shortName(function)), button -> { })
                    .bounds(this.leftPos + 90, this.topPos + 48, 80, 12).build());
        } else {
            this.fields = new EditBox[1];
            this.fields[0] = this.field(this.leftPos + 30, this.topPos + 27, 100,
                    (int) Math.round(this.state.getDouble("level") * 100D));
            this.addRenderableWidget(Button.builder(Component.literal("Apply"), button -> this.sendManual())
                    .bounds(this.leftPos + 28, this.topPos + 45, 55, 12).build());
        }

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
                .bounds(this.leftPos + 90, this.topPos + 70, 55, 12).build());
        RbmkControlAutoNetwork.request(this.pos);
    }

    private EditBox field(int x, int y, int max, int value) {
        EditBox box = new EditBox(this.font, x, y, 40, 9, Component.empty());
        box.setMaxLength(4);
        box.setValue(Integer.toString(value));
        this.addRenderableWidget(box);
        return box;
    }

    private static String shortName(RBMKFunction function) {
        return switch (function) {
            case LINEAR -> "Lin";
            case QUAD_UP -> "Quad";
            case QUAD_DOWN -> "InvQuad";
        };
    }

    private void sendFunction(int function) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("function", function);
        RbmkControlAutoNetwork.configure(this.pos, tag);
    }

    private void sendManual() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("level", parse(this.fields[0], 100) / 100D);
        RbmkControlAutoNetwork.configure(this.pos, tag);
    }

    private void sendAuto() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("levelUpper", parse(this.fields[0], 100));
        tag.putDouble("levelLower", parse(this.fields[1], 100));
        tag.putDouble("heatUpper", parse(this.fields[2], 9999));
        tag.putDouble("heatLower", parse(this.fields[3], 9999));
        RbmkControlAutoNetwork.configure(this.pos, tag);
    }

    private static double parse(EditBox box, int clamp) {
        try {
            return Mth.clamp(Double.parseDouble(box.getValue()), 0D, clamp);
        } catch (NumberFormatException exception) {
            box.setValue("0");
            return 0D;
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xC0101010);
        graphics.fill(this.leftPos + 1, this.topPos + 1, this.leftPos + this.imageWidth - 1,
                this.topPos + this.imageHeight - 1, 0xFF303030);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, 0x404040, false);
        if (this.state.getBoolean("auto")) {
            graphics.drawString(this.font, "LVL max/min heat", 30, 18, 0xFFFFFF, false);
            graphics.drawString(this.font, "HEAT max/min", 30, 42, 0xFFFFFF, false);
            graphics.drawString(this.font, "Extraction: " + (int) (this.state.getDouble("extraction") * 100D) + "%",
                    124, 27, 0xFFFFFF, false);
        } else {
            graphics.drawString(this.font, "Extraction %", 30, 18, 0xFFFFFF, false);
            graphics.drawString(this.font, "Extraction: " + (int) (this.state.getDouble("extraction") * 100D) + "%",
                    124, 27, 0xFFFFFF, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
