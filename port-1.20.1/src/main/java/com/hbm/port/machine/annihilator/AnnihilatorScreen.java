package com.hbm.port.machine.annihilator;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineAnnihilator}: the original 176 x 208
 * {@code textures/gui/processing/gui_annihilator.png}, the green pool text field at (31, 85) and the
 * monitor tooltip over slot 8 at (151, 35).
 *
 * <p>The original re-sent the whole pool name on every text edit; the port sends the same value
 * through {@link AnnihilatorPoolMessage}. The field keeps the original 20 character limit.</p>
 */
public class AnnihilatorScreen extends AbstractContainerScreen<AnnihilatorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_annihilator.png");
    private static final int FIELD_X = 31;
    private static final int FIELD_Y = 85;
    private static final int FIELD_WIDTH = 80;
    private static final int FIELD_HEIGHT = 8;

    private EditBox poolField;

    public AnnihilatorScreen(AnnihilatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 208;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void init() {
        super.init();
        this.poolField = new EditBox(this.font, this.leftPos + FIELD_X, this.topPos + FIELD_Y, FIELD_WIDTH, FIELD_HEIGHT, Component.empty());
        this.poolField.setTextColor(0x00FF00);
        this.poolField.setBordered(false);
        this.poolField.setMaxLength(20);
        this.poolField.setValue(this.menu.pool());
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.poolField.render(graphics, mouseX, mouseY, partialTick);

        ItemStack monitor = this.menu.getSlot(AnnihilatorEntity.SLOT_MONITOR).getItem();
        if (!monitor.isEmpty() && this.isHovering(151, 35, 18, 18, mouseX, mouseY)) {
            String name = monitor.getHoverName().getString();
            if (monitor.getItem() instanceof ItemFluidIdentifier) name = ItemFluidIdentifier.getPrimary(monitor).getName();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(name + ":"),
                    Component.literal(String.format(Locale.US, "%,d", this.menu.monitor()))), mouseX, mouseY);
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        this.poolField.mouseClicked(mouseX, mouseY, button);
        return true;
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.poolField.isFocused() && this.poolField.keyPressed(keyCode, scanCode, modifiers)) {
            this.menu.sendPool(this.poolField.getValue());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean charTyped(char codePoint, int modifiers) {
        if (this.poolField.isFocused() && this.poolField.charTyped(codePoint, modifiers)) {
            this.menu.sendPool(this.poolField.getValue());
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }
}
