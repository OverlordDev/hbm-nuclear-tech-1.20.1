package com.hbm.port.machine.woodburner;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIMachineWoodBurner}: power bar, burn bar, ON/OFF overlay and fuel tooltip. */
public class WoodBurnerScreen extends AbstractContainerScreen<WoodBurnerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/generators/gui_wood_burner_alt.png");

    public WoodBurnerScreen(WoodBurnerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0xffffff, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int power = menu.power() * 34 / (int) WoodBurnerEntity.MAX_POWER;
        if (power > 0) graphics.blit(TEXTURE, leftPos + 143, topPos + 52 - power, 176, 52 - power, 16, power);

        if (menu.maxBurnTime() > 0) {
            int burn = menu.burnTime() * 52 / menu.maxBurnTime();
            if (burn > 0) graphics.blit(TEXTURE, leftPos + 17, topPos + 70 - burn, 192, 52 - burn, 4, burn);
        }

        if (menu.isOn()) graphics.blit(TEXTURE, leftPos + 53, topPos + 17, 196, 0, 16, 15);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isHovering(143, 18, 16, 34, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(format(menu.power()) + " / " + format((int) WoodBurnerEntity.MAX_POWER) + " HE"), mouseX, mouseY);
            return;
        }
        if (isHovering(16, 17, 8, 54, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal((menu.burnTime() / 20) + "s"), mouseX, mouseY);
            return;
        }
        if (isHovering(53, 17, 16, 15, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(menu.isOn() ? "ON" : "OFF")
                    .withStyle(menu.isOn() ? ChatFormatting.GREEN : ChatFormatting.RED), mouseX, mouseY);
            return;
        }
        if (isHovering(26, 18, 16, 16, mouseX, mouseY) && menu.getCarried().isEmpty() && !menu.getSlot(WoodBurnerEntity.SLOT_FUEL).hasItem()) {
            List<Component> bonuses = WoodBurnerEntity.BURN_MODULE.getTimeDesc();
            bonuses.addAll(WoodBurnerEntity.BURN_MODULE.getHeatDesc());
            if (!bonuses.isEmpty()) graphics.renderComponentTooltip(font, bonuses, mouseX, mouseY);
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (button == 0 && isHovering(53, 17, 16, 15, mouseX, mouseY)) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WoodBurnerMenu.BUTTON_TOGGLE);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return handled;
    }

    private static String format(int value) { return String.format(Locale.US, "%,d", value); }
}
