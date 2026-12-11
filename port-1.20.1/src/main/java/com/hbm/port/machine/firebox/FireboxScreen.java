package com.hbm.port.machine.firebox;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code GUIFirebox}: background bars, fire icon and the burn module tooltip. */
public class FireboxScreen extends AbstractContainerScreen<FireboxMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_firebox.png");

    public FireboxScreen(FireboxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int heat = menu.heat() * 69 / FireboxEntity.MAX_HEAT;
        if (heat > 0) graphics.blit(TEXTURE, leftPos + 81, topPos + 28, 176, 0, heat, 5);

        int burn = menu.burnTime() * 70 / Math.max(menu.maxBurnTime(), 1);
        if (burn > 0) graphics.blit(TEXTURE, leftPos + 81, topPos + 37, 176, 5, burn, 5);

        if (menu.wasOn()) graphics.blit(TEXTURE, leftPos + 25, topPos + 26, 176, 10, 18, 18);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isHovering(80, 27, 71, 7, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(format(menu.heat()) + " / " + format(FireboxEntity.MAX_HEAT) + "TU"), mouseX, mouseY);
        } else if (isHovering(80, 36, 71, 7, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.literal(menu.burnHeat() + "TU/t"),
                    Component.literal(menu.burnTime() / 20 + "s")), mouseX, mouseY);
        } else {
            Slot slot = hoveredSlot;
            if (slot != null && slot.index < 2 && !slot.hasItem() && menu.getCarried().isEmpty()) {
                List<Component> bonuses = FireboxEntity.fuelBonuses();
                if (!bonuses.isEmpty()) graphics.renderComponentTooltip(font, bonuses, mouseX, mouseY);
            }
        }
    }

    private static String format(int value) { return String.format(Locale.US, "%,d", value); }
}
