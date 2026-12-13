package com.hbm.port.machine.powergen;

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
 * Port of {@code com.hbm.inventory.gui.GUIMachineTurbofan}: 176 x 203
 * {@code textures/gui/generators/gui_turbofan.png}, the energy bar at (143, 16) 16 x 53, the
 * afterburner indicator at (98, 44) 16 x 16, the round gore gauge at (97, 16) 18 x 18 and the fuel
 * gauge at (35, 17) 34 x 52.
 *
 * <p>The title is centred at x 43 like the original; the player inventory label is the original
 * {@code ySize - 96 + 2}. The round gauge uses the original
 * {@code textures/gui/gauges/small_round.png} strip of thirteen 18 x 18 frames, selected with the
 * original {@code round(12 * progress)}.</p>
 */
public class TurbofanScreen extends AbstractContainerScreen<TurbofanMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/generators/gui_turbofan.png");
    private static final ResourceLocation GAUGE = new ResourceLocation("hbm", "textures/gui/gauges/small_round.png");
    private static final int GAUGE_X = 35;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_WIDTH = 34;
    private static final int GAUGE_HEIGHT = 52;
    private static final int POWER_X = 143;
    private static final int POWER_Y = 16;
    private static final int FRAMES = 13;

    public TurbofanScreen(TurbofanMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String name = this.title.getString();
        graphics.drawString(this.font, name, 43 - this.font.width(name) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int energy = (int) (this.menu.power() * 52L / TurbofanEntity.MAX_POWER);
        if (energy > 0) graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + 69 - energy, 192, 52 - energy, 16, energy);

        int afterburner = this.menu.afterburner();
        if (afterburner > 0) {
            int frame = Math.min(afterburner, 6);
            graphics.blit(TEXTURE, this.leftPos + 98, this.topPos + 44, 176, (frame - 1) * 16, 16, 16);
        }

        if (this.menu.showBlood()) this.gauge(graphics, this.leftPos + 97, this.topPos + 16, this.menu.bloodFill(), this.menu.bloodCapacity());

        int fill = (int) Math.min(GAUGE_HEIGHT, Math.max(0L, (long) this.menu.tankFill() * GAUGE_HEIGHT / this.menu.tankCapacity()));
        if (fill > 0) {
            int color = HbmFluids.fromId(this.menu.tankTypeId()).getColor();
            graphics.fill(this.leftPos + GAUGE_X, this.topPos + GAUGE_Y + GAUGE_HEIGHT - fill,
                    this.leftPos + GAUGE_X + GAUGE_WIDTH, this.topPos + GAUGE_Y + GAUGE_HEIGHT, 0xFF000000 | color);
        }
    }

    /** {@code GUIElements.renderGauge(Gauge.ROUND_SMALL, ...)}: one 18 x 18 frame of the strip. */
    private void gauge(GuiGraphics graphics, int x, int y, int fill, int capacity) {
        float progress = capacity <= 0 ? 0F : (float) fill / (float) capacity;
        int frame = Math.round((FRAMES - 1) * Mth.clamp(progress, 0F, 1F));
        graphics.blit(GAUGE, x, y, 0, frame * 18, 18, 18, 18, FRAMES * 18);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(POWER_X, POWER_Y, 16, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    String.format(Locale.US, "%,d", this.menu.power()) + "/"
                            + String.format(Locale.US, "%,d", TurbofanEntity.MAX_POWER) + " HE")), mouseX, mouseY);
        } else if (this.isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        } else if (this.menu.showBlood() && this.isHovering(97, 16, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    this.menu.bloodFill() + "/" + this.menu.bloodCapacity() + " mB")), mouseX, mouseY);
        } else if (this.menu.afterburner() > 0 && this.isHovering(98, 44, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal(
                    "Afterburner: " + this.menu.afterburner())), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
