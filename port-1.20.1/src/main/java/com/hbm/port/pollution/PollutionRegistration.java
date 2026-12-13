package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registration of the pollution slice: the pollution detector item.
 *
 * <p>The saved data needs no registry entry because it lives in the per-level
 * {@code DimensionDataStorage}; the world tick and entity hooks are the {@code @EventBusSubscriber}
 * in {@link PollutionEvents}. The class itself subscribes to the mod bus, so the slice works even
 * though {@code HbmPort} is owned by the merge step and is not edited. {@link #register(IEventBus)}
 * is the usual explicit entry point and the guards make a second wiring a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PollutionRegistration {
    private static Item pollutionDetector;
    private static boolean detectorRegistered;
    private static boolean creativeAdded;
    private static boolean hooksAdded;

    public static void register(IEventBus modBus) {
        if (hooksAdded) return;
        hooksAdded = true;
        modBus.addListener(PollutionRegistration::onRegister);
        modBus.addListener(PollutionRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ITEM) || detectorRegistered) return;
        detectorRegistered = true;
        event.register(Registries.ITEM, new ResourceLocation(HbmPort.MOD_ID, "pollution_detector"), () -> {
            pollutionDetector = new PollutionDetectorItem(new Item.Properties().stacksTo(1));
            return pollutionDetector;
        });
    }

    @SubscribeEvent
    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES || creativeAdded) return;
        creativeAdded = true;
        if (pollutionDetector != null) event.accept(pollutionDetector);
    }

    /** Set from the registry event so tests and other slices can resolve the item without a RegistryObject. */
    public static Item detector() {
        return pollutionDetector;
    }

    private PollutionRegistration() { }
}
