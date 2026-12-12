package com.hbm.port.machine.zirnox;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the ZIRNOX module. {@code HbmPort} must not be edited by this slice, so the
 * deferred registers are attached to the mod bus right after this mod's instance is constructed,
 * which is before {@code RegisterEvent} fills the registries.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZirnoxModEvents {
    private ZirnoxModEvents() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        ZirnoxRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
