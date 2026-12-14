package com.hbm.port.machine.turbinereformer;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineCatalyticReformer}: 176 x 238
 * {@code textures/gui/processing/gui_catalytic_reformer.png}, the 64,000 mB input gauge at (35, 18)
 * 16 x 52, the three 24,000 mB product gauges at (107, 18)/(125, 18)/(143, 18) 16 x 52 and the
 * 1,000,000 HE bar at (17, 18) 16 x 52.
 *
 * <p>The original also ghosts the catalytic converter into the empty catalyst slot. The port
 * renders the item and dims it, using the same (71, 36) slot position. Fluid gauges are filled with
 * the tank colour like the other ported machine screens.</p>
 */
public class ReformerScreen extends AbstractContainerScreen<ReformerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_catalytic_reformer.png");
    private static final int POWER_X = 17;
    private static final int GAUGE_Y = 18;
    private static final int GAUGE_HEIGHT = 52;
    private static final int INPUT_X = 35;
    private static final int[] OUTPUT_X = {107, 125, 143};

    public ReformerScreen(ReformerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 238;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 5, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        long energy = this.menu.power();
        if (energy > 0) {
            int bar = Math.min(GAUGE_HEIGHT, (int) (energy * GAUGE_HEIGHT / ReformerEntity.MAX_POWER));
            if (bar > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + GAUGE_Y + GAUGE_HEIGHT - bar,
                    176, GAUGE_HEIGHT - bar, 16, bar);
        }

        drawTank(graphics, INPUT_X, this.menu.tankFill(0), this.menu.tankCapacity(0), this.menu.tankTypeId(0));
        for (int i = 0; i < OUTPUT_X.length; i++) {
            drawTank(graphics, OUTPUT_X[i], this.menu.tankFill(i + 1), this.menu.tankCapacity(i + 1), this.menu.tankTypeId(i + 1));
        }

        if (this.menu.slots.get(ReformerEntity.SLOT_CATALYST).getItem().isEmpty()) {
            graphics.renderItem(new ItemStack(TurbineReformerRegistration.catalyticConverter()), this.leftPos + 71, this.topPos + 36);
            graphics.fill(this.leftPos + 71, this.topPos + 36, this.leftPos + 87, this.topPos + 52, 0x99000000);
        }
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int capacity, int typeId) {
        int bar = (int) Math.min(GAUGE_HEIGHT, Math.max(0L, (long) fill * GAUGE_HEIGHT / Math.max(1, capacity)));
        if (bar <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + GAUGE_Y + GAUGE_HEIGHT - bar, this.leftPos + x + 16,
                this.topPos + GAUGE_Y + GAUGE_HEIGHT, 0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(INPUT_X, GAUGE_Y, 16, GAUGE_HEIGHT, mouseX, mouseY)) {
            this.tankTooltip(graphics, 0, mouseX, mouseY);
        } else {
            for (int i = 0; i < OUTPUT_X.length; i++) {
                if (this.isHovering(OUTPUT_X[i], GAUGE_Y, 16, GAUGE_HEIGHT, mouseX, mouseY)) {
                    this.tankTooltip(graphics, i + 1, mouseX, mouseY);
                    break;
                }
            }
        }
        if (this.isHovering(POWER_X, GAUGE_Y, 16, GAUGE_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + ReformerEntity.MAX_POWER + " HE")), mouseX, mouseY);
        } else if (this.menu.slots.get(ReformerEntity.SLOT_CATALYST).getItem().isEmpty()
                && this.isHovering(71, 36, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("item.hbm.catalytic_converter")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
