package com.hbm.port.item.med;

import com.hbm.port.HbmPort;
import com.hbm.port.material.medical.MedicalRegistration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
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
 * Medicine items from {@code ItemPill}, {@code ItemSyringe}, {@code ItemSimpleConsumable} and
 * {@code ItemLemon}: herbal paste, red pill, first aid kit, the metal and simple syringes and the
 * four IV bags, plus the estradiol, taint and potion-sickness effects they apply.
 *
 * <p>Already ported and therefore reused instead of duplicated (see {@code merge/meds/NOTES.md}):
 * {@code med_ipecac} and {@code med_ptsd} from the food slice
 * ({@code com.hbm.port.item.food.FoodRegistration}, hunger 50/49 is the whole expressible effect),
 * and the plain {@code syringe_empty} / {@code syringe_metal_empty} containers from
 * {@code MissingItems2Registration}. {@code syringe_mkunicorn} is not registered: its only branch
 * sets the unported MKU contagion property. Potion-sickness gating follows the medical slice:
 * the system is not ported and its config defaults to off, so it never blocks use here.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the guard makes a
 * second call harmless. The original consumable tab has no 1.20.1 equivalent; the items go to
 * {@link CreativeModeTabs#FOOD_AND_DRINKS}, like the medical slice.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MedRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> PILL_HERBAL = ITEMS.register("pill_herbal", PillHerbalItem::new);
    public static final RegistryObject<Item> PILL_RED = ITEMS.register("pill_red", PillRedItem::new);
    public static final RegistryObject<Item> MED_BAG = ITEMS.register("med_bag", MedBagItem::new);
    public static final RegistryObject<Item> SYRINGE_ANTIDOTE = ITEMS.register("syringe_antidote",
            () -> new SimpleSyringeItem(SimpleSyringeItem.Kind.ANTIDOTE, List.of("Removes all potion effects")));
    public static final RegistryObject<Item> SYRINGE_POISON = ITEMS.register("syringe_poison",
            () -> new SimpleSyringeItem(SimpleSyringeItem.Kind.POISON, List.of("Deadly")));
    public static final RegistryObject<Item> SYRINGE_AWESOME = ITEMS.register("syringe_awesome",
            () -> new SimpleSyringeItem(SimpleSyringeItem.Kind.AWESOME,
                    List.of("Every good effect for 50 seconds"), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SYRINGE_METAL_STIMPAK = ITEMS.register("syringe_metal_stimpak",
            () -> new MetalSyringeItem(5F, List.of(), List.of("Heals 2.5 hearts")));
    public static final RegistryObject<Item> SYRINGE_METAL_MEDX = ITEMS.register("syringe_metal_medx",
            () -> new MetalSyringeItem(0F,
                    List.of(new MetalSyringeItem.Spec(() -> MobEffects.DAMAGE_RESISTANCE, 4 * 60 * 20, 2)),
                    List.of("Resistance III for 4 minutes")));
    public static final RegistryObject<Item> SYRINGE_METAL_PSYCHO = ITEMS.register("syringe_metal_psycho",
            () -> new MetalSyringeItem(0F,
                    List.of(new MetalSyringeItem.Spec(() -> MobEffects.DAMAGE_RESISTANCE, 2 * 60 * 20, 0),
                            new MetalSyringeItem.Spec(() -> MobEffects.DAMAGE_BOOST, 2 * 60 * 20, 0)),
                    List.of("Resistance I for 2 minutes", "Strength I for 2 minutes")));
    public static final RegistryObject<Item> SYRINGE_METAL_SUPER = ITEMS.register("syringe_metal_super",
            () -> new MetalSyringeItem(25F,
                    List.of(new MetalSyringeItem.Spec(() -> MobEffects.MOVEMENT_SLOWDOWN, 10 * 20, 0)),
                    List.of("Heals 25 hearts", "Slowness I for 10 seconds")));
    public static final RegistryObject<Item> SYRINGE_TAINT = ITEMS.register("syringe_taint", TaintSyringeItem::new);
    public static final RegistryObject<Item> IV_EMPTY = ITEMS.register("iv_empty",
            () -> new IvItem(IvItem.Kind.DONATE_BLOOD));
    public static final RegistryObject<Item> IV_BLOOD = ITEMS.register("iv_blood",
            () -> new IvItem(IvItem.Kind.BLOOD));
    public static final RegistryObject<Item> IV_XP_EMPTY = ITEMS.register("iv_xp_empty",
            () -> new IvItem(IvItem.Kind.DRAIN_XP));
    public static final RegistryObject<Item> IV_XP = ITEMS.register("iv_xp",
            () -> new IvItem(IvItem.Kind.XP));

    /** {@code HbmPotion.estradiol}: beneficial, 0xEB2C2C, no per-tick effect in the original. */
    public static final RegistryObject<MobEffect> ESTRADIOL_EFFECT = EFFECTS.register("estradiol",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xEB2C2C) { });
    /** {@code HbmPotion.taint}: harmful, 0x800080; see {@link TaintMobEffect}. */
    public static final RegistryObject<MobEffect> TAINT_EFFECT = EFFECTS.register("taint", TaintMobEffect::new);
    /** {@code HbmPotion.potionsickness}: beneficial, 0xFF8080, marker only in the original. */
    public static final RegistryObject<MobEffect> POTION_SICKNESS_EFFECT = EFFECTS.register("potionsickness",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFF8080) { });

    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();

    static {
        ITEM_MAP.put("pill_herbal", PILL_HERBAL);
        ITEM_MAP.put("pill_red", PILL_RED);
        ITEM_MAP.put("med_bag", MED_BAG);
        ITEM_MAP.put("syringe_antidote", SYRINGE_ANTIDOTE);
        ITEM_MAP.put("syringe_poison", SYRINGE_POISON);
        ITEM_MAP.put("syringe_awesome", SYRINGE_AWESOME);
        ITEM_MAP.put("syringe_metal_stimpak", SYRINGE_METAL_STIMPAK);
        ITEM_MAP.put("syringe_metal_medx", SYRINGE_METAL_MEDX);
        ITEM_MAP.put("syringe_metal_psycho", SYRINGE_METAL_PSYCHO);
        ITEM_MAP.put("syringe_metal_super", SYRINGE_METAL_SUPER);
        ITEM_MAP.put("syringe_taint", SYRINGE_TAINT);
        ITEM_MAP.put("iv_empty", IV_EMPTY);
        ITEM_MAP.put("iv_blood", IV_BLOOD);
        ITEM_MAP.put("iv_xp_empty", IV_XP_EMPTY);
        ITEM_MAP.put("iv_xp", IV_XP);
    }

    /** The registered item for an id of this slice, or {@code null} outside it. */
    public static Item item(String path) {
        RegistryObject<Item> item = ITEM_MAP.get(path);
        return item == null ? null : item.get();
    }

    private static boolean registered;

    private MedRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener(MedRegistration::addCreativeItems);
    }

    /** An already-registered hbm item (containers reused from other slices), looked up at use time. */
    static Item existingItem(String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, path));
    }

    /** {@code ItemSimpleConsumable.tryAddItem}: inventory first, drop when full. */
    static void give(Player player, String itemPath) {
        ItemStack stack = new ItemStack(existingItem(itemPath));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    static MobEffect radxEffect() {
        return MedicalRegistration.RADX_EFFECT.get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(PILL_HERBAL);
            event.accept(PILL_RED);
            event.accept(MED_BAG);
            event.accept(SYRINGE_ANTIDOTE);
            event.accept(SYRINGE_POISON);
            event.accept(SYRINGE_AWESOME);
            event.accept(SYRINGE_METAL_STIMPAK);
            event.accept(SYRINGE_METAL_MEDX);
            event.accept(SYRINGE_METAL_PSYCHO);
            event.accept(SYRINGE_METAL_SUPER);
            event.accept(SYRINGE_TAINT);
            event.accept(IV_EMPTY);
            event.accept(IV_BLOOD);
            event.accept(IV_XP_EMPTY);
            event.accept(IV_XP);
        }
    }
}
