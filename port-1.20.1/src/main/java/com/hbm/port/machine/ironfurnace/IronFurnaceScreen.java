package com.hbm.port.machine.ironfurnace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public class IronFurnaceScreen extends AbstractContainerScreen<IronFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_furnace_iron.png");

    public IronFurnaceScreen(IronFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, imageHeight - 94, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int progress = menu.progress() * 70 / Math.max(menu.processingTime(), 1);
        if (progress > 0) graphics.blit(TEXTURE, leftPos + 53, topPos + 36, 176, 18, progress, 5);

        int burn = menu.burnTime() * 70 / Math.max(menu.maxBurnTime(), 1);
        if (burn > 0) graphics.blit(TEXTURE, leftPos + 53, topPos + 45, 176, 23, burn, 5);

        if (canSmelt()) graphics.blit(TEXTURE, leftPos + 70, topPos + 16, 176, 0, 18, 18);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isHovering(52, 35, 71, 7, mouseX, mouseY)) {
            int percent = menu.progress() * 100 / Math.max(menu.processingTime(), 1);
            graphics.renderTooltip(font, Component.literal(percent + "%"), mouseX, mouseY);
        } else if (isHovering(52, 44, 71, 7, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(menu.burnTime() / 20 + "s"), mouseX, mouseY);
        } else {
            Slot slot = hoveredSlot;
            if (slot != null && (slot.index == IronFurnaceEntity.SLOT_FUEL_A || slot.index == IronFurnaceEntity.SLOT_FUEL_B)
                    && !slot.hasItem() && menu.getCarried().isEmpty()) {
                graphics.renderComponentTooltip(font, menu.fuelBonuses(), mouseX, mouseY);
            }
        }
    }

    /** Client side equivalent of TileEntityFurnaceIron.canSmelt using the synced slots. */
    private boolean canSmelt() {
        if (menu.burnTime() <= 0 || minecraft == null || minecraft.level == null) return false;
        ItemStack input = menu.getSlot(IronFurnaceEntity.SLOT_INPUT).getItem();
        if (input.isEmpty()) return false;
        SmeltingRecipe recipe = minecraft.level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(input), minecraft.level).orElse(null);
        if (recipe == null) return false;
        ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
        if (result.isEmpty()) return false;
        ItemStack output = menu.getSlot(IronFurnaceEntity.SLOT_OUTPUT).getItem();
        if (output.isEmpty()) return true;
        return ItemStack.isSameItem(result, output) && result.getCount() + output.getCount() <= output.getMaxStackSize();
    }
}
