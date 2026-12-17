package com.hbm.port.material.coltan;

import com.hbm.port.HbmPort;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * The needle of the coltan compass. {@code TextureColtass.updateCompass} turns a 32 frame strip: the target angle is
 * {@code -((yaw - 90) * pi / 180 - atan2(dz, dx))}, the displayed angle chases it with a velocity of a tenth of the error,
 * damped by 0.8, and anywhere but the overworld (or without a stored centre) the needle spins randomly.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ColtanCompassClient {
    private static double currentAngle;
    private static double angleDelta;
    private static long lastUpdate = Long.MIN_VALUE;

    private ColtanCompassClient() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ColtanRegistration.COLTAN_TOOL.get(),
                new ResourceLocation(HbmPort.MOD_ID, "angle"), (ClampedItemPropertyFunction) (stack, level, entity, seed) -> {
                    if (entity == null || level == null) return 0F;
                    double target;
                    if (level.dimension() == Level.OVERWORLD && stack.hasTag() && stack.getTag().contains(ColtanCompassItem.KEY_X)) {
                        double dx = stack.getTag().getInt(ColtanCompassItem.KEY_X) - entity.getX();
                        double dz = stack.getTag().getInt(ColtanCompassItem.KEY_Z) - entity.getZ();
                        double yaw = entity.getYRot() % 360.0D;
                        target = -((yaw - 90.0D) * Math.PI / 180.0D - Math.atan2(dz, dx));
                    } else {
                        target = Math.random() * Math.PI * 2.0D;
                    }
                    long time = level.getGameTime();
                    if (time != lastUpdate) {
                        lastUpdate = time;
                        step(target);
                    }
                    return (float) Mth.positiveModulo(currentAngle / (Math.PI * 2.0D), 1.0D);
                }));
    }

    /** One tick of the original smoothing. */
    static void step(double target) {
        double diff = target - currentAngle;
        while (diff < -Math.PI) diff += Math.PI * 2.0D;
        while (diff >= Math.PI) diff -= Math.PI * 2.0D;
        diff = Math.max(-1.0D, Math.min(1.0D, diff));
        angleDelta += diff * 0.1D;
        angleDelta *= 0.8D;
        currentAngle += angleDelta;
    }
}
