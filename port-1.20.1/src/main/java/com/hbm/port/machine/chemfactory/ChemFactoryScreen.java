package com.hbm.port.machine.chemfactory;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.assembly.BlueprintItem;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineChemicalFactory}: 248 x 216
 * {@code textures/gui/processing/gui_chemical_factory.png}, the twelve 24,000 mB input gauges at
 * (60/65/70, 20 + module * 22), the twelve output gauges at (189/194/199, 20 + module * 22), the
 * energy bar at (224, 18) 16 x 68, the four 22 px progress bars at (113, 29 + i * 22), the two
 * status LEDs per module at (113/121, 21 + i * 22) and the water/spent-steam bars at (224/233,
 * 125) 7 x 52.
 *
 * <p>The original rendered the fluid texture atlas inside the gauges and opened the global recipe
 * selector; the port draws the atlas tiles and cycles the ported recipes with the four recipe
 * boxes, like the chemical plant screen. Ghost items cycle inside empty input slots (see
 * {@link #drawGhostItems}).</p>
 */
public class ChemFactoryScreen extends AbstractContainerScreen<ChemFactoryMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_chemical_factory.png");
    private static final int POWER_X = 224;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 68;
    private static final int MODULE_Y = 20;
    private static final int MODULE_STEP = 22;
    private static final int INPUT_X = 60;
    private static final int OUTPUT_X = 189;
    private static final int TANK_STEP = 5;
    private static final int TANK_WIDTH = 3;
    private static final int TANK_HEIGHT = 16;
    private static final int COOLANT_Y = 125;
    private static final int COOLANT_HEIGHT = 52;
    private static final int WATER_X = 224;
    private static final int LPS_X = 233;
    private static final int RECIPE_X = 74;
    private static final int RECIPE_Y = 19;

    public ChemFactoryScreen(ChemFactoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 216;
        this.inventoryLabelX = 26;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 106 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, 248, 116);
        graphics.blit(TEXTURE, this.leftPos + 18, this.topPos + 116, 18, 116, 230, 100);

        int power = (int) Math.min(POWER_HEIGHT, POWER_HEIGHT * this.menu.power() / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    0, 184 - power, 16, power);
        }

        for (int module = 0; module < ChemFactoryEntity.MODULES; module++) {
            int progress = this.menu.progressPermille(module);
            if (progress > 0) {
                int width = Math.min(22, (int) Math.ceil(22D * progress / 1000D));
                if (width > 0) graphics.blit(TEXTURE, this.leftPos + 113, this.topPos + 29 + module * MODULE_STEP, 0, 216, width, 6);
            }
            this.drawLeds(graphics, module);
        }

        for (int module = 0; module < ChemFactoryEntity.MODULES; module++) {
            ChemicalPlantRecipe selected = selectedRecipe(module);
            if (selected != null && selected.itemOutputCount() > 0) {
                graphics.renderItem(selected.itemOutput(0).stack(), this.leftPos + 75, this.topPos + MODULE_Y + module * MODULE_STEP);
            } else if (selected == null) {
                net.minecraft.world.item.Item template = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                        new ResourceLocation("hbm", "template_folder"));
                if (template != net.minecraft.world.item.Items.AIR) {
                    graphics.renderItem(new net.minecraft.world.item.ItemStack(template), this.leftPos + 75, this.topPos + MODULE_Y + module * MODULE_STEP);
                }
            }
            this.drawGhostItems(graphics, module, selected);
            for (int tank = 0; tank < 3; tank++) {
                int index = module * 3 + tank;
                this.drawColumn(graphics, INPUT_X + tank * TANK_STEP, MODULE_Y + module * MODULE_STEP, this.menu.tankFill(index), this.menu.tankTypeId(index), TANK_WIDTH, TANK_HEIGHT);
                this.drawColumn(graphics, OUTPUT_X + tank * TANK_STEP, MODULE_Y + module * MODULE_STEP, this.menu.tankFill(index + ChemFactoryEntity.TANK_COUNT),
                        this.menu.tankTypeId(index + ChemFactoryEntity.TANK_COUNT), TANK_WIDTH, TANK_HEIGHT);
            }
        }
        this.drawColumn(graphics, WATER_X, COOLANT_Y, this.menu.tankFill(24), this.menu.tankTypeId(24), 7, COOLANT_HEIGHT);
        this.drawColumn(graphics, LPS_X, COOLANT_Y, this.menu.tankFill(25), this.menu.tankTypeId(25), 7, COOLANT_HEIGHT);
    }

    /** The original two LEDs: left active, right has power and coolant. */
    private void drawLeds(GuiGraphics graphics, int module) {
        int y = 21 + module * MODULE_STEP;
        if (this.menu.didProcess(module)) {
            graphics.blit(TEXTURE, this.leftPos + 113, this.topPos + y, 4, 222, 4, 4);
            graphics.blit(TEXTURE, this.leftPos + 121, this.topPos + y, 4, 222, 4, 4);
        } else if (this.menu.recipeIndex(module) >= 0) {
            graphics.blit(TEXTURE, this.leftPos + 113, this.topPos + y, 0, 222, 4, 4);
            ChemicalPlantRecipe selected = selectedRecipe(module);
            if (selected != null && this.menu.power() >= selected.power()) {
                graphics.blit(TEXTURE, this.leftPos + 121, this.topPos + y, 0, 222, 4, 4);
            }
        }
    }

    /**
     * Original ghost items: for every empty item-input slot of the selected recipe, cycle through
     * the ingredient's stacks ({@code extractForCyclingDisplay(20)}) and wash them with the slot
     * background. The port washes with a translucent grey fill instead of a 50%-alpha re-blit of
     * the slot region, which 1.20.1 {@code GuiGraphics.blit} cannot tint.
     */
    private void drawGhostItems(GuiGraphics graphics, int module, ChemicalPlantRecipe selected) {
        if (selected == null) return;
        for (int i = 0; i < selected.itemInputCount(); i++) {
            int menuSlot = ChemFactoryEntity.SLOT_ITEM_INPUT + module * ChemFactoryEntity.SLOTS_PER_MODULE + i;
            net.minecraft.world.inventory.Slot slot = this.menu.getSlot(menuSlot);
            if (slot.hasItem()) continue;
            var input = selected.itemInput(i);
            net.minecraft.world.item.ItemStack ghost = GhostItems.cyclingStack(input.ingredient(), input.count());
            if (ghost.isEmpty()) continue;
            graphics.renderItem(ghost, this.leftPos + slot.x, this.topPos + slot.y);
            graphics.fill(this.leftPos + slot.x, this.topPos + slot.y, this.leftPos + slot.x + 16, this.topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }

    /** One vertical gauge occupying {@code top .. top + height}, filled upwards like {@code renderTank}. */
    private void drawColumn(GuiGraphics graphics, int x, int top, int fill, int typeId, int width, int height) {
        int capacity = height == COOLANT_HEIGHT ? ChemFactoryEntity.COOLANT_CAPACITY : ChemFactoryEntity.TANK_CAPACITY;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        FluidGuiRenderer.drawVerticalTank(graphics, fluid, fill, capacity, this.leftPos + x, this.topPos + top, width, height);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.tooltip(graphics, mouseX, mouseY)) return;
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private boolean tooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
            return true;
        }
        for (int module = 0; module < ChemFactoryEntity.MODULES; module++) {
            if (this.isHovering(RECIPE_X, RECIPE_Y + module * MODULE_STEP, 18, 18, mouseX, mouseY)) {
                ChemicalPlantRecipe selected = selectedRecipe(module);
                if (selected == null) {
                    graphics.renderTooltip(this.font, Component.literal("No recipe selected").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
                } else {
                    graphics.renderComponentTooltip(this.font, List.of(Component.literal(selected.name()),
                            Component.literal(String.format("%.2fs, %d HE/t", selected.duration() / 20D, selected.power()))), mouseX, mouseY);
                }
                return true;
            }
        }
        for (int module = 0; module < ChemFactoryEntity.MODULES; module++) {
            for (int tank = 0; tank < 3; tank++) {
                int index = module * 3 + tank;
                int y = MODULE_Y + module * MODULE_STEP;
                if (this.tankTooltip(graphics, index, INPUT_X + tank * TANK_STEP, y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) return true;
                if (this.tankTooltip(graphics, index + ChemFactoryEntity.TANK_COUNT, OUTPUT_X + tank * TANK_STEP, y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) return true;
            }
        }
        if (this.tankTooltip(graphics, 24, WATER_X, COOLANT_Y, 7, COOLANT_HEIGHT, mouseX, mouseY)) return true;
        return this.tankTooltip(graphics, 25, LPS_X, COOLANT_Y, 7, COOLANT_HEIGHT, mouseX, mouseY);
    }

    private boolean tankTooltip(GuiGraphics graphics, int tank, int x, int y, int width, int height, int mouseX, int mouseY) {
        if (!this.isHovering(x, y, width, height, mouseX, mouseY)) return false;
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
        return true;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            for (int module = 0; module < ChemFactoryEntity.MODULES; module++) {
                if (!this.isHovering(RECIPE_X, RECIPE_Y + module * MODULE_STEP, 18, 18, mouseX, mouseY)) continue;
                if (this.minecraft != null && this.minecraft.getConnection() != null) {
                    int id = button == 0 ? module : module + ChemFactoryEntity.MODULES;
                    this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(this.menu.containerId, id));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private ChemicalPlantRecipe selectedRecipe(int module) {
        List<ChemicalPlantRecipe> available = availableRecipes(module);
        int index = this.menu.recipeIndex(module);
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }

    private List<ChemicalPlantRecipe> availableRecipes(int module) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        int blueprint = ChemFactoryEntity.SLOT_BLUEPRINT + module * ChemFactoryEntity.SLOTS_PER_MODULE;
        return ChemicalPlantRecipes.available(level, BlueprintItem.pool(this.menu.getSlot(blueprint).getItem()));
    }
}
