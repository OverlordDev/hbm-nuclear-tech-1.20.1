package com.hbm.port.client.items1;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * Worn-model ports of {@code ModelGasMask} (64x32) and {@code ModelM65} (32x32): the
 * original Techne box lists transcribed into {@link LayerDefinition}s under a humanoid
 * {@code head} part, following the {@code CrabModel} precedent. Every shape keeps its
 * original texture offset, box offset, pivot and rotation; pivots are head-local because
 * the originals hung their shapes off the bipedal head part at (0, 0, 0).
 */
public final class MaskModels {
    private MaskModels() { }

    /** Humanoid model carrying only the mask shapes on its head part. */
    public static final class MaskModel extends HumanoidModel<LivingEntity> {
        private final List<ModelPart> maskParts = new ArrayList<>();
        private final List<ModelPart> filterParts = new ArrayList<>();

        public MaskModel(ModelPart root) {
            super(root);
            // The gas mask and the M65 each define only their own subset of the shared name list.
            for (String name : MASK_NAMES) {
                if (!this.head.hasChild(name)) continue;
                ModelPart part = this.head.getChild(name);
                if (name.startsWith("filter")) {
                    this.filterParts.add(part);
                } else {
                    this.maskParts.add(part);
                }
            }
        }

        /**
         * Renders the mask shapes about the head pivot at the original whole-model scale
         * (1.15 for the gas mask, 18/16 * 1.01 for the M65). The M65 filter shapes render
         * only when a filter is actually fitted, as in the original.
         */
        public void renderMask(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                float scale, boolean withFilter) {
            pose.pushPose();
            this.head.translateAndRotate(pose);
            pose.scale(scale, scale, scale);
            for (ModelPart part : this.maskParts) part.render(pose, buffer, light, overlay);
            if (withFilter) {
                for (ModelPart part : this.filterParts) part.render(pose, buffer, light, overlay);
            }
            pose.popPose();
        }
    }

    private static final String[] MASK_NAMES = {
            "Shape1", "Shape2", "Shape3", "Shape4", "Shape5", "Shape6",
            "maskHead", "nose", "outlet", "noseSlope", "eye1", "eye2", "iForgot",
            "filterConnector", "filter1", "filter2"};

    public static LayerDefinition gasMaskLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        shape(head, "Shape1", 0, 0, 0F, 0F, 0F, 8F, 8F, 3F, -4F, -7.9625F, -4F, 0F);
        shape(head, "Shape2", 22, 0, 0F, 0F, 0F, 2F, 2F, 1F, -3F, -4.9625F, -4.5333334F, 0F);
        shape(head, "Shape3", 22, 0, 0F, 0F, 0F, 2F, 2F, 1F, 1F, -4.9625F, -4.5F, 0F);
        shape(head, "Shape4", 0, 11, 0F, 0F, 0F, 2F, 2F, 2F, -1F, -4.9625F, -4F, -0.7853982F);
        shape(head, "Shape5", 0, 15, 0F, 2F, -0.5F, 3F, 4F, 3F, -1.5F, -4.9625F, -4F, -0.7853982F);
        shape(head, "Shape6", 0, 22, 0F, 0F, 0F, 8F, 1F, 5F, -4F, -4.9625F, -1F, 0F);
        return finish(mesh, 64, 32);
    }

    public static LayerDefinition m65Layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        shape(head, "maskHead", 0, 0, 0F, 0F, 0F, 8F, 8F, 8F, -4F, -7.5F, -4F, 0F);
        shape(head, "nose", 0, 16, 0F, 0F, 0F, 3F, 3F, 1F, -1.5F, -3F, -5F, 0F);
        shape(head, "outlet", 0, 20, 0F, -2F, 0F, 2F, 2F, 1F, -1F, -3F, -5F, -0.4799655F);
        shape(head, "noseSlope", 8, 16, 0F, 0F, -2F, 3F, 2F, 2F, -1.5F, -1.5F, -4F, 0.6108652F);
        shape(head, "eye1", 0, 23, 0F, 0F, 0F, 3F, 3F, 0F, -3.5F, -5.5F, -4.2F, 0F);
        shape(head, "eye2", 0, 26, 0F, 0F, 0F, 3F, 3F, 0F, 0.5F, -5.5F, -4.2F, 0F);
        shape(head, "iForgot", 6, 20, 0F, 0F, 0F, 2F, 2F, 1F, -1F, -2.7F, -6F, 0F);
        shape(head, "filterConnector", 6, 23, 0F, 0F, -3F, 2F, 2F, 1F, -1F, -1.5F, -4F, 0.6108652F);
        shape(head, "filter1", 18, 21, 0F, -1F, -5F, 3F, 4F, 2F, -1.5F, -1.5F, -4F, 0.6108652F);
        shape(head, "filter2", 18, 16, 0F, -0.5F, -5F, 4F, 3F, 2F, -2F, -1.5F, -4F, 0.6108652F);
        return finish(mesh, 32, 32);
    }

    private static void shape(PartDefinition head, String name, int u, int v,
            float bx, float by, float bz, float w, float h, float d,
            float px, float py, float pz, float rotX) {
        head.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).addBox(bx, by, bz, w, h, d),
                PartPose.offsetAndRotation(px, py, pz, rotX, 0F, 0F));
    }

    private static LayerDefinition finish(MeshDefinition mesh, int width, int height) {
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, width, height);
    }
}
