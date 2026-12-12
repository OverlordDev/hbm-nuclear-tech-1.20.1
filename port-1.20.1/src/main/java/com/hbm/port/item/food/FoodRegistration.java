package com.hbm.port.item.food;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BowlFoodItem;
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
 * Food and edible consumables from 1.7.10 {@code ModItems} and
 * {@code ItemConserve.EnumFoodType}.
 *
 * <p>Every entry is the original nutrition value and saturation modifier (the second
 * {@code ItemFood} constructor argument, not the final saturation points), the original stack
 * size, and the original potion effects with their exact 1.7.10 duration and amplifier. Items
 * whose original class had container, explosion, subtype-render, armour-recharge, radiation or
 * other custom logic are documented in {@code merge/food/NOTES.md} and are not registered.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited. This class therefore
 * self-registers from {@link FMLConstructModEvent} and also exposes the usual
 * {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FoodRegistration {
    /** One original potion effect: effect, duration in ticks, 0-based amplifier and chance. */
    public record EffectSpec(MobEffect effect, int duration, int amplifier, float chance) { }

    /** One original food item: registry id, texture, nutrition, saturation modifier and effects. */
    public record FoodSpec(String id, String texture, int nutrition, float saturation, int stack,
                           boolean alwaysEdible, boolean bowl, List<EffectSpec> effects) { }

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();

    public static final List<FoodSpec> FOODS = List.of(
            // Vanilla ItemFood and ItemLemon entries from ModItems.init().
            spec("ingot_smore", 10, 20F),
            spec("lemon", 3, 0.5F),
            spec("definitelyfood", 3, 0.5F),
            spec("med_ipecac", "med_ipecac_new", 0, 0F, 64, false, false, effect(MobEffects.HUNGER, 50, 49)),
            spec("med_ptsd", "med_ptsd_new", 0, 0F, 64, false, false, effect(MobEffects.HUNGER, 50, 49)),
            spec("loops", 4, 0.25F),
            spec("loop_stew", 10, 0.5F, 1, false, true,
                    effect(MobEffects.REGENERATION, 400, 1),
                    effect(MobEffects.DAMAGE_RESISTANCE, 1200, 2),
                    effect(MobEffects.MOVEMENT_SPEED, 1200, 1),
                    effect(MobEffects.DAMAGE_BOOST, 400, 2)),
            spec("spongebob_macaroni", 5, 1F),
            spec("bio_wafer", 4, 2F),
            spec("fooditem", 2, 5F),
            spec("twinkie", 3, 0.25F),
            spec("static_sandwich", 6, 1F),
            spec("pudding", 6, 1F),
            spec("nugget", 200, 1F),
            spec("cheese", 5, 0.75F),
            spec("cheese_quesadilla", "quesadilla", 8, 1F),
            spec("glyphid_meat", 3, 0.5F),
            spec("glyphid_meat_grilled", 8, 0.75F, effect(MobEffects.DAMAGE_BOOST, 180, 1)),
            spec("cotton_candy", 5, 0.6F, 64, true, false,
                    effect(MobEffects.POISON, 300, 0),
                    effect(MobEffects.WITHER, 100, 0),
                    effect(MobEffects.WEAKNESS, 500, 2),
                    effect(MobEffects.MOVEMENT_SPEED, 500, 2),
                    effect(MobEffects.DAMAGE_RESISTANCE, 600, 4)),
            spec("glowing_stew", 6, 0.6F, 1, false, true),
            spec("balefire_scrambled", 6, 0.6F, 1, false, true),
            spec("balefire_and_ham", 6, 0.6F, 1, false, true),
            spec("apple_euphemium", 20, 100F, 1, true, false,
                    effect(MobEffects.DAMAGE_RESISTANCE, 2147483647, 120),
                    effect(MobEffects.FIRE_RESISTANCE, 2147483647, 0),
                    effect(MobEffects.SATURATION, 2147483647, 120)),
            spec("schnitzel_vegan", 0, 0.6F, 64, false, false,
                    effect(MobEffects.BLINDNESS, 200, 0),
                    effect(MobEffects.CONFUSION, 600, 0),
                    effect(MobEffects.HUNGER, 3600, 4),
                    effect(MobEffects.WITHER, 60, 0)),
            spec("mucho_mango", 10, 0.6F, 64, true, false, effect(MobEffects.MOVEMENT_SPEED, 200, 0)),
            // ItemConserve.EnumFoodType. BHOLE, RECURSION and FIST need the original vortex,
            // self-duplication and magic-damage logic and are skipped.
            spec("canned_beef", 8, 0.75F),
            spec("canned_tuna", 4, 0.75F),
            spec("canned_mystery", 6, 0.5F),
            spec("canned_pashtet", 4, 0.5F),
            spec("canned_cheese", 3, 1F),
            spec("canned_slime", 15, 5F),
            spec("canned_milk", 5, 0.25F),
            spec("canned_ass", 6, 0.75F),
            // The original enum literally contains 075F, which Java reads as 75.0F.
            spec("canned_pizza", 8, 75F),
            spec("canned_tube", 2, 0.25F),
            spec("canned_tomato", 4, 0.5F),
            spec("canned_asbestos", 7, 1F),
            spec("canned_hotdogs", 5, 0.75F),
            spec("canned_leftovers", 1, 0.1F),
            spec("canned_yogurt", 3, 0.5F),
            spec("canned_stew", 5, 0.5F),
            spec("canned_chinese", 6, 0.1F),
            spec("canned_oil", 3, 1F),
            spec("canned_spam", 8, 1F),
            spec("canned_fried", 10, 0.75F),
            spec("canned_napalm", 6, 1F),
            spec("canned_diesel", 6, 1F),
            spec("canned_kerosene", 6, 1F),
            spec("canned_bark", 2, 1F));

    static {
        for (FoodSpec spec : FOODS) {
            ITEM_MAP.put(spec.id(), ITEMS.register(spec.id(), () -> create(spec)));
        }
    }

    private static boolean registered;

    private FoodRegistration() { }

    private static FoodSpec spec(String id, int nutrition, float saturation, EffectSpec... effects) {
        return spec(id, id, nutrition, saturation, 64, false, false, effects);
    }

    private static FoodSpec spec(String id, String texture, int nutrition, float saturation,
                                 EffectSpec... effects) {
        return spec(id, texture, nutrition, saturation, 64, false, false, effects);
    }

    private static FoodSpec spec(String id, int nutrition, float saturation, int stack,
                                 boolean alwaysEdible, boolean bowl, EffectSpec... effects) {
        return new FoodSpec(id, id, nutrition, saturation, stack, alwaysEdible, bowl, List.of(effects));
    }

    private static FoodSpec spec(String id, String texture, int nutrition, float saturation, int stack,
                                 boolean alwaysEdible, boolean bowl, EffectSpec... effects) {
        return new FoodSpec(id, texture, nutrition, saturation, stack, alwaysEdible, bowl, List.of(effects));
    }

    private static EffectSpec effect(MobEffect effect, int duration, int amplifier) {
        return new EffectSpec(effect, duration, amplifier, 1F);
    }

    private static Item create(FoodSpec spec) {
        Item.Properties properties = new Item.Properties().stacksTo(spec.stack()).food(food(spec));
        return spec.bowl() ? new BowlFoodItem(properties) : new Item(properties);
    }

    private static FoodProperties food(FoodSpec spec) {
        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(spec.nutrition())
                .saturationMod(spec.saturation());
        if (spec.alwaysEdible()) builder.alwaysEat();
        for (EffectSpec effect : spec.effects()) {
            builder.effect(() -> new MobEffectInstance(effect.effect(), effect.duration(), effect.amplifier()),
                    effect.chance());
        }
        return builder.build();
    }

    /** Registers the slice on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(FoodRegistration::addCreativeItems);
    }

    /** HbmPort is not edited by this slice; FMLConstructModEvent fires before the registries. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) creativeItems().forEach(event::accept);
    }
}
