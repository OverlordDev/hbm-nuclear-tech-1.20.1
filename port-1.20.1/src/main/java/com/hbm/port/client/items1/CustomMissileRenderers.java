package com.hbm.port.client.items1;

import com.hbm.port.missile.assembly.ItemCustomMissile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Ports of {@code ItemRenderMissilePart} and {@code ItemRenderMissile} on the
 * {@code MissilePronter} stacking rule: thruster at the base, fins then fuselage, warhead
 * on top, each part model drawn whole with its texture.
 */
public final class CustomMissileRenderers {
    private CustomMissileRenderers() { }

    private static String idOf(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id == null ? "" : id.getPath();
    }

    private static String idOf(net.minecraft.world.item.Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        return id == null ? "" : id.getPath();
    }

    /** Port of {@code ItemRenderMissilePart}. */
    public static final class Part extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var spec = MissilePartSpecs.forId(idOf(stack));
            if (spec == null) return;
            var mesh = ClientItemObjMesh.load(spec.model());
            pose.pushPose();
            switch (context) {
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND,
                        THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    pose.translate(0.5D, 0D, 0D);
                    pose.scale(0.4F, 0.4F, 0.4F);
                }
                case GROUND, FIXED -> pose.scale(0.4F, 0.4F, 0.4F);
                case GUI -> {
                    double height = spec.guiHeight() == 0F ? 4D : spec.guiHeight();
                    double scale = 10D / height;
                    legacyGuiSpace(pose);
                    pose.translate(height / 2D * scale, 0D, 0D);
                    pose.mulPose(Axis.ZP.rotationDegrees(135F));
                    pose.mulPose(Axis.XP.rotationDegrees(145F));
                    if (spec.type().equals("WARHEAD")) pose.translate(0D, height / 8D * scale, 0D);
                    if (spec.type().equals("FUSELAGE")) pose.translate(0D, height / 4D * scale, 0D);
                    pose.translate(3.5D, 14D, 0D);
                    pose.scale((float) -scale, (float) -scale, (float) -scale);
                    pose.mulPose(Axis.YP.rotationDegrees((float) -(System.currentTimeMillis() / 25 % 360)));
                }
                default -> { }
            }
            if (mesh.isEmpty()) {
                drawSprite(pose, buffers, tex("textures/item/" + idOf(stack) + ".png"), light, overlay);
            } else {
                mesh.drawAll(pose.last(), buffer(buffers, tex(spec.texture())), light, overlay, -1);
            }
            pose.popPose();
        }
    }

    /** Port of {@code ItemRenderMissile} with the {@code MissilePronter} stack. */
    public static final class Assembled extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var struct = ItemCustomMissile.getStruct(stack);
            pose.pushPose();
            boolean gui = context == ItemDisplayContext.GUI;
            if (gui && (struct == null || struct.warhead == null && struct.fuselage == null && struct.thruster == null)) {
                drawSprite(pose, buffers, tex("textures/item/missile_custom.png"), light, overlay);
                pose.popPose();
                return;
            }
            if (gui) {
                double height = 0D;
                height += heightOf(struct == null ? null : struct.warhead);
                height += heightOf(struct == null ? null : struct.fuselage);
                height += heightOf(struct == null ? null : struct.thruster);
                if (height == 0D) height = 4D;
                double scale = 20D / height;
                legacyGuiSpace(pose);
                pose.translate(height / 2D * scale, 0D, 0D);
                pose.mulPose(Axis.ZP.rotationDegrees(135F));
                pose.mulPose(Axis.XP.rotationDegrees(215F));
                pose.translate(7D, 14D, 0D);
                pose.scale((float) -scale, (float) -scale, (float) -scale);
                pose.mulPose(Axis.YP.rotationDegrees((float) -(System.currentTimeMillis() / 25 % 360)));
            } else {
                pose.scale(0.2F, 0.2F, 0.2F);
                pose.translate(2D, 0D, 0D);
            }
            if (struct == null || !drawStack(struct, pose, buffers, light, overlay)) {
                drawSprite(pose, buffers, tex("textures/item/missile_custom.png"), light, overlay);
            }
            pose.popPose();
        }

        /** Total stacked height of the assembled missile, for preview transforms. */
        public static double heightOfStack(com.hbm.port.missile.assembly.MissileStruct struct) {
            double height = 0D;
            height += heightOf(struct.warhead);
            height += heightOf(struct.fuselage);
            height += heightOf(struct.thruster);
            return height;
        }

        /** Draws an assembled missile in model space; used by block entity previews. */
        public static void renderStruct(com.hbm.port.missile.assembly.MissileStruct struct, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            drawStack(struct, pose, buffers, light, overlay);
        }

        private static float heightOf(com.hbm.port.missile.assembly.ItemCustomMissilePart part) {
            if (part == null) return 0F;
            var spec = MissilePartSpecs.forId(idOf(part));
            return spec == null ? 0F : spec.height();
        }

        private static boolean drawStack(com.hbm.port.missile.assembly.MissileStruct struct, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            boolean any = false;
            if (struct.thruster != null && drawPart(struct.thruster, pose, buffers, light, overlay)) {
                any = true;
                pose.translate(0D, heightOf(struct.thruster), 0D);
            }
            if (struct.fuselage != null) {
                if (struct.fins != null) any |= drawPart(struct.fins, pose, buffers, light, overlay);
                if (drawPart(struct.fuselage, pose, buffers, light, overlay)) {
                    any = true;
                    pose.translate(0D, heightOf(struct.fuselage), 0D);
                }
            }
            if (struct.warhead != null) any |= drawPart(struct.warhead, pose, buffers, light, overlay);
            return any;
        }

        private static boolean drawPart(com.hbm.port.missile.assembly.ItemCustomMissilePart part, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var spec = MissilePartSpecs.forId(idOf(part));
            if (spec == null) return false;
            var mesh = ClientItemObjMesh.load(spec.model());
            if (mesh.isEmpty()) return false;
            mesh.drawAll(pose.last(), buffer(buffers, tex(spec.texture())), light, overlay, -1);
            return true;
        }
    }
}
