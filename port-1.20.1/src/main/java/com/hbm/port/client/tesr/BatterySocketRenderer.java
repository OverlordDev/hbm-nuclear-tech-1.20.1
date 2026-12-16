package com.hbm.port.client.tesr;

import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.item.battery.ItemBatterySc;
import com.hbm.port.item.battpack.ItemBatteryPack;
import com.hbm.port.machine.battery.BatterySocketEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RenderBatterySocket}: Socket, Supports (block two above the core, the
 * original {@code frame} test), then the inserted battery pack drawn from its variant part
 * and texture, the super-capacitor battery, or any other item spun in the socket with the
 * original 1-in-4 corner spark beams. The creative-battery branch of the original draws the
 * HorsePronter sunburst horse instead of an item; there is no horse renderer in the port,
 * so that branch draws only the spark beams.
 */
final class BatterySocketRenderer extends TesrRenderer<BatterySocketEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/battery.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/battery_socket.png");
    private static final ResourceLocation TEX_SC = tex("textures/models/machines/battery_sc.png");

    @Override
    public void render(BatterySocketEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);
        pose.translate(-0.5, 0, 0.5);

        part(MESH, "Socket", pose, buffers, TEX, light, overlay);
        if (blockAbove(tile, 2)) part(MESH, "Supports", pose, buffers, TEX, light, overlay);

        ItemStack render = tile.getItem(BatterySocketEntity.SLOT_BATTERY);
        if (!render.isEmpty()) {
            if (render.getItem() instanceof ItemBatteryPack pack) {
                var variant = pack.variant();
                part(MESH, variant.isCapacitor() ? "Capacitor" : "Battery", pose, buffers,
                        tex("textures/models/machines/" + variant.texture + ".png"), light, overlay);
            } else if (render.getItem() instanceof ItemBatterySc) {
                part(MESH, "Battery", pose, buffers, TEX_SC, light, overlay);
            } else if (render.getItem() instanceof ItemBatteryCreative) {
                sparks(tile, pose, buffers);
            } else {
                pose.pushPose();
                pose.translate(0, 0.5, 0);
                pose.scale(1.5F, 1.5F, 1.5F);
                rotY(pose, -((time(tile, partial) % 360) * 2.5));
                ItemStack one = render.copy();
                one.setCount(1);
                Minecraft.getInstance().getItemRenderer().renderStatic(one, ItemDisplayContext.FIXED, light,
                        OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(), tile.getBlockPos().hashCode());
                pose.popPose();
                sparks(tile, pose, buffers);
            }
        }

        pose.popPose();
    }

    private void sparks(BatterySocketEntity tile, PoseStack pose, MultiBufferSource buffers) {
        long gameTime = tile.getLevel() == null ? 0 : tile.getLevel().getGameTime();
        Random rand = new Random(gameTime / 5);
        rand.nextBoolean();
        int seed = (int) (System.currentTimeMillis() % 1000) / 50;
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) {
                if (rand.nextInt(4) != 0) continue;
                pose.pushPose();
                pose.translate(0, 0.75, 0);
                TesrBeam.pront(pose, buffers, 0.4375 * i, 1.1875, 0.4375 * j, TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID,
                        0x404040, 0x002040, seed, 15, 0.0625F, 3, 0.025F);
                TesrBeam.pront(pose, buffers, 0.4375 * i, 1.1875, 0.4375 * j, TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID,
                        0x404040, 0x002040, seed, 1, 0F, 3, 0.025F);
                pose.popPose();
            }
        }
    }
}
