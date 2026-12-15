package com.hbm.port.entity.mob.client;

import com.hbm.port.entity.mob.EntityCyberCrab;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Port of {@code com.hbm.render.model.ModelCrab} (texture 64x32, 20 boxes), generated box for
 * box from the original addBox/rotation-point/angle calls. The leg swing of
 * {@code setRotationAngles} is reproduced in {@link #setupAnim(EntityCyberCrab, float, float,
 * float, float, float)}: feet (boxes 9-12) swing by
 * {@code -(cos(limbSwing * 1.3324) * 0.4) * limbSwingAmount * 1.5} about their base Y angles and
 * the legs (boxes 5-8) copy the feet.
 *
 * <p>Deviations: the original {@code mirror = true} on every box has no CubeListBuilder
 * equivalent used here (UVs flip only), and the {@code renderAll} translate/rotate
 * (0, 1.5, 0) / -90 degrees about Y is left to the living renderer setup, so the facing is the
 * vanilla one and was not visually verified in a running client.</p>
 */
public class CrabModel extends EntityModel<EntityCyberCrab> {
    private final ModelPart root;
    private final ModelPart[] boxes = new ModelPart[20];

    public CrabModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 20; i++) {
            this.boxes[i] = root.getChild("box" + i);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("box0", CubeListBuilder.create().texOffs(1, 1).addBox(0F, 0F, 0F, 4F, 1F, 4F), PartPose.offsetAndRotation(-2F, -3F, -2F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box1", CubeListBuilder.create().texOffs(17, 1).addBox(0F, 0F, 0F, 4F, 1F, 6F), PartPose.offsetAndRotation(-2F, -4F, -3F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box2", CubeListBuilder.create().texOffs(33, 1).addBox(0F, 0F, 0F, 3F, 1F, 3F), PartPose.offsetAndRotation(-1.5F, -5F, -1.5F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box3", CubeListBuilder.create().texOffs(49, 1).addBox(0F, 0F, 0F, 4F, 1F, 2F), PartPose.offsetAndRotation(-2F, -4.5F, -1F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box4", CubeListBuilder.create().texOffs(1, 9).addBox(0F, 0F, 0F, 6F, 1F, 4F), PartPose.offsetAndRotation(-3F, -4F, -2F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box5", CubeListBuilder.create().texOffs(25, 9).addBox(-0.5F, 0F, 2F, 1F, 1F, 3F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.17453293F, 0.78539816F, 0.0F));
        root.addOrReplaceChild("box6", CubeListBuilder.create().texOffs(41, 9).addBox(-0.5F, 0F, 2F, 1F, 1F, 3F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.17453293F, -0.78539816F, 0.0F));
        root.addOrReplaceChild("box7", CubeListBuilder.create().texOffs(1, 17).addBox(-0.5F, 0F, 2F, 1F, 1F, 3F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.17453293F, -2.35619449F, 0.0F));
        root.addOrReplaceChild("box8", CubeListBuilder.create().texOffs(17, 17).addBox(-0.5F, 0F, 2F, 1F, 1F, 3F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.17453293F, 2.35619449F, 0.0F));
        root.addOrReplaceChild("box9", CubeListBuilder.create().texOffs(57, 9).addBox(-0.5F, 1F, 4F, 1F, 3F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, 0.17453293F, -0.78539816F, 0.0F));
        root.addOrReplaceChild("box10", CubeListBuilder.create().texOffs(33, 17).addBox(-0.5F, 1F, 4F, 1F, 3F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, 0.17453293F, 0.78539816F, 0.0F));
        root.addOrReplaceChild("box11", CubeListBuilder.create().texOffs(41, 17).addBox(-0.5F, 1F, 4F, 1F, 3F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, 0.17453293F, -2.35619449F, 0.0F));
        root.addOrReplaceChild("box12", CubeListBuilder.create().texOffs(49, 17).addBox(-0.5F, 1F, 4F, 1F, 3F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, 0.17453293F, 2.35619449F, 0.0F));
        root.addOrReplaceChild("box13", CubeListBuilder.create().texOffs(17, 1).addBox(-0.5F, 0F, 1.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.43633231F, -0.6981317F, 0.0F));
        root.addOrReplaceChild("box14", CubeListBuilder.create().texOffs(33, 9).addBox(-0.5F, 0F, 1.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.43633231F, 0.87266463F, 0.0F));
        root.addOrReplaceChild("box15", CubeListBuilder.create().texOffs(49, 9).addBox(-0.5F, 0F, 1.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.43633231F, -2.26892803F, 0.0F));
        root.addOrReplaceChild("box16", CubeListBuilder.create().texOffs(9, 17).addBox(-0.5F, 0F, 1.5F, 1F, 1F, 1F), PartPose.offsetAndRotation(0F, -3F, 0F, -0.43633231F, 2.44346095F, 0.0F));
        root.addOrReplaceChild("box17", CubeListBuilder.create().texOffs(1, 25).addBox(0F, 0F, 0F, 2F, 1F, 4F), PartPose.offsetAndRotation(-1F, -4.5F, -2F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box18", CubeListBuilder.create().texOffs(17, 25).addBox(0F, 0F, 0F, 5F, 1F, 3F), PartPose.offsetAndRotation(-2.5F, -3.5F, -1.5F, 0F, 0F, 0.0F));
        root.addOrReplaceChild("box19", CubeListBuilder.create().texOffs(33, 25).addBox(0F, 0F, 0F, 3F, 1F, 5F), PartPose.offsetAndRotation(-1.5F, -3.5F, -2.5F, 0F, 0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(EntityCyberCrab crab, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float f9 = (-(Mth.cos(limbSwing * 0.6662F * 2.0F + 0.0F) * 0.4F) * limbSwingAmount) * 1.5F;
        this.boxes[10].yRot = 0.78539816F + f9;
        this.boxes[9].yRot = -0.78539816F - f9;
        this.boxes[11].yRot = -2.35619449F - f9;
        this.boxes[12].yRot = 2.35619449F + f9;
        this.boxes[5].yRot = this.boxes[10].yRot;
        this.boxes[6].yRot = this.boxes[9].yRot;
        this.boxes[7].yRot = this.boxes[11].yRot;
        this.boxes[8].yRot = this.boxes[12].yRot;
    }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        this.root.render(poses, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
