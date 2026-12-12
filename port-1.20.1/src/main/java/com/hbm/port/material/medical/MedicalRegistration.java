package com.hbm.port.material.medical;

import com.hbm.port.HbmPort;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Radiation medical consumables from {@code ItemSimpleConsumable}, {@code ItemPill},
 * {@code ModItems} and {@code HbmPotion}.
 *
 * <p>The three radaway items applied {@code HbmPotion.radaway}, whose
 * {@code performEffect} removed {@code level + 1} RAD every tick because
 * {@code HbmPotion.isReady} returned true unconditionally. Their 140, 350 and 500 tick
 * durations therefore remove exactly 140, 350 and 500 RAD, one point per tick. {@code radx} is
 * an {@code ItemPill} granting {@code HbmPotion.radx} for {@code 3 * 60 * 20} ticks at amplifier
 * 0; the original potion had no per-tick effect and was read by
 * {@code HazmatRegistry.getResistance} as a flat +0.2 radiation resistance. {@code pill_iodine}
 * removes the eight vanilla negative effects plus the radiation effect.</p>
 *
 * <p>HbmPort must not be edited by this slice, so
 * {@link com.hbm.port.radiation.RadiationRegistration} chains {@link #register(IEventBus)} the
 * same way HbmPort chains the radiation slice itself. The original consumable creative tab has
 * no 1.20.1 equivalent; the items go to {@link CreativeModeTabs#FOOD_AND_DRINKS}.</p>
 */
public final class MedicalRegistration {
    /** {@code ItemSimpleConsumable.init()}: doRadaway(stack, user, 140). */
    public static final int RADAWAY_TICKS = 140;
    /** doRadaway(stack, user, 350). */
    public static final int RADAWAY_STRONG_TICKS = 350;
    /** doRadaway(stack, user, 500). */
    public static final int RADAWAY_FLUSH_TICKS = 500;
    /** {@code ItemPill.onFoodEaten} for radx: 3 * 60 * 20 ticks at amplifier 0. */
    public static final int RADX_TICKS = 3 * 60 * 20;
    /** {@code HazmatRegistry.getResistance}: +0.2 while the radx effect is active. */
    public static final double RADX_RESISTANCE = 0.2D;

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> RADAWAY = ITEMS.register("radaway", () -> new RadAwayItem(RADAWAY_TICKS));
    public static final RegistryObject<Item> RADAWAY_STRONG = ITEMS.register("radaway_strong", () -> new RadAwayItem(RADAWAY_STRONG_TICKS));
    public static final RegistryObject<Item> RADAWAY_FLUSH = ITEMS.register("radaway_flush", () -> new RadAwayItem(RADAWAY_FLUSH_TICKS));
    public static final RegistryObject<Item> RADX = ITEMS.register("radx", RadxItem::new);
    public static final RegistryObject<Item> PILL_IODINE = ITEMS.register("pill_iodine", PillIodineItem::new);

    public static final RegistryObject<MobEffect> RADAWAY_EFFECT = EFFECTS.register("radaway", RadAwayMobEffect::new);
    public static final RegistryObject<MobEffect> RADX_EFFECT = EFFECTS.register("radx", RadxMobEffect::new);

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener(MedicalRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(RADAWAY);
            event.accept(RADAWAY_STRONG);
            event.accept(RADAWAY_FLUSH);
            event.accept(RADX);
            event.accept(PILL_IODINE);
        }
    }

    private MedicalRegistration() { }
}
