package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.FlamerType;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Seventh weapon slice: the .75 bolt rifle of {@code XFactory75Bolt}, the accelerator weapons of
 * {@code XFactoryAccelerator} (Tau cannon, coilgun, N-I-4-N-I) and the flamethrowers of
 * {@code XFactoryFlamer}, with their ten original ammo entries.
 *
 * <p>Ported are the exact original durability, draw, inspect, damage, fire/dry delay, auto flag,
 * hipfire spread, reload begin/cycle durations, jam duration, magazine capacity/type, muzzle
 * offsets, receiver sounds, default ammo, quality and burst count. The {@code ServerConfig}
 * wrappers do not exist in the port, so the class constants below hold the original defaults
 * ({@code GUN_BOLTER_DAMAGE = 15F}, {@code GUN_TAU_CANNON_DAMAGE = 25F},
 * {@code GUN_TAU_CANNON_CHARGE_DAMAGE = 5F}, {@code GUN_COILGUN_DAMAGE = 35F},
 * {@code GUN_NI4NI_DAMAGE = 35F}, {@code GUN_FLAMER_DAMAGE = 1F},
 * {@code GUN_TOPAZ_DAMAGE = 1.5F}, {@code GUN_DAYBREAKER_DAMAGE = 25F}).</p>
 *
 * <p>Bullet configs keep the original velocities, lifetimes, gravity, spread, projectile counts,
 * damage multipliers, damage classes, penetration, armor threshold negation/armor piercing, beam
 * impacts, flamethrower ignition/lingering-fire pairs and the coilgun block-breaking thresholds.
 * Casings, render rotations and the casing reload count are not ported (no casing items and no 3D
 * renderer), and {@code setProjectiles(2)} on the Topaz fuels is kept, so one fuel item fires two
 * flame projectiles exactly like the original clones.</p>
 *
 * <p>Not ported: 3D models/animation buses, recoil, crosshairs/scopes, smoke nodes, weapon mods and
 * the keybind layer. Consequently the Tau cannon's secondary spin-up/charge shot (secondary input),
 * the N-I-4-N-I coin throw and its passive coin charging (custom entity plus secondary input) and
 * the flamethrower protective modules are absent; their data (the charge bullet config and
 * {@link #TAU_CHARGE_MAG}) is still registered. The original orchestra loops
 * ({@code weapon.fire.tauLoop}, {@code weapon.fire.flameLoop}) have no audio buses here, so the Tau
 * and the two un-sounded flamethrowers fire silently while the daybreaker keeps its configured
 * {@code hbm:weapon.fire.blackPowder} shot. The guns keep the original {@code gun_darter} fallback
 * sprite that {@code ItemGunBaseNT} declared before the 3D renderer replaced it.</p>
 *
 * <p>No recipes: the original gun recipes need the weapon-part chain
 * ({@code ANY_RESISTANTALLOY.heavyBarrel()}, {@code BIGMT.mechanism()}, ...), the flamer fuels come
 * from the ammo press and the accelerator rounds from the ammo press/soldering station, none of
 * which is in the port. All seventeen items are creative-only.</p>
 */
public final class Guns7Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured damages */

    /** {@code XFactory75Bolt.GUN_BOLTER_DAMAGE} default. */
    public static final float BOLTER_DAMAGE = 15F;
    /** {@code XFactoryAccelerator.GUN_TAU_CANNON_DAMAGE} default. */
    public static final float TAU_CANNON_DAMAGE = 25F;
    /** {@code XFactoryAccelerator.GUN_TAU_CANNON_CHARGE_DAMAGE} default, per spin-up unit. */
    public static final float TAU_CANNON_CHARGE_DAMAGE = 5F;
    /** {@code XFactoryAccelerator.GUN_COILGUN_DAMAGE} default. */
    public static final float COILGUN_DAMAGE = 35F;
    /** {@code XFactoryAccelerator.GUN_NI4NI_DAMAGE} default. */
    public static final float NI4NI_DAMAGE = 35F;
    /** {@code XFactoryFlamer.GUN_FLAMER_DAMAGE} default. */
    public static final float FLAMER_DAMAGE = 1F;
    /** {@code XFactoryFlamer.GUN_TOPAZ_DAMAGE} default. */
    public static final float TOPAZ_DAMAGE = 1.5F;
    /** {@code XFactoryFlamer.GUN_DAYBREAKER_DAMAGE} default. */
    public static final float DAYBREAKER_DAMAGE = 25F;

    /* ------------------------------------------------------------------ .75 bolt configs */

    /** {@code b75}: tiny 2 block explosion on impact. */
    public static final BulletConfig B75 = new BulletConfig().setAmmo(EnumAmmo.B75)
            .setImpact(ImpactEffect.B75_TINY);

    /** {@code b75_inc}: damage 0.8, armor piercing 0.1, sets 300 phosphorus ticks. */
    public static final BulletConfig B75_INC = new BulletConfig().setAmmo(EnumAmmo.B75_INC)
            .setDamageMult(0.8F).setArmorPiercing(0.1F).setImpact(ImpactEffect.PHOSPHORUS);

    /** {@code b75_exp}: damage 1.5, armor piercing -0.25, standard 5 block explosion. */
    public static final BulletConfig B75_EXP = new BulletConfig().setAmmo(EnumAmmo.B75_EXP)
            .setDamageMult(1.5F).setArmorPiercing(-0.25F).setImpact(ImpactEffect.B75_STANDARD);

    /* ------------------------------------------------------------------ accelerator configs */

    /** {@code tau_uranium}: subatomic beam, life 5, penetrates, no damage falloff by pen. */
    public static final BulletConfig TAU_URANIUM = new BulletConfig().setAmmo(EnumAmmo.TAU_URANIUM)
            .setupDamageClass(DamageClass.SUBATOMIC).setBeam().setLife(5).setDoesPenetrate(true)
            .setDamageFalloffByPen(false).setBeamImpact(BeamImpact.STANDARD);

    /** {@code tau_uranium_charge}: the charged shot clone, additionally spectral. */
    public static final BulletConfig TAU_URANIUM_CHARGE = new BulletConfig().setAmmo(EnumAmmo.TAU_URANIUM)
            .setupDamageClass(DamageClass.SUBATOMIC).setBeam().setLife(5).setDoesPenetrate(true)
            .setDamageFalloffByPen(false).setSpectral(true).setBeamImpact(BeamImpact.STANDARD);

    /** {@code coil_tungsten}: velocity 7.5, life 50, spectral, penetrates, breaks hardness &lt; 1.25. */
    public static final BulletConfig COIL_TUNGSTEN = new BulletConfig().setAmmo(EnumAmmo.COIL_TUNGSTEN)
            .setVel(7.5F).setLife(50).setDoesPenetrate(true).setDamageFalloffByPen(false).setSpectral(true)
            .setBreakThreshold(1.25F);

    /** {@code coil_ferrouranium}: same flight values, breaks hardness &lt; 2.5. */
    public static final BulletConfig COIL_FERROURANIUM = new BulletConfig().setAmmo(EnumAmmo.COIL_FERROURANIUM)
            .setVel(7.5F).setLife(50).setDoesPenetrate(true).setDamageFalloffByPen(false).setSpectral(true)
            .setBreakThreshold(2.5F);

    /** {@code ni4ni_arc}: physical beam, life 5, threshold negation 10, armor piercing 0.2, no penetration. */
    public static final BulletConfig NI4NI_ARC = new BulletConfig().setupDamageClass(DamageClass.PHYSICAL)
            .setBeam().setLife(5).setThresholdNegation(10F).setArmorPiercing(0.2F).setDoesPenetrate(false)
            .setBeamImpact(BeamImpact.STANDARD);

    /** {@code XFactoryAccelerator.tauChargeMag}: the cached charged-shot belt, kept as original data. */
    public static final MagazineBelt TAU_CHARGE_MAG = new MagazineBelt().addConfigs(TAU_URANIUM_CHARGE);

    /* ------------------------------------------------------------------ flamer configs */

    /** {@code flame_diesel}: fire damage, life 100, velocity 1, gravity 0.02, 20 tick self delay. */
    public static final BulletConfig FLAME_DIESEL = new BulletConfig().setAmmo(EnumAmmo.FLAME_DIESEL)
            .setupDamageClass(DamageClass.FIRE).setLife(100).setVel(1F).setGrav(0.02D)
            .setSelfDamageDelay(20).setKnockback(0F).setReloadCount(500).setFlamer(FlamerType.DIESEL);

    /** {@code flame_gas}: life 10, spread 0.05, no gravity, only ignites blocks. */
    public static final BulletConfig FLAME_GAS = new BulletConfig().setAmmo(EnumAmmo.FLAME_GAS)
            .setupDamageClass(DamageClass.FIRE).setLife(10).setSpread(0.05F).setVel(1F).setGrav(0D)
            .setSelfDamageDelay(20).setKnockback(0F).setReloadCount(500).setFlamer(FlamerType.GAS);

    /** {@code flame_napalm}: life 200, 2.5x1 lingering diesel fire for 200 ticks. */
    public static final BulletConfig FLAME_NAPALM = new BulletConfig().setAmmo(EnumAmmo.FLAME_NAPALM)
            .setupDamageClass(DamageClass.FIRE).setLife(200).setVel(1F).setGrav(0.02D)
            .setSelfDamageDelay(20).setKnockback(0F).setReloadCount(500).setFlamer(FlamerType.NAPALM);

    /** {@code flame_balefire}: life 200, 3x1 lingering balefire for 300 ticks. */
    public static final BulletConfig FLAME_BALEFIRE = new BulletConfig().setAmmo(EnumAmmo.FLAME_BALEFIRE)
            .setupDamageClass(DamageClass.FIRE).setLife(200).setVel(1F).setGrav(0.02D)
            .setSelfDamageDelay(20).setKnockback(0F).setReloadCount(500).setFlamer(FlamerType.BALEFIRE);

    /** {@code flame_nograv = flame_diesel.clone().setGrav(0)}. */
    public static final BulletConfig FLAME_NOGRAV = FLAME_DIESEL.clone().setGrav(0D);
    /** {@code flame_nograv_bf = flame_balefire.clone().setGrav(0).setLife(100)}. */
    public static final BulletConfig FLAME_NOGRAV_BF = FLAME_BALEFIRE.clone().setGrav(0D).setLife(100);

    /** {@code flame_topaz_diesel}: two projectiles, spread 0.05, life 60, no gravity. */
    public static final BulletConfig FLAME_TOPAZ_DIESEL = FLAME_DIESEL.clone().setProjectiles(2)
            .setSpread(0.05F).setLife(60).setGrav(0D);
    /** {@code flame_topaz_gas}: two projectiles, spread 0.05 (life 10, no gravity inherited). */
    public static final BulletConfig FLAME_TOPAZ_GAS = FLAME_GAS.clone().setProjectiles(2).setSpread(0.05F);
    /** {@code flame_topaz_napalm}: two projectiles, spread 0.05, life 60, no gravity. */
    public static final BulletConfig FLAME_TOPAZ_NAPALM = FLAME_NAPALM.clone().setProjectiles(2)
            .setSpread(0.05F).setLife(60).setGrav(0D);
    /** {@code flame_topaz_balefire}: two projectiles, spread 0.05, life 60, no gravity. */
    public static final BulletConfig FLAME_TOPAZ_BALEFIRE = FLAME_BALEFIRE.clone().setProjectiles(2)
            .setSpread(0.05F).setLife(60).setGrav(0D);

    /** {@code flame_daybreaker_diesel}: life 200, velocity 2, gravity 0.035, 5 block explosion + 6x2x200 diesel fire. */
    public static final BulletConfig FLAME_DAYBREAKER_DIESEL = FLAME_DIESEL.clone().setLife(200).setVel(2F)
            .setGrav(0.035D).setImpact(ImpactEffect.DAYBREAKER_DIESEL);
    /** {@code flame_daybreaker_gas}: life 200, velocity 2, gravity 0.035, 5 block explosion only. */
    public static final BulletConfig FLAME_DAYBREAKER_GAS = FLAME_GAS.clone().setLife(200).setVel(2F)
            .setGrav(0.035D).setImpact(ImpactEffect.DAYBREAKER_GAS);
    /** {@code flame_daybreaker_napalm}: 7.5 block explosion + 6x2x300 diesel fire. */
    public static final BulletConfig FLAME_DAYBREAKER_NAPALM = FLAME_NAPALM.clone().setLife(200).setVel(2F)
            .setGrav(0.035D).setImpact(ImpactEffect.DAYBREAKER_NAPALM);
    /** {@code flame_daybreaker_balefire}: 5 block explosion + 7.5x2.5x400 balefire fire. */
    public static final BulletConfig FLAME_DAYBREAKER_BALEFIRE = FLAME_BALEFIRE.clone().setLife(200)
            .setVel(2F).setGrav(0.035D).setImpact(ImpactEffect.DAYBREAKER_BALEFIRE);

    public static final BulletConfig[] ALL_BULLETS = {B75, B75_INC, B75_EXP, TAU_URANIUM,
            TAU_URANIUM_CHARGE, COIL_TUNGSTEN, COIL_FERROURANIUM, NI4NI_ARC, FLAME_DIESEL, FLAME_GAS,
            FLAME_NAPALM, FLAME_BALEFIRE, FLAME_NOGRAV, FLAME_NOGRAV_BF, FLAME_TOPAZ_DIESEL,
            FLAME_TOPAZ_GAS, FLAME_TOPAZ_NAPALM, FLAME_TOPAZ_BALEFIRE, FLAME_DAYBREAKER_DIESEL,
            FLAME_DAYBREAKER_GAS, FLAME_DAYBREAKER_NAPALM, FLAME_DAYBREAKER_BALEFIRE};

    private static final BulletConfig[] BOLT_ROUNDS = {B75, B75_INC, B75_EXP};
    private static final BulletConfig[] FLAME_ROUNDS = {FLAME_DIESEL, FLAME_GAS, FLAME_NAPALM, FLAME_BALEFIRE};
    private static final BulletConfig[] TOPAZ_ROUNDS = {FLAME_TOPAZ_DIESEL, FLAME_TOPAZ_GAS,
            FLAME_TOPAZ_NAPALM, FLAME_TOPAZ_BALEFIRE};
    private static final BulletConfig[] DAYBREAKER_ROUNDS = {FLAME_DAYBREAKER_DIESEL, FLAME_DAYBREAKER_GAS,
            FLAME_DAYBREAKER_NAPALM, FLAME_DAYBREAKER_BALEFIRE};

    /* ------------------------------------------------------------------ gun configs */

    /** {@code gun_bolter}: dura 3000, draw 20, inspect 31, damage 15, delay 2, spread 0.005, reload 40, jam 55, mag 30. */
    public static final GunConfig BOLTER_CONFIG = new GunConfig().dura(3_000F).draw(20).inspect(31)
            .rec(new Receiver(0).dmg(BOLTER_DAMAGE).delay(2).auto(true).spread(0.005F)
                    .reload(40).jam(55)
                    .sound("hbm:weapon.fire.blackPowder", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(BOLT_ROUNDS))
                    .offset(1D, -0.0625D * 2.5D, -0.25D));

    /** {@code gun_tau}: dura 6400, draw 10, inspect 10, damage 25, delay 4, auto, belt-fed. */
    public static final GunConfig TAU_CONFIG = new GunConfig().dura(6_400F).draw(10).inspect(10)
            .rec(new Receiver(0).dmg(TAU_CANNON_DAMAGE).spreadHipfire(0F).delay(4).auto(true).spread(0F)
                    .mag(new MagazineBelt().addConfigs(TAU_URANIUM))
                    .offset(1D, -0.0625D * 2.5D, -0.25D));

    /** {@code gun_coilgun}: dura 400, draw 5, inspect 39, damage 35, delay 5, reload 20, jam 33, single reload. */
    public static final GunConfig COILGUN_CONFIG = new GunConfig().dura(400F).draw(5).inspect(39)
            .rec(new Receiver(0).dmg(COILGUN_DAMAGE).delay(5).reload(20).jam(33)
                    .sound("hbm:weapon.coilgunShoot", 1F, 1F)
                    .mag(MagazineStandard.single(0, 1).addConfigs(COIL_TUNGSTEN, COIL_FERROURANIUM))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code gun_n_i_4_n_i}: dura 0, draw 5, inspect 39, damage 35, delay 10, infinite arc magazine. */
    public static final GunConfig NI4NI_CONFIG = new GunConfig().dura(0F).draw(5).inspect(39)
            .rec(new Receiver(0).dmg(NI4NI_DAMAGE).delay(10)
                    .sound("hbm:weapon.coilgunShoot", 1F, 1F)
                    .mag(new MagazineInfinite(NI4NI_ARC))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code gun_flamer}: dura 20000, draw 10, inspect 17, damage 1, delay 1, reload 90, jam 17, mag 300. */
    public static final GunConfig FLAMER_CONFIG = new GunConfig().dura(20_000F).draw(10).inspect(17)
            .rec(new Receiver(0).dmg(FLAMER_DAMAGE).spreadHipfire(0F).delay(1).auto(true).reload(90).jam(17)
                    .mag(MagazineStandard.full(0, 300).addConfigs(FLAME_ROUNDS))
                    .offset(0.75D, -0.0625D, -0.25D));

    /** {@code gun_flamer_topaz}: damage 1.5, mag 500, the two-projectile Topaz fuels. */
    public static final GunConfig TOPAZ_CONFIG = new GunConfig().dura(20_000F).draw(10).inspect(17)
            .rec(new Receiver(0).dmg(TOPAZ_DAMAGE).spreadHipfire(0F).delay(1).auto(true).reload(90).jam(17)
                    .mag(MagazineStandard.full(0, 500).addConfigs(TOPAZ_ROUNDS))
                    .offset(0.75D, -0.0625D, -0.25D));

    /** {@code gun_flamer_daybreaker}: damage 25, delay 10, mag 50, powder sound, explosive fuels. */
    public static final GunConfig DAYBREAKER_CONFIG = new GunConfig().dura(20_000F).draw(10).inspect(17)
            .rec(new Receiver(0).dmg(DAYBREAKER_DAMAGE).spreadHipfire(0F).delay(10).auto(true)
                    .reload(90).jam(17).sound("hbm:weapon.fire.blackPowder", 1F, 1F)
                    .mag(MagazineStandard.full(0, 50).addConfigs(DAYBREAKER_ROUNDS))
                    .offset(0.75D, -0.0625D, -0.25D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_B75 = ammoItem(EnumAmmo.B75);
    public static final RegistryObject<Item> AMMO_B75_INC = ammoItem(EnumAmmo.B75_INC);
    public static final RegistryObject<Item> AMMO_B75_EXP = ammoItem(EnumAmmo.B75_EXP);
    public static final RegistryObject<Item> AMMO_FLAME_DIESEL = ammoItem(EnumAmmo.FLAME_DIESEL);
    public static final RegistryObject<Item> AMMO_FLAME_GAS = ammoItem(EnumAmmo.FLAME_GAS);
    public static final RegistryObject<Item> AMMO_FLAME_NAPALM = ammoItem(EnumAmmo.FLAME_NAPALM);
    public static final RegistryObject<Item> AMMO_FLAME_BALEFIRE = ammoItem(EnumAmmo.FLAME_BALEFIRE);
    public static final RegistryObject<Item> AMMO_TAU_URANIUM = ammoItem(EnumAmmo.TAU_URANIUM);
    public static final RegistryObject<Item> AMMO_COIL_TUNGSTEN = ammoItem(EnumAmmo.COIL_TUNGSTEN);
    public static final RegistryObject<Item> AMMO_COIL_FERROURANIUM = ammoItem(EnumAmmo.COIL_FERROURANIUM);

    public static final RegistryObject<Item> GUN_BOLTER =
            gun("gun_bolter", WeaponQuality.SPECIAL, B75, 15, BOLTER_CONFIG);
    public static final RegistryObject<Item> GUN_TAU =
            gun("gun_tau", WeaponQuality.A_SIDE, TAU_URANIUM, 15, TAU_CONFIG);
    public static final RegistryObject<Item> GUN_COILGUN =
            gun("gun_coilgun", WeaponQuality.SPECIAL, COIL_TUNGSTEN, 5, COILGUN_CONFIG);
    public static final RegistryObject<Item> GUN_N_I_4_N_I =
            gun("gun_n_i_4_n_i", WeaponQuality.SPECIAL, null, 0, NI4NI_CONFIG);
    public static final RegistryObject<Item> GUN_FLAMER =
            gun("gun_flamer", WeaponQuality.A_SIDE, FLAME_DIESEL, 1, FLAMER_CONFIG);
    public static final RegistryObject<Item> GUN_FLAMER_TOPAZ =
            gun("gun_flamer_topaz", WeaponQuality.B_SIDE, FLAME_DIESEL, 1, TOPAZ_CONFIG);
    public static final RegistryObject<Item> GUN_FLAMER_DAYBREAKER =
            gun("gun_flamer_daybreaker", WeaponQuality.LEGENDARY, FLAME_DIESEL, 1, DAYBREAKER_CONFIG);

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
        modBus.addListener(Guns7Registration::addCreativeItems);
        /* HbmPort must not be edited by this slice, so the next weapon slice chains from here. */
        Guns8Registration.register(modBus);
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

    private Guns7Registration() { }
}
