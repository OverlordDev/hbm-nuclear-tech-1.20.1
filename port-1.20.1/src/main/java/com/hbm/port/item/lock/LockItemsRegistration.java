package com.hbm.port.item.lock;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the lock item set from {@code ModItems}: the {@code pin} used for
 * pin-picking, the four padlocks ({@code padlock_rusty} lockMod 1, {@code padlock} 0.1,
 * {@code padlock_reinforced} 0.02, {@code padlock_unbreakable} 0, the last with no creative
 * tab in the original), the {@code key_kit} counterfeit-key kit and the
 * {@code upgrade_muffler} plug. All padlocks and the key kit stack to 1; the pin stacks
 * to 8, like the originals.
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes
 * {@link #register(IEventBus)}; the {@code registered} guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LockItemsRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModItems.pin}: plain item, stack size 8, consumed by pin-picking. */
    public static final RegistryObject<Item> PIN = ITEMS.register("pin",
            () -> new Item(new Item.Properties().stacksTo(8)));
    /** {@code ModItems.key_kit}: the counterfeit-key kit (texture {@code key_pair}). */
    public static final RegistryObject<Item> KEY_KIT = ITEMS.register("key_kit",
            () -> new ItemCounterfeitKeys(new Item.Properties().stacksTo(1)));
    /** {@code ModItems.padlock_rusty}: {@code new ItemLock(1)}. */
    public static final RegistryObject<Item> PADLOCK_RUSTY = ITEMS.register("padlock_rusty",
            () -> new ItemLock(new Item.Properties().stacksTo(1), 1.0D));
    /** {@code ModItems.padlock}: {@code new ItemLock(0.1)}. */
    public static final RegistryObject<Item> PADLOCK = ITEMS.register("padlock",
            () -> new ItemLock(new Item.Properties().stacksTo(1), 0.1D));
    /** {@code ModItems.padlock_reinforced}: {@code new ItemLock(0.02)}. */
    public static final RegistryObject<Item> PADLOCK_REINFORCED = ITEMS.register("padlock_reinforced",
            () -> new ItemLock(new Item.Properties().stacksTo(1), 0.02D));
    /** {@code ModItems.padlock_unbreakable}: {@code new ItemLock(0)}, no creative tab. */
    public static final RegistryObject<Item> PADLOCK_UNBREAKABLE = ITEMS.register("padlock_unbreakable",
            () -> new ItemLock(new Item.Properties().stacksTo(1), 0.0D));
    /** {@code ModItems.upgrade_muffler}: the muffler plug. */
    public static final RegistryObject<Item> UPGRADE_MUFFLER = ITEMS.register("upgrade_muffler",
            () -> new ItemMuffler(new Item.Properties()));

    private static boolean registered;

    private LockItemsRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(LockItemsRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
        event.accept(PIN);
        event.accept(KEY_KIT);
        event.accept(PADLOCK_RUSTY);
        event.accept(PADLOCK);
        event.accept(PADLOCK_REINFORCED);
        event.accept(UPGRADE_MUFFLER);
    }
}
