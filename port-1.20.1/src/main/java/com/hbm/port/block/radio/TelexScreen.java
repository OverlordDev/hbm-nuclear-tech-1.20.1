package com.hbm.port.block.radio;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code com.hbm.inventory.gui.GUIScreenRadioTelex}: 256 x 244, original texture and control rects. */
public final class TelexScreen extends AbstractContainerScreen<TelexMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_telex.png");
    private final String[] txBuffer = new String[5];
    private EditBox txFrequency;
    private EditBox rxFrequency;
    private boolean textFocus = false;
    private int cursorPos = 0;

    TelexScreen(TelexMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 256;
        imageHeight = 244;
        inventoryLabelY = -10000;
        for (int i = 0; i < 5; i++) txBuffer[i] = menu.entity.txBuffer[i] == null ? "" : menu.entity.txBuffer[i];
        for (int i = 4; i > 0; i--) {
            if (!txBuffer[i].isEmpty()) {
                cursorPos = i;
                break;
            }
        }
    }

    @Override protected void init() {
        super.init();
        txFrequency = new EditBox(font, leftPos + 29, topPos + 110, 90, 14, Component.empty());
        txFrequency.setTextColor(0x00ff00);
        txFrequency.setBordered(false);
        txFrequency.setMaxLength(10);
        txFrequency.setValue(menu.entity.txChannel == null ? "" : menu.entity.txChannel);
        rxFrequency = new EditBox(font, leftPos + 29, topPos + 224, 90, 14, Component.empty());
        rxFrequency.setTextColor(0x00ff00);
        rxFrequency.setBordered(false);
        rxFrequency.setMaxLength(10);
        rxFrequency.setValue(menu.entity.rxChannel == null ? "" : menu.entity.rxChannel);
        addRenderableWidget(txFrequency);
        addRenderableWidget(rxFrequency);
    }

    private boolean hit(double mouseX, double mouseY, int x, int y, int w, int h) {
        return isHovering(x, y, w, h, mouseX, mouseY);
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void send(CompoundTag tag) {
        RadioRegistration.NETWORK.sendToServer(new RadioNetwork.Edit(menu.containerId, tag));
    }

    private void submitChar(char c) {
        String line = txBuffer[cursorPos];
        if (line.length() < RadioTelexEntity.lineWidth) txBuffer[cursorPos] = line + c;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int line = 0; line < 5; line++) {
            String text = txBuffer[line];
            int y = 11 + 14 * line;
            String format = "\u00a7r";
            for (int index = 0; index < text.length(); index++) {
                char c = text.charAt(index);
                int x = 11 + 7 * index + (7 - font.width(String.valueOf(c))) / 2;
                if (c == '\u00a7' && text.length() > index + 1) {
                    format = "\u00a7" + text.charAt(index + 1);
                    x -= 3;
                }
                String glyph = format + c;
                if (c == RadioTelexEntity.bell) glyph = "\u00a7cB";
                if (c == RadioTelexEntity.print) glyph = "\u00a7cP";
                if (c == RadioTelexEntity.clear) glyph = "\u00a7c<";
                if (c == RadioTelexEntity.pause) glyph = "\u00a7cW";
                graphics.drawString(font, glyph, x, y, 0x00ff00, false);
            }
            if (System.currentTimeMillis() % 1000 < 500 && textFocus && cursorPos == line) {
                int x = Math.max(11 + 7 * (text.length() - 1) + 7, 11);
                graphics.drawString(font, "|", x, y, 0x00ff00, false);
            }
        }
        for (int line = 0; line < 5; line++) {
            String text = menu.entity.rxBuffer[line] == null ? "" : menu.entity.rxBuffer[line];
            int y = 145 + 14 * line;
            String format = "\u00a7r";
            int x = 11;
            for (int index = 0; index < text.length(); index++) {
                char c = text.charAt(index);
                x += (7 - font.width(String.valueOf(c))) / 2;
                if (c == '\u00a7' && text.length() > index + 1) {
                    format = "\u00a7" + text.charAt(index + 1);
                    c = ' ';
                } else if (c == '\u00a7') {
                    c = ' ';
                } else if (index > 0 && text.charAt(index - 1) == '\u00a7') {
                    c = ' ';
                    x -= 14;
                }
                graphics.drawString(font, format + c, x, y, 0x00ff00, false);
                x += 7;
            }
        }
        Random rand = new Random(menu.entity.sendingChar);
        double offset = 0;
        for (int i = 0; i < 48; i++) {
            double y1 = 93.5 + offset;
            if (menu.entity.sendingChar != ' ' && i > 4 && i < 43) offset = rand.nextGaussian() * 7; else offset = 0;
            offset = Mth.clamp(offset, -7D, 7D);
            double y2 = 93.5 + offset;
            int top = (int) Math.round(Math.min(y1, y2));
            int bottom = (int) Math.round(Math.max(y1, y2)) + 1;
            graphics.fill(199 + i, top, 200 + i, bottom, 0xff00ff00);
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean result = super.mouseClicked(mouseX, mouseY, button);
        textFocus = isHovering(7, 7, 242, 74, mouseX, mouseY);
        char character = 0;
        String cmd = null;
        if (hit(mouseX, mouseY, 7, 85, 18, 18)) character = RadioTelexEntity.bell;
        if (hit(mouseX, mouseY, 27, 85, 18, 18)) character = RadioTelexEntity.print;
        if (hit(mouseX, mouseY, 47, 85, 18, 18)) character = RadioTelexEntity.clear;
        if (hit(mouseX, mouseY, 67, 85, 18, 18)) character = '\u00a7';
        if (hit(mouseX, mouseY, 87, 85, 18, 18)) character = RadioTelexEntity.pause;
        if (hit(mouseX, mouseY, 127, 105, 18, 18) || hit(mouseX, mouseY, 127, 219, 18, 18)) cmd = "sve";
        if (hit(mouseX, mouseY, 147, 105, 18, 18)) cmd = "snd";
        if (hit(mouseX, mouseY, 167, 105, 18, 18)) {
            cmd = "rxdel";
            for (int j = 0; j < 5; j++) txBuffer[j] = "";
            CompoundTag tag = new CompoundTag();
            for (int j = 0; j < 5; j++) tag.putString("tx" + j, txBuffer[j]);
            send(tag);
        }
        if (hit(mouseX, mouseY, 147, 219, 18, 18)) cmd = "rxprt";
        if (hit(mouseX, mouseY, 167, 219, 18, 18)) cmd = "rxcls";
        if (cmd != null) {
            click();
            CompoundTag tag = new CompoundTag();
            tag.putString("cmd", cmd);
            if ("snd".equals(cmd)) for (int j = 0; j < 5; j++) tag.putString("tx" + j, txBuffer[j]);
            if ("sve".equals(cmd)) {
                tag.putString("txChan", txFrequency.getValue());
                tag.putString("rxChan", rxFrequency.getValue());
            }
            send(tag);
        }
        if (character != 0) {
            click();
            textFocus = true;
            txFrequency.setFocused(false);
            rxFrequency.setFocused(false);
            submitChar(character);
        }
        if (cmd != null || character != 0 || textFocus) return true;
        return result;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (txFrequency.isFocused() && key != 256) return txFrequency.keyPressed(key, scan, mods) || txFrequency.canConsumeInput();
        if (rxFrequency.isFocused() && key != 256) return rxFrequency.keyPressed(key, scan, mods) || rxFrequency.canConsumeInput();
        if (textFocus) {
            if (key == 256) {
                textFocus = false;
                return true;
            }
            if (key == 265) cursorPos--;
            if (key == 264) cursorPos++;
            cursorPos = Mth.clamp(cursorPos, 0, 4);
            if (key == 259 && !txBuffer[cursorPos].isEmpty()) {
                txBuffer[cursorPos] = txBuffer[cursorPos].substring(0, txBuffer[cursorPos].length() - 1);
                return true;
            }
            if (key == 265 || key == 264 || key == 259) return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override public boolean charTyped(char c, int mods) {
        if (txFrequency.isFocused()) return txFrequency.charTyped(c, mods);
        if (rxFrequency.isFocused()) return rxFrequency.charTyped(c, mods);
        if (textFocus && SharedConstants.isAllowedChatCharacter(c)) {
            submitChar(c);
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override public void onClose() {
        CompoundTag tag = new CompoundTag();
        for (int j = 0; j < 5; j++) tag.putString("tx" + j, txBuffer[j]);
        send(tag);
        super.onClose();
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        String hint = null;
        if (hit(mouseX, mouseY, 7, 85, 18, 18)) hint = "BELL: Plays a bell when this character is received";
        if (hit(mouseX, mouseY, 27, 85, 18, 18)) hint = "PRINT: Forces recipient to print message after transmission ends";
        if (hit(mouseX, mouseY, 47, 85, 18, 18)) hint = "CLEAR SCREEN: Wipes message buffer when this character is received";
        if (hit(mouseX, mouseY, 67, 85, 18, 18)) hint = "FORMAT: Inserts format character for message formatting";
        if (hit(mouseX, mouseY, 87, 85, 18, 18)) hint = "PAUSE: Pauses message transmission for one second";
        if (hit(mouseX, mouseY, 127, 105, 18, 18) || hit(mouseX, mouseY, 127, 219, 18, 18)) hint = "SAVE ID";
        if (hit(mouseX, mouseY, 147, 105, 18, 18)) hint = "SEND MESSAGE";
        if (hit(mouseX, mouseY, 167, 105, 18, 18)) hint = "DELETE MESSAGE BUFFER";
        if (hit(mouseX, mouseY, 147, 219, 18, 18)) hint = "PRINT MESSAGE";
        if (hit(mouseX, mouseY, 167, 219, 18, 18)) hint = "CLEAR SCREEN";
        if (hint != null) graphics.renderTooltip(font, Component.literal(hint), mouseX, mouseY);
    }
}
