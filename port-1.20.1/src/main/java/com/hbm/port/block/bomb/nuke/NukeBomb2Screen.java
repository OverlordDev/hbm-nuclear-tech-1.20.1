package com.hbm.port.block.bomb.nuke;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUINukeCustom}, {@code GUINukeFleija}, {@code GUINukeTsar},
 * {@code GUINukePrototype}, {@code GUINukeSolinium}, {@code GUINukeN2} and {@code GUINukeFstbmb} in
 * one screen: the original 176/256 px schematic textures, every component ghost overlay at its
 * original UV and position, the original readiness lamps and the Tsar Bomba info panel.
 *
 * <p>The custom nuke's seven floating stage panels are shown as a vanilla tooltip at the same anchor
 * rectangles; the text is the original literal English from {@code GUINukeCustom.drawScreen}. The
 * balefire timer uses a 1.20.1 {@link EditBox} at the original text-field position; typing sends the
 * encoded menu button, the start button at (142, 35) sends button 0. Documented in
 * {@code merge/bombs2/NOTES.md}.</p>
 */
public class NukeBomb2Screen extends AbstractContainerScreen<NukeBomb2Menu> {
    private static final ResourceLocation UTILITY = new ResourceLocation("hbm", "textures/gui/gui_utility.png");
    private static final ResourceLocation MIKE_SCHEMATIC = new ResourceLocation("hbm",
            "textures/gui/weapon/ivy_mike_schematic.png");

    private final NukeBomb2Kind kind;
    private final ResourceLocation texture;
    private EditBox timerField;

    public NukeBomb2Screen(NukeBomb2Menu menu, Inventory inventory, Component title,
            NukeBomb2Kind kind) {
        super(menu, inventory, title);
        this.kind = kind;
        this.texture = kind.guiTexture();
        this.imageWidth = kind.guiWidth();
        this.imageHeight = kind.guiHeight();
    }

