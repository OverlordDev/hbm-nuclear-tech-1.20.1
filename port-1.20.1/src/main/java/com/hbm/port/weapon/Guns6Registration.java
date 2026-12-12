package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Sixth weapon slice: the energy weapon family of {@code XFactoryEnergy} - the tesla cannon, the
 * laser pistol in its standard, "Pew Pew" and legendary "Morning Glory" variants, and the lasrifle -
 * plus the three capacitor rounds and the hitscan beam projectile.
 *
 * <p>Ported are the exact original durability, draw, inspect, damage, fire/dry delay, hipfire spread,
 * reload begin/cycle/end, jam, magazine capacity/type, muzzle offsets, sound, default ammo, quality
 * and burst count. The {@code ServerConfig} wrappers do not exist in the port, so the class constants
 * hold the original defaults ({@code GUN_TESLA_CANNON_DAMAGE = 35F},
 * {@code GUN_LASER_PISTOL_DAMAGE = 25F}, {@code GUN_PEW_PEW_DAMAGE = 30F},
 * {@code GUN_MORNING_GLORY_DAMAGE = 30F}, {@code GUN_LASER_RIFLE_DAMAGE = 50F}).</p>
 *
 * <p>Bullet configs carry the original damage classes (electric, laser, fire), beam flag, lifetime,
 * penetration, wear, armor threshold negation/armor piercing and the four beam impact lambdas. Casings
 * and render rotations are not ported (no casing items, no 3D renderer). The emerald variants are
 * clones of the laser variants with armor piercing 0.5 and threshold negation 50/75/50, exactly like
 * the original {@code energy_las.clone()} chain.</p>
 *
 * <p>Not ported: 3D models/animation buses (the five guns keep the generic {@code gun_darter} sprite
 * fallback used by earlier slices), recoil, crosshairs/scopes, smoke nodes, weapon mods, the keybind
 * layer and the ammo press.</p>
 *
 * <p>No recipes: the original gun recipes need the weapon-part chain ({@code ANY_RESISTANTALLOY.heavyBarrel()},
 * {@code BIGMT.mechanism()}, {@code ANY_HARDPLASTIC.grip()}, ...) which is not in the port; the Morning
 * Glory pedestal recipe additionally needs secret selenium steel. The capacitor rounds come from the
 * ammo press, which is also unported. All eight items are creative-only.</p>
 */
