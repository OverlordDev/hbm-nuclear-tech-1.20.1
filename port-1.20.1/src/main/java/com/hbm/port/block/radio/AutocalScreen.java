package com.hbm.port.block.radio;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code com.hbm.inventory.gui.GUIScreenRadioAUTOCAL}: 170 x 138, overlays at (170, 0/18/36). */
public final class AutocalScreen extends AbstractContainerScreen<AutocalMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_rtty_autocal.png");

    AutocalScreen(AutocalMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 170;
        imageHeight = 138;
        inventoryLabelY = -10000;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int color = menu.entity.suspended ? 0xff8000 : 0x00ff00;
        for (int i = 0; i < menu.entity.history.length; i++) {
            String line = menu.entity.history[i];
            if (line != null && !line.isEmpty()) graphics.drawString(font, line, 7, 73 + i * 10, color, false);
        }
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.entity.isOn) graphics.blit(TEXTURE, leftPos + 8, topPos + 36, imageWidth, 0, 18, 18);
        if (!menu.entity.ignoreError) graphics.blit(TEXTURE, leftPos + 28, topPos + 36, imageWidth, 18, 18, 18);
        if (!menu.entity.autoReboot) graphics.blit(TEXTURE, leftPos + 48, topPos + 36, imageWidth, 36, 18, 18);
    }

    private void send(CompoundTag tag) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        RadioRegistration.NETWORK.sendToServer(new RadioNetwork.Edit(menu.containerId, tag));
    }

    private static File uploadDir() {
        return new File(Minecraft.getInstance().gameDirectory, "hbmComputerUpload");
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovering(8, 36, 18, 18, mouseX, mouseY)) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("on", true);
            send(tag);
            return true;
        }
        if (isHovering(28, 36, 18, 18, mouseX, mouseY)) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("ignore", true);
            send(tag);
            return true;
        }
        if (isHovering(48, 36, 18, 18, mouseX, mouseY)) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("auto", true);
            send(tag);
            return true;
        }
        if (isHovering(84, 36, 18, 18, mouseX, mouseY)) {
            try {
                File script = new File(uploadDir(), "script.txt");
                if (script.exists()) {
                    CompoundTag tag = new CompoundTag();
                    tag.putString("payload", new String(Files.readAllBytes(script.toPath()), StandardCharsets.UTF_8));
                    send(tag);
                }
            } catch (Throwable ignored) { }
            return true;
        }
        if (isHovering(104, 36, 18, 18, mouseX, mouseY)) {
            try {
                File dir = uploadDir();
                if (!dir.exists()) dir.mkdir();
                File script = new File(dir, "script.txt");
                if (!script.exists()) script.createNewFile();
                script.setExecutable(false);
                Util.getPlatform().openFile(script);
            } catch (Throwable ignored) { }
            return true;
        }
        if (isHovering(124, 36, 18, 18, mouseX, mouseY)) return true;
        if (isHovering(144, 36, 18, 18, mouseX, mouseY)) {
            try {
                File dir = uploadDir();
                if (!dir.exists()) dir.mkdir();
                File doc = new File(dir, "documentation_v1.1.md");
                if (!doc.exists()) {
                    doc.createNewFile();
                    try (PrintWriter printer = new PrintWriter(doc, StandardCharsets.US_ASCII.name())) {
                        for (String line : AutocalDocs.DOCS) printer.println(line);
                    }
                }
                Util.getPlatform().openFile(doc);
            } catch (Throwable ignored) { }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
        String hint = null;
        if (isHovering(8, 36, 18, 18, mouseX, mouseY)) hint = "ON/OFF";
        if (isHovering(28, 36, 18, 18, mouseX, mouseY)) hint = "Ignore Errors";
        if (isHovering(48, 36, 18, 18, mouseX, mouseY)) hint = "Automatic Reboot";
        if (isHovering(84, 36, 18, 18, mouseX, mouseY)) hint = "Upload Program";
        if (isHovering(104, 36, 18, 18, mouseX, mouseY)) hint = "Open Program File";
        if (isHovering(124, 36, 18, 18, mouseX, mouseY)) hint = "Download Program - Currently unsupported!";
        if (isHovering(144, 36, 18, 18, mouseX, mouseY)) hint = "Open Documentation";
        if (hint != null) graphics.renderTooltip(font, Component.literal(hint), mouseX, mouseY);
    }
}
