package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIRBMKOutgasser}: 176 x 186, progress bar at (82, 50, 13, 6) and gas gauge at
 * (115, 24, 10, 42).
 */
public class RbmkOutgasserScreen extends AbstractContainerScreen<RbmkOutgasserMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_rbmk_outgasser.png");

    public RbmkOutgasserScreen(RbmkOutgasserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = (int) Mth.clamp((long) this.menu.progress() * 13 / Math.max(1, RbmkOutgasserEntity.DURATION), 0, 13);
        if (progress > 0) graphics.blit(TEXTURE, this.leftPos + 82, this.topPos + 50, 176, 0, progress, 6);

        int gasHeight = (int) Mth.clamp((long) this.menu.gasScaled() * 42 / 1_000, 0, 42);
        if (gasHeight > 0) {
            HbmFluid gas = HbmFluids.fromId(this.menu.gasType());
            graphics.fill(this.leftPos + 115, this.topPos + 66 - gasHeight,
                    this.leftPos + 125, this.topPos + 66, 0xFF000000 | gas.getColor());
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(115, 24, 10, 42, mouseX, mouseY)) {
            HbmFluid gas = HbmFluids.fromId(this.menu.gasType());
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(gas.getName()),
                    Component.literal(RbmkOutgasserEntity.gasFromScale(this.menu.gasScaled()) + "/"
                            + RbmkOutgasserEntity.GAS_CAPACITY + " mB"),
                    Component.literal("Progress: " + this.menu.progress() + "/" + RbmkOutgasserEntity.DURATION)), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
