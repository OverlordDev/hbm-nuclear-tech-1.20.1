package com.hbm.port.item.breedrod;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the one real original {@code rod_*} item missing from the port:
 * {@code ModItems.rod_of_discord} ({@code ItemDiscord}, stack 1, original consumable tab mapped
 * to {@code TOOLS_AND_UTILITIES}, {@code setFull3D} mapped to the handheld item model).
 *
 * <p>The other 71 old-format {@code item.rod_*.name} keys in the original lang files are
 * orphan legacy strings: 1.7.10 {@code ModItems} never declares or registers them, no texture,
 * model, recipe or Java reference exists ({@code ItemBreedingRod} uses metadata subtypes whose
 * lang keys are {@code item.rod.<type>.name}, already ported as the 51 flat
 * {@code rod_<type>}/{@code rod_dual_<type>}/{@code rod_quad_<type>} items). They are therefore
 * deliberately not registered; see {@code merge/breedrod1/NOTES.md}.</p>
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus.</p>
 */
public final class BreedRodRegistration {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModItems.rod_of_discord}: stack 1, no crafting remainder. */
    public static final RegistryObject<Item> ROD_OF_DISCORD = ITEMS.register("rod_of_discord",
            () -> new DiscordRodItem(new Item.Properties().stacksTo(1)));

    private static boolean registered;

    private BreedRodRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(BreedRodRegistration::addCreativeItems);
    }

    /** The item of this slice for an id, or {@code null} outside it. */
    public static Item item(String id) {
        return "rod_of_discord".equals(id) ? ROD_OF_DISCORD.get() : null;
    }

    /** Everything this slice contributes to the creative screen, in registration order. */
    public static List<Item> creativeItems() {
        return List.of(ROD_OF_DISCORD.get());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) creativeItems().forEach(event::accept);
    }
}
