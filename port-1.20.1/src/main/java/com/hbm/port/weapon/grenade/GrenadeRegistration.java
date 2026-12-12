package com.hbm.port.weapon.grenade;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the universal grenade system: the shell/filling/fuze/extra components, the
 * universal grenade, the thrown entity, the submunition entity and the assembly recipe serializer.
 *
 * <p>The 1.7.10 {@code ItemEnumMulti} items stored the subtype in metadata; the port registers one
 * item per enum constant ({@code grenade_shell_frag}, {@code grenade_filling_he}, ...) and keeps the
 * original ordinals inside the grenade NBT. Shells use their original per-shell stack limit (4, 4, 2,
 * 1); every other component keeps the original stack size of 64.</p>
 */
public final class GrenadeRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);

    public static final Map<GrenadeShell, RegistryObject<Item>> SHELLS = new EnumMap<>(GrenadeShell.class);
    public static final Map<GrenadeFilling, RegistryObject<Item>> FILLINGS = new EnumMap<>(GrenadeFilling.class);
    public static final Map<GrenadeFuze, RegistryObject<Item>> FUZES = new EnumMap<>(GrenadeFuze.class);
    public static final Map<GrenadeExtra, RegistryObject<Item>> EXTRAS = new EnumMap<>(GrenadeExtra.class);

    public static final RegistryObject<Item> GRENADE_UNIVERSAL = ITEMS.register("grenade_universal",
            ItemGrenadeUniversal::new);

    public static final RegistryObject<EntityType<EntityGrenadeUniversal>> GRENADE_ENTITY =
            ENTITY_TYPES.register("entity_grenade_universal",
                    () -> EntityType.Builder.<EntityGrenadeUniversal>of(EntityGrenadeUniversal::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("entity_grenade_universal"));

    public static final RegistryObject<EntityType<GrenadePelletEntity>> GRENADE_PELLET =
            ENTITY_TYPES.register("grenade_pellet",
                    () -> EntityType.Builder.<GrenadePelletEntity>of(GrenadePelletEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("grenade_pellet"));

    public static final RegistryObject<RecipeSerializer<GrenadeAssemblyRecipe>> ASSEMBLY_SERIALIZER =
            RECIPE_SERIALIZERS.register("grenade_assembly", () -> GrenadeAssemblyRecipe.SERIALIZER);

    private static boolean registered;

    static {
        for (GrenadeShell shell : GrenadeShell.values()) {
            SHELLS.put(shell, ITEMS.register(shell.id(), () -> new ItemGrenadeShell(shell)));
        }
        for (GrenadeFilling filling : GrenadeFilling.values()) {
            FILLINGS.put(filling, ITEMS.register(filling.id(), () -> new ItemGrenadeFilling(filling)));
        }
        for (GrenadeFuze fuze : GrenadeFuze.values()) {
            FUZES.put(fuze, ITEMS.register(fuze.id(), () -> new ItemGrenadeFuze(fuze)));
        }
        for (GrenadeExtra extra : GrenadeExtra.values()) {
            EXTRAS.put(extra, ITEMS.register(extra.id(), () -> new ItemGrenadeExtra(extra)));
        }
    }

    private GrenadeRegistration() { }

    /** Registers everything on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(GrenadeRegistration::addCreativeItems);
    }

    public static Item shellItem(GrenadeShell shell) { return SHELLS.get(shell).get(); }
    public static Item fillingItem(GrenadeFilling filling) { return FILLINGS.get(filling).get(); }
    public static Item fuzeItem(GrenadeFuze fuze) { return FUZES.get(fuze).get(); }
    public static Item extraItem(GrenadeExtra extra) { return EXTRAS.get(extra).get(); }

    /** Every component item, in the original enum order. */
    public static List<Item> componentItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : SHELLS.values()) items.add(item.get());
        for (RegistryObject<Item> item : FILLINGS.values()) items.add(item.get());
        for (RegistryObject<Item> item : FUZES.values()) items.add(item.get());
        for (RegistryObject<Item> item : EXTRAS.values()) items.add(item.get());
        return items;
    }

    /**
     * The original {@code getSubItems} matrix: every shell with every compatible filling, every
     * fuze, and every extra (475 stacks).
     */
    public static List<ItemStack> universalVariants() {
        List<ItemStack> stacks = new ArrayList<>();
        for (GrenadeShell shell : GrenadeShell.values()) {
            for (GrenadeFilling filling : GrenadeFilling.values()) {
                if (!filling.compatibleShells().contains(shell)) continue;
                for (GrenadeFuze fuze : GrenadeFuze.values()) {
                    stacks.add(ItemGrenadeUniversal.make(shell, filling, fuze));
                    for (GrenadeExtra extra : GrenadeExtra.values()) {
                        stacks.add(ItemGrenadeUniversal.make(shell, filling, fuze, extra));
                    }
                }
            }
        }
        return stacks;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        componentItems().forEach(event::accept);
        universalVariants().forEach(event::accept);
    }
}
