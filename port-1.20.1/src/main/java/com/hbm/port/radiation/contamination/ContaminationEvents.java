package com.hbm.port.radiation.contamination;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the contamination slice: the capability is attached to every living entity so
 * the original {@code HbmLivingProps} list survives entity save/load. The per-tick application is
 * not a separate listener; it runs inside {@code EntityRadiationHandler.tick} before the sickness
 * check, which preserves the original {@code EntityEffectHandler.onUpdate} order.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ContaminationEvents {
    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(HbmPort.MOD_ID, "contamination");

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof LivingEntity) {
            event.addCapability(CAPABILITY_ID, new EntityContamination());
        }
    }

    private ContaminationEvents() { }
}
