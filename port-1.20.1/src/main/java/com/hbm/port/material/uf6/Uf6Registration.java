package com.hbm.port.material.uf6;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Yellowcake item from {@code ModItems}: the original
 * {@code new Item().setUnlocalizedName("powder_yellowcake").setTextureName("hbm:powder_yellowcake")}
 * in {@code MainRegistry.partsTab}. There is no stack-size override, so the item keeps the vanilla
 * 64, and no special behaviour, so a plain {@code Item} is enough.
 *
 * <p>HbmPort is owned by the merge step and is not edited here; until the explicit call lands,
 * {@link Uf6RegistrationHook} registers this deferred register from the mod bus during mod
 * construction. The guard keeps a later double call harmless.</p>
 */
public final class Uf6Registration {
    /** {@code ModItems.powder_yellowcake}. */
    public static final String POWDER_YELLOWCAKE_NAME = "powder_yellowcake";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    public static final RegistryObject<Item> POWDER_YELLOWCAKE =
            ITEMS.register(POWDER_YELLOWCAKE_NAME, () -> new Item(new Item.Properties()));
    private static boolean registered;

    private Uf6Registration() { }

    /** Registers the item deferred register and the creative-tab listener. Safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Uf6Registration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(POWDER_YELLOWCAKE);
    }
}
