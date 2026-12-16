package com.hbm.port.entity.mob2.client;

import com.hbm.port.entity.mob2.EntityPigeon;
import com.hbm.port.entity.mob2.EntityRADBeast;
import com.hbm.port.entity.mob2.EntityChopperMine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Box models for the pigeon, chopper mine and radiation beast. */
final class PigeonModel extends EntityModel<EntityPigeon> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart beak;
    private final ModelPart body;
    private final ModelPart bodyFat;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart leftWing;
    private final ModelPart rightWing;
    private final ModelPart ass;
    private final ModelPart feathers;

    PigeonModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.beak = root.getChild("beak");
        this.body = root.getChild("body");
        this.bodyFat = root.getChild("bodyFat");
        this.leftLeg = root.getChild("leftLeg");
        this.rightLeg = root.getChild("rightLeg");
        this.leftWing = root.getChild("leftWing");
        this.rightWing = root.getChild("rightWing");
        this.ass = root.getChild("ass");
        this.feathers = root.getChild("feathers");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2F, -6F, -2F, 4, 6, 4),
                PartPose.offset(0F, 16F, -2F));
        root.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(14, 0).addBox(-1F, -4F, -4F, 2, 2, 2),
                PartPose.offset(0F, 16F, -2F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 10).addBox(-3F, -3F, -4F, 6, 6, 8),
                PartPose.offset(0F, 17F, 0F));
        root.addOrReplaceChild("bodyFat", CubeListBuilder.create().texOffs(0, 10).addBox(-3F, -3F, -4F, 6, 6, 8, new CubeDeformation(1F)),
                PartPose.offset(0F, 17F, 0F));
        root.addOrReplaceChild("ass", CubeListBuilder.create().texOffs(0, 24).addBox(-2F, -2F, -2F, 4, 4, 4),
                PartPose.offset(0F, 20F, 4F));
        root.addOrReplaceChild("feathers", CubeListBuilder.create().texOffs(16, 24).addBox(-1F, -0.5F, -2F, 2, 1, 4),
                PartPose.offset(0F, 21.5F, 7.5F));
        root.addOrReplaceChild("leftLeg", CubeListBuilder.create().texOffs(20, 0).addBox(-1F, 0F, 0F, 2, 4, 2),
                PartPose.offset(1F, 20F, -1F));
        root.addOrReplaceChild("rightLeg", CubeListBuilder.create().texOffs(20, 0).addBox(-1F, 0F, 0F, 2, 4, 2),
                PartPose.offset(-1F, 20F, -1F));
        root.addOrReplaceChild("leftWing", CubeListBuilder.create().texOffs(28, 0).addBox(0F, 0F, -3F, 1, 4, 6),
                PartPose.offset(3F, -2F, 0F));
        root.addOrReplaceChild("rightWing", CubeListBuilder.create().texOffs(28, 10).addBox(-1F, 0F, -3F, 1, 4, 6),
                PartPose.offset(-3F, -2F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(EntityPigeon entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        swapBody(entity.isFat());
        this.head.xRot = this.beak.xRot = headPitch / (180F / (float) Math.PI);
        this.head.yRot = this.beak.yRot = netHeadYaw / (180F / (float) Math.PI);
        this.body.xRot = this.bodyFat.xRot = this.ass.xRot = -((float) Math.PI / 4F);
        this.feathers.xRot = -((float) Math.PI / 8F);
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.rightWing.zRot = ageInTicks;
        this.leftWing.zRot = -ageInTicks;
        if (entity.isFat()) {
            this.head.z = -4F;
            this.beak.z = -4F;
            this.ass.z = 5F;
            this.feathers.z = 8.5F;
            this.leftWing.x = 4F;
            this.rightWing.x = -4F;
        } else {
            this.head.z = -2F;
            this.beak.z = -2F;
            this.ass.z = 4F;
            this.feathers.z = 7.5F;
            this.leftWing.x = 3F;
            this.rightWing.x = -3F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        this.head.render(poses, buffer, light, overlay, red, green, blue, alpha);
        this.beak.render(poses, buffer, light, overlay, red, green, blue, alpha);
        if (this.bodyFat.visible) this.bodyFat.render(poses, buffer, light, overlay, red, green, blue, alpha);
        if (this.body.visible) this.body.render(poses, buffer, light, overlay, red, green, blue, alpha);
        this.rightLeg.render(poses, buffer, light, overlay, red, green, blue, alpha);
        this.leftLeg.render(poses, buffer, light, overlay, red, green, blue, alpha);
        this.ass.render(poses, buffer, light, overlay, red, green, blue, alpha);
        this.feathers.render(poses, buffer, light, overlay, red, green, blue, alpha);
    }

    void swapBody(boolean fat) {
        this.body.visible = !fat;
        this.bodyFat.visible = fat;
    }
}

final class ChopperMineModel extends EntityModel<EntityChopperMine> {
    private final ModelPart root;

    ChopperMineModel(ModelPart root) {
        this.root = root;
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bullet", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 8, 8, 8),
                PartPose.offset(-4F, -4F, -4F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void setupAnim(EntityChopperMine entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) { }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poses, buffer, light, overlay, red, green, blue, alpha);
    }
}

final class RadBeastModel extends EntityModel<EntityRADBeast> {
    private final ModelPart root;

    RadBeastModel(ModelPart root) {
        this.root = root;
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -4F, -4F, 8, 8, 8),
                PartPose.offset(0F, 6F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4F, 0F, -2F, 8, 12, 4),
                PartPose.offset(0F, 10F, 0F));
        root.addOrReplaceChild("rod1", CubeListBuilder.create().texOffs(0, 16).addBox(-1F, -8F, -1F, 2, 8, 2),
                PartPose.offset(3F, 10F, 0F));
        root.addOrReplaceChild("rod2", CubeListBuilder.create().texOffs(0, 16).addBox(-1F, -8F, -1F, 2, 8, 2),
                PartPose.offset(-3F, 10F, 0F));
        root.addOrReplaceChild("rod3", CubeListBuilder.create().texOffs(0, 16).addBox(-1F, -8F, -1F, 2, 8, 2),
                PartPose.offset(0F, 10F, 3F));
        root.addOrReplaceChild("rod4", CubeListBuilder.create().texOffs(0, 16).addBox(-1F, -8F, -1F, 2, 8, 2),
                PartPose.offset(0F, 10F, -3F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(EntityRADBeast entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) { }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poses, buffer, light, overlay, red, green, blue, alpha);
    }
}
