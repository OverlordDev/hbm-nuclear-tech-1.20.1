package com.hbm.port.machine.industrial;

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
 * Port of {@code com.hbm.inventory.gui.GUIMachineHydrotreater}: 176 x 238
 * {@code textures/gui/processing/gui_hydrotreater.png}, the 1,000,000 HE bar at (17, 18) 16 x 52
 * and the four 64,000/64,000/24,000/24,000 mB gauges at (35, 18), (53, 18), (125, 18) and
 * (143, 18), each 16 x 52.
 *
 * <p>The original renders the fluid texture atlas inside the gauges; the port fills them with the
 * tank's fluid colour, like the other ported machine screens. The original power bar arithmetic is
 * {@code power * 54 / maxPower}, which can exceed the 52-pixel sprite by two pixels; the port keeps
 * the 54-based value for the tooltip ratio but clamps the drawn sprite to 52 pixels. The empty
 * catalyst slot shows the original ghost catalytic converter with its item tooltip.</p>
 */
public class HydrotreaterScreen extends AbstractContainerScreen<HydrotreaterMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_hydrotreater.png");
    private static final int POWER_X = 17;
    private static final int POWER_Y = 18;
    private static final int POWER_HEIGHT = 52;
    private static final int TANK_Y = 18;
    private static final int TANK_HEIGHT = 52;
    private static final int[] TANK_X = {35, 53, 125, 143};

    public HydrotreaterScreen(HydrotreaterMenu menu, Inventory inventory, Component title) {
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

        int bar = (int) Math.min(POWER_HEIGHT, this.menu.power() * 54L / HydrotreaterEntity.MAX_POWER);
        if (bar > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 70 - bar, 176, POWER_HEIGHT - bar, 16, bar);
        }

        for (int i = 0; i < TANK_X.length; i++) {
            this.drawTank(graphics, TANK_X[i], TANK_Y, TANK_HEIGHT, this.menu.tankFill(i), this.menu.tankCapacity(i), this.menu.tankTypeId(i));
        }
    }

    private void drawTank(GuiGraphics graphics, int x, int y, int height, int fill, int capacity, int typeId) {
        int bar = (int) Math.min(height, Math.max(0L, (long) fill * height / Math.max(1, capacity)));
        if (bar <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y + height - bar, this.leftPos + x + 16, this.topPos + y + height,
                0xFF000000 | fluid.getColor());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        for (int i = 0; i < TANK_X.length; i++) {
            if (this.isHovering(TANK_X[i], TANK_Y - 1, 16, TANK_HEIGHT, mouseX, mouseY)) {
                this.tankTooltip(graphics, i, mouseX, mouseY);
                break;
            }
        }
        if (this.isHovering(POWER_X, POWER_Y, 16, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + HydrotreaterEntity.MAX_POWER + " HE")), mouseX, mouseY);
        }

        if (this.menu.slots.get(HydrotreaterEntity.SLOT_CATALYST).getItem().isEmpty()
                && this.isHovering(89, 36, 16, 16, mouseX, mouseY)) {
            ItemStack ghost = new ItemStack(IndustrialRegistration.catalyticConverter());
            graphics.renderItem(ghost, this.leftPos + 89, this.topPos + 36);
            graphics.renderComponentTooltip(this.font, List.of(ghost.getHoverName()), mouseX, mouseY);
        }

        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int mouseX, int mouseY) {
        graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
    }
}
