package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.hbm.port.block.final1.ObjTesterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RendererObjTester} (the dropship POD block entity) plus the
 * {@code ItemRenderLibrary} item entry for {@code obj_tester}. The tile renderer draws
 * the {@code Pod} group and four {@code Leg} groups rotated 45+90i degrees about Y, out
 * to (0.5, 1.75, 0), rolled 150 degrees about Z and back, exactly like the original. The
 * item renderer draws the soyuz module groups with the library's inventory transform;
 * its non-inventory contexts follow the {@code ItemRenderBase} chain it extends in the
 * original.
 */
public final class ObjTesterRenderer implements BlockEntityRenderer<ObjTesterBlockEntity> {
    private static final ResourceLocation POD_TEX =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/dropship.png");

    public ObjTesterRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public int getViewDistance() {
        return 4096;
    }

    @Override
    public boolean shouldRenderOffScreen(ObjTesterBlockEntity blockEntity) {
        return true;
    }

    @Override
    public void render(ObjTesterBlockEntity blockEntity, float partialTicks, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        var mesh = ClientItemObjMesh.load("models/dropship.obj");
        var out = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(POD_TEX));
        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        mesh.draw("Pod", pose.last(), out, light, overlay, -1);
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(45F + 90F * i));
            pose.translate(0.5D, 1.75D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees(150F));
            pose.translate(-0.5D, -1.75D, 0D);
            mesh.draw("Leg", pose.last(), out, light, overlay, -1);
            pose.popPose();
        }
        pose.popPose();
    }

    /** The {@code obj_tester} item renderer from {@code ItemRenderLibrary}. */
    public static final class Item extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var mesh = ClientItemObjMesh.load("models/soyuz_module.obj");
            pose.pushPose();
            if (context == ItemDisplayContext.GUI) {
                pose.translate(0.5D, 0.5D, 0.5D);
                pose.translate(0D, -4D / 16D, 0D);
                pose.scale(2F / 16F, 2F / 16F, 2F / 16F);
                pose.mulPose(Axis.XP.rotationDegrees(-30F));
                pose.mulPose(Axis.YP.rotationDegrees(45F));
                pose.scale(-1F, -1F, -1F);
            } else {
                if (context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED) {
                    pose.scale(1.5F, 1.5F, 1.5F);
                } else {
                    pose.translate(0.5D, 0.25D, 0D);
                }
                pose.scale(0.25F, 0.25F, 0.25F);
                if (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                        && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                    pose.mulPose(Axis.YP.rotationDegrees(90F));
                }
            }
            if (mesh.isEmpty()) {
                drawSprite(pose, buffers, tex("textures/item/obj_tester.png"), light, overlay);
                pose.popPose();
                return;
            }
            drawPart(mesh, "Dome", "textures/models/soyuz_capsule/module_dome.png", pose, buffers, light, overlay);
            drawPart(mesh, "Capsule", "textures/models/soyuz_capsule/module_lander.png", pose, buffers, light, overlay);
            drawPart(mesh, "Propulsion", "textures/models/soyuz_capsule/module_propulsion.png", pose, buffers, light, overlay);
            drawPart(mesh, "Solar", "textures/models/soyuz_capsule/module_solar.png", pose, buffers, light, overlay);
            pose.popPose();
        }

        private static void drawPart(ClientItemObjMesh mesh, String part, String texture, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            mesh.draw(part, pose.last(), buffer(buffers, tex(texture)), light, overlay, -1);
        }
    }
}
