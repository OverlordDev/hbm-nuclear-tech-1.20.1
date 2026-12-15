package com.hbm.port.block.machines4;

import com.hbm.port.weapon.ItemGunBase;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TableScreen extends AbstractContainerScreen<TableMenu> {
    private static final String[] TYPES = {"helmet", "chestplate", "leggings", "boots", "servo", "cladding", "insert", "special", "battery"};
    private final ResourceLocation texture;
    private float yaw, pitch;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Machines4Registration.ARMOR_MENU.get(), TableScreen::new);
            MenuScreens.register(Machines4Registration.WEAPON_MENU.get(), TableScreen::new);
        });
    }

    @SubscribeEvent public static void overlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("teleporter", (gui, g, partial, w, h) -> {
            var mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)
                    || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof TeleporterEntity pad)) return;
            int x = w / 2, y = h / 2 + mc.font.lineHeight;
            g.drawCenteredString(mc.font, pad.getBlockState().getBlock().getName(), x, y, 0xffff00);
            if (pad.target.getY() == -1) g.drawCenteredString(mc.font, "No destination set!", x, y + mc.font.lineHeight, 0xff5555);
            else {
                g.drawCenteredString(mc.font, String.format(Locale.US, "%,d / %,d", pad.getPower(), pad.getMaxPower()),
                        x, y + mc.font.lineHeight, pad.getPower() >= TeleporterEntity.COST ? 0x55ff55 : 0xff5555);
                g.drawCenteredString(mc.font, "Destination: " + pad.target.getX() + " / " + pad.target.getY() + " / "
                        + pad.target.getZ() + " (D: " + pad.getUpdateTag().get("dim").getAsString() + ")", x, y + 2 * mc.font.lineHeight, 0xffffff);
            }
        });
    }

    private TableScreen(TableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = menu.armor ? 198 : 176;
        imageHeight = menu.armor ? 222 : 240;
        texture = new ResourceLocation("hbm", "textures/gui/machine/gui_" + (menu.armor ? "armor" : "weapon") + "_modifier.png");
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        int offset = menu.armor ? 22 : 0;
        g.drawString(font, title, offset + 88 - font.width(title) / 2, 6, menu.armor ? 4210752 : 0xffffff, false);
        g.drawString(font, playerInventoryTitle, offset + 8, imageHeight - 94, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(texture, leftPos + (menu.armor ? 22 : 0), topPos, 0, 0, 176, imageHeight);
        ItemStack host = menu.getSlot(menu.host).getItem();
        if (menu.armor) {
            g.blit(texture, leftPos, topPos + 31, 176, 96, 22, 100);
            if (!host.isEmpty() || System.currentTimeMillis() % 1000 < 500) {
                g.blit(texture, leftPos + 63, topPos + 60, 176, host.isEmpty() ? 52 : 74, 22, 22);
            }
            for (int i = 0; i < menu.host; i++) {
                Slot slot = menu.getSlot(i);
                if (slot.hasItem()) g.blit(texture, leftPos + slot.x - 1, topPos + slot.y - 1, 176, slot.mayPlace(slot.getItem()) ? 34 : 16, 18, 18);
            }
        } else if (!host.isEmpty()) {
            g.blit(texture, leftPos + 35, topPos + 112, 176 + 6 * menu.config.get(), 0, 6, 8);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(leftPos + 88, topPos + 57, 100);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            g.renderItem(host, -8, -8);
            pose.popPose();
        }
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!menu.armor && button == 0 && isHovering(8, 18, 160, 79, x, y)) {
            yaw = (float) ((x - leftPos - 88) / 80 * 180);
            pitch = (float) ((topPos + 57.5 - y) / 39.5 * 90);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (!menu.armor && x >= leftPos + 26 && x < leftPos + 33 && y > topPos + 111 && y <= topPos + 121
                && menu.getSlot(menu.host).getItem().getItem() instanceof ItemGunBase gun && gun.getConfigCount() > 1) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, (menu.config.get() + 1) % gun.getConfigCount());
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        if (menu.armor && hoveredSlot != null && hoveredSlot.index <= menu.host && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int i = hoveredSlot.index;
            g.renderTooltip(font, Component.translatable(i == menu.host ? "armormod.inserthere" : "armormod.type." + TYPES[i])
                    .withStyle(i == menu.host ? ChatFormatting.YELLOW : ChatFormatting.LIGHT_PURPLE), x, y);
        }
    }
}
