package com.hbm.port.item.armorfood;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

/**
 * Port of {@code GUIRTTYDesignator}/{@code GUIScreenPager}: the 184x42 channel entry screen
 * with the original texture, 15-character text field at (27 + 4, 19 + 4, 90 - 8, 14), title
 * string from {@code container.rttyDesignator}/{@code container.rttyPager}, and the 18x18
 * confirm button at (137, 17) that plays the button click and sends the {@code chan} update
 * packet. Escape or the inventory key closes the screen.
 */
public class RttyChannelScreen extends Screen {
    private static final ResourceLocation DESIGNATOR = new ResourceLocation(HbmPort.MOD_ID,
            "textures/gui/machine/gui_rtty_designator.png");
    private static final ResourceLocation PAGER = new ResourceLocation(HbmPort.MOD_ID,
            "textures/gui/machine/gui_rtty_pager.png");
    private static final int WIDTH = 184;
    private static final int HEIGHT = 42;
    private static final int MAX_CHAN_LENGTH = 15;
    private final boolean pager;
    private final String initialChannel;
    private final ResourceLocation texture;
    private EditBox channel;
    private int left;
    private int top;

    public RttyChannelScreen(boolean pager, String initialChannel) {
        super(Component.translatable(pager ? "container.rttyPager" : "container.rttyDesignator"));
        this.pager = pager;
        this.initialChannel = initialChannel;
        this.texture = pager ? PAGER : DESIGNATOR;
    }

    @Override
    protected void init() {
        super.init();
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.channel = new EditBox(this.font, this.left + 27 + 4, this.top + 19 + 4, 90 - 8, 14,
                Component.empty());
        this.channel.setMaxLength(MAX_CHAN_LENGTH);
        this.channel.setValue(this.initialChannel);
        this.addRenderableWidget(this.channel);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.blit(this.texture, this.left, this.top, 0, 0, WIDTH, HEIGHT);
        super.render(graphics, mouseX, mouseY, partialTick);
        Component title = this.getTitle();
        graphics.drawString(this.font, title,
                this.left + WIDTH / 2 - this.font.width(title) / 2, this.top + 6, 4210752, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= this.left + 137 && mouseX < this.left + 155
                && mouseY >= this.top + 17 && mouseY < this.top + 35) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
            ArmorFoodNetwork.sendChannel(this.channel.getValue());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.channel.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode == 256 || (this.minecraft != null
                && keyCode == this.minecraft.options.keyInventory.getKey().getValue())) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return this.channel.charTyped(codePoint, modifiers) || super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
