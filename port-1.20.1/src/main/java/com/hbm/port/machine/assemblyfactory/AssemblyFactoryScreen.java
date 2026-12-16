package com.hbm.port.machine.assemblyfactory;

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
 * Port of {@code com.hbm.inventory.gui.GUIMachineAssemblyFactory}: 256 x 240
 * {@code textures/gui/processing/gui_assembly_factory.png}, the energy bar at (234, 18) 16 x 92,
 * the four module progress bars at (45/154, 63/119) 37 x 6, the four input gauges at
 * (105/214, 20/76) 5 x 32, the four output gauges at (105/214, 54/110) 5 x 16, the water and steam
 * gauges at (232/241, 149) 7 x 52 and the four recipe selectors at (6/115, 53/109) 18 x 18.
 *
 * <p>The original renders the fluid texture atlas inside the gauges, draws ghost recipe inputs and
 * opens {@code GUIScreenRecipeSelector}; the port draws the atlas tiles and
 * cycles the ported recipes with the four selector buttons, like the other ported machines. TESR
 * arms are not drawn.</p>
 */
public class AssemblyFactoryScreen extends AbstractContainerScreen<AssemblyFactoryMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_assembly_factory.png");
    private static final int POWER_X = 234;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 92;
    private static final int SELECTOR_Y = 53;
    private static final int PROGRESS_Y = 63;
    private static final int INPUT_Y = 20;
    private static final int INPUT_HEIGHT = 32;
    private static final int OUTPUT_Y = 54;
    private static final int OUTPUT_HEIGHT = 16;
    private static final int TANK_WIDTH = 5;
    private static final int COOLANT_WIDTH = 7;
    private static final int WATER_X = 232;
    private static final int STEAM_X = 241;
    private static final int COOLANT_Y = 149;
    private static final int COOLANT_HEIGHT = 52;

    public AssemblyFactoryScreen(AssemblyFactoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 240;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 113 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 33, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, 256, 140);
        graphics.blit(TEXTURE, this.leftPos + 25, this.topPos + 140, 25, 140, 231, 100);

        int power = (int) Math.min(POWER_HEIGHT, (long) POWER_HEIGHT * this.menu.power() / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    0, 232 - power, 16, power);
        }

        for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT; module++) {
            int progress = this.menu.moduleProgress(module);
            if (progress > 0) {
                int width = Math.min(37, (int) Math.ceil(37D * progress / 1000D));
                if (width > 0) graphics.blit(TEXTURE, this.leftPos + 45 + (module % 2) * 109, this.topPos + PROGRESS_Y + (module / 2) * 56, 0, 240, width, 6);
            }

            boolean active = this.menu.moduleActive(module);
            AssemblyFactoryRecipe selected = selectedRecipe(module);
            if (active || selected != null) {
                int v = active ? 4 : 0;
                graphics.blit(TEXTURE, this.leftPos + 45 + (module % 2) * 109, this.topPos + 55 + (module / 2) * 56, v, 236, 4, 4);
            }
            if (active || (selected != null && this.menu.power() >= selected.power() && this.menu.canCool())) {
                int v = active ? 4 : 0;
                graphics.blit(TEXTURE, this.leftPos + 53 + (module % 2) * 109, this.topPos + 55 + (module / 2) * 56, v, 236, 4, 4);
            }

            int iconX = 7 + (module % 2) * 109;
            int iconY = 54 + (module / 2) * 56;
            graphics.renderItem(selected != null ? selected.output() : GhostItems.templateFolder(),
                    this.leftPos + iconX, this.topPos + iconY);
            this.drawGhostItems(graphics, module, selected);

            this.drawTank(graphics, 105 + (module % 2) * 109, INPUT_Y + (module / 2) * 56, TANK_WIDTH, INPUT_HEIGHT,
                    this.menu.inputFill(module), this.menu.inputType(module));
            this.drawTank(graphics, 105 + (module % 2) * 109, OUTPUT_Y + (module / 2) * 56, TANK_WIDTH, OUTPUT_HEIGHT,
                    this.menu.outputFill(module), this.menu.outputType(module));
        }

        this.drawTank(graphics, WATER_X, COOLANT_Y, COOLANT_WIDTH, COOLANT_HEIGHT, this.menu.waterFill(), HbmFluids.WATER.getId());
        this.drawTank(graphics, STEAM_X, COOLANT_Y, COOLANT_WIDTH, COOLANT_HEIGHT, this.menu.steamFill(), HbmFluids.SPENTSTEAM.getId());
    }

    /** Original ghost recipe inputs: cycling stacks in empty module input slots, washed like chemfactory. */
    private void drawGhostItems(GuiGraphics graphics, int module, AssemblyFactoryRecipe recipe) {
        if (recipe == null) return;
        int base = AssemblyFactoryEntity.SLOT_INPUT + module * AssemblyFactoryEntity.MODULE_SLOTS;
        for (int i = 0; i < recipe.inputCount() && i < AssemblyFactoryEntity.INPUT_COUNT; i++) {
            Slot slot = this.menu.getSlot(base + i);
            if (slot.hasItem()) continue;
            ItemStack ghost = GhostItems.cyclingStack(recipe.input(i), recipe.count(i));
            if (ghost.isEmpty()) continue;
            graphics.renderItem(ghost, this.leftPos + slot.x, this.topPos + slot.y);
            graphics.fill(this.leftPos + slot.x, this.topPos + slot.y, this.leftPos + slot.x + 16,
                    this.topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }

    private void drawTank(GuiGraphics graphics, int x, int y, int width, int height, int fill, int typeId) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(typeId), fill, AssemblyFactoryEntity.TANK_CAPACITY,
                this.leftPos + x, this.topPos + y, width, height);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        boolean hovered = false;
        for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT && !hovered; module++) {
            int x = 6 + (module % 2) * 109;
            int y = SELECTOR_Y + (module / 2) * 56;
            if (!this.isHovering(x, y, 18, 18, mouseX, mouseY)) continue;
            AssemblyFactoryRecipe selected = selectedRecipe(module);
            if (selected == null) {
                graphics.renderTooltip(this.font, Component.literal("No recipe selected").withStyle(ChatFormatting.YELLOW), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.literal(selected.getId().toString()),
                        Component.literal(String.format("%.2fs, %d HE/t", selected.duration() / 20D, selected.power()))), mouseX, mouseY);
            }
            hovered = true;
        }

        if (!hovered && this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
            hovered = true;
        }

        if (!hovered) {
            for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT && !hovered; module++) {
                hovered = this.tankTooltip(graphics, this.menu.inputFill(module), this.menu.inputType(module), 105 + (module % 2) * 109, INPUT_Y + (module / 2) * 56, TANK_WIDTH, INPUT_HEIGHT, mouseX, mouseY);
                if (!hovered) hovered = this.tankTooltip(graphics, this.menu.outputFill(module), this.menu.outputType(module), 105 + (module % 2) * 109, OUTPUT_Y + (module / 2) * 56, TANK_WIDTH, OUTPUT_HEIGHT, mouseX, mouseY);
            }
        }
        if (!hovered) hovered = this.tankTooltip(graphics, this.menu.waterFill(), HbmFluids.WATER.getId(), WATER_X, COOLANT_Y, COOLANT_WIDTH, COOLANT_HEIGHT, mouseX, mouseY);
        if (!hovered && this.menu.steamFill() > 0) this.tankTooltip(graphics, this.menu.steamFill(), HbmFluids.SPENTSTEAM.getId(), STEAM_X, COOLANT_Y, COOLANT_WIDTH, COOLANT_HEIGHT, mouseX, mouseY);

        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private boolean tankTooltip(GuiGraphics graphics, int fill, int typeId, int x, int y, int width, int height, int mouseX, int mouseY) {
        if (!this.isHovering(x, y, width, height, mouseX, mouseY)) return false;
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(typeId).getName()),
                Component.literal(fill + "/" + AssemblyFactoryEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        return true;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && this.minecraft != null && this.minecraft.getConnection() != null) {
            for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT; module++) {
                if (!this.isHovering(6 + (module % 2) * 109, SELECTOR_Y + (module / 2) * 56, 18, 18, mouseX, mouseY)) continue;
                int id = module * 2 + (button == 0 ? 0 : 1);
                this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(this.menu.containerId, id));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private AssemblyFactoryRecipe selectedRecipe(int module) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return null;
        List<AssemblyFactoryRecipe> available = AssemblyFactoryRecipes.available(level, BlueprintItem.pool(this.menu.getSlot(AssemblyFactoryEntity.SLOT_TEMPLATE + module * AssemblyFactoryEntity.MODULE_SLOTS).getItem()));
        int index = this.menu.moduleRecipeIndex(module);
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }
}
