package com.hbm.port.missile;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code GUILaunchPadLarge}: the original 176 x 236 panel texture with the fuel,
 * oxidizer and missile indicators, the power bar, the two tank gauges and the state text
 * drawn centred at (34, 107) with the original per-state scale and colour.
 *
 * <p>The coordinate edit boxes the port used to add are removed; targeting uses the
 * designator slot or the target stored on the pad, like the original. The 3D missile preview
 * of the original is replaced by the missile item rendered through its own item model.</p>
 */
public class LaunchPadScreen extends AbstractContainerScreen<LaunchPadMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "hbm", "textures/gui/weapon/gui_launch_pad_large.png");

    public LaunchPadScreen(LaunchPadMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 236;
        this.inventoryLabelY = 142;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int fuel = this.menu.fuelState();
        int oxidizer = this.menu.oxidizerState();
        if (fuel != 0) graphics.blit(TEXTURE, this.leftPos + 130, this.topPos + 23, fuel > 0 ? 192 : 198, 0, 6, 8);
        if (oxidizer != 0) graphics.blit(TEXTURE, this.leftPos + 148, this.topPos + 23, oxidizer > 0 ? 192 : 198, 0, 6, 8);
        if (!this.menu.getSlot(0).getItem().isEmpty()) {
            graphics.blit(TEXTURE, this.leftPos + 112, this.topPos + 23,
                    this.menu.power() >= 75_000L ? 192 : 198, 0, 6, 8);
        }

        long capacity = this.menu.maxPower();
        int power = capacity <= 0L ? 0 : (int) (this.menu.power() * 52L / capacity);
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + 107, this.topPos + 88 - power, 176, 52 - power, 16, power);
        }

        drawTank(graphics, 125, this.menu.fuelFill(), this.menu.fuelCapacity(), this.menu.fuelTypeId());
        drawTank(graphics, 143, this.menu.oxidizerFill(), this.menu.oxidizerCapacity(), this.menu.oxidizerTypeId());

        ItemStack missile = this.menu.getSlot(0).getItem();
        if (!missile.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(this.leftPos + 62, this.topPos + 128, 100);
            graphics.pose().scale(4F, 4F, 1F);
            graphics.renderItem(missile, 0, 0);
            graphics.pose().popPose();
        }
    }

    private void drawTank(GuiGraphics graphics, int x, int fill, int capacity, int typeId) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(typeId), fill, capacity,
                this.leftPos + x, this.topPos + 36, 16, 52);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component title = this.title;
        graphics.drawString(this.font, title, this.imageWidth / 2 - this.font.width(title) / 2, 4, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);

        String key;
        int color;
        float scale;
        switch (this.menu.state()) {
            case LaunchPadEntity.STATE_READY -> { key = "gui.hbm.missile.state.ready"; color = 0x00FF00; scale = 0.8F; }
            case LaunchPadEntity.STATE_LOADING -> { key = "gui.hbm.missile.state.loading"; color = 0xFF8000; scale = 0.6F; }
            default -> { key = "gui.hbm.missile.state.missing"; color = 0xFF0000; scale = 0.5F; }
        }
        String text = Component.translatable(key).getString();
        graphics.pose().pushPose();
        graphics.pose().translate(34F, 107F, 0F);
        graphics.pose().scale(scale, scale, 1F);
        graphics.drawString(this.font, text, -this.font.width(text) / 2, -this.font.lineHeight / 2, color, false);
        graphics.pose().popPose();
    }
}
