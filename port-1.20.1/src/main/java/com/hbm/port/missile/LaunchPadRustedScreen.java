package com.hbm.port.missile;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUILaunchPadRusted} without its GUI texture: the 176 x 236 panel, the four slots,
 * the two "code/key inserted" lamps, the eight launch-code digits and the "release missile"
 * hotspot are drawn directly.
 *
 * <p>The digits are the original ones: {@code new Random(x * 131_071 + z).nextInt(100_000_000)},
 * shown only when both components are inserted and a missile is locked. The hotspot at 26/36 sends
 * {@link PadReleaseMessage}, the replacement of the original {@code NBTControlPacket} release.</p>
 */
public class LaunchPadRustedScreen extends AbstractContainerScreen<LaunchPadRustedMenu> {
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_DARK = 0xFF8B8B8B;
    private static final int SLOT = 0xFF373737;

    public LaunchPadRustedScreen(LaunchPadRustedMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 236;
        this.inventoryLabelY = 142;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, PANEL);
        graphics.fill(this.leftPos + 4, this.topPos + 4, this.leftPos + this.imageWidth - 4, this.topPos + 136, PANEL_DARK);
        for (int[] slot : SLOT_POSITIONS) {
            graphics.fill(this.leftPos + slot[0] - 1, this.topPos + slot[1] - 1,
                    this.leftPos + slot[0] + 17, this.topPos + slot[1] + 17, SLOT);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int x = 8 + col * 18, y = 154 + row * 18;
                graphics.fill(this.leftPos + x - 1, this.topPos + y - 1,
                        this.leftPos + x + 17, this.topPos + y + 17, SLOT);
            }
        }
        for (int col = 0; col < 9; col++) {
            int x = 8 + col * 18, y = 212;
            graphics.fill(this.leftPos + x - 1, this.topPos + y - 1,
                    this.leftPos + x + 17, this.topPos + y + 17, SLOT);
        }

        boolean hasCode = this.menu.hasCode();
        boolean hasKey = this.menu.hasKey();
        if (hasCode) graphics.fill(this.leftPos + 121, this.topPos + 32, this.leftPos + 127, this.topPos + 40, 0xFF00C000);
        if (hasKey) graphics.fill(this.leftPos + 139, this.topPos + 32, this.leftPos + 145, this.topPos + 40, 0xFF00C000);
        if (this.menu.missileLoaded()) {
            graphics.fill(this.leftPos + 26, this.topPos + 36, this.leftPos + 42, this.topPos + 52,
                    hasCode && hasKey ? 0xFFC08000 : 0xFF804000);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component title = this.title;
        graphics.drawString(this.font, title, this.imageWidth / 2 - this.font.width(title) / 2, 5, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        if (!this.menu.missileLoaded()) return;

        graphics.drawString(this.font, Component.translatable("gui.hbm.missile.rusted.locked"), 34, 38, 0x804000, false);
        if (!this.menu.hasCode() || !this.menu.hasKey()) return;
        graphics.drawString(this.font, Component.literal(String.format("%08d", launchCode(this.menu))), 104, 85, 0x404040, false);
    }

    /** The original GUI's deterministic eight digit code: {@code Random(x * 131_071 + z)}. */
    public static int launchCode(LaunchPadRustedMenu menu) {
        if (!(menu.padContainer() instanceof LaunchPadRustedEntity pad)) return 0;
        Random random = new Random(pad.getBlockPos().getX() * 131_071L + pad.getBlockPos().getZ());
        return random.nextInt(100_000_000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.menu.missileLoaded() && isOverHotspot(mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.translatable("gui.hbm.missile.rusted.release"), mouseX, mouseY);
        }
    }

    private boolean isOverHotspot(double mouseX, double mouseY) {
        int x = (int) mouseX - this.leftPos, y = (int) mouseY - this.topPos;
        return x >= 26 && x < 42 && y >= 36 && y < 52;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isOverHotspot(mouseX, mouseY) && this.menu.missileLoaded()) {
            MissileNetwork.sendToServer(new PadReleaseMessage());
            this.playClickSound();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void playClickSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
        }
    }

    private static final int[][] SLOT_POSITIONS = {{26, 72}, {116, 45}, {134, 45}, {26, 99}};
}
