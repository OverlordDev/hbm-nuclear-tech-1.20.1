package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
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
        if (energy > 0) graphics.fill(this.leftPos + 8, this.topPos + 70 - energy, this.leftPos + 24, this.topPos + 70, 0xFFA00000);

        int air = (int) Mth.clamp((long) this.menu.airFill() * 52 / Math.max(1, this.menu.airCapacity()), 0, 52);
        if (air > 0) {
            HbmFluid fluid = HbmFluids.fromId(this.menu.airType());
            graphics.fill(this.leftPos + 76, this.topPos + 71 + 52 - air, this.leftPos + 94, this.topPos + 71 + 52, 0xFF000000 | fluid.getColor());
        }

        int output = this.menu.outputTarget() <= 0 ? 0
                : (int) Mth.clamp(this.menu.output() * 52D / (double) this.menu.outputTarget(), 0D, 52D);
        if (output > 0) graphics.fill(this.leftPos + 52, this.topPos + 80, this.leftPos + 52 + output, this.topPos + 88, 0xFFA00000);

        if (this.menu.output() > 0) {
            graphics.fill(this.leftPos + 160, this.topPos + 71, this.leftPos + 168, this.topPos + 79, 0xFF00FF00);
            graphics.fill(this.leftPos + 180, this.topPos + 71, this.leftPos + 188, this.topPos + 79, 0xFF00FF00);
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
        } else if (this.isHovering(76, 71, 18, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.airFill() + " / " + this.menu.airCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(43, 71, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.output() + " / " + this.menu.outputTarget() + " KyU")), mouseX, mouseY);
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
