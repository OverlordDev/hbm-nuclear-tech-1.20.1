package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineRadarNT}: 216 x 234
 * {@code textures/gui/machine/gui_radar_nt.png}, the 200 x 200 map at (8, 17), the power bar at
 * (8, 221) 200 x 16 and the eight side buttons at (-10, 88 + 10i) 8 x 8.
 *
 * <p>The map is drawn from the synced 40,000 byte height map with the original colour formula
 * {@code ((height - 50) * 255 / 78) << 8}; blips use the original projection
 * {@code (pos - radar) / (range * 2 + 1) * 192}. The buttons send menu button ids 0..7 instead of
 * the 1.7.10 {@code NBTControlPacket}. Hovering the map still shows the block coordinates.</p>
 */
public class RadarViewScreen extends AbstractContainerScreen<RadarViewMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_radar_nt.png");
    private static final int MAP_LEFT = 8;
    private static final int MAP_TOP = 17;
    private static final int MAP_SIZE = 200;
    private static final int CENTRE_X = 108;
    private static final int CENTRE_Y = 117;
    private static final String[] BUTTONS = {
            "radar.detectMissiles", "radar.detectShells", "radar.detectPlayers", "radar.smartMode",
            "radar.redMode", "radar.showMap", "radar.toggleGui", "radar.clearMap"
    };

    public RadarViewScreen(RadarViewMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 216;
        this.imageHeight = 234;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) { }

    @Override protected void init() {
        super.init();
        if (this.menu.radarPos() != null) SatelliteNetwork.sendToServer(new RadarRequestMessage(this.menu.radarPos()));
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.showMap()) {
            byte[] map = this.menu.map();
            for (int i = 0; i < map.length; i++) {
                int height = map[i];
                if (height <= 0) continue;
                int colour = ((height - 50) * 255 / 78) << 8;
                int x = this.leftPos + MAP_LEFT + i % MAP_SIZE;
                int y = this.topPos + MAP_TOP + i / MAP_SIZE;
                graphics.fill(x, y, x + 1, y + 1, 0xFF000000 | colour);
            }
        }

        int bar = (int) (this.menu.power() * 200L / this.menu.maxPower());
        if (bar > 0) graphics.blit(TEXTURE, this.leftPos + 8, this.topPos + 221, 0, 234, bar, 16);

        for (int i = 0; i < BUTTONS.length; i++) {
            boolean on = switch (i) {
                case 0 -> this.menu.scanMissiles();
                case 1 -> this.menu.scanShells();
                case 2 -> this.menu.scanPlayers();
                case 3 -> this.menu.smartMode();
                case 4 -> this.menu.redMode();
                case 5 -> this.menu.showMap();
                default -> false;
            };
            if (on) graphics.fill(this.leftPos - 10, this.topPos + 88 + i * 10, this.leftPos - 2, this.topPos + 96 + i * 10, 0xFF00FF00);
            else graphics.fill(this.leftPos - 10, this.topPos + 88 + i * 10, this.leftPos - 2, this.topPos + 96 + i * 10, 0xFF303030);
        }

        BlockPos radar = this.menu.radarPos();
        if (radar == null) return;
        int range = Math.max(1, this.menu.range());
        for (RadarEntry entry : this.menu.entries()) {
            double x = (entry.posX - radar.getX()) / (range * 2D + 1D) * 192D;
            double z = (entry.posZ - radar.getZ()) / (range * 2D + 1D) * 192D;
            int colour = 0xFF000000 | blipColour(entry.blipLevel);
            graphics.fill(this.leftPos + CENTRE_X + (int) x - 2, this.topPos + CENTRE_Y + (int) z - 2,
                    this.leftPos + CENTRE_X + (int) x + 2, this.topPos + CENTRE_Y + (int) z + 2, colour);
        }
    }

    private static int blipColour(int level) {
        return switch (level) {
            case 0 -> 0x00FF00;
            case 1 -> 0x00AA00;
            case 2 -> 0xFFFF00;
            case 3 -> 0xFF8800;
            case 4 -> 0xFF0000;
            case RadarEntry.PLAYER -> 0x00FFFF;
            default -> 0xAA00FF;
        };
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            for (int i = 0; i < BUTTONS.length; i++) {
                if (this.isHovering(-10, 88 + i * 10, 8, 8, mouseX, mouseY)) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        for (int i = 0; i < BUTTONS.length; i++) {
            if (this.isHovering(-10, 88 + i * 10, 8, 8, mouseX, mouseY)) {
                graphics.renderComponentTooltip(this.font, List.of(Component.translatable(BUTTONS[i])), mouseX, mouseY);
                this.renderTooltip(graphics, mouseX, mouseY);
                return;
            }
        }

        if (this.isHovering(8, 221, 200, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + "HE")), mouseX, mouseY);
        } else if (this.isHovering(MAP_LEFT, MAP_TOP, MAP_SIZE, MAP_SIZE, mouseX, mouseY) && this.menu.radarPos() != null) {
            List<Component> lines = new ArrayList<>();
            BlockPos radar = this.menu.radarPos();
            int range = this.menu.range();
            int targetX = (int) ((mouseX - this.leftPos - CENTRE_X) * (range * 2D + 1D) / 192D + radar.getX());
            int targetZ = (int) ((mouseY - this.topPos - CENTRE_Y) * (range * 2D + 1D) / 192D + radar.getZ());
            lines.add(Component.literal(targetX + " / " + targetZ));
            for (RadarEntry entry : this.menu.entries()) {
                int blipX = this.leftPos + CENTRE_X + (int) ((entry.posX - radar.getX()) / (range * 2D + 1D) * 192D);
                int blipY = this.topPos + CENTRE_Y + (int) ((entry.posZ - radar.getZ()) / (range * 2D + 1D) * 192D);
                if (Math.abs(mouseX - blipX) <= 4 && Math.abs(mouseY - blipY) <= 4) {
                    lines.add(Component.translatable(entry.unlocalizedName));
                    lines.add(Component.literal(entry.posX + " / " + entry.posZ));
                    lines.add(Component.literal("Alt.: " + entry.posY));
                    break;
                }
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
