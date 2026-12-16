package com.hbm.port.machine.foundry;

import com.hbm.port.client.gui.MoltenColumnRenderer;
import com.hbm.port.client.gui.MoltenColumnSpec;
import com.hbm.port.machine.chemfactory.GhostItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUICrucible}: the original 176 x 214 texture, gauge positions and the exact
 * {@code drawStack} additive blended tinted strips from {@code gui_crucible.png} (normal column
 * u=176, additive column u=210, 34 x 79 px at waste x=17 / recipe x=62, bottom y=97). Tooltips are
 * the original {@code drawStackInfo} lists (red Empty, yellow material name + formatted amount,
 * shift shows mB), progress/heat TU lines and recipe.print().
 */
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
        else graphics.renderItem(GhostItems.templateFolder(), leftPos + 107, topPos + 81);

        MoltenColumnRenderer.draw(graphics, TEXTURE, leftPos, topPos,
                MoltenColumnSpec.crucible(layers(menu.recipeStacks()), CrucibleEntity.recipeZCapacity, 62));
        MoltenColumnRenderer.draw(graphics, TEXTURE, leftPos, topPos,
                MoltenColumnSpec.crucible(layers(menu.wasteStacks()), CrucibleEntity.wasteZCapacity, 17));
    }

    private static List<MoltenColumnSpec.Stack> layers(List<MoltenStack> stacks) {
        List<MoltenColumnSpec.Stack> layers = new ArrayList<>(stacks.size());
        for (MoltenStack stack : stacks) {
            boolean additive = stack.material.behavior() == MoltenMaterial.SmeltingBehavior.ADDITIVE;
            layers.add(new MoltenColumnSpec.Stack(stack.amount, additive, stack.material.moltenColor()));
        }
        return layers;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (inRect(mouseX, mouseY, 106, 80, 18, 18)) {
            CrucibleRecipe recipe = menu.recipe();
            if (recipe != null) graphics.renderComponentTooltip(this.font, recipe.print(), mouseX, mouseY);
            else graphics.renderTooltip(this.font, Component.translatable("gui.recipe.setRecipe").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
        } else if (inRect(mouseX, mouseY, 16, 17, 36, 81)) {
            graphics.renderComponentTooltip(this.font, stackInfo(menu.wasteStacks()), mouseX, mouseY);
        } else if (inRect(mouseX, mouseY, 61, 17, 36, 81)) {
            graphics.renderComponentTooltip(this.font, stackInfo(menu.recipeStacks()), mouseX, mouseY);
        } else if (inRect(mouseX, mouseY, 125, 81, 34, 7)) {
            graphics.renderTooltip(this.font, Component.literal(String.format(Locale.US, "%,d", menu.progress()) + " / "
                    + String.format(Locale.US, "%,d", CrucibleEntity.processTime) + "TU"), mouseX, mouseY);
        } else if (inRect(mouseX, mouseY, 125, 90, 34, 7)) {
            graphics.renderTooltip(this.font, Component.literal(String.format(Locale.US, "%,d", menu.heat()) + " / "
                    + String.format(Locale.US, "%,d", CrucibleEntity.maxHeat) + "TU"), mouseX, mouseY);
        }
    }

    private static List<Component> stackInfo(List<MoltenStack> stacks) {
        List<Component> lines = new ArrayList<>();
        if (stacks.isEmpty()) lines.add(Component.literal(ChatFormatting.RED + "Empty"));
        boolean shift = Screen.hasShiftDown();
        for (MoltenStack stack : stacks) {
            lines.add(Component.literal(ChatFormatting.YELLOW + Component.translatable(stack.material.unlocalizedName()).getString()
                    + ": " + MatsFormat.amount(stack.amount, shift)));
        }
        return lines;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }
}
