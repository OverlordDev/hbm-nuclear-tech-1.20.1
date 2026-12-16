package com.hbm.port.machine.assembly;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.chemfactory.GhostItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code GUIMachineAssemblyMachine}: 176 x 256, power bar, 70 px progress bar and the
 * two 52 x 16 tank gauges at (8, 99) and (80, 99) (original bottom edge 115), drawn with the
 * original fluid texture atlas tiles (horizontal, orientation 1).
 */
public class AssemblyScreen extends AbstractContainerScreen<AssemblyMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_assembly_machine.png");

    public AssemblyScreen(AssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        long maxPower = Math.max(menu.maxPower(), 1L);
        int powerHeight = (int) (menu.power() * 61L / maxPower);
        if (powerHeight > 0) {
            if (powerHeight > 61) powerHeight = 61;
            graphics.blit(TEXTURE, leftPos + 152, topPos + 79 - powerHeight, 176, 61 - powerHeight, 16, powerHeight);
        }

        int progress = menu.progressPermille();
        if (progress > 0) {
            int width = (int) Math.ceil(70D * progress / 1000D);
            if (width > 70) width = 70;
            if (width > 0) graphics.blit(TEXTURE, leftPos + 62, topPos + 126, 176, 61, width, 16);
        }

        AssemblyRecipe selected = selectedRecipe();
        graphics.renderItem(selected != null ? selected.output() : GhostItems.templateFolder(),
                leftPos + 8, topPos + 126);
        drawGhostItems(graphics, selected);

        drawTank(graphics, 8, menu.inputTankFill(), menu.inputTankTypeId());
        drawTank(graphics, 80, menu.outputTankFill(), menu.outputTankTypeId());
    }

    /** Original {@code GuiInfoContainerProcessor.renderRecipeIcons} ghost slots for the assembler. */
    private void drawGhostItems(GuiGraphics graphics, AssemblyRecipe recipe) {
        if (recipe == null) return;
        for (int i = 0; i < recipe.inputCount() && i < AssemblyEntity.INPUT_COUNT; i++) {
            Slot slot = menu.getSlot(AssemblyEntity.SLOT_INPUT + i);
            if (slot.hasItem()) continue;
            ItemStack ghost = GhostItems.cyclingStack(recipe.input(i), recipe.count(i));
            if (ghost.isEmpty()) continue;
            graphics.renderItem(ghost, leftPos + slot.x, topPos + slot.y);
            graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }

    /** Horizontal gauge (original orientation 1) over the 52 x 16 window at top 99. */
    private void drawTank(GuiGraphics graphics, int x, int fill, int typeId) {
        FluidGuiRenderer.drawHorizontalTank(graphics, HbmFluids.fromId(typeId), fill, AssemblyEntity.TANK_CAPACITY,
                leftPos + x, topPos + 99, 52, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isHovering(152, 18, 16, 61, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(shortNumber(menu.power()) + "/" + shortNumber(menu.maxPower()) + "HE"), mouseX, mouseY);
        }

        if (isHovering(8, 99, 52, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.literal(HbmFluids.fromId(menu.inputTankTypeId()).getName()),
                    Component.literal(menu.inputTankFill() + "/" + AssemblyEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        }
        if (isHovering(80, 99, 52, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.literal(HbmFluids.fromId(menu.outputTankTypeId()).getName()),
                    Component.literal(menu.outputTankFill() + "/" + AssemblyEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        }
        if (isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            AssemblyRecipe selected = selectedRecipe();
            if (selected == null) {
                graphics.renderTooltip(font, Component.literal("No recipe selected").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
            } else {
                Component name = selected.output().getHoverName();
                Component info = Component.literal(String.format("%.2fs, %d HE/t", selected.duration() / 20D, selected.power()));
                graphics.renderComponentTooltip(font, List.of(name, info), mouseX, mouseY);
            }
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            if (minecraft != null && minecraft.getConnection() != null) {
                minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(menu.containerId, button == 0 ? 0 : 1));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private AssemblyRecipe selectedRecipe() {
        List<AssemblyRecipe> available = availableRecipes();
        int index = menu.recipeIndex();
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }

    private List<AssemblyRecipe> availableRecipes() {
        Level level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        return AssemblyRecipes.available(level, BlueprintItem.pool(menu.getSlot(1).getItem()));
    }

    /** BobMathUtil.getShortNumber, as used by the original electricity tooltip. */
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
