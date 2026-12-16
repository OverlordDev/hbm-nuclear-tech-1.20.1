package com.hbm.port.entity.mob2.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Port of com.hbm.render.model.ModelHunterChopper: every original box, rotation point and rotation. */
final class HunterChopperModel {
    private final ModelPart root;
    private final ModelPart rotorBlades;
    private final ModelPart torsoRotorBlades;
    private final ModelPart tailRotorBlades;

    HunterChopperModel(ModelPart root) {
        this.root = root;
        this.rotorBlades = root.getChild("RotorBlades");
        this.torsoRotorBlades = root.getChild("TorsoRotorBlades");
        this.tailRotorBlades = root.getChild("TailRotorBlades");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("RotorPivotStem", CubeListBuilder.create().texOffs(40, 22).addBox(0F, 0F, 0F, 1F, 4F, 1F), PartPose.offsetAndRotation(-0.5F, 0F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("RotorPivotTop", CubeListBuilder.create().texOffs(40, 27).addBox(0F, 0F, 0F, 3F, 1F, 3F), PartPose.offsetAndRotation(-1.5F, -1F, -1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("RotorPivotPlate", CubeListBuilder.create().texOffs(40, 31).addBox(0F, 0F, 0F, 6F, 1F, 6F), PartPose.offsetAndRotation(-3F, 1.5F, -3F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoBaseCenter", CubeListBuilder.create().texOffs(70, 0).addBox(0F, 0F, 0F, 14F, 4F, 2F), PartPose.offsetAndRotation(-8F, 4F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoPlateLeft", CubeListBuilder.create().texOffs(70, 6).addBox(0F, -4F, 0F, 14F, 4F, 1F), PartPose.offsetAndRotation(-8F, 8F, -2F, -0.2268928F, 0F, 0F));
        root.addOrReplaceChild("TorsoBaseBottom", CubeListBuilder.create().texOffs(70, 11).addBox(0F, 0F, 0F, 7F, 2F, 4F), PartPose.offsetAndRotation(-4F, 8F, -2F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoPlateRight", CubeListBuilder.create().texOffs(70, 17).addBox(0F, -4F, -1F, 14F, 4F, 1F), PartPose.offsetAndRotation(-8F, 8F, 2F, 0.2268928F, 0F, 0F));
        root.addOrReplaceChild("TorsoPlateBottom", CubeListBuilder.create().texOffs(70, 22).addBox(-5F, -2F, 0F, 5F, 2F, 4F), PartPose.offsetAndRotation(-4F, 10F, -2F, 0F, 0F, 0.2094395F));
        root.addOrReplaceChild("WingLeftPlate", CubeListBuilder.create().texOffs(110, 0).addBox(0F, -3F, 0F, 9F, 3F, 1F), PartPose.offsetAndRotation(-8F, 9F, -3F, -0.2268928F, 0F, 0F));
        root.addOrReplaceChild("WingRightPlate", CubeListBuilder.create().texOffs(130, 0).addBox(0F, -3F, 0F, 9F, 3F, 1F), PartPose.offsetAndRotation(-8F, 9F, 2F, 0.2268928F, 0F, 0F));
        root.addOrReplaceChild("WingLeft", CubeListBuilder.create().texOffs(110, 4).addBox(0F, 0F, 0F, 3F, 1F, 6F), PartPose.offsetAndRotation(-3F, 10F, -8F, 0.3490659F, 0F, 0F));
        root.addOrReplaceChild("WingLeftFront", CubeListBuilder.create().texOffs(110, 11).addBox(0F, 0F, 0F, 2F, 1F, 7F), PartPose.offsetAndRotation(-3F, 10F, -8F, 0.3490659F, -0.3490659F, -0.1745329F));
        root.addOrReplaceChild("WingLeftTip", CubeListBuilder.create().texOffs(110, 19).addBox(0F, 0F, 0F, 5F, 2F, 1F), PartPose.offsetAndRotation(-4F, 9F, -8F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingRight", CubeListBuilder.create().texOffs(130, 4).addBox(0F, 0F, -6F, 3F, 1F, 6F), PartPose.offsetAndRotation(-3F, 10F, 8F, -0.3490659F, 0F, 0F));
        root.addOrReplaceChild("WingRightFront", CubeListBuilder.create().texOffs(130, 11).addBox(0F, 0F, -7F, 2F, 1F, 7F), PartPose.offsetAndRotation(-3F, 10F, 8F, -0.3490659F, 0.3490659F, -0.1745329F));
        root.addOrReplaceChild("WingRightTip", CubeListBuilder.create().texOffs(130, 19).addBox(0F, 0F, 0F, 5F, 2F, 1F), PartPose.offsetAndRotation(-4F, 9F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoBaseBack", CubeListBuilder.create().texOffs(70, 28).addBox(0F, 0F, 0F, 3F, 2F, 3F), PartPose.offsetAndRotation(3F, 7.5F, -1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoBoxBottom", CubeListBuilder.create().texOffs(70, 33).addBox(0F, -2F, 0F, 7F, 2F, 2F), PartPose.offsetAndRotation(-3F, 10F, -1F, 0F, 0F, 0.1570796F));
        root.addOrReplaceChild("TorsoPlateBack", CubeListBuilder.create().texOffs(70, 37).addBox(0F, 0F, 0F, 3F, 1F, 2F), PartPose.offsetAndRotation(6F, 4F, -1F, 0F, 0F, 0.2268928F));
        root.addOrReplaceChild("TorsoBoxBack", CubeListBuilder.create().texOffs(70, 40).addBox(0F, 0F, 0F, 2F, 4F, 2F), PartPose.offsetAndRotation(6F, 5F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoPlateLeftBack", CubeListBuilder.create().texOffs(70, 46).addBox(0F, -4F, -1F, 3F, 4F, 1F), PartPose.offsetAndRotation(6F, 8.5F, -1F, -0.2268928F, 0F, 0F));
        root.addOrReplaceChild("TorsoPlateRightBack", CubeListBuilder.create().texOffs(70, 51).addBox(0F, -4F, 0F, 3F, 4F, 1F), PartPose.offsetAndRotation(6F, 8.5F, 1F, 0.2268928F, 0F, 0F));
        root.addOrReplaceChild("TailFrontBase", CubeListBuilder.create().texOffs(24, 54).addBox(0F, 0F, 0F, 5F, 2F, 2F), PartPose.offsetAndRotation(8F, 6F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("TailFrontPlate", CubeListBuilder.create().texOffs(24, 58).addBox(-5F, 0F, 0F, 5F, 1F, 2F), PartPose.offsetAndRotation(13F, 6F, -1F, 0F, 0F, 0.2268928F));
        root.addOrReplaceChild("TailBackBase", CubeListBuilder.create().texOffs(24, 61).addBox(0F, 0F, 0F, 4F, 2F, 1F), PartPose.offsetAndRotation(13F, 6F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TailRotorFront", CubeListBuilder.create().texOffs(24, 64).addBox(0F, 0F, 0F, 1F, 3F, 1F), PartPose.offsetAndRotation(15.5F, 8F, -0.5F, 0F, 0F, -0.2268928F));
        root.addOrReplaceChild("TailRotorTop", CubeListBuilder.create().texOffs(24, 68).addBox(0F, 0F, 0F, 3F, 1F, 1F), PartPose.offsetAndRotation(17F, 6F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TailRotorBack", CubeListBuilder.create().texOffs(24, 70).addBox(0F, 0F, 0F, 1F, 4F, 1F), PartPose.offsetAndRotation(20F, 6F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TailRotorBottom", CubeListBuilder.create().texOffs(24, 75).addBox(0F, 0F, 0F, 3F, 1F, 1F), PartPose.offsetAndRotation(18F, 10F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TailRotorPivot", CubeListBuilder.create().texOffs(24, 77).addBox(0F, 0F, 0F, 1F, 2F, 1F), PartPose.offsetAndRotation(18F, 8F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("HeadNeck", CubeListBuilder.create().texOffs(0, 40).addBox(-1F, 0F, 0F, 1F, 6F, 3F), PartPose.offsetAndRotation(-7F, 4F, -1.5F, 0F, 0F, 0.2268928F));
        root.addOrReplaceChild("HeadBack", CubeListBuilder.create().texOffs(0, 49).addBox(0F, 0F, 0F, 1F, 7F, 4F), PartPose.offsetAndRotation(-8.5F, 3.5F, -2F, 0F, 0F, 0.2268928F));
        root.addOrReplaceChild("HeadBase", CubeListBuilder.create().texOffs(0, 60).addBox(-2F, 1F, 0F, 2F, 6F, 4F), PartPose.offsetAndRotation(-8.5F, 3.5F, -2F, 0F, 0F, 0.2268928F));
        root.addOrReplaceChild("HeadTop", CubeListBuilder.create().texOffs(0, 70).addBox(-2F, 0F, 0F, 2F, 2F, 4F), PartPose.offsetAndRotation(-8.5F, 3.5F, -2F, 0F, 0F, -0.2268928F));
        root.addOrReplaceChild("HeadFront", CubeListBuilder.create().texOffs(0, 76).addBox(0F, 0F, 0F, 2F, 4F, 2F), PartPose.offsetAndRotation(-13F, 5F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("HeadLeft", CubeListBuilder.create().texOffs(0, 82).addBox(-3F, 0F, 0F, 3F, 4F, 1F), PartPose.offsetAndRotation(-10F, 5F, -2F, 0F, 0.3490659F, 0F));
        root.addOrReplaceChild("HeadRight", CubeListBuilder.create().texOffs(0, 87).addBox(-3F, 0F, -1F, 3F, 4F, 1F), PartPose.offsetAndRotation(-10F, 5F, 2F, 0F, -0.3490659F, 0F));
        root.addOrReplaceChild("HeadFrontTop", CubeListBuilder.create().texOffs(0, 92).addBox(-3F, 0F, 0F, 3F, 1F, 2F), PartPose.offsetAndRotation(-10.5F, 4F, -1F, 0F, 0F, -0.3490659F));
        root.addOrReplaceChild("TorsoRotorBottom", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 3F, 1F, 1F), PartPose.offsetAndRotation(-7F, 11.5F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoRotorFront", CubeListBuilder.create().texOffs(0, 2).addBox(0F, 0F, 0F, 1F, 3F, 1F), PartPose.offsetAndRotation(-8F, 9F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoRotorBack", CubeListBuilder.create().texOffs(0, 6).addBox(0F, 0F, 0F, 1F, 2F, 1F), PartPose.offsetAndRotation(-4F, 10F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoRotorPivot", CubeListBuilder.create().texOffs(0, 9).addBox(0F, 0F, 0F, 1F, 2F, 1F), PartPose.offsetAndRotation(-6F, 8.5F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("TorsoRotorBlades", CubeListBuilder.create().texOffs(112, 120).mirror().addBox(-1.5F, -1.5F, 0F, 3F, 3F, 0F), PartPose.offset(-5.5F, 10F, 0F));
        root.addOrReplaceChild("TailRotorBlades", CubeListBuilder.create().texOffs(120, 120).mirror().addBox(-1.5F, -1.5F, 0F, 3F, 3F, 0F), PartPose.offset(18.5F, 8.5F, 0F));
        root.addOrReplaceChild("RotorBlades", CubeListBuilder.create().texOffs(76, 68).addBox(-30F, 0F, -30F, 60F, 0F, 60F), PartPose.offsetAndRotation(0F, 1.5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Antenna1", CubeListBuilder.create().texOffs(0, 95).addBox(0F, 0F, 0F, 4F, 1F, 1F), PartPose.offsetAndRotation(-14F, 4F, 0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Antenna2", CubeListBuilder.create().texOffs(0, 97).addBox(0F, 0F, 0F, 2F, 1F, 1F), PartPose.offsetAndRotation(-15F, 7F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("GunPivot", CubeListBuilder.create().texOffs(0, 106).addBox(0F, 0F, 0F, 1F, 2F, 2F), PartPose.offsetAndRotation(-11F, 10F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("GunBarrel", CubeListBuilder.create().texOffs(0, 110).addBox(-6F, 0F, -0.5F, 6F, 1F, 1F), PartPose.offsetAndRotation(-10.5F, 11.5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("GunBack", CubeListBuilder.create().texOffs(0, 112).addBox(0F, -1F, -1F, 2F, 2F, 2F), PartPose.offsetAndRotation(-10.5F, 12F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    void setupAnim() {
        float time = (System.currentTimeMillis() % 360000L) / (1000F / 60F);
        float f = 0.1F;
        this.rotorBlades.yRot = time * (f * 5F);
        this.torsoRotorBlades.zRot = time * (f * 5F);
        this.tailRotorBlades.zRot = time * (f * 5F);
    }

    void renderAll(com.mojang.blaze3d.vertex.PoseStack poses, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay) {
        setupAnim();
        this.root.getChild("RotorPivotStem").render(poses, buffer, light, overlay);
        this.root.getChild("RotorPivotTop").render(poses, buffer, light, overlay);
        this.root.getChild("RotorPivotPlate").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoBaseCenter").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoPlateLeft").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoBaseBottom").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoPlateRight").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoPlateBottom").render(poses, buffer, light, overlay);
        this.root.getChild("WingLeftPlate").render(poses, buffer, light, overlay);
        this.root.getChild("WingRightPlate").render(poses, buffer, light, overlay);
        this.root.getChild("WingLeft").render(poses, buffer, light, overlay);
        this.root.getChild("WingLeftFront").render(poses, buffer, light, overlay);
        this.root.getChild("WingLeftTip").render(poses, buffer, light, overlay);
        this.root.getChild("WingRight").render(poses, buffer, light, overlay);
        this.root.getChild("WingRightFront").render(poses, buffer, light, overlay);
        this.root.getChild("WingRightTip").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoBaseBack").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoBoxBottom").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoPlateBack").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoBoxBack").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoPlateLeftBack").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoPlateRightBack").render(poses, buffer, light, overlay);
        this.root.getChild("TailFrontBase").render(poses, buffer, light, overlay);
        this.root.getChild("TailFrontPlate").render(poses, buffer, light, overlay);
        this.root.getChild("TailBackBase").render(poses, buffer, light, overlay);
        this.root.getChild("TailRotorFront").render(poses, buffer, light, overlay);
        this.root.getChild("TailRotorTop").render(poses, buffer, light, overlay);
        this.root.getChild("TailRotorBack").render(poses, buffer, light, overlay);
        this.root.getChild("TailRotorBottom").render(poses, buffer, light, overlay);
        this.root.getChild("TailRotorPivot").render(poses, buffer, light, overlay);
        this.root.getChild("HeadNeck").render(poses, buffer, light, overlay);
        this.root.getChild("HeadBack").render(poses, buffer, light, overlay);
        this.root.getChild("HeadBase").render(poses, buffer, light, overlay);
        this.root.getChild("HeadTop").render(poses, buffer, light, overlay);
        this.root.getChild("HeadFront").render(poses, buffer, light, overlay);
        this.root.getChild("HeadLeft").render(poses, buffer, light, overlay);
        this.root.getChild("HeadRight").render(poses, buffer, light, overlay);
        this.root.getChild("HeadFrontTop").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoRotorBottom").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoRotorFront").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoRotorBack").render(poses, buffer, light, overlay);
        this.root.getChild("TorsoRotorPivot").render(poses, buffer, light, overlay);
        this.tailRotorBlades.render(poses, buffer, light, overlay);
        this.torsoRotorBlades.render(poses, buffer, light, overlay);
        this.root.getChild("RotorBlades").render(poses, buffer, light, overlay);
        this.root.getChild("Antenna1").render(poses, buffer, light, overlay);
        this.root.getChild("Antenna2").render(poses, buffer, light, overlay);
    }
}
