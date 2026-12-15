package com.hbm.port.entity.mob.client;

import com.hbm.port.entity.mob.EntityRubble;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Port of {@code com.hbm.render.model.ModelRubble}: the ten Techne shapes with their original
 * boxes, rotation points and rotations, on the original 64x32 texture size (every box samples
 * texel (0, 0), as in the original). The rubble renderer draws it with the stone fallback
 * texture because the original block-texture lookup ({@code RenderBlocks} icon by id/meta) has
 * no 1.20.1 equivalent; the stored block is still synced on the entity.
 */
public class RubbleModel extends EntityModel<EntityRubble> {
    private final ModelPart root;

    public RubbleModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("shape1", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 14F, 6F, 6F), PartPose.offsetAndRotation(-7F, 1F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("shape2", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 6F, 13F, 5F), PartPose.offsetAndRotation(-7F, -6F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("shape3", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 6F, 6F, 6F), PartPose.offsetAndRotation(1F, 1F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("shape4", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 14F, 7F, 4F), PartPose.offsetAndRotation(-7F, -7F, 2F, 0F, 0.4363323F, 0F));
        root.addOrReplaceChild("shape5", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 6F, 6F, 11F), PartPose.offsetAndRotation(0F, -6F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("shape6", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 8F, 8F, 8F), PartPose.offsetAndRotation(-4F, -4F, -4F, 0F, 0F, 0F));
        root.addOrReplaceChild("shape7", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 6F, 5F, 7F), PartPose.offsetAndRotation(-7F, -5F, 1F, 0F, 0F, 0F));
        root.addOrReplaceChild("shape8", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 12F, 6F, 4F), PartPose.offsetAndRotation(-6F, -1F, 3F, 0F, 0F, -0.3490659F));
        root.addOrReplaceChild("shape9", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 12F, 6F, 6F), PartPose.offsetAndRotation(-6F, 2F, -3F, 0F, -0.2094395F, 0F));
        root.addOrReplaceChild("shape10", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 6F, 10F, 4F), PartPose.offsetAndRotation(-5F, -3F, -6F, 0F, 0F, -0.3490659F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(EntityRubble rubble, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) { }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        this.root.render(poses, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
