package com.hbm.port.item.recipes2;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import java.util.List;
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
 * The two forcefield upgrade items the soldering recipes were blocked on:
 * {@code ModItems.upgrade_radius} and {@code ModItems.upgrade_health}. Both use the plain
 * {@code ItemMachineUpgrade()} constructor in 1.7.10, i.e. type {@code SPECIAL}, tier 0, with
 * the stack size then raised to 16; they sit in the original control tab, mapped to the
 * ingredients tab like the other machine upgrades. Their textures are byte-identical copies
 * of the originals. The original GUI tooltip lines (range/health and consumption deltas) are
 * not ported: the port {@code MachineUpgradeItem} carries no tooltip text.
 *
 * <p>{@code HbmPort} is merge-owned and is not edited in this worktree: this class
 * self-registers from {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber}
 * and also exposes {@link #register(IEventBus)}; the {@code registered} guard makes a second
 * call harmless. Merge step: optionally call {@code Recipes2Registration.register(modBus)}
 * from {@code HbmPort}.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Recipes2Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModItems.upgrade_radius}: SPECIAL tier 0, stacks to 16. */
    public static final RegistryObject<Item> UPGRADE_RADIUS = ITEMS.register("upgrade_radius",
            () -> new MachineUpgradeItem(new Item.Properties().stacksTo(16), MachineUpgradeItem.UpgradeType.SPECIAL, 0));
    /** {@code ModItems.upgrade_health}: SPECIAL tier 0, stacks to 16. */
    public static final RegistryObject<Item> UPGRADE_HEALTH = ITEMS.register("upgrade_health",
            () -> new MachineUpgradeItem(new Item.Properties().stacksTo(16), MachineUpgradeItem.UpgradeType.SPECIAL, 0));

    private static boolean registered;

    private Recipes2Registration() { }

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
        modBus.addListener(Recipes2Registration::addCreativeItems);
    }

    /** Everything this slice contributes to the creative screen, in registration order. */
    public static List<Item> creativeItems() {
        return List.of(UPGRADE_RADIUS.get(), UPGRADE_HEALTH.get());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
