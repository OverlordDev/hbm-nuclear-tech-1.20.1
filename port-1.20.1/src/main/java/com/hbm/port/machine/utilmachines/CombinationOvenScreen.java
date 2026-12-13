package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIFurnaceCombo}: 176 x 186
 * {@code gui_furnace_combination.png}, a 38 x 5 progress bar at (45, 37), a 37 x 5 heat bar at
 * (45, 46) and the 16 x 52 tank gauge at (118, 18).
 *
 * <p>The original renders the fluid atlas inside the gauge; the port fills it with the fluid colour.
 * Hover text keeps the original {@code "%,d / %,d TU"} formatting for progress and heat.</p>
 */
public class CombinationOvenScreen extends AbstractContainerScreen<CombinationOvenMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_furnace_combination.png");
    private static final int TANK_X = 118;
    private static final int TANK_Y = 18;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;

    public CombinationOvenScreen(CombinationOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = this.menu.progress() * 38 / this.menu.processTime();
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + 45, this.topPos + 37, 176, 0, progress, 5);
        }
        int heat = this.menu.heat() * 37 / this.menu.maxHeat();
        if (heat > 0) {
            graphics.blit(TEXTURE, this.leftPos + 45, this.topPos + 46, 176, 5, heat, 5);
        }

        int fill = this.menu.tankFill();
        if (fill > 0) {
            int height = Math.min(TANK_HEIGHT, fill * TANK_HEIGHT / Math.max(1, this.menu.tankCapacity()));
            graphics.fill(this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_HEIGHT - height,
                    this.leftPos + TANK_X + TANK_WIDTH, this.topPos + TANK_Y + TANK_HEIGHT, 0xFF000000 | tankColor());
        }
    }

    private int tankColor() {
        return HbmFluids.fromId(this.menu.tankTypeId()).getColor();
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(45, 37, 39, 7, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(String.format(Locale.US, "%,d", this.menu.progress())
                    + " / " + String.format(Locale.US, "%,d", this.menu.processTime()) + "TU")), mouseX, mouseY);
        } else if (this.isHovering(45, 46, 39, 7, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(String.format(Locale.US, "%,d", this.menu.heat())
                    + " / " + String.format(Locale.US, "%,d", this.menu.maxHeat()) + "TU")), mouseX, mouseY);
        } else if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable(HbmFluids.fromId(this.menu.tankTypeId()).getUnlocalizedName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}

