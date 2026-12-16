package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.Guidance;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Seventh weapon slice: the rocket-launcher family of {@code XFactoryRocket} and the rounds they
 * fire.
 *
 * <p>Transferred exactly: the six launchers' quality, durability, draw/inspect timings, receiver
 * damage, fire/dry delay, spread and hipfire spread, reload begin/cycle/end, jam duration, magazine
 * kind and capacity, muzzle offsets, fire sound/volume/pitch and default ammo; the five
 * {@code rocket_template} rounds, the fliegerfaust micro rocket, the RPZB/quadro/missile-launcher
 * clones and the laser beam config; the 300/400 tick lifetimes, 0/7 velocity, 0 gravity, 0.4 per
 * tick acceleration with the 7 and 4 caps, 10 tick self-damage delay, impact lambdas with their
 * 5/3.5/3/1.5 radii, 1/0.5/0.75 damage multipliers and the 300/600 tick lingering fires.</p>
 *
 * <p>The {@code ServerConfig} wrappers are absent, so the class constants hold the original defaults
 * ({@code GUN_PANZERSCHRECK_DAMAGE = 25F}, {@code GUN_STINGER_DAMAGE = 35F},
 * {@code GUN_QUADRO_DAMAGE = 40F}, {@code GUN_FLIEGERFAUST_DAMAGE = 15F},
 * {@code GUN_MISSILE_LAUNCHER_DAMAGE = 50F}, {@code GUN_LASER_DAMAGE = 75F}).</p>
 *
 * <p>Not ported: 3D models/animation buses, recoil, crosshairs, scopes, weapon mods, the keybind
 * layer (the fliegerfaust's "salvo all nine" secondary action and the aim-based lock-on keybinds),
 * the 60 tick Stinger lock progress (the laser's red-brick "corrupted" shaft is wired by the
 * jungle2 slice through {@code BulletConfig.corrupted}). Lock-on is
 * acquired on the trigger pull instead, see {@link RocketGuidance}. The six guns therefore use the
 * original fallback sprite {@code gun_darter}.</p>
 *
 * <p>No recipes: the original launcher recipes need the unported weapon-part chain
 * ({@code DESH.heavyBarrel()}, {@code WEAPONSTEEL.mechanism()}, {@code ANY_PLASTIC.grip()}, ...)
 * and advanced circuits, and the rocket rounds come from the unported ammo press. All twelve items
 * are creative-only.</p>
 */
public final class RocketsRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured damages */

    /** {@code XFactoryRocket.GUN_PANZERSCHRECK_DAMAGE} default. */
    public static final float PANZERSCHRECK_DAMAGE = 25F;
    /** {@code XFactoryRocket.GUN_STINGER_DAMAGE} default. */
    public static final float STINGER_DAMAGE = 35F;
    /** {@code XFactoryRocket.GUN_QUADRO_DAMAGE} default. */
    public static final float QUADRO_DAMAGE = 40F;
    /** {@code XFactoryRocket.GUN_FLIEGERFAUST_DAMAGE} default. */
    public static final float FLIEGERFAUST_DAMAGE = 15F;
    /** {@code XFactoryRocket.GUN_MISSILE_LAUNCHER_DAMAGE} default. */
    public static final float MISSILE_LAUNCHER_DAMAGE = 50F;
    /** {@code XFactoryRocket.GUN_LASER_DAMAGE} default. */
    public static final float LASER_DAMAGE = 75F;

    /* ------------------------------------------------------------------ rocket configs */

    /** {@code baseRocket}: life 300, self-damage delay 10, velocity 0, gravity 0, accel lambda. */
    public static final BulletConfig BASE_ROCKET = new BulletConfig()
            .setLife(300).setSelfDamageDelay(10).setVel(0F).setGrav(0D)
            .setRocket(RocketEntity.ACCEL_CAP, Guidance.NONE);

    /** {@code rocket_template}: HE, HEAT, DEMO, INC and phosphorus, in the original order. */
    public static final BulletConfig[] ROCKET_TEMPLATE = {
            BASE_ROCKET.clone().setAmmo(EnumAmmo.ROCKET_HE).setImpact(ImpactEffect.ROCKET_HE),
            BASE_ROCKET.clone().setAmmo(EnumAmmo.ROCKET_HEAT).setDamageMult(0.5F)
                    .setImpact(ImpactEffect.ROCKET_HEAT),
            BASE_ROCKET.clone().setAmmo(EnumAmmo.ROCKET_DEMO).setDamageMult(0.75F)
                    .setImpact(ImpactEffect.ROCKET_DEMO),
            BASE_ROCKET.clone().setAmmo(EnumAmmo.ROCKET_INC).setDamageMult(0.75F)
                    .setImpact(ImpactEffect.ROCKET_INC),
            BASE_ROCKET.clone().setAmmo(EnumAmmo.ROCKET_PHOSPHORUS).setDamageMult(0.75F)
                    .setImpact(ImpactEffect.ROCKET_PHOSPHORUS)};

    /** {@code makeRPZB}: plain clone. */
    public static final BulletConfig[] ROCKET_RPZB = cloneAll(ROCKET_TEMPLATE, 300, RocketEntity.ACCEL_CAP,
            Guidance.NONE);
    /** {@code makeQD}: life 400, {@code LAMBDA_STEERING_ACCELERATE}. */
    public static final BulletConfig[] ROCKET_QD = cloneAll(ROCKET_TEMPLATE, 400, RocketEntity.STEERING_CAP,
            Guidance.AIM);
    /** {@code makeML}: plain clone. */
    public static final BulletConfig[] ROCKET_ML = cloneAll(ROCKET_TEMPLATE, 300, RocketEntity.ACCEL_CAP,
            Guidance.NONE);

    /** {@code rocket_ff}: velocity 7, no accel lambda, tiny explosion, micro rocket ammo. */
    public static final BulletConfig ROCKET_FF = BASE_ROCKET.clone().setAmmo(EnumAmmo.ROCKET_MICRO)
            .setVel(7F).setRocket(0F, Guidance.NONE).setImpact(ImpactEffect.ROCKET_MICRO);

    /**
     * {@code XFactoryRocket.laser}: redstone-fed hitscan beam, subatomic damage class, 1 block
     * explosion on impact.
     */
    public static final BulletConfig LASER = new BulletConfig()
            .setItem(Items.REDSTONE)
            .setupDamageClass(DamageClass.SUBATOMIC)
            .setBeam()
            .setSpread(0F)
            .setLife(5)
            .setDoesPenetrate(true)
            .setBeamImpact(BeamImpact.ROCKET_LASER)
            .setCorrupted(true);

    private static BulletConfig[] cloneAll(BulletConfig[] source, int life, float maxAccel, Guidance guidance) {
        BulletConfig[] clones = new BulletConfig[source.length];
        for (int i = 0; i < source.length; i++) {
            clones[i] = source[i].clone().setLife(life).setRocket(maxAccel, guidance);
        }
        return clones;
    }

    /* ------------------------------------------------------------------ gun configs */

    /** {@code gun_panzerschreck}: dura 300, draw 7, inspect 40, damage 25, delay 5, reload 50, jam 40, mag 1. */
    public static final GunConfig PANZERSCHRECK_CONFIG = new GunConfig().dura(300F).draw(7).inspect(40)
            .rec(new Receiver(0).dmg(PANZERSCHRECK_DAMAGE).delay(5).reload(50).jam(40)
                    .sound("hbm:weapon.rpgShoot", 1F, 1F)
                    .mag(MagazineStandard.single(0, 1).addConfigs(ROCKET_RPZB))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_stinger}: dura 300, damage 35, delay 5, reload 50, jam 40, lock-on fire, mag 1. */
    public static final GunConfig STINGER_CONFIG = new GunConfig().dura(300F).draw(7).inspect(40)
            .rec(new Receiver(0).dmg(STINGER_DAMAGE).delay(5).reload(50).jam(40)
                    .sound("hbm:weapon.rpgShoot", 1F, 1F)
                    .lockon(150D, 10D)
                    .mag(MagazineStandard.single(0, 1).addConfigs(ROCKET_RPZB))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_quadro}: dura 400, damage 40, delay 10, reload 55, jam 40, full mag 4. */
    public static final GunConfig QUADRO_CONFIG = new GunConfig().dura(400F).draw(7).inspect(40).hideCrosshair(false)
            .rec(new Receiver(0).dmg(QUADRO_DAMAGE).spreadHipfire(0F).delay(10).reload(55).jam(40)
                    .sound("hbm:weapon.rpgShoot", 1F, 1F)
                    .mag(MagazineStandard.full(0, 4).addConfigs(ROCKET_QD))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_fliegerfaust}: dura 225, damage 15, spread 0.015, auto, delay 4, reload 85, jam 60, mag 9. */
    public static final GunConfig FLIEGERFAUST_CONFIG = new GunConfig().dura(9F * 25F).draw(7).inspect(40)
            .rec(new Receiver(0).dmg(FLIEGERFAUST_DAMAGE).spread(0.015F).spreadHipfire(0.015F).auto(true)
                    .delay(4).reload(85).jam(60)
                    .sound("hbm:weapon.rocketFlame", 1F, 1F)
                    .mag(MagazineStandard.full(0, 9).addConfigs(ROCKET_FF))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D)
                    .offsetScoped(1D, -0.0625D * 1.5D, -0.125D));

    /** {@code gun_missile_launcher}: dura 500, damage 50, delay 5, reload 48, jam 33, optional lock-on, mag 1. */
    public static final GunConfig MISSILE_LAUNCHER_CONFIG = new GunConfig().dura(500F).draw(20).inspect(40)
            .hideCrosshair(false)
            .rec(new Receiver(0).dmg(MISSILE_LAUNCHER_DAMAGE).spreadHipfire(0F).delay(5).reload(48).jam(33)
                    .sound("hbm:weapon.rpgShoot", 1F, 1F)
                    .lockonOptional(150D, 20D)
                    .mag(MagazineStandard.single(0, 1).addConfigs(ROCKET_ML))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_missile_launcher_laser}: dura 50000, damage 75, delay 20, reload 48, jam 33, mag 20 redstone. */
    public static final GunConfig MISSILE_LAUNCHER_LASER_CONFIG = new GunConfig().dura(50_000F).draw(20).inspect(40)
            .hideCrosshair(false)
            .rec(new Receiver(0).dmg(LASER_DAMAGE).spreadHipfire(0F).delay(20).reload(48).jam(33)
                    .sound("hbm:weapon.rpgShoot", 1F, 2F)
                    .lockonOptional(150D, 20D)
                    .mag(MagazineStandard.full(0, 20).addConfigs(LASER))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_ROCKET_HE = ammoItem(EnumAmmo.ROCKET_HE);
    public static final RegistryObject<Item> AMMO_ROCKET_HEAT = ammoItem(EnumAmmo.ROCKET_HEAT);
    public static final RegistryObject<Item> AMMO_ROCKET_DEMO = ammoItem(EnumAmmo.ROCKET_DEMO);
    public static final RegistryObject<Item> AMMO_ROCKET_INC = ammoItem(EnumAmmo.ROCKET_INC);
    public static final RegistryObject<Item> AMMO_ROCKET_PHOSPHORUS = ammoItem(EnumAmmo.ROCKET_PHOSPHORUS);
    public static final RegistryObject<Item> AMMO_ROCKET_MICRO = ammoItem(EnumAmmo.ROCKET_MICRO);

    public static final RegistryObject<Item> GUN_PANZERSCHRECK =
            gun("gun_panzerschreck", WeaponQuality.A_SIDE, ROCKET_TEMPLATE[0], 3, PANZERSCHRECK_CONFIG);
    public static final RegistryObject<Item> GUN_STINGER =
            gun("gun_stinger", WeaponQuality.SPECIAL, ROCKET_TEMPLATE[1], 3, STINGER_CONFIG);
    public static final RegistryObject<Item> GUN_QUADRO =
            gun("gun_quadro", WeaponQuality.A_SIDE, ROCKET_TEMPLATE[0], 4, QUADRO_CONFIG);
    public static final RegistryObject<Item> GUN_FLIEGERFAUST =
            gun("gun_fliegerfaust", WeaponQuality.SPECIAL, ROCKET_FF, 9, FLIEGERFAUST_CONFIG);
    public static final RegistryObject<Item> GUN_MISSILE_LAUNCHER =
            gun("gun_missile_launcher", WeaponQuality.A_SIDE, ROCKET_TEMPLATE[1], 5, MISSILE_LAUNCHER_CONFIG);
    public static final RegistryObject<Item> GUN_MISSILE_LAUNCHER_LASER =
            gun("gun_missile_launcher_laser", WeaponQuality.CORRUPTED, null, 0,
                    MISSILE_LAUNCHER_LASER_CONFIG);

    private static RegistryObject<Item> gun(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig config) {
        RegistryObject<Item> item = ITEMS.register(name,
                () -> new ItemGunStandard(new Item.Properties(), quality, defaultAmmo, defaultAmount, config));
        CREATIVE_ITEMS.add(item);
        return item;
    }

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        RocketEntity.ENTITY_TYPES.register(modBus);
        modBus.addListener(RocketsRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) CREATIVE_ITEMS.forEach(event::accept);
    }

    /** Every item this slice registers, in creative-tab order; the tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_ITEMS) items.add(item.get());
        return items;
    }

    private RocketsRegistration() { }
}