    @Override protected void init() {
        super.init();
        if (this.kind == NukeBomb2Kind.BALEFIRE) {
            this.timerField = new EditBox(this.font, this.leftPos + 94, this.topPos + 40, 29, 12,
                    Component.empty());
            this.timerField.setMaxLength(3);
            this.timerField.setTextColor(0xFF0000);
            this.timerField.setBordered(false);
            this.timerField.setValue(String.valueOf(Math.max(1, this.menu.timer() / 20)));
            this.addRenderableWidget(this.timerField);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title,
                this.imageWidth / 2 - this.font.width(this.title) / 2, this.kind.titleY(), 4210752,
                false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.kind.inventoryX(),
                this.kind.inventoryTitleY(), 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(this.texture, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        switch (this.kind) {
            case CUSTOM -> this.drawCustomOverlays(graphics);
            case FLEIJA -> this.drawFleijaOverlays(graphics);
            case TSAR -> this.drawTsarOverlays(graphics);
            case PROTOTYPE -> { }
            case SOLINIUM -> this.drawSoliniumOverlays(graphics);
            case N2 -> this.drawN2Overlay(graphics);
            case BALEFIRE -> this.drawBalefireOverlays(graphics);
        }
        if (this.kind.hasDesc()) {
            graphics.blit(UTILITY, this.leftPos - 16, this.topPos + 16, 8, 0, 16, 16);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.kind.hasDesc() && this.isHovering(-16, 16, 16, 16, mouseX, mouseY)) {
            this.drawDesc(graphics);
        }
        if (this.kind == NukeBomb2Kind.CUSTOM) this.drawCustomInfo(graphics, mouseX, mouseY);
        if (this.kind == NukeBomb2Kind.BALEFIRE) this.drawTimer(graphics);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.kind == NukeBomb2Kind.BALEFIRE && !this.menu.started()
                && this.isHovering(142, 35, 18, 18, mouseX, mouseY)) {
            this.sendButton(NukeBomb2Menu.BUTTON_START);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.timerField != null && this.timerField.isFocused()
                && this.timerField.keyPressed(keyCode, scanCode, modifiers)) {
            this.applyTimer();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean charTyped(char codePoint, int modifiers) {
        if (this.timerField != null && this.timerField.isFocused()
                && this.timerField.charTyped(codePoint, modifiers)) {
            this.applyTimer();
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void applyTimer() {
        String text = this.timerField.getValue();
        if (text.isEmpty()) return;
        try {
            int seconds = Math.max(1, Math.min(999, Integer.parseInt(text)));
            this.sendButton(NukeBomb2Menu.BUTTON_TIMER_BASE + seconds);
        } catch (NumberFormatException ignored) {
            // The original only sent the packet when the field held a number.
        }
    }

    private void sendButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    /** {@code GUINukeCustom} background overlays: highest stage plus the salted marker. */
    private void drawCustomOverlays(GuiGraphics graphics) {
        if (this.menu.customEuph() > 0F) {
            graphics.blit(this.texture, this.leftPos + 142, this.topPos + 89, 176, 108, 18, 18);
        } else if (this.menu.customSchrab() > 0F) {
            graphics.blit(this.texture, this.leftPos + 106, this.topPos + 89, 176, 90, 18, 18);
        } else if (this.menu.customAmat() > 0F) {
            graphics.blit(this.texture, this.leftPos + 70, this.topPos + 89, 176, 54, 18, 18);
        } else if (this.menu.customHydro() > 0F) {
            graphics.blit(this.texture, this.leftPos + 52, this.topPos + 89, 176, 36, 18, 18);
        } else if (this.menu.customNuke() > 0F) {
            graphics.blit(this.texture, this.leftPos + 34, this.topPos + 89, 176, 18, 18, 18);
        } else if (this.menu.customTnt() > 0F) {
            graphics.blit(this.texture, this.leftPos + 16, this.topPos + 89, 176, 0, 18, 18);
        }
        if (this.menu.customDirty() > 0F && this.menu.customNuke() > 0F
                && this.menu.customAmat() == 0F && this.menu.customSchrab() == 0F
                && this.menu.customEuph() == 0F) {
            graphics.blit(this.texture, this.leftPos + 88, this.topPos + 89, 176, 72, 18, 18);
        }
    }

    /** {@code GUINukeCustom.drawScreen}: the seven original stage panels. */
    private void drawCustomInfo(GuiGraphics graphics, int mouseX, int mouseY) {
        int[][] anchors = {{16, 89}, {34, 89}, {52, 89}, {70, 89}, {88, 89}, {106, 89}, {142, 89}};
        for (int i = 0; i < anchors.length; i++) {
            if (!this.isHovering(anchors[i][0], anchors[i][1], 18, 18, mouseX, mouseY)) continue;
            graphics.renderComponentTooltip(this.font, this.customInfo(i), mouseX, mouseY);
            return;
        }
    }

    private List<Component> customInfo(int index) {
        List<Component> lines = new ArrayList<>();
        switch (index) {
            case 0 -> {
                lines.add(Component.literal("Conventional Explosives (Level " + fmt(this.menu.customTnt()) + "/"
                        + (int) Math.min(this.menu.customTnt(), NukeCustomNuke.MAX_TNT) + ")"));
                lines.add(Component.literal("Caps at " + NukeCustomNuke.MAX_TNT));
                lines.add(Component.literal("N\u00b2-like above level 75"));
                lines.add(Component.literal("\"Goes boom\""));
            }
            case 1 -> {
                lines.add(Component.literal("Nuclear (Level " + fmt(this.menu.customNuke()) + "/"
                        + nukeAdj() + ")"));
                lines.add(Component.literal("Requires TNT level 16"));
                lines.add(Component.literal("Caps at " + NukeCustomNuke.MAX_NUKE));
                lines.add(Component.literal("Has fallout"));
                lines.add(Component.literal("\"Now I am become death, destroyer of worlds.\""));
            }
            case 2 -> {
                lines.add(Component.literal("Thermonuclear (Level " + fmt(this.menu.customHydro()) + "/"
                        + hydroAdj() + ")"));
                lines.add(Component.literal("Requires nuclear level 100"));
                lines.add(Component.literal("Caps at " + NukeCustomNuke.MAX_HYDRO));
                lines.add(Component.literal("Reduces added fallout by salted stage by 75%"));
                lines.add(Component.literal("\"And for my next trick, I'll make"));
                lines.add(Component.literal("the island of Elugelab disappear!\""));
            }
            case 3 -> {
                lines.add(Component.literal("Antimatter (Level " + fmt(this.menu.customAmat()) + "/"
                        + amatAdj() + ")"));
                lines.add(Component.literal("Requires nuclear level 50"));
                lines.add(Component.literal("Caps at " + NukeCustomNuke.MAX_AMAT));
                lines.add(Component.literal("\"Antimatter, Balefire, whatever.\""));
            }
            case 4 -> {
                lines.add(Component.literal("Salted (Level " + fmt(this.menu.customDirty()) + "/"
                        + (int) Math.min(this.menu.customDirty(), NukeCustomNuke.MAX_DIRTY) + ")"));
                lines.add(Component.literal("Extends fallout of nuclear and"));
                lines.add(Component.literal("thermonuclear stages"));
                lines.add(Component.literal("Caps at 100"));
                lines.add(Component.literal("\"Not to be confused with tablesalt.\""));
            }
            case 5 -> {
                lines.add(Component.literal("Schrabidium (Level " + fmt(this.menu.customSchrab()) + "/"
                        + schrabAdj() + ")"));
                lines.add(Component.literal("Requires nuclear level 50"));
                lines.add(Component.literal("Caps at " + NukeCustomNuke.MAX_SCHRAB));
                lines.add(Component.literal("\"For the hundredth time,"));
                lines.add(Component.literal("you can't bypass these caps!\""));
            }
            default -> {
                lines.add(Component.literal("Ice cream (Level unknown)"));
                lines.add(Component.literal("\"Probably not ice cream but the label came off.\""));
            }
        }
        return lines;
    }

    private static String fmt(float value) {
        return value == (int) value ? Integer.toString((int) value) : Float.toString(value);
    }

    private int nukeAdj() {
        float tnt = this.menu.customTnt();
        float nuke = this.menu.customNuke();
        return nuke == 0F ? 0 : (int) Math.min(nuke + tnt / 2F, NukeCustomNuke.MAX_NUKE);
    }

    private int hydroAdj() {
        float tnt = this.menu.customTnt();
        float nuke = this.menu.customNuke();
        float hydro = this.menu.customHydro();
        return hydro == 0F ? 0
                : (int) Math.min(hydro + nuke / 2F + tnt / 4F, NukeCustomNuke.MAX_HYDRO);
    }

    private int amatAdj() {
        float tnt = this.menu.customTnt();
        float nuke = this.menu.customNuke();
        float hydro = this.menu.customHydro();
        float amat = this.menu.customAmat();
        return amat == 0F ? 0 : (int) Math.min(amat + hydro / 2F + nuke / 4F + tnt / 8F,
                NukeCustomNuke.MAX_AMAT);
    }

    private int schrabAdj() {
        float tnt = this.menu.customTnt();
        float nuke = this.menu.customNuke();
        float hydro = this.menu.customHydro();
        float amat = this.menu.customAmat();
        float schrab = this.menu.customSchrab();
        return schrab == 0F ? 0 : (int) Math.min(
                schrab + amat / 2F + hydro / 4F + nuke / 8F + tnt / 16F, NukeCustomNuke.MAX_SCHRAB);
    }

    /** {@code GUINukeFleija} overlays. */
    private void drawFleijaOverlays(GuiGraphics graphics) {
        if (this.menu.hasItem(0, NukeBomb2Registration.FLEIJA_IGNITER.get()))
            graphics.blit(this.texture, this.leftPos + 7, this.topPos + 88, 176, 0, 30, 20);
        if (this.menu.hasItem(1, NukeBomb2Registration.FLEIJA_IGNITER.get()))
            graphics.blit(this.texture, this.leftPos + 139, this.topPos + 88, 206, 0, 30, 20);
        if (this.menu.hasItem(2, NukeBomb2Registration.FLEIJA_PROPELLANT.get()))
            graphics.blit(this.texture, this.leftPos + 57, this.topPos + 77, 176, 62, 18, 14);
        if (this.menu.hasItem(3, NukeBomb2Registration.FLEIJA_PROPELLANT.get()))
            graphics.blit(this.texture, this.leftPos + 57, this.topPos + 91, 176, 76, 18, 14);
        if (this.menu.hasItem(4, NukeBomb2Registration.FLEIJA_PROPELLANT.get()))
            graphics.blit(this.texture, this.leftPos + 57, this.topPos + 105, 176, 90, 18, 14);
        int[][] cores = {{85, 77, 176, 20, 18, 15}, {103, 77, 194, 20, 18, 15},
                {85, 92, 176, 35, 18, 12}, {103, 92, 194, 35, 18, 12},
                {85, 104, 176, 47, 18, 15}, {103, 104, 194, 47, 18, 15}};
        for (int i = 0; i < cores.length; i++) {
            if (!this.menu.hasItem(5 + i, NukeBomb2Registration.FLEIJA_CORE.get())) continue;
            graphics.blit(this.texture, this.leftPos + cores[i][0], this.topPos + cores[i][1],
                    cores[i][2], cores[i][3], cores[i][4], cores[i][5]);
        }
    }

    /** {@code GUINukeTsar}: the Tsar texture plus the Ivy Mike lamp, lenses and core. */
    private void drawTsarOverlays(GuiGraphics graphics) {
        if (this.menu.filled()) {
            graphics.blit(MIKE_SCHEMATIC, this.leftPos + 18, this.topPos + 50, 176, 18, 16, 16);
        } else if (this.menu.ready()) {
            graphics.blit(MIKE_SCHEMATIC, this.leftPos + 18, this.topPos + 50, 176, 0, 16, 16);
        }
        for (int i = 0; i < 4; i++) {
            if (!this.menu.hasItem(i, NukeBombRegistration.EXPLOSIVE_LENSES.get())) continue;
            switch (i) {
                case 0 -> graphics.blit(MIKE_SCHEMATIC, this.leftPos + 40, this.topPos + 36, 209, 1, 23, 23);
                case 1 -> graphics.blit(MIKE_SCHEMATIC, this.leftPos + 40, this.topPos + 59, 209, 24, 23, 23);
                case 2 -> graphics.blit(MIKE_SCHEMATIC, this.leftPos + 63, this.topPos + 36, 232, 1, 23, 23);
                default -> graphics.blit(MIKE_SCHEMATIC, this.leftPos + 63, this.topPos + 59, 232, 24, 23, 23);
            }
        }
        if (this.menu.hasItem(5, NukeBomb2Registration.TSAR_CORE.get())) {
            graphics.blit(MIKE_SCHEMATIC, this.leftPos + 91, this.topPos + 41, 176, 220, 80, 36);
        }
    }

    /** {@code GUINukeSolinium} overlays. */
    private void drawSoliniumOverlays(GuiGraphics graphics) {
        int[][] parts = {{0, 24, 84, 0, 222, 22, 14}, {1, 46, 84, 22, 222, 18, 14},
                {2, 76, 84, 52, 222, 18, 14}, {3, 94, 84, 70, 222, 22, 14},
                {4, 64, 84, 40, 222, 12, 28}, {5, 24, 98, 0, 236, 22, 14},
                {6, 46, 98, 22, 236, 18, 14}, {7, 76, 98, 52, 236, 18, 14},
                {8, 94, 98, 70, 236, 22, 14}};
        for (int[] part : parts) {
            boolean present = switch (part[0]) {
                case 4 -> this.menu.hasItem(4, NukeBomb2Registration.SOLINIUM_CORE.get());
                case 0, 3, 5, 8 -> this.menu.hasItem(part[0],
                        NukeBomb2Registration.SOLINIUM_IGNITER.get());
                default -> this.menu.hasItem(part[0],
                        NukeBomb2Registration.SOLINIUM_PROPELLANT.get());
            };
            if (present) {
                graphics.blit(this.texture, this.leftPos + part[1], this.topPos + part[2], part[3],
                        part[4], part[5], part[6]);
            }
        }
        if (this.menu.ready()) {
            graphics.blit(this.texture, this.leftPos + 134, this.topPos + 90, 176, 0, 16, 16);
        }
    }

    /** {@code GUINukeN2}: the charge bar grows upwards by six pixels per inserted charge. */
    private void drawN2Overlay(GuiGraphics graphics) {
        int count = 0;
        for (int i = 0; i < 12; i++) {
            if (this.menu.hasItem(i, NukeBomb2Registration.N2_CHARGE.get())) count++;
        }
        if (count > 0) {
            graphics.blit(this.texture, this.leftPos + 35, this.topPos + 120 - 6 * count, 176, 0,
                    34, 6 * count);
        }
    }

    /** {@code GUINukeFstbmb}: egg, battery, start button and the countdown readout. */
    private void drawBalefireOverlays(GuiGraphics graphics) {
        if (this.menu.hasItem(0, NukeBomb2Registration.EGG_BALEFIRE.get())) {
            graphics.blit(this.texture, this.leftPos + 19, this.topPos + 90, 176, 0, 30, 16);
        }
        int battery = this.battery();
        if (battery == 1) {
            graphics.blit(this.texture, this.leftPos + 88, this.topPos + 93, 176, 16, 18, 10);
        } else if (battery == 2) {
            graphics.blit(this.texture, this.leftPos + 88, this.topPos + 93, 194, 16, 18, 10);
        }
        if (this.menu.started()) {
            graphics.blit(this.texture, this.leftPos + 142, this.topPos + 35, 176, 26, 18, 18);
        }
    }

    private int battery() {
        if (this.menu.hasItem(1, NukeBomb2Registration.BATTERY_SPARK.get())) return 1;
        if (this.menu.hasItem(1, NukeBomb2Registration.BATTERY_TRIXITE.get())) return 2;
        return 0;
    }

    private void drawTimer(GuiGraphics graphics) {
        if (this.battery() == 0) return;
        int timer = this.menu.timer();
        String minutes = String.format("%02d", timer / 1200);
        String seconds = String.format("%02d", (timer / 20) % 60);
        String text = minutes + ":" + seconds;
        graphics.pose().pushPose();
        graphics.pose().scale(0.75F, 0.75F, 0.75F);
        graphics.drawString(this.font, text,
                (int) ((69 - this.font.width(text) / 2) / 0.75F), (int) (95.5F / 0.75F), 0xFF0000,
                false);
        graphics.pose().popPose();
    }

    /** {@code drawCustomInfoStat} of the original: the requirement list at the info panel anchor. */
    private void drawDesc(GuiGraphics graphics) {
        String[] lines = Component.translatable(this.kind.descKey()).getString().split("\\$");
        int width = 0;
        for (String line : lines) width = Math.max(width, this.font.width(line));
        int x = this.leftPos - 8;
        int y = this.topPos + 32;
        graphics.fill(x - 4, y - 4, x + width + 4, y + lines.length * 10 + 2, 0xF0100010);
        graphics.fill(x - 4, y - 4, x + width + 4, y - 3, 0x505000FF);
        graphics.fill(x - 4, y + lines.length * 10 + 1, x + width + 4, y + lines.length * 10 + 2,
                0x505000FF);
        for (int i = 0; i < lines.length; i++) {
            graphics.drawString(this.font, lines[i], x, y + i * 10, 0xFFFFFF, true);
        }
    }
}
