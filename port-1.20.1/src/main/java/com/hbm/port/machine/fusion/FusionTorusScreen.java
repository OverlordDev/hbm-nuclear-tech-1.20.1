package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.chemfactory.GhostItems;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code GUIFusionTorus}: 230 x 244 {@code textures/gui/reactors/gui_fusion_torus.png}.
 * The energy bar (8, 18, 16 x 62), the four fuel tanks at (44/62/80/152, 18), the two coolant
 * tanks at (188/206, 46), the progress and bonus bars at (98, 81/91) and the three state LEDs at
 * (160/170/180, 115) keep their original positions.
 *
 * <p>The original recipe selector (43, 80, 18 x 18) opened the blueprint selector; blueprints are
 * not ported, so the same button cycles the ten default recipes and shift-click cycles backwards.
 * The selector renders the recipe's item output at (44, 81) or the template folder when no recipe
 * is selected; fluid-only recipes (original {@code ItemFluidIcon}) cannot be drawn as the
 * {@code fluid_icon} item is not part of the port. The gauges are drawn as bars instead of the
 * original smooth gauges.</p>
 */
public class FusionTorusScreen extends AbstractContainerScreen<FusionTorusMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_fusion_torus.png");

    public FusionTorusScreen(FusionTorusMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 244;
        this.inventoryLabelY = this.imageHeight - 93;
    }

    private void cycle(boolean forward) {
        if (this.minecraft == null || this.minecraft.gameMode == null) return;
        int id = forward ? FusionTorusMenu.BUTTON_NEXT_RECIPE : FusionTorusMenu.BUTTON_PREVIOUS_RECIPE;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 106 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 35, this.inventoryLabelY, 4210752, false);

        String temp = Math.round(this.menu.temperature()) + "K";
        graphics.drawString(this.font, temp, 220 - this.font.width(temp), 22,
                this.menu.temperature() > 123F ? 0xFF0000 : 0x00A0A0, false);
        graphics.drawString(this.font, "/123K", 190, 32, 4210752, false);

        String in = String.format(Locale.US, "%,d", this.menu.klystronEnergy()) + " KyU";
        graphics.drawString(this.font, in, 44, 108, 0xA00000, false);
        String out = String.format(Locale.US, "%,d", this.menu.plasmaEnergy()) + " TU";
        graphics.drawString(this.font, out, 80, 108, 0xA00000, false);
        String fuel = Math.round(this.menu.fuelConsumption() * 100D) + "%";
        graphics.drawString(this.font, fuel, 118, 108, 0xA00000, false);

        String recipe = this.menu.recipeIndex() < 0 ? "-" : FusionRecipes.nameAt(this.menu.recipeIndex());
        graphics.drawString(this.font, recipe, 44, 128, 0x404040, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) Mth.clamp(this.menu.power() * 62L / this.menu.maxPower(), 0L, 62L);
        if (energy > 0) graphics.fill(this.leftPos + 8, this.topPos + 80 - energy, this.leftPos + 24, this.topPos + 80, 0xFFA00000);

        this.drawTank(graphics, 44, 70, this.menu.tankFill(0), this.menu.tankCapacity(), this.menu.tankType(0), 52);
        this.drawTank(graphics, 62, 70, this.menu.tankFill(1), this.menu.tankCapacity(), this.menu.tankType(1), 52);
        this.drawTank(graphics, 80, 70, this.menu.tankFill(2), this.menu.tankCapacity(), this.menu.tankType(2), 52);
        this.drawTank(graphics, 152, 70, this.menu.tankFill(3), this.menu.tankCapacity(), this.menu.tankType(3), 52);
        this.drawTank(graphics, 188, 98, this.menu.coolantFill(0), FusionTorusEntity.COOLANT_CAPACITY,
                HbmFluids.PERFLUOROMETHYL_COLD.getId(), 52);
        this.drawTank(graphics, 206, 98, this.menu.coolantFill(1), FusionTorusEntity.COOLANT_CAPACITY,
                HbmFluids.PERFLUOROMETHYL.getId(), 52);

        int progress = (int) Math.ceil(70D * this.menu.progress());
        if (progress > 0) graphics.fill(this.leftPos + 98, this.topPos + 81, this.leftPos + 98 + progress, this.topPos + 87, 0xFFFF0000);
        int bonus = (int) Math.min(Math.ceil(70D * this.menu.bonus()), 70D);
        if (bonus > 0) graphics.fill(this.leftPos + 98, this.topPos + 91, this.leftPos + 98 + bonus, this.topPos + 97, 0xFF00FF00);

        if (this.menu.didProcess()) {
            graphics.fill(this.leftPos + 160, this.topPos + 115, this.leftPos + 168, this.topPos + 123, 0xFF00FF00);
            graphics.fill(this.leftPos + 180, this.topPos + 115, this.leftPos + 188, this.topPos + 123, 0xFF00FF00);
        }

        // Original GUIFusionTorus.renderItem(recipe != null ? recipe.getIcon() : TEMPLATE_FOLDER, 44, 81).
        int recipeIndex = this.menu.recipeIndex();
        FusionRecipes.FusionRecipe recipe = recipeIndex >= 0 && recipeIndex < FusionRecipes.ALL.size()
                ? FusionRecipes.ALL.get(recipeIndex) : null;
        ItemStack icon = recipe == null ? GhostItems.templateFolder()
                : recipe.hasItemOutput() ? recipe.outputItem() : ItemStack.EMPTY;
        if (!icon.isEmpty()) graphics.renderItem(icon, this.leftPos + 44, this.topPos + 81);
    }

    private void drawTank(GuiGraphics graphics, int x, int bottom, int fill, int capacity, int typeId, int height) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(typeId), fill, capacity,
                this.leftPos + x, this.topPos + bottom - height, 16, height);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && this.isHovering(43, 80, 18, 18, mouseX, mouseY)) {
            this.cycle(button == 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(43, 80, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal("Recipe"), Component.literal("Left click: next, right click: previous")), mouseX, mouseY);
        } else if (this.isHovering(8, 18, 16, 62, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", this.menu.power()) + " / "
                            + String.format(Locale.US, "%,d", this.menu.maxPower()) + " HE")), mouseX, mouseY);
        } else if (this.isHovering(188, 46, 16, 52, mouseX, mouseY) || this.isHovering(206, 46, 16, 52, mouseX, mouseY)) {
            int index = this.isHovering(188, 46, 16, 52, mouseX, mouseY) ? 0 : 1;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.coolantFill(index) + " / " + FusionTorusEntity.COOLANT_CAPACITY + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
