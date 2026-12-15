package com.hbm.port.block.radio;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code com.hbm.inventory.gui.GUIRadioRec}: 220 x 42 region of {@code gui_radio.png}. */
public final class RadioRecScreen extends AbstractContainerScreen<RadioRecMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_radio.png");
    private EditBox frequency;

    RadioRecScreen(RadioRecMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 220;
        imageHeight = 42;
        inventoryLabelY = -10000;
    }

    @Override protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        titleLabelY = 6;
        frequency = new EditBox(font, leftPos + 29, topPos + 21, 82, 14, Component.empty());
        frequency.setBordered(false);
        frequency.setTextColor(0x00ff00);
        frequency.setMaxLength(10);
        frequency.setValue(menu.entity.channel == null ? "" : menu.entity.channel);
        addRenderableWidget(frequency);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.entity.isOn) graphics.blit(TEXTURE, leftPos + 173, topPos + 17, 0, 42, 18, 18);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 4210752, false);
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovering(137, 17, 18, 18, mouseX, mouseY)) {
            click();
            CompoundTag tag = new CompoundTag();
            tag.putString("channel", frequency.getValue());
            RadioRegistration.NETWORK.sendToServer(new RadioNetwork.Edit(menu.containerId, tag));
            return true;
        }
        if (isHovering(173, 17, 18, 18, mouseX, mouseY)) {
            click();
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("isOn", !menu.entity.isOn);
            RadioRegistration.NETWORK.sendToServer(new RadioNetwork.Edit(menu.containerId, tag));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (frequency.isFocused() && key != 256) return frequency.keyPressed(key, scan, mods) || frequency.canConsumeInput();
        return super.keyPressed(key, scan, mods);
    }

    @Override public boolean charTyped(char c, int mods) {
        if (frequency.isFocused()) return frequency.charTyped(c, mods);
        return super.charTyped(c, mods);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(137, 17, 18, 18, mouseX, mouseY)) graphics.renderTooltip(font, Component.literal("Save Settings"), mouseX, mouseY);
        if (isHovering(173, 17, 18, 18, mouseX, mouseY)) graphics.renderTooltip(font, Component.literal("Toggle"), mouseX, mouseY);
    }
}
