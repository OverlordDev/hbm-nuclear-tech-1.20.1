package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.chemfactory.GhostItems;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code GUIMachinePlasmaForge}: 176 x 244
 * {@code textures/gui/reactors/gui_fusion_plasmaforge.png}. Energy bar (152, 18, 16 x 62) with
 * the original sprite rows, progress bar (62, 81, up to 70 px), status LEDs (51/56, 76), the two
 * smooth gauges (34, 124) input plasma and (70, 124) booster at 5 px tip / 0xA00000, the input
 * tank (80, 18, 16 x 52), the recipe selector box (7, 80, 18 x 18) with its output icon /
 * template folder fallback and cycling ghost inputs in empty recipe slots. Clicking the selector
 * still advances to the next ported recipe (the original opened {@code GUIScreenRecipeSelector}).
 * The booster slot isotopic list tooltip (icon grid of {@code drawStackText}) is not ported.
 */
public class FusionPlasmaForgeScreen extends AbstractContainerScreen<FusionPlasmaForgeMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_fusion_plasmaforge.png");

    public FusionPlasmaForgeScreen(FusionPlasmaForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 244;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    private FusionForgeRecipes.Recipe selectedRecipe() {
        int index = this.menu.recipeIndex() - 1;
        List<FusionForgeRecipes.Recipe> recipes = FusionForgeRecipes.all();
        return index >= 0 && index < recipes.size() ? recipes.get(index) : null;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) (this.menu.power() * 62L / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            power = Math.min(power, 62);
            graphics.blit(TEXTURE, this.leftPos + 152, this.topPos + 80 - power, 176, 62 - power, 16, power);
        }

        if (this.menu.progress() > 0D) {
            int width = (int) Math.ceil(70D * this.menu.progress());
            if (width > 0) graphics.blit(TEXTURE, this.leftPos + 62, this.topPos + 81, 176, 62, width, 16);
        }

        FusionForgeRecipes.Recipe selected = this.selectedRecipe();
        if (this.menu.didProcess()) {
            graphics.blit(TEXTURE, this.leftPos + 51, this.topPos + 76, 195, 0, 3, 6);
            graphics.blit(TEXTURE, this.leftPos + 56, this.topPos + 76, 195, 0, 3, 6);
        } else if (selected != null) {
            graphics.blit(TEXTURE, this.leftPos + 51, this.topPos + 76, 192, 0, 3, 6);
            if (this.menu.power() >= selected.power()) {
                graphics.blit(TEXTURE, this.leftPos + 56, this.topPos + 76, 192, 0, 3, 6);
            }
        }

        double inputGauge = selected == null || selected.ignitionTemp() <= 0 ? 0D
                : Math.min((double) this.menu.plasma() / (double) selected.ignitionTemp(), 1.5D) / 1.5D;
        double boosterGauge = this.menu.maxBooster() <= 0 ? 0D
                : (double) this.menu.booster() / (double) this.menu.maxBooster();
        this.drawNeedle(graphics, 34, 124, inputGauge, 0xA00000);
        this.drawNeedle(graphics, 70, 124, boosterGauge, 0xA00000);

        graphics.renderItem(selected != null ? selected.output() : GhostItems.templateFolder(),
                this.leftPos + 8, this.topPos + 81);
        this.drawGhostItems(graphics, selected);

        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(this.menu.tankType()), this.menu.tankFill(),
                FusionPlasmaForgeEntity.TANK_CAPACITY, this.leftPos + 80, this.topPos + 18, 16, 52);
    }

    /** Original {@code GUIElements.drawSmoothGauge} needle (tip 5, back 2, side 1). */
    private void drawNeedle(GuiGraphics graphics, int centerX, int centerY, double progress, int color) {
        double clamped = Math.max(0D, Math.min(1D, progress));
        double angle = Math.toRadians(-clamped * 270D - 45D);
        int argb = 0xFF000000 | color;
        for (int step = 1; step <= 5; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 1, this.topPos + y + 1, argb);
        }
    }

    /** Original {@code GUIMachinePlasmaForge.renderItem(...extractForCyclingDisplay(20))} ghost layer. */
    private void drawGhostItems(GuiGraphics graphics, FusionForgeRecipes.Recipe recipe) {
        if (recipe == null) return;
        List<FusionForgeRecipes.Input> inputs = recipe.inputs();
        for (int i = 0; i < inputs.size() && i < FusionPlasmaForgeEntity.INPUT_SLOTS; i++) {
            Slot slot = this.menu.getSlot(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST + i);
            if (slot.hasItem()) continue;
            FusionForgeRecipes.Input input = inputs.get(i);
            ItemStack ghost;
            if (!input.alternatives().isEmpty()) ghost = GhostItems.cyclingStack(input.alternatives(), input.count());
            else {
                ghost = input.stack().copy();
                ghost.setCount(Math.max(1, input.count()));
            }
            if (ghost.isEmpty()) continue;
            graphics.renderItem(ghost, this.leftPos + slot.x, this.topPos + slot.y);
            graphics.fill(this.leftPos + slot.x, this.topPos + slot.y, this.leftPos + slot.x + 16,
                    this.topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isHovering(7, 80, 18, 18, mouseX, mouseY)) {
            int size = FusionForgeRecipes.all().size();
            if (size > 0 && this.minecraft != null && this.minecraft.player != null) {
                int index = Math.floorMod(this.menu.recipeIndex(), size);
                FusionForgeControlNetwork.setRecipe(this.menu.pos(), FusionForgeRecipes.nameAt(index));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        FusionForgeRecipes.Recipe selected = this.selectedRecipe();
        if (this.isHovering(80, 18, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable(HbmFluids.fromId(this.menu.tankType()).getUnlocalizedName()),
                    Component.literal(this.menu.tankFill() + "/" + FusionPlasmaForgeEntity.TANK_CAPACITY + " mB")),
                    mouseX, mouseY);
        } else if (this.isHovering(152, 18, 16, 62, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(
                    shortNumber(this.menu.power()) + "/" + shortNumber(this.menu.maxPower()) + "HE"), mouseX, mouseY);
        } else if (this.isHovering(7, 80, 18, 18, mouseX, mouseY)) {
            if (selected == null) {
                graphics.renderTooltip(this.font, Component.translatable("gui.recipe.setRecipe").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.literal(selected.name()),
                        Component.literal(String.format(Locale.US, "%.2fs, %,d HE/t", selected.duration() / 20D, selected.power()))), mouseX, mouseY);
            }
        } else if (this.isHovering(25, 115, 18, 18, mouseX, mouseY)) {
            Component line;
            if (selected != null) {
                line = Component.literal(ChatFormatting.GREEN + "-> " + ChatFormatting.RESET
                        + shortNumber(this.menu.plasma()) + "TU / " + shortNumber(selected.ignitionTemp()) + "TU");
            } else {
                line = Component.literal("0TU / 0TU");
            }
            graphics.renderTooltip(this.font, line, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    /** BobMathUtil.getShortNumber, as used by the original electricity and plasma tooltips. */
    private static String shortNumber(long value) {
        double result;
        String suffix;
        long absolute = Math.abs(value);
        if (absolute >= 1.0E18D) { result = value / 1.0E18D; suffix = "E"; }
        else if (absolute >= 1.0E15D) { result = value / 1.0E15D; suffix = "P"; }
        else if (absolute >= 1.0E12D) { result = value / 1.0E12D; suffix = "T"; }
        else if (absolute >= 1.0E9D) { result = value / 1.0E9D; suffix = "G"; }
        else if (absolute >= 1.0E6D) { result = value / 1.0E6D; suffix = "M"; }
        else if (absolute >= 1.0E3D) { result = value / 1.0E3D; suffix = "k"; }
        else return Long.toString(value);
        result = result <= -100.0D ? Math.round(result * 10.0D) / 10.0D : Math.round(result * 100.0D) / 100.0D;
        return result + suffix;
    }
}
