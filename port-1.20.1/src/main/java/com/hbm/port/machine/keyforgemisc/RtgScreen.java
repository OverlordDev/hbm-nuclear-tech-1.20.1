package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.machine.slopperradiolysis.RtgPellets;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineRTG}: the original 176 x 188
 * {@code textures/gui/gui_rtg.png}, the 16 x 51 heat bar at (124, 10) and the 16 x 51 power bar at
 * (146, 10), plus the info panel at (gui - 12, 25) that lists every accepted RTG pellet with its
 * {@code heat * 5} HE/tick output.
 */
public class RtgScreen extends AbstractContainerScreen<RtgMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_rtg.png");
    private static final ResourceLocation UTILITY = new ResourceLocation("hbm", "textures/gui/gui_utility.png");

    public RtgScreen(RtgMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 188;
        this.inventoryLabelY = 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 60 - this.font.width(this.title) / 2, 7, 10925486, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.heat() > 0) {
            int heat = this.menu.heat() * 51 / RtgEntity.HEAT_MAX;
            if (heat > 0) graphics.blit(TEXTURE, this.leftPos + 124, this.topPos + 61 - heat, 176, 10 + (51 - heat), 16, heat);
        }

        if (this.menu.power() > 0) {
            int power = (int) (this.menu.power() * 51L / RtgEntity.POWER_MAX);
            if (power > 0) graphics.blit(TEXTURE, this.leftPos + 146, this.topPos + 61 - power, 192, 10 + (51 - power), 16, power);
        }

        graphics.blit(UTILITY, this.leftPos - 12, this.topPos + 25, 8, 0, 16, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (this.isHovering(146, 10, 16, 51, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(format(this.menu.power()) + " / "
                    + format(RtgEntity.POWER_MAX) + " HE"), mouseX, mouseY);
            return;
        }
        if (this.isHovering(124, 10, 16, 51, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.translatable("desc.gui.rtg.heat", this.menu.heat()), mouseX, mouseY);
            return;
        }
        if (this.isHovering(-12, 25, 16, 16, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("desc.gui.rtg.pellets"));
            for (RtgPellets.Pellet pellet : RtgPellets.Pellet.values()) {
                ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.pellet(pellet));
                lines.add(Component.translatable("desc.gui.rtg.pelletPower", stack.getHoverName(), pellet.heat * 5));
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    private static String format(long value) { return String.format(Locale.US, "%,d", value); }
}
