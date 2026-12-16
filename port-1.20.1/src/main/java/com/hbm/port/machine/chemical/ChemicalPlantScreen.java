package com.hbm.port.machine.chemical;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.assembly.BlueprintItem;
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
 * Port of {@code com.hbm.inventory.gui.GUIMachineChemicalPlant}: 176 x 256
 * {@code textures/gui/processing/gui_chemplant.png}, the three 24,000 mB input gauges at
 * (8/26/44, 18) 16 x 34, the three output gauges at (80/98/116, 18) 16 x 34, the energy bar at
 * (152, 18) 16 x 61, the 70 px progress bar at (62, 126) and the two status LEDs at (51, 121).
 *
 * <p>The original renders the fluid texture atlas inside the gauges and opens the global recipe
 * selector; the port draws the atlas tiles and cycles the ported recipes
 * with a button at the original selector position, like the assembly machine screen. Ghost recipe
 * icons inside empty slots are not drawn.</p>
 */
public class ChemicalPlantScreen extends AbstractContainerScreen<ChemicalPlantMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_chemplant.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 61;
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 34;
    private static final int[] INPUT_X = {8, 26, 44};
    private static final int[] OUTPUT_X = {80, 98, 116};
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 126;
    private static final int PROGRESS_WIDTH = 70;
    private static final int PROGRESS_HEIGHT = 16;
    private static final int LED_X = 51;
    private static final int LED_Y = 121;

    public ChemicalPlantScreen(ChemicalPlantMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 70 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) Math.min(POWER_HEIGHT, (long) POWER_HEIGHT * this.menu.power() / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_HEIGHT - power, 16, power);
        }

        int progress = this.menu.progressPermille();
        if (progress > 0) {
            int width = Math.min(PROGRESS_WIDTH, (int) Math.ceil((double) PROGRESS_WIDTH * progress / 1000D));
            if (width > 0) {
                int v = this.menu.restricted() ? 77 : 61;
                graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 176, v, width, PROGRESS_HEIGHT);
            }
        }

        this.drawLeds(graphics, progress > 0);

        ChemicalPlantRecipe selected = selectedRecipe();
        ItemStack icon = selected != null && selected.itemOutputCount() > 0
                ? selected.itemOutput(0).stack() : GhostItems.templateFolder();
        graphics.renderItem(icon, this.leftPos + 8, this.topPos + 126);
        this.drawGhostItems(graphics, selected);

        for (int i = 0; i < 3; i++) {
            this.drawTank(graphics, INPUT_X[i], this.menu.tankFill(i), this.menu.tankTypeId(i));
            this.drawTank(graphics, OUTPUT_X[i], this.menu.tankFill(i + 3), this.menu.tankTypeId(i + 3));
        }
    }

    /** Original {@code GuiInfoContainerProcessor.renderRecipeIcons} ghost slots for the chemical plant. */
    private void drawGhostItems(GuiGraphics graphics, ChemicalPlantRecipe recipe) {
        if (recipe == null) return;
        for (int i = 0; i < recipe.itemInputCount() && i < 3; i++) {
            Slot slot = this.menu.getSlot(ChemicalPlantEntity.SLOT_ITEM_INPUT + i);
            if (slot.hasItem()) continue;
            ChemicalPlantRecipe.ItemInput input = recipe.itemInput(i);
            ItemStack ghost = GhostItems.cyclingStack(input.ingredient(), input.count());
            if (ghost.isEmpty()) continue;
            graphics.renderItem(ghost, this.leftPos + slot.x, this.topPos + slot.y);
            graphics.fill(this.leftPos + slot.x, this.topPos + slot.y, this.leftPos + slot.x + 16,
                    this.topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }

    /** The original {@code renderStandardLEDs}: left active, right has power. */
    private void drawLeds(GuiGraphics graphics, boolean active) {
        if (active) {
            graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 195, 0, 3, 6);
            graphics.blit(TEXTURE, this.leftPos + LED_X + 5, this.topPos + LED_Y, 195, 0, 3, 6);
        } else if (this.menu.recipeIndex() >= 0) {
            graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 192, 0, 3, 6);
            if (this.menu.power() >= selectedPower()) graphics.blit(TEXTURE, this.leftPos + LED_X + 5, this.topPos + LED_Y, 192, 0, 3, 6);
        }
    }

    private long selectedPower() {
        ChemicalPlantRecipe selected = selectedRecipe();
        return selected == null ? 0L : selected.power();
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int typeId) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(typeId), fill, ChemicalPlantEntity.TANK_CAPACITY,
                this.leftPos + x, this.topPos + TANK_Y, 16, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            ChemicalPlantRecipe selected = selectedRecipe();
            if (selected == null) {
                graphics.renderTooltip(this.font, Component.literal("No recipe selected").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.literal(selected.name()),
                        Component.literal(String.format("%.2fs, %d HE/t", selected.duration() / 20D, selected.power()))), mouseX, mouseY);
            }
        } else if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
        } else {
            for (int i = 0; i < 3; i++) {
                if (this.tankTooltip(graphics, i, INPUT_X[i], mouseX, mouseY)) break;
                if (this.tankTooltip(graphics, i + 3, OUTPUT_X[i], mouseX, mouseY)) break;
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private boolean tankTooltip(GuiGraphics graphics, int tank, int x, int mouseX, int mouseY) {
        if (!this.isHovering(x, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) return false;
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
        return true;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && this.isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            if (this.minecraft != null && this.minecraft.getConnection() != null) {
                this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(this.menu.containerId, button == 0 ? 0 : 1));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private ChemicalPlantRecipe selectedRecipe() {
        List<ChemicalPlantRecipe> available = availableRecipes();
        int index = this.menu.recipeIndex();
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }

    private List<ChemicalPlantRecipe> availableRecipes() {
        Level level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        return ChemicalPlantRecipes.available(level, BlueprintItem.pool(this.menu.getSlot(1).getItem()));
    }
}
