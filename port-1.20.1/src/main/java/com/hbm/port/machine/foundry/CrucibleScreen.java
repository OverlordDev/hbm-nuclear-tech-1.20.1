package com.hbm.port.machine.foundry;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Port of {@code GUICrucible}; the original 176 x 214 texture and gauge positions are kept. */
public class CrucibleScreen extends AbstractContainerScreen<CrucibleMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_crucible.png");

    public CrucibleScreen(CrucibleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 214;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    private boolean inRect(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + width && mouseY >= topPos + y && mouseY < topPos + y + height;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inRect(mouseX, mouseY, 106, 80, 18, 18)) {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int progress = Math.min(33, menu.progress() * 33 / Math.max(1, CrucibleEntity.processTime));
        if (progress > 0) graphics.blit(TEXTURE, leftPos + 126, topPos + 82, 176, 0, progress, 5);
        int heat = Math.min(33, menu.heat() * 33 / Math.max(1, CrucibleEntity.maxHeat));
        if (heat > 0) graphics.blit(TEXTURE, leftPos + 126, topPos + 91, 176, 5, heat, 5);

        CrucibleRecipe recipe = menu.recipe();
        if (recipe != null) graphics.renderItem(recipe.icon, leftPos + 107, topPos + 81);

        drawTank(graphics, 62, menu.recipeTotal(), CrucibleEntity.recipeZCapacity, menu.materialColor(menu.recipeMaterialId()));
        drawTank(graphics, 17, menu.wasteTotal(), CrucibleEntity.wasteZCapacity, menu.materialColor(menu.wasteMaterialId()));
    }

    private void drawTank(GuiGraphics graphics, int x, int amount, int capacity, int color) {
        if (amount <= 0) return;
        int height = Math.min(79, amount * 79 / Math.max(1, capacity));
        graphics.fill(leftPos + x, topPos + 97 - height, leftPos + x + 34, topPos + 97, 0xFF000000 | color);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (inRect(mouseX, mouseY, 106, 80, 18, 18)) {
            CrucibleRecipe recipe = menu.recipe();
            Component line = recipe == null ? Component.translatable("gui.recipe.setRecipe")
                    : Component.literal(recipe.name);
            graphics.renderTooltip(this.font, line, mouseX, mouseY);
        } else if (inRect(mouseX, mouseY, 62, 17, 34, 81)) {
            graphics.renderTooltip(this.font, Component.literal(MatsFormat.amount(menu.recipeTotal())), mouseX, mouseY);
        } else if (inRect(mouseX, mouseY, 17, 17, 34, 81)) {
            graphics.renderTooltip(this.font, Component.literal(MatsFormat.amount(menu.wasteTotal())), mouseX, mouseY);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        if (menu.recipe() != null) {
            ItemStack icon = menu.recipe().icon;
            if (!icon.isEmpty()) graphics.drawString(this.font, icon.getHoverName(), 107, 66, 0xFFFFFF, false);
        }
    }
}
