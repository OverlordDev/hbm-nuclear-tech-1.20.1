package com.hbm.port.machine.excavator;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineExcavator}: 242 x 204
 * {@code textures/gui/machine/gui_mining_drill.png}. The top 242 x 96 strip holds the machine and
 * the player inventory is drawn at (33, 104), exactly the two {@code drawTexturedModalRect} calls of
 * the original.
 *
 * <p>The five toggles sit at {@code (6 + 24 * i, 42)} and are 20 x 40, their state lamps at
 * {@code (11 + 24 * i, 5)}. The energy gauge is at (220, 18) with a 52 px span, the tank gauge at
 * (202, 18) with the same span and the missing-drill warning at (171, 74). Toggling sends the menu
 * button id instead of the original {@code NBTControlPacket}; the original lever sound is not
 * ported, so the vanilla button click is used. Like the original, the GUI draws no title, only the
 * player inventory label.</p>
 */
public class ExcavatorScreen extends AbstractContainerScreen<ExcavatorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_mining_drill.png");
    private static final String[] TOOLTIPS = {
            "excavator.drill", "excavator.crusher", "excavator.walling", "excavator.veinminer", "excavator.silktouch"
    };
    private static final int BUTTON_X = 6;
    private static final int BUTTON_Y = 42;
    private static final int BUTTON_WIDTH = 20;
    private static final int BUTTON_HEIGHT = 40;
    private static final int TANK_X = 202;
    private static final int TANK_Y = 18;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;

    public ExcavatorScreen(ExcavatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 242;
        this.imageHeight = 204;
        this.inventoryLabelX = 41;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, 242, 96);
        graphics.blit(TEXTURE, this.leftPos + 33, this.topPos + 104, 33, 104, 176, 100);

        int energy = (int) Math.min(TANK_HEIGHT, this.menu.power() * TANK_HEIGHT / Math.max(1L, this.menu.maxPower()));
        if (energy > 0) {
            graphics.blit(TEXTURE, this.leftPos + 220, this.topPos + 70 - energy, 229, 156 - energy, 16, energy);
        }

        if (this.menu.power() > this.menu.consumption()) {
            graphics.blit(TEXTURE, this.leftPos + 224, this.topPos + 4, 239, 156, 9, 12);
        }

        if (!this.menu.flag(ExcavatorEntity.FLAG_HAS_DRILL) && blinking()) {
            graphics.blit(TEXTURE, this.leftPos + 171, this.topPos + 74, 209, 154, 18, 18);
        }

        for (int i = 0; i < 5; i++) {
            if (!this.menu.flag(1 << i)) continue;
            graphics.blit(TEXTURE, this.leftPos + BUTTON_X + i * 24, this.topPos + BUTTON_Y, 209, 114, 20, 40);
            boolean ready = switch (i) {
                case 0 -> this.menu.flag(ExcavatorEntity.FLAG_HAS_DRILL)
                        && this.menu.power() >= this.menu.consumption();
                case 3 -> this.menu.flag(ExcavatorEntity.FLAG_CAN_VEIN_MINE);
                case 4 -> this.menu.flag(ExcavatorEntity.FLAG_CAN_SILK_TOUCH);
                default -> true;
            };
            if (ready) graphics.blit(TEXTURE, this.leftPos + 11 + i * 24, this.topPos + 5, 209, 104, 10, 10);
            else if (blinking()) graphics.blit(TEXTURE, this.leftPos + 11 + i * 24, this.topPos + 5, 219, 104, 10, 10);
        }

        int fill = this.menu.tankFill();
        int height = (int) Math.min(TANK_HEIGHT, Math.max(0L, (long) fill * TANK_HEIGHT / Math.max(1, this.menu.tankCapacity())));
        if (height > 0) {
            int color = 0xFF000000 | HbmFluids.fromId(this.menu.tankTypeId()).getColor();
            graphics.fill(this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_HEIGHT - height,
                    this.leftPos + TANK_X + TANK_WIDTH, this.topPos + TANK_Y + TANK_HEIGHT, color);
        }
    }

    private static boolean blinking() {
        return Util.getMillis() % 1000 < 500;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < 5; i++) {
                if (this.isHovering(BUTTON_X + i * 24, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT, mouseX, mouseY)) {
                    return this.clickButton(i);
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickButton(int id) {
        if (this.minecraft == null || this.minecraft.gameMode == null) return false;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        for (int i = 0; i < 5; i++) {
            if (this.isHovering(BUTTON_X + i * 24, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT, mouseX, mouseY)) {
                graphics.renderComponentTooltip(this.font,
                        List.of(Component.translatable(TOOLTIPS[i])), mouseX, mouseY);
                this.renderTooltip(graphics, mouseX, mouseY);
                return;
            }
        }
        if (this.isHovering(220, TANK_Y, 16, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE"),
                    Component.literal("Draw: " + this.menu.consumption() + " HE/t")), mouseX, mouseY);
        } else if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + this.menu.tankCapacity() + " mB")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
