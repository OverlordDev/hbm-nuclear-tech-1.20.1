package com.hbm.port.block.gases;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge-bus side of the gas slice: attaches {@link GasExposure} to every living entity. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GasesEvents {
    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(HbmPort.MOD_ID, "gas_exposure");

    private GasesEvents() { }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof LivingEntity) event.addCapability(CAPABILITY_ID, new GasExposure());
    }
}
