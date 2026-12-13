package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIFusionBreeder}: 176 x 200 {@code textures/gui/reactors/gui_fusion_breeder.png}.
 * The two 16 x 52 tanks keep their original positions (26, 18) and (134, 18), the 42 x 14 flux
 * progress bar sits at (67, 46) and the flux gauge at (88, 32). The tank contents are drawn as
 * coloured fills instead of the original textured tank overlay.
 */
public class FusionBreederScreen extends AbstractContainerScreen<FusionBreederMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_fusion_breeder.png");

    public FusionBreederScreen(FusionBreederMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 200;
        this.inventoryLabelY = this.imageHeight - 93;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 35, this.inventoryLabelY, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = (int) Math.ceil(this.menu.progress() * 42D / this.menu.capacity());
        if (progress > 0) graphics.fill(this.leftPos + 67, this.topPos + 48, this.leftPos + 67 + Math.min(progress, 42), this.topPos + 58, 0xFFA00000);

        tank(graphics, 26, 18, this.menu.tank0Fill(), this.menu.tank0Type());
        tank(graphics, 134, 18, this.menu.tank1Fill(), this.menu.tank1Type());

        double gauge = 1D - Math.pow(Math.E, -this.menu.neutronEnergy() * 10D / this.menu.capacity());
        int height = (int) Mth.clamp(gauge * 52D, 0D, 52D);
        if (height > 0) graphics.fill(this.leftPos + 88, this.topPos + 32 + 52 - height, this.leftPos + 88 + 5, this.topPos + 32 + 52, 0xFFA00000);
    }

    private void tank(GuiGraphics graphics, int x, int y, int fill, int typeId) {
        int height = (int) Mth.clamp((long) fill * 52L / Math.max(1, this.menu.tankCapacity()), 0L, 52L);
        if (height <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(typeId);
        graphics.fill(this.leftPos + x, this.topPos + y + 52 - height, this.leftPos + x + 16, this.topPos + y + 52, 0xFF000000 | fluid.getColor());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(67, 46, 42, 14, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", (long) Math.ceil(this.menu.progress())) + " / "
                            + String.format(Locale.US, "%,d", (long) this.menu.capacity()) + " flux")), mouseX, mouseY);
        } else if (this.isHovering(88, 32, 5, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", (long) Math.ceil(this.menu.neutronEnergy())) + " flux/t")), mouseX, mouseY);
        } else if (this.isHovering(26, 18, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.tank0Fill() + " / " + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.isHovering(134, 18, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.tank1Fill() + " / " + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
