package com.hbm.port.block.utility;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import com.hbm.port.client.gui.UpgradePanelSpec;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class UtilityScreen extends AbstractContainerScreen<UtilityMenu> {
    private final ResourceLocation texture;
    private boolean draggingRate;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(UtilityRegistration.MENU.get(), UtilityScreen::new));
    }
    UtilityScreen(UtilityMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        texture = new ResourceLocation("hbm", "textures/gui/" + menu.texture + ".png");
        imageWidth = menu.width;
        imageHeight = menu.height;
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        boolean well = menu.tile instanceof DerrickEntity;
        g.drawString(font, title, (well ? 126 : 88) - font.width(title) / 2, well ? 10 : 6, 4210752, false);
        g.drawString(font, playerInventoryTitle, well ? 12 : 8, imageHeight - (menu.height == 189 ? 91 : 94), 4210752, false);
    }
    @Override protected void renderBg(GuiGraphics g, float tick, int x, int y) {
        int l = leftPos, t = topPos;
        g.blit(texture, l, t, 0, 0, imageWidth, imageHeight);
        if (menu.tile.capacity > 0) {
            int h = menu.read(0) * 88 / menu.tile.capacity;
            g.blit(texture, l + 97, t + 105 - h, 176, 88 - h, 16, h);
            if (menu.read(1) != 0) g.blit(texture, l + 80, t + 72, 192, 0, 14, 14);
        } else if (menu.tile instanceof DerrickEntity) {
            int h = menu.read(0) * 34 / 100000, k = menu.read(3);
            g.blit(texture, l + 8, t + 56 - h, 184, 34 - h, 16, h);
            if (k != 0) g.blit(texture, l + 50, t + 19, 184 + (k - 1) * 14, 34, 14, 14);
            g.blit(texture, l + 48, t + 44, 200, 0, 18, 34);
            gauge(g, l + 76, t + 74, menu.read(1), 64000, HbmFluids.OIL);
            gauge(g, l + 112, t + 74, menu.read(2), 64000, HbmFluids.GAS);
            UpgradePanelSpec.Panel panel = UpgradePanelSpec.OIL_WELL;
            GuiInfoPanels.draw(g, l + panel.iconX(), t + panel.iconY(), panel.type());
        } else if (menu.tile instanceof HeaterEntity.Burner) {
            int mult = Math.max(1, menu.read(4)), h = Math.min(52, menu.read(0) * 52 / (500000 * mult));
            HbmFluid type = HbmFluids.fromId(menu.read(2));
            g.blit(texture, l + 116, t + 69 - h, 194, 52 - h, 16, h);
            g.blit(texture, l + 71 + Math.max(0, menu.read(3) - 1) * 32 / (10 * mult - 1), t + 23, 210, 14, 4, 8);
            if (menu.read(5) != 0) {
                g.blit(texture, l + 70, t + 54, 210, 0, 35, 14);
                if (menu.read(1) > 0 && type.hasTrait(FT_Flammable.class)) g.blit(texture, l + 79, t + 34, 176, 0, 18, 18);
            }
            gauge(g, l + 44, t + 69, menu.read(1), 16000, type);
        }
    }
    private void gauge(GuiGraphics g, int x, int bottom, int fill, int max, HbmFluid type) {
        FluidGuiRenderer.drawVerticalTank(g, type, fill, max, x, bottom - 52, 16, 52);
    }
    @Override public void render(GuiGraphics g, int x, int y, float tick) {
        renderBackground(g);
        super.render(g, x, y, tick);
        String tip = null;
        boolean derrickPanel = false;
        if (menu.tile.capacity > 0) {
            if (isHovering(96, 16, 18, 90, x, y)) tip = menu.read(0) + " / " + menu.tile.capacity;
            if (isHovering(62, 72, 14, 14, x, y)) tip = "Click: Provide one, Shift-click: Provide stack";
            if (isHovering(80, 72, 14, 14, x, y)) tip = "Toggle output";
        } else if (menu.tile instanceof DerrickEntity) {
            UpgradePanelSpec.Panel panel = UpgradePanelSpec.OIL_WELL;
            if (isHovering(panel.iconX(), panel.iconY(), panel.size(), panel.size(), x, y)) derrickPanel = true;
            else if (isHovering(8, 22, 16, 34, x, y)) tip = menu.read(0) + " / 100000 HE";
            else if (isHovering(76, 22, 16, 52, x, y)) tip = "OIL " + menu.read(1) + " / 64000 mB";
            else if (isHovering(112, 22, 16, 52, x, y)) tip = "GAS " + menu.read(2) + " / 64000 mB";
        } else if (menu.tile instanceof HeaterEntity.Burner) {
            HbmFluid type = HbmFluids.fromId(menu.read(2));
            if (isHovering(116, 17, 16, 52, x, y)) tip = menu.read(0) + " / " + 500000 * menu.read(4) + " TU";
            if (isHovering(44, 17, 16, 52, x, y)) tip = type.getName() + " " + menu.read(1) + " / 16000 mB";
            if (isHovering(70, 54, 35, 15, x, y)) tip = "Ignition";
            if (isHovering(79, 34, 18, 18, x, y) && type.hasTrait(FT_Flammable.class)) {
                tip = type.getTrait(FT_Flammable.class).getHeatEnergy() * menu.read(3) / 1000 + " TU/t";
            }
            if (draggingRate || isHovering(70, 23, 36, 8, x, y)) tip = menu.read(3) + " mB/t";
        }
        if (derrickPanel) g.renderComponentTooltip(font, UpgradePanelSpec.OIL_WELL.lines(), x, y);
        else if (tip != null) g.renderTooltip(font, Component.literal(tip), x, y);
        renderTooltip(g, x, y);
    }
    private boolean send(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        return true;
    }
    private boolean rate(double x) {
        int max = 10 * Math.max(1, menu.read(4));
        return send(Mth.clamp((int) (x - leftPos - 70) * max / 32, 1, max));
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (menu.tile.capacity > 0) {
            if (isHovering(62, 72, 14, 14, x, y)) return send(hasShiftDown() ? 2 : 1);
            if (isHovering(80, 72, 14, 14, x, y)) return send(0);
        } else if (menu.tile instanceof HeaterEntity.Burner) {
            if (isHovering(80, 54, 16, 14, x, y)) return send(0);
            if (isHovering(70, 23, 36, 8, x, y)) {
                draggingRate = true;
                return rate(x);
            }
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return draggingRate ? rate(x) : super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        draggingRate = false;
        return super.mouseReleased(x, y, button);
    }

    static void hum(Level level, BlockPos pos, BlockState state) {
        Minecraft.getInstance().getSoundManager().play(new AbstractTickableSoundInstance(
                UtilityRegistration.sound("electrichum"), SoundSource.BLOCKS, RandomSource.create()) {
            {
                looping = true;
                volume = 0.25F;
                x = pos.getX();
                y = pos.getY();
                z = pos.getZ();
            }
            @Override public void tick() {
                if (Minecraft.getInstance().level != level || !level.hasChunkAt(pos) || level.getBlockState(pos) != state) stop();
            }
        });
    }
}
