package com.hbm.port.machine.orbusprecass;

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
 * Port of {@code GUIMachinePrecAss}: 176 x 256 {@code textures/gui/processing/gui_precass.png},
 * the two 52 x 16 tank gauges at (8, 99) and (80, 99), the 16 x 61 energy bar at (152, 18), the
 * 70 x 16 progress bar at (62, 126), the two status LEDs at (51, 121)/(56, 121) and the recipe slot
 * at (8, 126).
 *
 * <p>The original renders the fluid texture atlas and the full {@code GUIScreenRecipeSelector}; the
 * port draws the atlas tiles (horizontal, orientation 1) and cycles the ported recipe list with a
 * button at the original selector position, like the other ported recipe machines.</p>
 */
public class PrecAssScreen extends AbstractContainerScreen<PrecAssMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_precass.png");
    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 61;
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 126;
    private static final int PROGRESS_WIDTH = 70;
    private static final int TANK_Y = 99;
    private static final int TANK_WIDTH = 52;
    private static final int TANK_HEIGHT = 16;
    private static final int INPUT_TANK_X = 8;
    private static final int OUTPUT_TANK_X = 80;
    private static final int LED_X = 51;
    private static final int LED_Y = 121;

    public PrecAssScreen(PrecAssMenu menu, Inventory inventory, Component title) {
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
                graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 176, v, width, 16);
            }
        }

        this.drawLeds(graphics, progress > 0);

        PrecAssRecipe selected = this.selectedRecipe();
        graphics.renderItem(selected != null ? selected.icon() : GhostItems.templateFolder(),
                this.leftPos + 8, this.topPos + 126);
        this.drawGhostItems(graphics, selected);

        this.drawTank(graphics, INPUT_TANK_X, this.menu.inputFill(), this.menu.inputTypeId());
        this.drawTank(graphics, OUTPUT_TANK_X, this.menu.outputFill(), this.menu.outputTypeId());
    }

    /** Original {@code GUIMachinePrecAss} cycling ghost inputs into empty module input slots. */
    private void drawGhostItems(GuiGraphics graphics, PrecAssRecipe recipe) {
        if (recipe == null) return;
        for (int i = 0; i < recipe.itemInputCount() && i < PrecAssEntity.INPUT_COUNT; i++) {
            Slot slot = this.menu.getSlot(PrecAssEntity.SLOT_ITEM_INPUT + i);
            if (slot.hasItem()) continue;
            PrecAssRecipe.ItemInput input = recipe.itemInput(i);
            ItemStack ghost = input.brokenTarget() != null
                    ? BrokenItem.make(input.brokenTarget())
                    : GhostItems.cyclingStack(input.accepted(), input.count());
            if (ghost.isEmpty()) continue;
            if (input.brokenTarget() != null) ghost.setCount(Math.max(1, input.count()));
            graphics.renderItem(ghost, this.leftPos + slot.x, this.topPos + slot.y);
            graphics.fill(this.leftPos + slot.x, this.topPos + slot.y, this.leftPos + slot.x + 16,
                    this.topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }

    /** The original {@code renderStandardLEDs}: left active, right has power for the recipe. */
    private void drawLeds(GuiGraphics graphics, boolean active) {
        if (active) {
            graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 195, 0, 3, 6);
        } else if (this.selectedRecipe() != null) {
            graphics.blit(TEXTURE, this.leftPos + LED_X, this.topPos + LED_Y, 192, 0, 3, 6);
        }
        if (active) {
            graphics.blit(TEXTURE, this.leftPos + LED_X + 5, this.topPos + LED_Y, 195, 0, 3, 6);
        } else {
            PrecAssRecipe selected = this.selectedRecipe();
            if (selected != null && this.menu.power() >= selected.power()) graphics.blit(TEXTURE, this.leftPos + LED_X + 5, this.topPos + LED_Y, 192, 0, 3, 6);
        }
    }

    /** Horizontal gauge (original orientation 1) over the port's 52 x 16 window. */
    private void drawTank(GuiGraphics graphics, int x, int fill, int typeId) {
        FluidGuiRenderer.drawHorizontalTank(graphics, HbmFluids.fromId(typeId), fill, PrecAssEntity.TANK_CAPACITY,
                this.leftPos + x, this.topPos + TANK_Y, TANK_WIDTH, TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(shortNumber(this.menu.power()) + "/" + shortNumber(this.menu.maxPower()) + "HE"), mouseX, mouseY);
        }
        if (this.isHovering(INPUT_TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.inputTypeId()).getName()),
                    Component.literal(this.menu.inputFill() + "/" + PrecAssEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        }
        if (this.isHovering(OUTPUT_TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.outputTypeId()).getName()),
                    Component.literal(this.menu.outputFill() + "/" + PrecAssEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        }
        if (this.isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            PrecAssRecipe selected = this.selectedRecipe();
            if (selected == null) {
                graphics.renderTooltip(this.font, Component.literal("No recipe selected").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, List.of(selected.displayName(),
                        Component.literal(String.format("%.2fs, %d HE/t", selected.duration() / 20D, selected.power()))), mouseX, mouseY);
            }
        }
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

    private PrecAssRecipe selectedRecipe() {
        List<PrecAssRecipe> available = availableRecipes();
        int index = this.menu.recipeIndex();
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }

    private List<PrecAssRecipe> availableRecipes() {
        Level level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        return PrecAssRecipes.available(com.hbm.port.machine.assembly.BlueprintItem.pool(this.menu.getSlot(PrecAssEntity.SLOT_BLUEPRINT).getItem()));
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
