package com.hbm.port.machine.mininglaser;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMiningLaser}: the original 176 x 222
 * {@code textures/gui/machine/gui_laser_miner.png}, the 16 x 88 energy bar at (8, 18), the 8 x 34
 * progress bar at (66, 36), the 18 x 18 on/off button at (61, 17), the 7 x 52 fluid gauge at
 * (35, 72) and the scan width number at (43, 26).
 *
 * <p>The original drew the fluid atlas inside the gauge and an upgrade info panel at (87, 31);
 * the port draws the atlas tiles and omits the
 * info panel because the upgrade info provider is not ported.</p>
 */
public class MiningLaserScreen extends AbstractContainerScreen<MiningLaserMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_laser_miner.png");
    private static final int POWER_X = 8;
    private static final int POWER_Y = 18;
    private static final int POWER_WIDTH = 16;
    private static final int POWER_HEIGHT = 88;
    private static final int PROGRESS_X = 66;
    private static final int PROGRESS_Y = 36;
    private static final int PROGRESS_WIDTH = 8;
    private static final int PROGRESS_HEIGHT = 34;
    private static final int BUTTON_X = 61;
    private static final int BUTTON_Y = 17;
    private static final int BUTTON_SIZE = 18;
    private static final int TANK_X = 35;
    private static final int TANK_Y = 72;
    private static final int TANK_WIDTH = 7;
    private static final int TANK_HEIGHT = 52;

    public MiningLaserScreen(MiningLaserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 4, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        String width = Integer.toString(this.menu.laserWidth());
        graphics.drawString(this.font, width, 43 - this.font.width(width) / 2, 26, 0xFFFFFF, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = this.menu.maxPower() <= 0 ? 0
                : (int) Math.min(POWER_HEIGHT, this.menu.power() * POWER_HEIGHT / this.menu.maxPower());
        if (power > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + POWER_Y + POWER_HEIGHT - power,
                    176, POWER_HEIGHT - power, POWER_WIDTH, power);
        }

        int progress = Math.min(PROGRESS_HEIGHT, this.menu.progressPermille() * PROGRESS_HEIGHT / 1000);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y, 192, 0, PROGRESS_WIDTH, progress);
        }

        if (this.menu.isOn()) {
            graphics.blit(TEXTURE, this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, 200, 0, BUTTON_SIZE, BUTTON_SIZE);
        }

        FluidGuiRenderer.drawVerticalTank(graphics, HbmFluids.fromId(this.menu.tankTypeId()), this.menu.tankFill(),
                this.menu.tankCapacity(), this.leftPos + TANK_X, this.topPos + TANK_Y, TANK_WIDTH, TANK_HEIGHT);
        UpgradePanelSpec.Panel panel = UpgradePanelSpec.MINING_LASER;
        GuiInfoPanels.draw(graphics, this.leftPos + panel.iconX(), this.topPos + panel.iconY(), panel.type());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        UpgradePanelSpec.Panel panel = UpgradePanelSpec.MINING_LASER;
        if (this.isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, panel.lines(),
                    this.leftPos + panel.anchorX(), this.topPos + panel.anchorY());
        } else if (this.isHovering(POWER_X, POWER_Y, POWER_WIDTH, POWER_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"), mouseX, mouseY);
        } else if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isHovering(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE, mouseX, mouseY)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, MiningLaserMenu.BUTTON_TOGGLE);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
