package com.hbm.port.block.powergen2;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.client.gui.GuiInfoPanels;
import java.util.ArrayList;
import java.util.List;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final ResourceLocation texture;
    private final EditBox[] fields = new EditBox[2];
    private boolean syncing, dragging;
    private String tip;
    private Component panelTip;
    private final StartupDigits startup = new StartupDigits();

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Powergen2Registration.GAS_MENU.get(), MachineScreen::new);
            MenuScreens.register(Powergen2Registration.HEATER_MENU.get(), MachineScreen::new);
            GasTurbine.clientSound = turbine -> {
                turbine.playing = true;
                Minecraft.getInstance().getSoundManager().play(new RunningSound(turbine));
            };
        });
    }

    private static final class RunningSound extends AbstractTickableSoundInstance {
        private final GasTurbine turbine;

        RunningSound(GasTurbine turbine) {
            super(HbmSounds.get("block.turbinegasRunning"), SoundSource.BLOCKS, RandomSource.create());
            this.turbine = turbine;
            looping = true;
            volume = 2;
            x = turbine.getBlockPos().getX();
            y = turbine.getBlockPos().getY();
            z = turbine.getBlockPos().getZ();
            tick();
        }

        @Override public void tick() {
            if (turbine.isRemoved() || turbine.rpm < 10 || turbine.state == -1) {
                turbine.playing = false;
                stop();
            } else pitch = (float) (0.55 + 0.1 * turbine.rpm / 10);
        }
    }

    private MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        texture = new ResourceLocation("hbm", "textures/gui/" + (menu.gas ? "generators/gui_turbinegas" : "machine/gui_heatex") + ".png");
        imageHeight = menu.gas ? 223 : 204;
        inventoryLabelY = imageHeight - 94;
    }

    private void send(int id) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    @Override protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        if (menu.gas) return;
        for (int i = 0; i < 2; i++) {
            int button = 11 + i;
            EditBox field = new EditBox(font, leftPos + 73, topPos + 31 + 18 * i, 30, 10,
                    Component.literal(i == 0 ? "Amount per cycle" : "Cycle tick delay"));
            field.setBordered(false);
            field.setTextColor(0x00ff00);
            field.setMaxLength(5);
            field.setFilter(s -> s.matches("[0-9]*"));
            field.setResponder(s -> {
                if (syncing) return;
                send(10);
                for (int j = 0; j < s.length(); j++) send(s.charAt(j) - '0');
                send(button);
            });
            fields[i] = addRenderableWidget(field);
        }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        double dx = x - leftPos, dy = y - topPos;
        if (menu.gas && button == 0) {
            if (Math.hypot(dx - 88, dy - 40) <= 8) send(61);
            else if (isHovering(74, 86, 29, 13, x, y)) send(62);
            else if (isHovering(36, 37, 16, 66, x, y)) {
                dragging = true;
                send(Mth.clamp(100 - (int) dy, 0, 60));
            } else return super.mouseClicked(x, y, button);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging) return super.mouseDragged(x, y, button, dx, dy);
        send(Mth.clamp(100 + topPos - (int) y, 0, 60));
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != 256 && getFocused() instanceof EditBox box && box.isFocused()) return box.keyPressed(key, scan, modifiers) || box.canConsumeInput();
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        tip = null;
        panelTip = null;
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        if (tip != null) g.renderTooltip(font, Component.literal(tip), x, y);
        else if (panelTip != null) g.renderTooltip(font, panelTip, x, y);
    }

    /** Original {@code drawPowerMeterDisplay}: seven digits at (65, 71), leading zeros blanked. */
    private void drawPowerMeter(GuiGraphics g, int number) {
        int[] digit = StartupDigits.digits(number);
        for (int i = 0; i < 7; i++) {
            g.blit(texture, leftPos + 65 + i * 7, topPos + 71, 194 + digit[i] * 5, 0, 5, 11);
        }
        int useless = StartupDigits.uselessZeros(digit);
        for (int i = 0; i < useless; i++) {
            g.blit(texture, leftPos + 65 + i * 7, topPos + 71, 244, 0, 5, 11);
        }
    }

    private void tank(GuiGraphics g, int i, int x, int bottom, int height, int capacity, int mx, int my) {
        HbmFluid fluid = HbmFluids.fromId(menu.value(i * 2 + 1));
        int fill = menu.value(i * 2);
        FluidGuiRenderer.drawVerticalTank(g, fluid, fill, capacity, leftPos + x, topPos + bottom - height, 16, height);
        if (isHovering(x, bottom - height, 16, height, mx, my)) tip = fluid.getName() + "  " + fill + " / " + capacity + " mB";
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(texture, x, y, 0, 0, imageWidth, imageHeight);
        if (!menu.gas) {
            tank(g, 0, 44, 88, 52, 24000, mx, my);
            tank(g, 1, 116, 88, 52, 24000, mx, my);
            syncing = true;
            for (int i = 0; i < 2; i++) {
                if (!fields[i].isFocused()) fields[i].setValue(Integer.toString(menu.value(8 + i)));
                if (isHovering(70, 26 + i * 18, 36, 18, mx, my)) tip = fields[i].getMessage().getString();
            }
            syncing = false;
            return;
        }
        tank(g, 0, 8, 65, 48, 100000, mx, my);
        tank(g, 1, 8, 103, 32, 16000, mx, my);
        tank(g, 2, 147, 98, 36, 16000, mx, my);
        tank(g, 3, 147, 58, 36, 160000, mx, my);
        int phase = menu.value(11), h = menu.value(12) * 64 / 800;
        g.blit(texture, x + 74, y + 86, 194, menu.value(10) == 1 ? 11 : 24, 29, 13);
        g.blit(texture, x + 80, y + 32, phase == 0 ? 178 : phase < 0 ? 194 : 210, 38, 16, 16);
        g.blit(texture, x + 36, y + 97 - menu.value(9), 178, 0, 16, 6);
        g.blit(texture, x + 26, y + 109, 0, 223, menu.value(8) * 142 / 1000000, 16);
        g.blit(texture, x + 136, y + 92 - h, 176, 64 - h, 2, h);
        for (int row = 0; row < 48; row++) {
            int start = -1;
            for (int col = 0; col <= 48; col++) {
                double angle = Math.atan2(col - 23.5, 23.5 - row) / (2 * Math.PI);
                boolean lit = col < 48 && (angle < 0 ? angle + 1 : angle) < menu.value(13) / 100D;
                if (lit && start < 0) start = col;
                if (!lit && start >= 0) {
                    g.blit(texture, x + 64 + start, y + 16 + row, 176 + start, 64 + row, col - start, 1);
                    start = -1;
                }
            }
        }
        if (phase == 1) drawPowerMeter(g, (int) (20D * menu.value(14)));
        else if (phase == -1) drawPowerMeter(g, startup.advance(menu.value(15)));
        boolean lowFuel = menu.value(0) < 5000 || menu.value(2) < 1000;
        if (lowFuel) GuiInfoPanels.draw(g, x - 16, y + 34 + 32, 7);
        if (menu.value(0) == 0 || menu.value(2) == 0) GuiInfoPanels.draw(g, x - 16, y + 34 + 32, 6);
        GuiInfoPanels.draw(g, x - 16, y + 34, 3);
        GuiInfoPanels.draw(g, x - 16, y + 34 + 16, 2);
        if (isHovering(-16, 34, 16, 16, mx, my)) {
            panelTip = Component.translatable("desc.gui.turbinegas.automode");
        } else if (isHovering(-16, 50, 16, 16, mx, my)) {
            List<Component> fuels = new ArrayList<>();
            fuels.add(Component.translatable("desc.gui.turbinegas.fuels"));
            for (HbmFluid fluid : HbmFluids.all()) {
                FT_Combustible trait = fluid.getTrait(FT_Combustible.class);
                if (trait != null && trait.getGrade() == FT_Combustible.FuelGrade.GAS) {
                    fuels.add(Component.literal("  " + fluid.getName()));
                }
            }
            panelTip = fuels.get(0);
            g.renderComponentTooltip(font, fuels, mx, my);
            panelTip = null;
        } else if (lowFuel && isHovering(-16, 66, 16, 16, mx, my)) {
            panelTip = Component.translatable("desc.gui.turbinegas.warning");
        }
        if (isHovering(26, 109, 142, 16, mx, my)) tip = menu.value(8) + " / 1000000 HE";
        if (isHovering(64, 16, 48, 48, mx, my)) tip = "RPM " + menu.value(13) + "%";
        if (isHovering(130, 28, 14, 64, mx, my)) tip = menu.value(12) + " °C";
        if (isHovering(36, 37, 16, 66, mx, my)) tip = menu.value(9) * 100 / 60 + "%";
        if (isHovering(65, 71, 49, 11, mx, my)) tip = menu.value(14) + " HE/t";
    }
}