public final class Guns6Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured damages */

    /** {@code XFactoryEnergy.GUN_TESLA_CANNON_DAMAGE} default. */
    public static final float TESLA_CANNON_DAMAGE = 35F;
    /** {@code XFactoryEnergy.GUN_LASER_PISTOL_DAMAGE} default. */
    public static final float LASER_PISTOL_DAMAGE = 25F;
    /** {@code XFactoryEnergy.GUN_PEW_PEW_DAMAGE} default. */
    public static final float PEW_PEW_DAMAGE = 30F;
    /** {@code XFactoryEnergy.GUN_MORNING_GLORY_DAMAGE} default. */
    public static final float MORNING_GLORY_DAMAGE = 30F;
    /** {@code XFactoryEnergy.GUN_LASER_RIFLE_DAMAGE} default. */
    public static final float LASER_RIFLE_DAMAGE = 50F;

    /* ------------------------------------------------------------------ bullet configs */

    private static BulletConfig beam(EnumAmmo ammo, DamageClass damageClass) {
        BulletConfig config = new BulletConfig().setAmmo(ammo).setupDamageClass(damageClass).setBeam()
                .setSpread(0F).setLife(5).setImpactsEntities(true);
        return config;
    }

    /** {@code energy_tesla}: electric beam, penetrates, life 5, {@code LAMBDA_LIGHTNING_HIT}. */
    public static final BulletConfig TESLA = beam(EnumAmmo.CAPACITOR, DamageClass.ELECTRIC)
            .setDoesPenetrate(true).setBeamImpact(BeamImpact.LIGHTNING);

    /** {@code energy_tesla_overcharge}: same, damage multiplier 1.5. */
    public static final BulletConfig TESLA_OVERCHARGE = beam(EnumAmmo.CAPACITOR_OVERCHARGE, DamageClass.ELECTRIC)
            .setDoesPenetrate(true).setDamageMult(1.5F).setBeamImpact(BeamImpact.LIGHTNING);

    /** {@code energy_tesla_ir}: damage multiplier 0.8, no penetration, chain lightning. */
    public static final BulletConfig TESLA_IR = beam(EnumAmmo.CAPACITOR_IR, DamageClass.ELECTRIC)
            .setDamageMult(0.8F).setBeamImpact(BeamImpact.LIGHTNING_SPLIT);

    /** {@code energy_tesla_ir_sub}: life 3, wear 3, penetration, damage multiplier 0.5, standard hit. */
    public static final BulletConfig TESLA_IR_SUB = beam(EnumAmmo.CAPACITOR_IR, DamageClass.ELECTRIC)
            .setLife(3).setWear(3F).setDoesPenetrate(true).setDamageMult(0.5F)
            .setBeamImpact(BeamImpact.STANDARD);

    /** {@code energy_las}: laser beam, life 5, no penetration, standard beam hit. */
    public static final BulletConfig LASER = beam(EnumAmmo.CAPACITOR, DamageClass.LASER)
            .setBeamImpact(BeamImpact.STANDARD);

    /** {@code energy_las_overcharge}: laser, penetrates. */
    public static final BulletConfig LASER_OVERCHARGE = beam(EnumAmmo.CAPACITOR_OVERCHARGE, DamageClass.LASER)
            .setDoesPenetrate(true).setBeamImpact(BeamImpact.STANDARD);

    /** {@code energy_las_ir}: fire damage class, no penetration, {@code LAMBDA_IR_HIT}. */
    public static final BulletConfig LASER_IR = beam(EnumAmmo.CAPACITOR_IR, DamageClass.FIRE)
            .setBeamImpact(BeamImpact.FIRE);

    /** {@code energy_emerald = energy_las.clone().setArmorPiercing(0.5F).setThresholdNegation(50F)}. */
    public static final BulletConfig EMERALD = LASER.clone().setArmorPiercing(0.5F).setThresholdNegation(50F);
    /** {@code energy_emerald_overcharge}: the overcharge clone with threshold negation 75. */
    public static final BulletConfig EMERALD_OVERCHARGE = LASER_OVERCHARGE.clone()
            .setArmorPiercing(0.5F).setThresholdNegation(75F);
    /** {@code energy_emerald_ir}: the infrared clone with threshold negation 50. */
    public static final BulletConfig EMERALD_IR = LASER_IR.clone().setArmorPiercing(0.5F).setThresholdNegation(50F);

    public static final BulletConfig[] ALL_BULLETS = {TESLA, TESLA_OVERCHARGE, TESLA_IR, TESLA_IR_SUB,
            LASER, LASER_OVERCHARGE, LASER_IR, EMERALD, EMERALD_OVERCHARGE, EMERALD_IR};

    private static final BulletConfig[] TESLA_ROUNDS = {TESLA, TESLA_OVERCHARGE, TESLA_IR};
    private static final BulletConfig[] LASER_ROUNDS = {LASER, LASER_OVERCHARGE, LASER_IR};
    private static final BulletConfig[] EMERALD_ROUNDS = {EMERALD, EMERALD_OVERCHARGE, EMERALD_IR};

    /* ------------------------------------------------------------------ gun configs */

    /** {@code gun_tesla_cannon}: dura 1000, draw 10, inspect 33, damage 35, delay 20, hipfire 1.5, reload 44 (all), jam 19, belt. */
    public static final GunConfig TESLA_CANNON_CONFIG = new GunConfig().dura(1_000F).draw(10).inspect(33)
            .rec(new Receiver(0).dmg(TESLA_CANNON_DAMAGE).delay(20).spreadHipfire(1.5F)
                    .reload(44).jam(19)
                    .sound("hbm:weapon.fire.tesla", 1F, 1F)
                    .mag(new MagazineBelt().addConfigs(TESLA_ROUNDS))
                    .offset(0.75D, 0D, -0.375D).offsetScoped(0.75D, 0D, -0.25D));

    /** {@code gun_laser_pistol}: dura 500, draw 10, inspect 26, damage 25, delay 5, spread 1/1, reload 45, jam 37, mag 30. */
    public static final GunConfig LASER_PISTOL_CONFIG = new GunConfig().dura(500F).draw(10).inspect(26)
            .rec(new Receiver(0).dmg(LASER_PISTOL_DAMAGE).delay(5).spread(1F).spreadHipfire(1F)
                    .reload(45).jam(37)
                    .sound("hbm:weapon.fire.laserPistol", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(LASER_ROUNDS))
                    .offset(0.75D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_laser_pistol_pew_pew}: damage 30, 5 rounds per trigger pull, delay 10, spread 0.25/1, mag 10, pitch 0.8. */
    public static final GunConfig PEW_PEW_CONFIG = new GunConfig().dura(500F).draw(10).inspect(26)
            .rec(new Receiver(0).dmg(PEW_PEW_DAMAGE).rounds(5).delay(10).spread(0.25F).spreadHipfire(1F)
                    .reload(45).jam(37)
                    .sound("hbm:weapon.fire.laserPistol", 1F, 0.8F)
                    .mag(MagazineStandard.full(0, 10).addConfigs(LASER_ROUNDS))
                    .offset(0.75D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_laser_pistol_morning_glory}: dura 1500, damage 30, delay 7, hipfire 0.5, mag 20, emerald rounds, pitch 1.1. */
    public static final GunConfig MORNING_GLORY_CONFIG = new GunConfig().dura(1_500F).draw(10).inspect(26)
            .rec(new Receiver(0).dmg(MORNING_GLORY_DAMAGE).delay(7).spread(0F).spreadHipfire(0.5F)
                    .reload(45).jam(37)
                    .sound("hbm:weapon.fire.laserPistol", 1F, 1.1F)
                    .mag(MagazineStandard.full(0, 20).addConfigs(EMERALD_ROUNDS))
                    .offset(0.75D, -0.0625D * 1.5D, -0.1875D));

    /** {@code gun_lasrifle}: dura 2000, damage 50, delay 8, hipfire 1, reload 44, jam 36, mag 24, scope texture (unported). */
    public static final GunConfig LASRIFLE_CONFIG = new GunConfig().dura(2_000F).draw(10).inspect(26)
            .rec(new Receiver(0).dmg(LASER_RIFLE_DAMAGE).delay(8).spreadHipfire(1F)
                    .reload(44).jam(36)
                    .sound("hbm:weapon.fire.laser", 1F, 1F)
                    .mag(MagazineStandard.full(0, 24).addConfigs(LASER_ROUNDS))
                    .offset(0.75D, -0.0625D * 1.5D, -0.1875D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_CAPACITOR = ammoItem(EnumAmmo.CAPACITOR);
    public static final RegistryObject<Item> AMMO_CAPACITOR_OVERCHARGE = ammoItem(EnumAmmo.CAPACITOR_OVERCHARGE);
    public static final RegistryObject<Item> AMMO_CAPACITOR_IR = ammoItem(EnumAmmo.CAPACITOR_IR);

    public static final RegistryObject<Item> GUN_TESLA_CANNON =
            gun("gun_tesla_cannon", WeaponQuality.A_SIDE, TESLA, 15, TESLA_CANNON_CONFIG);
    public static final RegistryObject<Item> GUN_LASER_PISTOL =
            gun("gun_laser_pistol", WeaponQuality.A_SIDE, LASER, 15, LASER_PISTOL_CONFIG);
    public static final RegistryObject<Item> GUN_LASER_PISTOL_PEW_PEW =
            gun("gun_laser_pistol_pew_pew", WeaponQuality.B_SIDE, LASER_OVERCHARGE, 10, PEW_PEW_CONFIG);
    public static final RegistryObject<Item> GUN_LASER_PISTOL_MORNING_GLORY =
            gun("gun_laser_pistol_morning_glory", WeaponQuality.LEGENDARY, EMERALD_OVERCHARGE, 20,
                    MORNING_GLORY_CONFIG);
    public static final RegistryObject<Item> GUN_LASRIFLE =
            gun("gun_lasrifle", WeaponQuality.A_SIDE, LASER, 24, LASRIFLE_CONFIG);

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
        BeamBulletEntity.ENTITY_TYPES.register(modBus);
        /* force the second entity type's static registration before the registry event closes */
        LingeringFireEntity.FIRE_LINGERING.getClass();
        modBus.addListener(Guns6Registration::addCreativeItems);
        /* HbmPort is not edited by this slice, so the seventh weapon registration hangs off this chain. */
        Guns7Registration.register(modBus);
        /* HbmPort is not edited by this slice, so the rocket registration hangs off this chain. */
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

    private Guns6Registration() { }
}
