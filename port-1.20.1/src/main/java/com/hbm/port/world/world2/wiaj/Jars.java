package com.hbm.port.world.world2.wiaj;

import com.hbm.port.HbmPort;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.wiaj.cannery.Jars}: the ten canning-scene registrations in the
 * original insertion order, keyed by the port item id of each original
 * {@code ComparableStack} key ({@code plant_item} MUSTARDWILLOW and {@code plant_flower} CD0 are
 * flattened port ids {@code hbm:plant_item_mustardwillow} and {@code hbm:plant_flower_cd0}).
 * Both willow keys map to a fresh {@link CanneryWillow}.
 */
public final class Jars {
    public static final Map<ResourceLocation, CanneryBase> canneries = new LinkedHashMap<>();
    private static boolean initialised;

    private Jars() { }

    public static void initJars() {
        if (initialised) return;
        initialised = true;
        put("heater_firebox", new CanneryFirebox());
        put("machine_stirling", new CanneryStirling());
        put("machine_stirling_steel", new CanneryStirling());
        put("machine_gascent", new CanneryCentrifuge());
        put("machine_fel", new CannerySILEX());
        put("machine_silex", new CannerySILEX());
        put("foundry_channel", new CanneryFoundryChannel());
        put("machine_crucible", new CanneryCrucible());
        put("plant_item_mustardwillow", new CanneryWillow());
        put("plant_flower_cd0", new CanneryWillow());
    }

    private static void put(String path, CanneryBase cannery) {
        canneries.put(new ResourceLocation(HbmPort.MOD_ID, path), cannery);
    }

    public static Map<ResourceLocation, CanneryBase> canneries() {
        initJars();
        return Collections.unmodifiableMap(canneries);
    }

    /** Original {@code Jars.canneries.get(new ComparableStack(stack))}. */
    public static CanneryBase getCannery(ItemStack stack) {
        initJars();
        if (stack.isEmpty()) return null;
        return canneries.get(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static CanneryBase getCannery(ResourceLocation itemId) {
        initJars();
        return canneries.get(itemId);
    }
}
