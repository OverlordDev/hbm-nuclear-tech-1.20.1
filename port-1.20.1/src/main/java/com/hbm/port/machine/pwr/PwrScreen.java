package com.hbm.port.machine.pwr;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.material.pwr.PwrFuel;
import com.hbm.port.material.pwr.PwrFuelRegistration;
import com.hbm.port.material.pwr.PwrFuels;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIPWR}: 176 x 188
 * {@code textures/gui/reactors/gui_pwr.png}. The fuel slot (53, 5), output (89, 32), identifier
 * (8, 59), the two 16 x 52 coolant tanks at (8, 5) and (26, 5), the 33 x 14 progress bar at
 * (54, 33), the 52 x 2 control-rod bar at (53, 54), the two heat gauges at (124, 40) and
 * (160, 40), the 26 x 26 heat warning at (147, 0), the fuel display at (89, 5) and the rod field
 * at (57, 63) all keep their original positions.
 *
 * <p>The original drew only {@code container.inventory} in the foreground; the screen title is
 * therefore not drawn either. The field sends the same {@code 100 - level} value through the
 * menu's rod button.</p>
 */
public class PwrScreen extends AbstractContainerScreen<PwrMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_pwr.png");
    private static final int TANK_TOP = 5;
    private static final int TANK_BOTTOM = 57;
    private static final int TANK_HEIGHT = 52;

    private EditBox field;

    public PwrScreen(PwrMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 188;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override
    protected void init() {
        super.init();
        this.field = new EditBox(this.font, this.leftPos + 57, this.topPos + 63, 30, 8, Component.empty());
        this.field.setMaxLength(3);
        this.field.setBordered(false);
        this.field.setTextColor(0x00FF00);
        this.field.setTextColorUneditable(0x008000);
        this.field.setValue(Integer.toString((int) (100 - this.menu.rodTarget())));
        this.addRenderableWidget(this.field);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.hullHeat() > this.menu.hullHeatCapacity() * 0.8D
                || this.menu.coreHeat() > this.menu.coreHeatCapacity() * 0.8D) {
            graphics.blit(TEXTURE, this.leftPos + 147, this.topPos, 176, 14, 26, 26);
        }

        double processTime = this.menu.processTime();
        int progress = processTime <= 0 ? 0 : (int) Mth.clamp(this.menu.progress() * 33D / processTime, 0D, 33D);
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + 54, this.topPos + 33, 176, 0, progress, 14);

        int rod = (int) Mth.clamp(this.menu.rodLevel() * 52D / 100D, 0D, 52D);
        if (rod > 0) graphics.blit(TEXTURE, this.leftPos + 53, this.topPos + 54, 176, 40, rod, 2);

        this.drawNeedle(graphics, 124, 40, (double) this.menu.coreHeat() / Math.max(1D, this.menu.coreHeatCapacity()));
        this.drawNeedle(graphics, 160, 40, (double) this.menu.hullHeat() / Math.max(1D, this.menu.hullHeatCapacity()));

        if (this.menu.typeLoaded() != -1 && this.menu.amountLoaded() > 0) {
            PwrFuel fuel = PwrFuels.byIndex(this.menu.typeLoaded());
            if (fuel != null) {
                ItemStack display = new ItemStack(PwrFuelRegistration.fresh(fuel));
                this.drawFuel(graphics, display, this.leftPos + 89, this.topPos + 5,
                        ChatFormatting.YELLOW + "" + this.menu.amountLoaded() + "/" + this.menu.rodCount());
            }
        }

        this.drawTank(graphics, this.leftPos + 8, this.topPos + TANK_BOTTOM, this.menu.tank0Fill(), PwrControllerEntity.TANK_CAPACITY, this.menu.tank0TypeId());
        this.drawTank(graphics, this.leftPos + 26, this.topPos + TANK_BOTTOM, this.menu.tank1Fill(), PwrControllerEntity.TANK_CAPACITY, this.menu.tank1TypeId());

        this.field.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawTank(GuiGraphics graphics, int x, int bottom, int fill, int capacity, int typeId) {
        int height = (int) Mth.clamp((long) fill * TANK_HEIGHT / Math.max(1, capacity), 0, TANK_HEIGHT);
        if (height <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(x, bottom - height, x + 16, bottom, 0xFF000000 | fluid.getColor());
    }

    private void drawNeedle(GuiGraphics graphics, int centerX, int centerY, double progress) {
        double angle = Math.toRadians(-Mth.clamp(progress, 0D, 1D) * 270D - 45D);
        for (int step = 1; step <= 6; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 1, this.topPos + y + 1, 0xFF7F0000);
        }
        graphics.fill(this.leftPos + centerX - 1, this.topPos + centerY - 1,
                this.leftPos + centerX + 2, this.topPos + centerY + 2, 0xFF7F0000);
    }

    /** The original half-scale fuel count label. */
    private void drawFuel(GuiGraphics graphics, ItemStack stack, int x, int y, String label) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0F, 0F, 32F);
        graphics.renderItem(stack, x, y);
        pose.scale(0.5F, 0.5F, 0.5F);
        graphics.drawString(this.font, label, (int) ((x + this.font.width(label) / 4F) * 2F), (int) ((y + 15) * 2F), 0xFFFF00, false);
        pose.popPose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(115, 31, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Core: "
                    + String.format(Locale.US, "%,d", this.menu.coreHeat()) + " / "
                    + String.format(Locale.US, "%,d", this.menu.coreHeatCapacity()) + " TU")), mouseX, mouseY);
        } else if (this.isHovering(151, 31, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Hull: "
                    + String.format(Locale.US, "%,d", this.menu.hullHeat()) + " / "
                    + String.format(Locale.US, "%,d", this.menu.hullHeatCapacity()) + " TU")), mouseX, mouseY);
        } else if (this.isHovering(52, 31, 36, 18, mouseX, mouseY)) {
            double processTime = this.menu.processTime();
            int percent = processTime <= 0 ? 0 : (int) (this.menu.progress() * 100D / processTime);
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(percent + "%")), mouseX, mouseY);
        } else if (this.isHovering(52, 53, 54, 4, mouseX, mouseY)) {
            double level = 100D - Math.round(this.menu.rodLevel() * 100D) / 100D;
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Control rod level: " + level + "%")), mouseX, mouseY);
        } else if (this.menu.typeLoaded() != -1 && this.menu.amountLoaded() > 0
                && this.isHovering(88, 4, 18, 18, mouseX, mouseY)) {
            PwrFuel fuel = PwrFuels.byIndex(this.menu.typeLoaded());
            if (fuel != null) graphics.renderTooltip(this.font, new ItemStack(PwrFuelRegistration.fresh(fuel)), mouseX, mouseY);
        } else if (this.isHovering(8, TANK_TOP, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.fluidTooltip(graphics, mouseX, mouseY, this.menu.tank0TypeId(), this.menu.tank0Fill());
        } else if (this.isHovering(26, TANK_TOP, 16, TANK_HEIGHT, mouseX, mouseY)) {
            this.fluidTooltip(graphics, mouseX, mouseY, this.menu.tank1TypeId(), this.menu.tank1Fill());
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void fluidTooltip(GuiGraphics graphics, int mouseX, int mouseY, int typeId, int fill) {
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.renderComponentTooltip(this.font, List.of(
                Component.translatable(fluid.getUnlocalizedName()),
                Component.literal(fill + "/" + PwrControllerEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.field.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && this.isHovering(88, 58, 18, 18, mouseX, mouseY)) {
            try {
                int level = (int) Mth.clamp(Double.parseDouble(this.field.getValue()), 0D, 100D);
                this.field.setValue(Integer.toString(level));
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, PwrMenu.BUTTON_ROD_BASE + level);
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
                }
            } catch (NumberFormatException ignored) {
                // The original only sends when NumberUtils.isNumber() succeeds.
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.field.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
