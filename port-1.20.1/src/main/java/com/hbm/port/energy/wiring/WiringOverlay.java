package com.hbm.port.energy.wiring;

import com.hbm.port.HbmPort;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT)
public final class WiringOverlay {
    @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) return;
        GuiGraphics g = event.getGuiGraphics();
        ItemStack stack = mc.player.getMainHandItem();
        CompoundTag tag = stack.getTag();
        if (stack.is(WiringRegistration.DRUM.get()) && tag != null && tag.contains("x")) {
            int distance = (int) mc.player.position().distanceTo(new net.minecraft.world.phys.Vec3(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")));
            g.drawCenteredString(mc.font, stack.getHoverName().getString() + ": " + distance + "m", g.guiWidth() / 2, g.guiHeight() / 2 - 10, 0xffffff);
        }
        if (!(mc.hitResult instanceof BlockHitResult hit)) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        if (!state.is(WiringRegistration.SEPARATOR.get())) return;
        BlockPos core = ((WiringBlock) state.getBlock()).core(state, pos);
        if (!(mc.level.getBlockEntity(core) instanceof WiringEntity e) || e.separator == null) return;
        Separator s = e.separator;
        int x = g.guiWidth() / 2 + 8, y = g.guiHeight() / 2;
        g.drawString(mc.font, state.getBlock().getName(), x + 1, y - 9, 0x404000, false);
        g.drawString(mc.font, state.getBlock().getName(), x, y - 10, 0xffff00, false);
        g.drawString(mc.font, "§a-> §r" + number(s.lastTick()) + "HE/t§c ->", x, y, 0xffffff);
        g.drawString(mc.font, "§a-> §r" + number(s.second) + "HE/s§c ->", x, y + 10, 0xffffff);
        g.drawString(mc.font, "Configured: " + number(s.configured) + "HE/t", x, y + 20, 0xffffff);
        g.drawString(mc.font, "Priority: §e" + s.priority.name(), x, y + 30, 0xffffff);
        if (s.redstone) g.drawString(mc.font, "§cDisabled by redstone", x, y + 40, 0xffffff);
    }

    private static String number(long amount) {
        if (amount < 1000) return Long.toString(amount);
        double value = amount;
        int index = -1;
        while (value >= 1000) {
            value /= 1000;
            index++;
        }
        return Double.toString(Math.round(value * 100) / 100.0) + "kMGTPE".charAt(index);
    }
}
