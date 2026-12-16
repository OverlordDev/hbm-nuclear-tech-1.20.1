package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.fluid.HbmFluid;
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
 * Port of {@code com.hbm.inventory.gui.GUIMachinePUREX}: the original 176 x 256
 * {@code textures/gui/processing/gui_purex.png}, the three 24,000 mB input gauges at
 * (8/26/44, 18) 16 x 52, the output gauge at (116, 36) 16 x 52, the energy bar at (152, 18)
 * 16 x 61, the 70 px progress bar at (62, 126), the two status LEDs at (51, 121)/(56, 121) and the
 * recipe icon at (8, 126).
 *
 * <p>The original opens the global recipe selector; the port cycles the ported recipes with a
 * button at the same selector position and draws the atlas tiles, like the
 * chemical plant screen.</p>
 */
public class PurexScreen extends AbstractContainerScreen<PurexMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_purex.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 61;
    private static final int TANK_HEIGHT = 52;
    private static final int[] INPUT_X = {8, 26, 44};
    private static final int INPUT_BOTTOM = 70;
    private static final int OUTPUT_X = 116;
    private static final int OUTPUT_BOTTOM = 88;
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 126;
    private static final int PROGRESS_WIDTH = 70;
    private static final int PROGRESS_HEIGHT = 16;
    private static final int LED_X = 51;
    private static final int LED_Y = 121;

    public PurexScreen(PurexMenu menu, Inventory inventory, Component title) {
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

        int power = (int) Math.min(POWER_HEIGHT, this.menu.maxPower() <= 0 ? 0
                : POWER_HEIGHT * this.menu.power() / this.menu.maxPower());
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

        PurexRecipe selected = selectedRecipe();
        ItemStack icon = selected != null && selected.itemOutputCount() > 0
                ? selected.itemOutput(0).stack() : GhostItems.templateFolder();
        graphics.renderItem(icon, this.leftPos + 8, this.topPos + 126);
        this.drawGhostItems(graphics, selected);

        for (int i = 0; i < 3; i++) this.drawTank(graphics, i, INPUT_X[i], INPUT_BOTTOM);
        this.drawTank(graphics, 3, OUTPUT_X, OUTPUT_BOTTOM);
    }

    /** Original {@code GUIMachinePUREX} cycling ghost inputs into the three empty input slots. */
    private void drawGhostItems(GuiGraphics graphics, PurexRecipe recipe) {
        if (recipe == null) return;
        for (int i = 0; i < recipe.itemInputCount() && i < 3; i++) {
            Slot slot = this.menu.getSlot(PurexEntity.SLOT_ITEM_INPUT + i);
            if (slot.hasItem()) continue;
            PurexRecipe.ItemInput input = recipe.itemInput(i);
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
        PurexRecipe selected = selectedRecipe();
        return selected == null ? 0L : selected.power();
    }

    private void drawTank(GuiGraphics graphics, int tank, int x, int bottom) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId(tank)), this.menu.tankFill(tank),
                PurexEntity.TANK_CAPACITY, this.leftPos + x, this.topPos + bottom - TANK_HEIGHT, 16, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            PurexRecipe selected = selectedRecipe();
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
                if (this.tankTooltip(graphics, i, INPUT_X[i], INPUT_BOTTOM, mouseX, mouseY)) break;
            }
            this.tankTooltip(graphics, 3, OUTPUT_X, OUTPUT_BOTTOM, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private boolean tankTooltip(GuiGraphics graphics, int tank, int x, int bottom, int mouseX, int mouseY) {
        if (!this.isHovering(x, bottom - TANK_HEIGHT, 16, TANK_HEIGHT, mouseX, mouseY)) return false;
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

    private PurexRecipe selectedRecipe() {
        List<PurexRecipe> available = availableRecipes();
        int index = this.menu.recipeIndex();
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }

    private List<PurexRecipe> availableRecipes() {
        Level level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        return PurexRecipes.all(level);
    }
}
