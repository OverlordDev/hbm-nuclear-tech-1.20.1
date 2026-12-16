package com.hbm.port.client.items1;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Port of {@code com.hbm.render.model.ModelB92} (texture 64x64, 21 boxes), generated box
 * for box from the original addBox/rotation-point/angle calls, following the
 * {@code CrabModel} precedent. The original {@code mirror = true} has no equivalent used
 * here.
 */
public final class B92Model {
    private B92Model() { }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        box(root, "Muzzle1", 22, 36, 0F, 0F, 0F, 2F, 3F, 2F, -24F, 0.5F, -1F, 0F);
        box(root, "Barrel1", 0, 0, 0F, 0F, 0F, 24F, 2F, 3F, -24F, 1F, -1.5F, 0F);
        box(root, "Barrel2", 0, 5, 0F, 0F, 0F, 22F, 1F, 2F, -22F, 0.5F, -1F, 0F);
        box(root, "Grip", 0, 8, 0F, 0F, 0F, 20F, 3F, 4F, -20F, 3F, -2F, 0F);
        box(root, "Front1", 10, 36, 0F, 0F, 0F, 2F, 4F, 4F, -22F, 0.5F, -2F, 0F);
        box(root, "Front2", 0, 36, 0F, 0F, 0F, 2F, 6F, 3F, -22F, 0F, -1.5F, 0F);
        box(root, "Body", 0, 15, 0F, 0F, 0F, 15F, 7F, 4F, 0F, 0.5F, -2F, 0F);
        box(root, "Top", 28, 60, 0F, 0F, 0F, 15F, 1F, 3F, 0F, 0F, -1.5F, 0F);
        box(root, "GripBottom", 24, 43, 0F, 0F, 0F, 18F, 1F, 2F, -18F, 5.5F, -1F, 0F);
        box(root, "Handle", 0, 45, 0F, 0F, 0F, 6F, 15F, 4F, 6F, 7F, -2F, -0.2268928F);
        box(root, "HandleBack", 20, 46, 5.5F, 0F, 0F, 1F, 15F, 3F, 6F, 7F, -1.5F, -0.2268928F);
        box(root, "Frame1", 28, 57, 0F, 0F, 0F, 7F, 1F, 2F, 0.5F, 11F, -1F, 0F);
        box(root, "Frame2", 28, 51, 0F, 0F, 0F, 2F, 4F, 2F, -2F, 6.5F, -1F, 0F);
        box(root, "Frame3", 46, 57, 0F, -1F, 0F, 3F, 1F, 2F, -2F, 10.5F, -1F, 0.5235988F);
        box(root, "Trigger", 36, 53, 0F, 0F, 0F, 2F, 3F, 1F, 4F, 7F, -0.5F, 0.1919862F);
        box(root, "BackPlate1", 56, 53, -1F, 0F, 0F, 1F, 4F, 3F, 15F, 0F, -1.5F, -0.5235988F);
        box(root, "Back", 42, 49, 0F, 0F, 0F, 2F, 4F, 4F, 15F, 3.5F, -2F, 0F);
        box(root, "BackPlate2", 48, 5, -2F, 0F, 0F, 2F, 4F, 4F, 15F, 0.5F, -2F, -0.4886922F);
        box(root, "Pump1", 46, 29, 0F, 0F, 0F, 7F, 2F, 2F, 10F, 1F, -1F, 0F);
        box(root, "Pump2", 44, 33, 0F, 0F, 0F, 3F, 3F, 7F, 17F, 0.5F, -3.5F, 0F);
        box(root, "BodyPlate", 0, 26, 0F, 0F, 0F, 14F, 5F, 5F, 1.5F, 2F, -2.5F, 0F);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void box(PartDefinition root, String name, int u, int v,
            float bx, float by, float bz, float w, float h, float d,
            float px, float py, float pz, float rotZ) {
        root.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).addBox(bx, by, bz, w, h, d),
                PartPose.offsetAndRotation(px, py, pz, 0F, 0F, rotZ));
    }

    /** Bakes the layer through the client entity model set. */
    public static ModelPart bake() {
        return net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(ClientItems1Client.B92_LAYER);
    }
}
