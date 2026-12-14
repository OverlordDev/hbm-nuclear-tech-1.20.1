package com.hbm.port.machine.turbinereformer;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineLargeTurbine}: 176 x 168
 * {@code textures/gui/generators/gui_turbine_large.png}, the 512,000 mB steam gauge at (62, 17)
 * 16 x 52, the 10,240,000 mB spent steam gauge at (134, 17) 16 x 52, the 34-pixel energy bar at
 * (123, 35) and the four steam-type icons at (99, 18).
 *
 * <p>The original renders the fluid texture atlas inside the gauges and shows an info panel with
 * "Error: Invalid fluid!" while the output tank has no type. The port fills the gauges with the
 * tank's fluid colour, like the other ported machine screens, keeps the type icons and shows the
 * same error text as a tooltip on the panel at (left - 16, top + 68).</p>
 */
public class LargeTurbineScreen extends AbstractContainerScreen<LargeTurbineMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/generators/gui_turbine_large.png");
    private static final int POWER_X = 123;
    private static final int POWER_Y = 35;
    private static final int POWER_HEIGHT = 34;
    private static final int TANK_Y = 17;
    private static final int TANK_HEIGHT = 52;
    private static final int INPUT_X = 62;
    private static final int OUTPUT_X = 134;

    public LargeTurbineScreen(LargeTurbineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) Math.min(Integer.MAX_VALUE, this.menu.power());
        if (energy > 0) {
            int bar = Math.min(POWER_HEIGHT, (int) ((long) energy * POWER_HEIGHT / LargeTurbineEntity.MAX_POWER));
            if (bar > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - bar,
                    176, POWER_HEIGHT - bar, 7, bar);
        }

        this.drawSteamIcon(graphics);
        this.drawTank(graphics, INPUT_X, TANK_Y, this.menu.tankFill(0), this.menu.tankCapacity(0), this.menu.tankTypeId(0));
        this.drawTank(graphics, OUTPUT_X, TANK_Y, this.menu.tankFill(1), this.menu.tankCapacity(1), this.menu.tankTypeId(1));

        if (this.menu.tankTypeId(1) == HbmFluids.NONE.getId()) {
            graphics.fill(this.leftPos - 16, this.topPos + 68, this.leftPos, this.topPos + 84, 0x80FF0000);
            graphics.fill(this.leftPos - 15, this.topPos + 69, this.leftPos - 1, this.topPos + 83, 0xFF202020);
        }
    }

    /** The original steam-type sprites at (99, 18), one 14 x 14 cell per accepted input type. */
    private void drawSteamIcon(GuiGraphics graphics) {
        int type = this.menu.tankTypeId(0);
        int v = type == HbmFluids.STEAM.getId() ? 0
                : type == HbmFluids.HOTSTEAM.getId() ? 14
                : type == HbmFluids.SUPERHOTSTEAM.getId() ? 28
                : type == HbmFluids.ULTRAHOTSTEAM.getId() ? 42 : -1;
        if (v >= 0) graphics.blit(TEXTURE, this.leftPos + 99, this.topPos + 18, 183, v, 14, 14);
    }

    private void drawTank(GuiGraphics graphics, int x, int y, int fill, int capacity, int typeId) {
        int bar = (int) Math.min(TANK_HEIGHT, Math.max(0L, (long) fill * TANK_HEIGHT / Math.max(1, capacity)));
        if (bar <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y + TANK_HEIGHT - bar, this.leftPos + x + 16,
                this.topPos + y + TANK_HEIGHT, 0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(INPUT_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 0, mouseX, mouseY);
        } else if (this.isHovering(OUTPUT_X, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 1, mouseX, mouseY);
        } else if (this.isHovering(POWER_X, POWER_Y, 7, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + LargeTurbineEntity.MAX_POWER + " HE")), mouseX, mouseY);
        } else if (this.menu.tankTypeId(1) == HbmFluids.NONE.getId()
                && this.isHovering(-16, 68, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Error: Invalid fluid!")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
