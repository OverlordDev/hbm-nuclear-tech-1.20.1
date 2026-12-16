package com.hbm.port.item.rbmkpellet;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
 * Registration of the 32 {@code rbmk_pellet_*} items and the {@code RBMKFuelCraftingHandler}
 * special crafting recipe serializer. The original items were metadata subtypes of
 * {@code ItemRBMKPellet} in {@code MainRegistry.controlTab}; the port keeps one item id per
 * family and stores the damage state in the stack tag (see {@link RbmkPelletItem}). The creative
 * entries mirror the original {@code getSubItems}: states 0..9 for the 27 xenon families and
 * 0..4 for the five {@code disableXenon()} families, in original declaration order. The original
 * control tab has no 1.20.1 counterpart; like the existing RBMK fuel-rod items this slice uses
 * the ingredients tab.
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus. No ore-dictionary tags
 * existed for the pellets in the original.</p>
 */
public final class RbmkPelletRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final Map<RbmkPelletType, RegistryObject<Item>> ITEMS_BY_TYPE = new EnumMap<>(RbmkPelletType.class);

    public static final RegistryObject<RecipeSerializer<RbmkFuelCraftingRecipe>> RBMK_FUEL_CRAFTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("rbmk_fuel_crafting", () -> RbmkFuelCraftingRecipe.SERIALIZER);

    static {
        for (RbmkPelletType type : RbmkPelletType.values()) {
            ITEMS_BY_TYPE.put(type, ITEMS.register(type.id, () -> new RbmkPelletItem(new Item.Properties(), type)));
        }
    }

    private static boolean registered;

    private RbmkPelletRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(RbmkPelletRegistration::addCreativeItems);
    }

    public static Item item(RbmkPelletType type) {
        return ITEMS_BY_TYPE.get(type).get();
    }

    public static Map<RbmkPelletType, RegistryObject<Item>> allItems() {
        return Collections.unmodifiableMap(ITEMS_BY_TYPE);
    }

    public static List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (RbmkPelletType type : RbmkPelletType.values()) ids.add(type.id);
        return ids;
    }

    /** The 295 creative stacks of the original {@code getSubItems}, in declaration order. */
    public static List<ItemStack> creativeStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (RbmkPelletType type : RbmkPelletType.values()) {
            for (int state = 0; state < type.creativeStates(); state++) {
                stacks.add(RbmkPelletItem.make(type, state));
            }
        }
        return stacks;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.INGREDIENTS) return;
        for (ItemStack stack : creativeStacks()) event.accept(stack);
    }
}
