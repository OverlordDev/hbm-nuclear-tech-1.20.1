package com.hbm.port.block.machines5;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "hbm", value = Dist.CLIENT)
public final class MachineOverlay {
    @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui || !(mc.hitResult instanceof BlockHitResult hit)) return;
        var pos = hit.getBlockPos();
        var state = mc.level.getBlockState(pos);
        if (!(state.getBlock() instanceof MachineBlock block)) return;
        var machine = block.root(mc.level, pos, state);
        if (machine == null || machine.tanks.length != 2) return;
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2 + 8, y = g.guiHeight() / 2;
        g.drawString(mc.font, block.getName(), x + 1, y - 9, 0x404000, false);
        g.drawString(mc.font, block.getName(), x, y - 10, 0xffff00, false);
        if (machine.geo) {
            g.drawString(mc.font, String.format(Locale.US, "%,d TU", machine.bufferedHeat), x, y, 0xffffff);
            y += 10;
        }
        for (int i = 0; i < 2; i++) {
            var tank = machine.tanks[i];
            var label = Component.empty().append(Component.literal(i == 0 ? "-> " : "<- ")
                    .withStyle(i == 0 ? ChatFormatting.GREEN : ChatFormatting.RED))
                    .append(Component.translatable(tank.getTankType().getUnlocalizedName()))
                    .append(": " + tank.getFill() + "/" + tank.getMaxFill() + "mB");
            g.drawString(mc.font, label, x, y + i * 10, 0xffffff);
        }
    }
}
