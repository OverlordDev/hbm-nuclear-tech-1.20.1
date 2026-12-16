package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorMaterial;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Items of the jungle2 slice: the secret booklet, the lore booklet, the four Trenchmaster
 * armor pieces (so the red-room armor pile rolls the original suit instead of falling back
 * to NCRPA every time) and the remaining flattened {@code item_secret} subtypes.
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} in this isolated worktree and also exposes the guarded
 * {@link #register(IEventBus)} entry point the merge step may call instead.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Jungle2Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    /** {@code ModItems.book_secret}: {@code ItemCustomLore}, hidden from creative (polaroid tab aside). */
    public static final RegistryObject<Item> BOOK_SECRET = ITEMS.register("book_secret", SecretBookItem::new);
    /** {@code ModItems.book_lore}: {@code ItemBookLore}, hidden from creative. */
    public static final RegistryObject<Item> BOOK_LORE = ITEMS.register("book_lore", BookLoreItem::new);
    /** {@code ModItems.item_secret} subtypes not yet flattened by the stones slice. */
    public static final RegistryObject<Item> SECRET_ABERRATOR = ITEMS.register("item_secret_aberrator", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SECRET_FOLLY = ITEMS.register("item_secret_folly", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SECRET_GLOB = ITEMS.register("item_secret_glob", () -> new Item(new Item.Properties()));

    /**
     * {@code HBM_TRENCH}: durability factor 150, defense {3, 8, 6, 3}, enchantment 0, iron
     * repair plate ({@code plate_iron}).
     */
    public static final HbmArmorMaterial TRENCH_MATERIAL = new HbmArmorMaterial("hbm_trench", 150,
            Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6,
                    ArmorItem.Type.BOOTS, 3),
            0, SoundEvents.ARMOR_EQUIP_IRON, () -> item("plate_iron"), 0F, 0F);

    /**
     * The helmet's {@code ArmorFSB} values, cloned onto every piece in the original:
     * strength/dig/jump/speed effects for 20 ticks, rad resist 1.0, step size 1 and the
     * {@code FULL_PACKAGE} hazard classes. VATS and the hat-hide flag have no port
     * {@code ArmorAbilities} field and are dropped, like every other set's.
     */
    public static final ArmorAbilities TRENCH_ABILITIES = ArmorAbilities.builder()
            .addEffect(MobEffects.DAMAGE_BOOST, 20, 2)
            .addEffect(MobEffects.DIG_SPEED, 20, 1)
            .addEffect(MobEffects.JUMP, 20, 1)
            .addEffect(MobEffects.MOVEMENT_SPEED, 20, 0)
            .setStepSize(1)
            .setRadResist(1.0D)
            .setHazardClass(ArmorAbilities.HazardClass.PARTICLE_COARSE, ArmorAbilities.HazardClass.PARTICLE_FINE,
                    ArmorAbilities.HazardClass.GAS_LUNG, ArmorAbilities.HazardClass.BACTERIA,
                    ArmorAbilities.HazardClass.GAS_BLISTERING, ArmorAbilities.HazardClass.GAS_MONOXIDE,
                    ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND)
            .build();

    public static final RegistryObject<Item> TRENCH_HELMET = trench("trenchmaster_helmet", ArmorItem.Type.HELMET, "starmetal_1");
    public static final RegistryObject<Item> TRENCH_PLATE = trench("trenchmaster_plate", ArmorItem.Type.CHESTPLATE, "starmetal_1");
    public static final RegistryObject<Item> TRENCH_LEGS = trench("trenchmaster_legs", ArmorItem.Type.LEGGINGS, "starmetal_2");
    public static final RegistryObject<Item> TRENCH_BOOTS = trench("trenchmaster_boots", ArmorItem.Type.BOOTS, "starmetal_1");

    /** The four red-room armor-pile pieces, in the original loot order. */
    public static final List<String> TRENCH_PIECES = List.of("trenchmaster_helmet", "trenchmaster_plate", "trenchmaster_legs", "trenchmaster_boots");

    private Jungle2Registration() { }

    private static RegistryObject<Item> trench(String id, ArmorItem.Type type, String texture) {
        return ITEMS.register(id, () -> new TrenchmasterArmorItem(TRENCH_MATERIAL, type,
                "hbm:textures/armor/" + texture + ".png", TRENCH_ABILITIES, new Item.Properties().stacksTo(1)));
    }

    static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }

    static Item item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(id(path));
        return item == null ? Items.AIR : item;
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        ITEMS.register(bus);
        bus.addListener(Jungle2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        event.accept(TRENCH_HELMET);
        event.accept(TRENCH_PLATE);
        event.accept(TRENCH_LEGS);
        event.accept(TRENCH_BOOTS);
    }
}
