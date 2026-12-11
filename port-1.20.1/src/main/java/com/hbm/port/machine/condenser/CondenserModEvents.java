package com.hbm.port.machine.condenser;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;

/**
 * Registers the condenser without touching {@code HbmPort}.
 *
 * <p>Automatic event subscribers are attached to the mod's own event bus while the mod container
 * is constructed, and {@link FMLConstructModEvent} is dispatched at the end of that stage, before
 * the registry events. Resolving the container from {@link ModList} avoids relying on
 * {@code ModLoadingContext.get()} being bound to this mod during the parallel dispatch. Once the
 * parent integrates the feature into {@code HbmPort}, the idempotent
 * {@link CondenserRegistration#register(net.minecraftforge.eventbus.api.IEventBus)} guard keeps
 * this hook from registering twice.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CondenserModEvents {
    private CondenserModEvents() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        ModList.get().getModContainerById(HbmPort.MOD_ID)
                .filter(FMLModContainer.class::isInstance)
                .map(FMLModContainer.class::cast)
                .ifPresent(container -> CondenserRegistration.register(container.getEventBus()));
    }
}
