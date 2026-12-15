package com.hbm.port.entity.drone;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Port of {@code com.hbm.render.entity.item.RenderDeliveryDrone}: draws the {@code Drone}
 * group of {@code drone.obj} with the texture for the drone kind (request texture for request
 * drones, express texture while the express byte is set, the plain texture otherwise), then
 * the {@code Crate} group for appearance 1 or the {@code Barrel} group for appearance 2,
 * without culling or yaw rotation, exactly like the original. The original GL smooth shading
 * toggle has no 1.20.1 equivalent and is dropped; the look was not verified in a running
 * client (see {@code merge/drone2/NOTES.md}).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RenderDeliveryDrone extends EntityRenderer<EntityDroneBase> {
    private static final ResourceLocation TEX = new ResourceLocation(HbmPort.MOD_ID, "textures/models/machines/drone.png");
    private static final ResourceLocation TEX_EXPRESS =
            new ResourceLocation(HbmPort.MOD_ID, "textures/models/machines/drone_express.png");
    private static final ResourceLocation TEX_REQUEST =
            new ResourceLocation(HbmPort.MOD_ID, "textures/models/machines/drone_request.png");

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DroneEntityRegistration.DELIVERY.get(), RenderDeliveryDrone::new);
        event.registerEntityRenderer(DroneEntityRegistration.REQUEST.get(), RenderDeliveryDrone::new);
    }

    public RenderDeliveryDrone(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityDroneBase drone) {
        if (drone instanceof EntityRequestDrone) return TEX_REQUEST;
        if (drone instanceof EntityDeliveryDrone delivery && delivery.isExpress()) return TEX_EXPRESS;
        return TEX;
    }

    @Override
    public void render(EntityDroneBase drone, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(drone)));
        DroneMesh mesh = DroneMesh.get();
        mesh.draw("Drone", poses.last(), buffer, light, 0);
        if (drone.getAppearance() == 1) mesh.draw("Crate", poses.last(), buffer, light, 0);
        if (drone.getAppearance() == 2) mesh.draw("Barrel", poses.last(), buffer, light, 0);
        super.render(drone, yaw, partial, poses, buffers, light);
    }
}
