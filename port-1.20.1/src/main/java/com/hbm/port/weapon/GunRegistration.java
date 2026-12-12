package com.hbm.port.weapon;

import com.hbm.port.HbmPort;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the Sedna-derived gun framework and the B92 pilot weapon.
 *
 * <p>HbmPort must not be edited by this slice, so {@link com.hbm.port.material.tool.ToolRegistration}
 * chains {@link #register(IEventBus)} the same way it already chains other registration classes.
 * The original weapon creative tab has no 1.20.1 equivalent; both items go to
 * {@link CreativeModeTabs#COMBAT}.</p>
 */
public final class GunRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /**
     * {@code GunB92}: {@code dmgMin = 16}, {@code dmgMax = 28}; the projectile constructor uses
     * {@code 3.0F} which {@code EntityB92Beam} multiplies by {@code 1.5F}; {@code setThrowableHeading}
     * is called with inaccuracy {@code 1.0F}; gravity 0 and a 100 tick lifetime.
     */
    public static final BulletConfig B92_BULLET = new BulletConfig()
            .setVel(B92BeamEntity.SPEED)
            .setSpread(B92BeamEntity.INACCURACY)
            .setDamage(16F, 28F)
            .setDamageMult(1F)
            .setWear(0F)
            .setKnockback(0F)
            .setHeadshot(1F)
            .setGrav(0D)
            .setLife(B92BeamEntity.MAX_LIFE)
            .setProjectiles(1)
            .setImpactsEntities(true)
            .setDoesPenetrate(false)
            .setSelfDamageDelay(5);

    /**
     * {@code GunB92}: no durability (the original called {@code damageItem} on an item without a
     * max damage value, which is a no-op), no draw delay, a single receiver fed by the 0..10
     * built-in energy magazine.
     */
    public static final GunConfig B92_CONFIG = new GunConfig()
            .dura(0F)
            .draw(0)
            .rec(new Receiver(0)
                    .dmg(1F)
                    .delay(0)
                    .dry(0)
                    .rounds(1)
                    .split(1F)
                    .spread(0F)
                    .spreadAmmo(1F)
                    .spreadHipfire(0F)
                    .spreadDurability(0F)
                    .auto(false)
                    .dryfire(true)
                    .mag(new MagazineEnergy(ItemGunB92.MAX_CHARGE, B92_BULLET)));

    public static final RegistryObject<Item> GUN_B92 = ITEMS.register("gun_b92",
            () -> new ItemGunB92(new Item.Properties(), B92_CONFIG));
    public static final RegistryObject<Item> GUN_B92_AMMO = ITEMS.register("gun_b92_ammo",
            () -> new GunB92CellItem(new Item.Properties()));

    public static final RegistryObject<EntityType<B92BeamEntity>> B92_BEAM = ENTITY_TYPES.register("b92_beam",
            () -> EntityType.Builder.<B92BeamEntity>of(B92BeamEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("b92_beam"));

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(GunRegistration::addCreativeItems);
        /* HbmPort must not be edited, so the 9mm slice hangs off this registration chain. */
        Guns3Registration.register(modBus);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(GUN_B92);
            event.accept(GUN_B92_AMMO);
        }
    }

    private GunRegistration() { }
}
