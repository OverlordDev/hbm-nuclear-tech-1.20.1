package com.hbm.port.machine.ammopress;

import com.hbm.port.machine.ammopress.AmmoPressRecipes.Recipe;
import java.util.ArrayList;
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
 * Port of {@code GUIMachineAmmoPress}: 176 x 200 background, the four-by-three recipe list on the
 * left, the search field at the original position, the 3 x 3 input grid, the output slot and the
 * original player inventory at 118 / 176. Paging is by the two arrows, the mouse wheel or the search
 * field, all with the original page stride of three recipes.
 */
public class AmmoPressScreen extends AbstractContainerScreen<AmmoPressMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_ammo_press.png");

    private final List<Recipe> recipes = new ArrayList<>();
    private int index;
    private int size;
    private String filter = "";
    private EditBox search;

    public AmmoPressScreen(AmmoPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 200;
        inventoryLabelY = 106;
        refresh();
    }

    @Override protected void init() {
        super.init();
        search = new EditBox(font, leftPos + 10, topPos + 75, 66, 12, Component.empty());
        search.setBordered(false);
        search.setTextColor(0xFFFFFF);
        search.setMaxLength(25);
        search.setResponder(value -> {
            filter = value.toLowerCase(Locale.ROOT);
            refresh();
        });
        addRenderableWidget(search);
    }

    private void refresh() {
        recipes.clear();
        for (Recipe recipe : AmmoPressRecipes.recipes()) {
            if (filter.isEmpty() || name(recipe).toLowerCase(Locale.ROOT).contains(filter)) recipes.add(recipe);
        }
        index = 0;
        size = Math.max(0, (int) Math.ceil((recipes.size() - 12) / 3D));
    }

    private static String name(Recipe recipe) {
        return AmmoPressRecipes.output(recipe).getHoverName().getString();
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (isHovering(7, 17, 9, 54, mouseX, mouseY)) graphics.blit(TEXTURE, leftPos + 7, topPos + 17, 176, 0, 9, 54);
        if (isHovering(88, 17, 9, 54, mouseX, mouseY)) graphics.blit(TEXTURE, leftPos + 88, topPos + 17, 185, 0, 9, 54);
        if (search != null && search.isFocused()) graphics.blit(TEXTURE, leftPos + 8, topPos + 72, 176, 54, 70, 16);

        int selected = menu.selectedRecipe();
        for (int i = index * 3; i < index * 3 + 12 && i < recipes.size(); i++) {
            int ind = i - index * 3;
            int x = leftPos + 16 + 18 * (ind / 3);
            int y = topPos + 17 + 18 * (ind % 3);
            int fullIndex = AmmoPressRecipes.recipes().indexOf(recipes.get(i));
            graphics.blit(TEXTURE, x, y, fullIndex == selected ? 194 : 212, 0, 18, 18);
            ItemStack stack = AmmoPressRecipes.output(recipes.get(i));
            graphics.renderItem(stack, x + 1, y + 1);
            graphics.renderItemDecorations(font, stack, x + 1, y + 1);
        }

        Recipe recipe = AmmoPressRecipes.get(selected);
        if (recipe != null) {
            for (int slot = 0; slot < AmmoPressRecipes.INPUT_SLOTS; slot++) {
                if (recipe.input()[slot] == null || !menu.slots.get(slot).getItem().isEmpty()) continue;
                ItemStack ghost = AmmoPressRecipes.displayIngredient(recipe, slot);
                graphics.setColor(1F, 1F, 1F, 0.5F);
                graphics.renderItem(ghost, leftPos + 116 + 18 * (slot % 3), topPos + 18 + 18 * (slot / 3));
                graphics.setColor(1F, 1F, 1F, 1F);
            }
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int i = index * 3; i < index * 3 + 12 && i < recipes.size(); i++) {
            int ind = i - index * 3;
            if (isHovering(16 + 18 * (ind / 3), 17 + 18 * (ind % 3), 18, 18, mouseX, mouseY)) {
                graphics.renderTooltip(font, AmmoPressRecipes.output(recipes.get(i)), mouseX, mouseY);
                break;
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (hoveredSlot != null) return handled;
        if (isHovering(7, 17, 9, 54, mouseX, mouseY)) {
            if (index > 0) index--;
            return true;
        }
        if (isHovering(88, 17, 9, 54, mouseX, mouseY)) {
            if (index < size) index++;
            return true;
        }
        for (int i = index * 3; i < index * 3 + 12 && i < recipes.size(); i++) {
            int ind = i - index * 3;
            if (!isHovering(16 + 18 * (ind / 3), 17 + 18 * (ind % 3), 18, 18, mouseX, mouseY)) continue;
            int selection = AmmoPressRecipes.recipes().indexOf(recipes.get(i));
            if (selection >= 0 && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selection);
            }
            return true;
        }
        return handled;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (isHovering(0, 0, imageWidth, imageHeight, mouseX, mouseY)) {
            if (delta > 0 && index > 0) index--;
            if (delta < 0 && index < size) index++;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (search != null && search.isFocused() && search.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean charTyped(char codePoint, int modifiers) {
        if (search != null && search.isFocused() && search.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }
}
