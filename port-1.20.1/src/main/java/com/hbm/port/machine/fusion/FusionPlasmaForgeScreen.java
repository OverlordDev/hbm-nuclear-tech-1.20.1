package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIMachinePlasmaForge}: 176 x 244
 * {@code textures/gui/reactors/gui_fusion_plasmaforge.png}. The energy bar (152, 18, 16 x 62), the
 * input tank (80, 18, 16 x 52), the progress bar (62, 81, up to 42 wide) and the recipe selector box
 * (7, 80, 18 x 18) keep their original positions. Instead of the original scrollable recipe list,
 * clicking the selector advances to the next ported recipe, a documented stand-in that uses the same
 * control packet the original sent.
 */
public class FusionPlasmaForgeScreen extends AbstractContainerScreen<FusionPlasmaForgeMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_fusion_plasmaforge.png");

    public FusionPlasmaForgeScreen(FusionPlasmaForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 244;
        this.inventoryLabelY = this.imageHeight - 93;
    }

    private String recipeName() {
        int index = this.menu.recipeIndex() - 1;
        return index < 0 ? "null" : FusionForgeRecipes.nameAt(index);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        String recipe = this.recipeName();
        graphics.drawString(this.font, recipe, 29, 84, 0x404040, false);
        graphics.drawString(this.font, "TU: " + String.format(Locale.US, "%,d", this.menu.plasma()), 34, 124, 0xA00000, false);
        graphics.drawString(this.font, "Booster: " + this.menu.booster(), 70, 124, 0xA00000, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) Mth.clamp(this.menu.power() * 62L / Math.max(1L, this.menu.maxPower()), 0L, 62L);
        if (energy > 0) graphics.fill(this.leftPos + 152, this.topPos + 80 - energy, this.leftPos + 168, this.topPos + 80, 0xFFA00000);

        int fill = (int) Mth.clamp((long) this.menu.tankFill() * 52L / Math.max(1, FusionPlasmaForgeEntity.TANK_CAPACITY), 0L, 52L);
        if (fill > 0) {
            HbmFluid fluid = HbmFluids.fromId(this.menu.tankType());
            graphics.fill(this.leftPos + 80, this.topPos + 18 + 52 - fill, this.leftPos + 96, this.topPos + 70, 0xFF000000 | fluid.getColor());
        }

        int progress = (int) Mth.clamp(this.menu.progress() * 42D, 0D, 42D);
        if (progress > 0) graphics.fill(this.leftPos + 62, this.topPos + 82, this.leftPos + 62 + progress, this.topPos + 96, 0xFFA00000);

        if (this.menu.didProcess()) graphics.fill(this.leftPos + 43, this.topPos + 117, this.leftPos + 60, this.topPos + 134, 0xFF00A000);
        if (this.menu.connected()) graphics.fill(this.leftPos + 8, this.topPos + 117, this.leftPos + 22, this.topPos + 134, 0xFF00A000);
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
        if (this.isHovering(152, 18, 16, 62, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", this.menu.power()) + " / "
                            + String.format(Locale.US, "%,d", this.menu.maxPower()) + " HE")), mouseX, mouseY);
        } else if (this.isHovering(80, 18, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.tankFill() + " / " + FusionPlasmaForgeEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        } else if (this.isHovering(7, 80, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Click to set recipe: " + this.recipeName())), mouseX, mouseY);
        } else if (this.isHovering(62, 81, 42, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    Math.round(this.menu.progress() * 100D) + "%")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
