package com.hbm.port.block.legacy3;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.machine.satellite.SatelliteRegistry;
import com.hbm.port.machine.satellite.SatelliteType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Port of {@code GUITrackingRadar}: 256 x 240, original texture regions and mode buttons. */
public class TrackingRadarScreen extends AbstractContainerScreen<TrackingRadarMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/gui/machine/gui_tracking_radar.png");

    protected int scrollIndex;
    protected int scrollBounds = 1;
    protected boolean wasClicking;
    protected boolean draggingScroll;
    protected boolean wasMouseInGui;

    public TrackingRadarScreen(TrackingRadarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 240;
    }

    private TrackingRadarEntity radar() { return this.menu.radar; }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        TrackingRadarEntity radar = this.radar();
        if (radar == null) return;
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, 256, 132);
        graphics.blit(TEXTURE, this.leftPos + 40, this.topPos + 140, 40, 140, 176, 100);

        if (radar.mode == 0) {
            graphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 17, 232, 155, 18, 9);
            graphics.blit(TEXTURE, this.leftPos + 19, this.topPos + 56, 9, 140, 9, 24);
            if (radar.progress > 0D) {
                int p = (int) Math.ceil(radar.progress * 168D);
                graphics.blit(TEXTURE, this.leftPos + 44, this.topPos + 117, 0, 240, p, 9);
            }
            if (radar.lastSecondaryTimer > 0) {
                graphics.setColor(1F, 1F, 0F, 1F);
                graphics.blit(TEXTURE, this.leftPos + 10, this.topPos + 81, 0, 165, 14, 35);
                graphics.setColor(1F, 1F, 1F, 1F);
            }
            if (radar.lastTertiaryTimer > 0) {
                graphics.setColor(1F, 1F, 0F, 1F);
                graphics.blit(TEXTURE, this.leftPos + 26, this.topPos + 81, 16, 165, 11, 35);
                graphics.setColor(1F, 1F, 1F, 1F);
            }
        } else if (radar.mode == 1) {
            graphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 26, 232, 164, 18, 9);
            graphics.blit(TEXTURE, this.leftPos + 10, this.topPos + 81, 0, 165, 14, 35);
        } else if (radar.mode == 2) {
            graphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 35, 232, 173, 18, 9);
            graphics.blit(TEXTURE, this.leftPos + 26, this.topPos + 81, 16, 165, 11, 35);
        }
        graphics.blit(TEXTURE, this.leftPos + 200, this.topPos + getScrollBarYPos(),
                this.draggingScroll ? 244 : 232, 140, 12, 15);
        int j = (int) (radar.power * 88L / TrackingRadarEntity.MAX_POWER);
        if (j > 0) graphics.blit(TEXTURE, this.leftPos + 232, this.topPos + 106 - j, 216, 228 - j, 16, j);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        TrackingRadarEntity radar = this.radar();
        if (radar == null) return;
        Component name = this.title;
        graphics.drawString(this.font, name, 110 - this.font.width(name) / 2, 6, 0xffffff, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 48, this.imageHeight - 96 + 2, 4210752, false);
        if (radar.mode < 0) {
            graphics.drawString(this.font, "No mode selected", 48, 22, 0x00ff00, false);
        } else if (radar.mode == 0) {
            if (radar.knownSats.isEmpty()) {
                graphics.drawString(this.font, "No known satellites", 48, 22, 0x00ff00, false);
            } else {
                for (int k = 0; k < 7; k++) {
                    int index = k + this.scrollIndex;
                    if (index >= radar.knownSats.size()) break;
                    int[] sat = radar.knownSats.get(index);
                    graphics.drawString(this.font, sat[1] + "-" + sat[2] + "-" + sat[3], 58, 22 + k * 12, 0x00ff00, false);
                    ItemStack icon = iconStack(sat[0]);
                    if (!icon.isEmpty()) {
                        graphics.pose().pushPose();
                        graphics.pose().scale(0.5F, 0.5F, 1F);
                        graphics.renderItem(icon, 48 * 2, (22 + k * 12) * 2);
                        graphics.pose().popPose();
                    }
                }
            }
        } else if (radar.mode == 1) {
            graphics.drawString(this.font, "Secondary tracking radar", 48, 22, 0x00ff00, false);
        } else if (radar.mode == 2) {
            graphics.drawString(this.font, "Tertiary tracking radar", 48, 22, 0x00ff00, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int j = 0; j < 3; j++) {
                if (this.inButton(mouseX, mouseY, 7, 17 + 9 * j, 18, 9)) {
                    if (this.radar() != null) Legacy3Network.sendControl(this.radar().getBlockPos(), j);
                    return true;
                }
            }
            if (this.inButton(mouseX, mouseY, 200, 18, 34, 88)) {
                this.draggingScroll = true;
                this.dragScroll(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.draggingScroll) {
            this.dragScroll(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.draggingScroll = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.wasMouseInGui && delta != 0 && this.radar() != null) {
            this.setScroll(this.scrollIndex - (delta > 0 ? 1 : -1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        TrackingRadarEntity radar = this.radar();
        if (radar != null) {
            this.scrollBounds = Math.max(0, radar.knownSats.size() - 7);
            if (this.scrollIndex < 0) this.scrollIndex = 0;
            if (this.scrollIndex > this.scrollBounds) this.scrollIndex = this.scrollBounds;
        }
        this.wasMouseInGui = this.inButton(mouseX, mouseY, 0, 0, this.imageWidth, this.imageHeight);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (radar != null && this.inButton(mouseX, mouseY, 232, 18, 16, 88)) {
            graphics.renderTooltip(this.font, Component.literal("Power: " + radar.power + "/" + TrackingRadarEntity.MAX_POWER),
                    mouseX, mouseY);
        }
    }

    /** Icon for a synced satellite registry id, using the ported satellite items. */
    private static ItemStack iconStack(int id) {
        for (SatelliteType type : SatelliteType.values()) {
            if (SatelliteRegistry.idOf(type) == id) {
                Item item = SatelliteRegistration.satellite(type);
                if (item != null) return new ItemStack(item);
            }
        }
        return id == 8 ? new ItemStack(SatelliteRegistration.SAT_GERALD.get()) : ItemStack.EMPTY;
    }

    private void dragScroll(double mouseY) {
        int range = 74;
        int sY = Mth.clamp((int) (mouseY - this.topPos - 24), 0, 92);
        double scrollFrac = (double) sY / (double) range;
        this.setScroll((int) Math.round(this.scrollBounds * scrollFrac));
    }

    private boolean inButton(double mouseX, double mouseY, int x, int y, int w, int h) {
        double localX = mouseX - this.leftPos;
        double localY = mouseY - this.topPos;
        return localX >= x && localX < x + w && localY >= y && localY < y + h;
    }

    public void setScroll(int scroll) {
        this.scrollIndex = Mth.clamp(scroll, 0, this.scrollBounds);
    }

    public int getScrollBarYPos() {
        int scrollArea = 88 - 15;
        double scrollProgress = (double) this.scrollIndex / (double) (this.scrollBounds < 1 ? 1 : this.scrollBounds);
        if (scrollProgress > 1D) scrollProgress = 1D;
        return 18 + (int) (scrollProgress * scrollArea);
    }
}
