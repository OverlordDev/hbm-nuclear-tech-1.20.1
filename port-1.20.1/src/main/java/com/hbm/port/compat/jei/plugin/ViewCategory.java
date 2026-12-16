package com.hbm.port.compat.jei.plugin;

import com.hbm.port.compat.jei.RecipeViews.Category;
import com.hbm.port.compat.jei.RecipeViews.Part;
import com.hbm.port.compat.jei.RecipeViews.View;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One layout for every machine: inputs on the left, outputs on the right, text lines below. */
final class ViewCategory implements IRecipeCategory<View> {
    private static final int SLOT = 18;
    private static final int ARROW_SPACE = 32;
    private static final int LINE = 10;

    private final RecipeType<View> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable arrow;
    private final int inputColumns, outputColumns, slotRows, width, height;

    ViewCategory(Category category, RecipeType<View> type, IGuiHelper gui) {
        this.type = type;
        List<ItemStack> machines = HbmJeiPlugin.machines(category);
        ItemStack machine = machines.isEmpty() ? new ItemStack(Items.BARRIER) : machines.get(0);
        this.title = category.titleKey() != null ? Component.translatable(category.titleKey()) : machine.getHoverName();
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, machine);
        this.arrow = gui.getRecipeArrow();

        int inputs = 1, outputs = 1, lines = 0;
        for (View view : category.views()) {
            inputs = Math.max(inputs, view.inputs().size());
            outputs = Math.max(outputs, view.outputs().size());
            lines = Math.max(lines, view.info().size());
        }
        this.inputColumns = columns(inputs);
        this.outputColumns = columns(outputs);
        this.slotRows = Math.max(rows(inputs, inputColumns), rows(outputs, outputColumns));
        this.width = Math.max((inputColumns + outputColumns) * SLOT + ARROW_SPACE, lines > 0 ? 130 : 0);
        this.height = slotRows * SLOT + (lines > 0 ? lines * LINE + 3 : 0);
    }

    private static int columns(int count) {
        if (count <= 3) return count;
        if (count <= 4) return 2;
        if (count <= 12) return 3;
        if (count <= 20) return 4;
        return 6;
    }

    private static int rows(int count, int columns) {
        return (count + columns - 1) / columns;
    }

    @Override public RecipeType<View> getRecipeType() { return type; }
    @Override public Component getTitle() { return title; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return width; }
    @Override public int getHeight() { return height; }

    private int left() {
        return (width - (inputColumns + outputColumns) * SLOT - ARROW_SPACE) / 2;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, View view, IFocusGroup focuses) {
        place(builder, view.inputs(), RecipeIngredientRole.INPUT, left(), inputColumns);
        place(builder, view.outputs(), RecipeIngredientRole.OUTPUT, left() + inputColumns * SLOT + ARROW_SPACE,
                outputColumns);
    }

    private void place(IRecipeLayoutBuilder builder, List<Part> parts, RecipeIngredientRole role, int x0, int columns) {
        int y0 = (slotRows - rows(Math.max(1, parts.size()), columns)) * SLOT / 2;
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            IRecipeSlotBuilder slot = builder
                    .addSlot(role, x0 + (i % columns) * SLOT + 1, y0 + (i / columns) * SLOT + 1)
                    .setStandardSlotBackground();
            if (part.fluid() != null) slot.addIngredient(HbmFluidIngredient.TYPE, part.fluid());
            else slot.addItemStacks(part.items());
            if (!part.notes().isEmpty()) {
                slot.addRichTooltipCallback((slotView, tooltip) -> part.notes().forEach(tooltip::add));
            }
        }
    }

    @Override
    public void draw(View view, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, left() + inputColumns * SLOT + (ARROW_SPACE - arrow.getWidth()) / 2,
                (slotRows * SLOT - arrow.getHeight()) / 2);
        Font font = Minecraft.getInstance().font;
        int y = slotRows * SLOT + 3;
        for (Component line : view.info()) {
            int textWidth = font.width(line);
            float scale = textWidth > width ? (float) width / textWidth : 1F;
            graphics.pose().pushPose();
            graphics.pose().translate((width - textWidth * scale) / 2F, y, 0F);
            graphics.pose().scale(scale, scale, 1F);
            graphics.drawString(font, line, 0, 0, 0xFF404040, false);
            graphics.pose().popPose();
            y += LINE;
        }
    }
}
