package com.hbm.port.machine.mixer;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMixer}: 176 x 204
 * {@code textures/gui/processing/gui_mixer.png}, the energy bar at (12, 18) 16 x 52, the 52 x 44
 * progress bar at (71, 31), the two 7 x 52 input gauges at (52/61, 18), the 16 x 52 output gauge
 * at (126, 18) and the 12 x 12 recipe selector at (71, 17).
 *
 * <p>The original renders the fluid texture atlas inside the gauges and opens the global recipe
 * selector; the port draws the atlas tiles, cycles the ported recipes with
 * a button at the original selector position, and does not draw the upgrade info panel icon
 * because its texture coordinates are not ported.</p>
 */
public class MixerScreen extends AbstractContainerScreen<MixerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_mixer.png");
    private static final int POWER_X = 12;
    private static final int POWER_Y = 18;
    private static final int POWER_WIDTH = 16;
    private static final int POWER_HEIGHT = 52;
    private static final int TANK_TOP = 18;
    private static final int TANK_BOTTOM = 70;
    private static final int TANK_HEIGHT = 52;
    private static final int[] TANK_X = {52, 61, 126};
    private static final int[] TANK_WIDTH = {7, 7, 16};
    private static final int PROGRESS_X = 71;
    private static final int PROGRESS_Y = 31;
    private static final int PROGRESS_WIDTH = 52;
    private static final int PROGRESS_HEIGHT = 44;
    private static final int SELECTOR_X = 71;
    private static final int SELECTOR_Y = 17;
    private static final int SELECTOR_SIZE = 12;

    public MixerScreen(MixerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 108 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = (int) Math.min(POWER_HEIGHT, POWER_HEIGHT * this.menu.power() / Math.max(1L, this.menu.maxPower()));
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_HEIGHT - power, POWER_WIDTH, power);
        }

        int processTime = this.menu.processTime();
        int progress = this.menu.progress();
        if (processTime > 0 && progress > 0) {
            int width = Math.min(PROGRESS_WIDTH, progress * PROGRESS_WIDTH / processTime);
            if (width > 0) {
                graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 192, 0, width, PROGRESS_HEIGHT);
            }
        }

        for (int tank = 0; tank < 3; tank++) this.drawTank(graphics, tank);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.MIXER;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    private void drawTank(GuiGraphics graphics, int tank) {
        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId(tank)), this.menu.tankFill(tank),
                this.menu.tankCapacity(tank), this.leftPos + TANK_X[tank], this.topPos + TANK_TOP, TANK_WIDTH[tank], TANK_HEIGHT);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.MIXER;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, panel.lines(), mouseX, mouseY);
        } else if (this.menu.recipeCount() > 1 && this.isHovering(SELECTOR_X, SELECTOR_Y, SELECTOR_SIZE, SELECTOR_SIZE, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal("Current recipe (" + (this.menu.recipeIndex() + 1)
                            + "/" + this.menu.recipeCount() + "):").withStyle(ChatFormatting.YELLOW),
                    Component.literal("-" + HbmFluids.fromId(this.menu.tankTypeId(0)).getName()),
                    Component.literal("-" + HbmFluids.fromId(this.menu.tankTypeId(1)).getName()),
                    Component.literal("Click to change!").withStyle(ChatFormatting.RED)), mouseX, mouseY);
        } else if (this.isHovering(POWER_X, POWER_Y, POWER_WIDTH, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE")), mouseX, mouseY);
        } else {
            for (int tank = 0; tank < 3; tank++) {
                if (!this.isHovering(TANK_X[tank], TANK_TOP, TANK_WIDTH[tank], TANK_HEIGHT, mouseX, mouseY)) continue;
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.literal(HbmFluids.fromId(this.menu.tankTypeId(tank)).getName()),
                        Component.literal(this.menu.tankFill(tank) + "/" + this.menu.tankCapacity(tank) + " mB")), mouseX, mouseY);
                break;
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && this.menu.recipeCount() > 1
                && this.isHovering(SELECTOR_X, SELECTOR_Y, SELECTOR_SIZE, SELECTOR_SIZE, mouseX, mouseY)) {
            if (this.minecraft != null && this.minecraft.getConnection() != null) {
                this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(this.menu.containerId, button == 0 ? 0 : 1));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
