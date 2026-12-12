package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Third weapon slice: the 9mm family of {@code XFactory9mm} and its four rounds.
 *
 * <p>Ported are the grease gun, the comically long pistol, the uzi and the akimbo uzis with the
 * exact original durability, draw, inspect, damage, fire/dry delay, auto flag, spread, reload, jam,
 * magazine, muzzle offset, sound, default ammo and quality values. The {@code ServerConfig}
 * wrappers do not exist in the port, so the class constants below hold the original defaults
 * ({@code GUN_GREASEGUN_DAMAGE = 3F}, {@code GUN_LONG_PISTOL_DAMAGE = 25F},
 * {@code GUN_UZI_DAMAGE = 3F} and both akimbo damages {@code 3F}).</p>
 *
 * <p>Not ported: 3D models/animation buses, recoil, crosshairs, smoke nodes, weapon mods and their
 * name mutators ({@code gun_greasegun_m3}, {@code gun_uzi_richter}), the casing/spent-casing
 * particles, the inspect-shot easter egg of the long pistol and the keybind layer. The guns keep
 * the original fallback sprite {@code gun_darter} that {@code ItemGunBaseNT} declared for every gun
 * before the 3D renderer replaced it.</p>
 */
public final class Guns3Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured damages */

    /** {@code XFactory9mm.GUN_GREASEGUN_DAMAGE} default. */
    public static final float GREASEGUN_DAMAGE = 3F;
    /** {@code XFactory9mm.GUN_LONG_PISTOL_DAMAGE} default. */
    public static final float LONG_PISTOL_DAMAGE = 25F;
    /** {@code XFactory9mm.GUN_UZI_DAMAGE} default. */
    public static final float UZI_DAMAGE = 3F;
    /** {@code XFactory9mm.GUN_UZI_AKIMBO_LEFT_DAMAGE} default. */
    public static final float UZI_AKIMBO_LEFT_DAMAGE = 3F;
    /** {@code XFactory9mm.GUN_UZI_AKIMBO_RIGHT_DAMAGE} default. */
    public static final float UZI_AKIMBO_RIGHT_DAMAGE = 3F;

    /* ------------------------------------------------------------------ bullet configs */

    private static BulletConfig ammo(EnumAmmo type) { return new BulletConfig().setAmmo(type); }

    /** {@code XFactory9mm.p9_sp}: plain round, all flight values at the Sedna defaults. */
    public static final BulletConfig P9_SP = ammo(EnumAmmo.P9_SP);
    /** {@code XFactory9mm.p9_fmj}: damage 0.8, threshold negation 2, armor piercing 0.1. */
    public static final BulletConfig P9_FMJ = ammo(EnumAmmo.P9_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(2F).setArmorPiercing(0.1F);
    /** {@code XFactory9mm.p9_jhp}: damage 1.5, headshot 1.5, armor piercing -0.25. */
    public static final BulletConfig P9_JHP = ammo(EnumAmmo.P9_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    /** {@code XFactory9mm.p9_ap}: penetrates, no damage falloff by pen, damage 1.25, threshold 5, AP 0.15. */
    public static final BulletConfig P9_AP = ammo(EnumAmmo.P9_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(5F).setArmorPiercing(0.15F);

    public static final BulletConfig[] ALL_BULLETS = {P9_SP, P9_FMJ, P9_JHP, P9_AP};
    private static final BulletConfig[] P9_ALL = {P9_SP, P9_FMJ, P9_JHP, P9_AP};

    /* ------------------------------------------------------------------ gun configs */

    /** {@code gun_greasegun}: dura 3000, draw 20, inspect 31, damage 3, delay 4, dry 40, auto, reload 60, jam 55, mag 30. */
    public static final GunConfig GREASEGUN_CONFIG = new GunConfig().dura(3_000F).draw(20).inspect(31)
            .rec(new Receiver(0).dmg(GREASEGUN_DAMAGE).delay(4).dry(40).auto(true).spread(0.015F)
                    .reload(60).jam(55)
                    .sound("hbm:weapon.fire.greaseGun", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(P9_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_lag}: dura 1700, draw 7, inspect 31, damage 25, delay 4, dry 10, semi, reload 53, jam 44, mag 17. */
    public static final GunConfig LAG_CONFIG = new GunConfig().dura(1_700F).draw(7).inspect(31)
            .rec(new Receiver(0).dmg(LONG_PISTOL_DAMAGE).delay(4).dry(10).spread(0.005F)
                    .reload(53).jam(44)
                    .sound("hbm:weapon.fire.pistol", 1F, 1F)
                    .mag(MagazineStandard.full(0, 17).addConfigs(P9_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_uzi}: dura 3000, draw 15, inspect 31, damage 3, delay 2, dry 25, auto, reload 55, jam 50, mag 30. */
    public static final GunConfig UZI_CONFIG = new GunConfig().dura(3_000F).draw(15).inspect(31)
            .rec(new Receiver(0).dmg(UZI_DAMAGE).delay(2).dry(25).auto(true).spread(0.005F)
                    .reload(55).jam(50)
                    .sound("hbm:weapon.fire.uzi", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(P9_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_uzi_akimbo}, left config: magnetically no hipfire penalty, side +0.375, magazine 0. */
    public static final GunConfig UZI_AKIMBO_LEFT_CONFIG = new GunConfig().dura(3_000F).draw(15).inspect(31)
            .rec(new Receiver(0).dmg(UZI_AKIMBO_LEFT_DAMAGE).spreadHipfire(0F).delay(2).dry(25)
                    .auto(true).spread(0.005F).reload(55).jam(50)
                    .sound("hbm:weapon.fire.uzi", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(P9_ALL))
                    .offset(1D, -0.15625D, 0.375D));

    /** {@code gun_uzi_akimbo}, right config: side -0.375, own magazine index 1. */
    public static final GunConfig UZI_AKIMBO_RIGHT_CONFIG = new GunConfig().dura(3_000F).draw(15).inspect(31)
            .rec(new Receiver(0).dmg(UZI_AKIMBO_RIGHT_DAMAGE).spreadHipfire(0F).delay(2).dry(25)
                    .auto(true).spread(0.005F).reload(55).jam(50)
                    .sound("hbm:weapon.fire.uzi", 1F, 1F)
                    .mag(MagazineStandard.full(1, 30).addConfigs(P9_ALL))
                    .offset(1D, -0.15625D, -0.375D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_P9_SP = ammoItem(EnumAmmo.P9_SP);
    public static final RegistryObject<Item> AMMO_P9_FMJ = ammoItem(EnumAmmo.P9_FMJ);
    public static final RegistryObject<Item> AMMO_P9_JHP = ammoItem(EnumAmmo.P9_JHP);
    public static final RegistryObject<Item> AMMO_P9_AP = ammoItem(EnumAmmo.P9_AP);

    public static final RegistryObject<Item> GUN_GREASEGUN =
            gun("gun_greasegun", WeaponQuality.A_SIDE, P9_SP, 30, GREASEGUN_CONFIG);
    public static final RegistryObject<Item> GUN_LAG =
            gun("gun_lag", WeaponQuality.A_SIDE, P9_JHP, 17, LAG_CONFIG);
    public static final RegistryObject<Item> GUN_UZI =
            gun("gun_uzi", WeaponQuality.A_SIDE, P9_SP, 30, UZI_CONFIG);
    public static final RegistryObject<Item> GUN_UZI_AKIMBO =
            gun("gun_uzi_akimbo", WeaponQuality.B_SIDE, P9_SP, 60, UZI_AKIMBO_LEFT_CONFIG, UZI_AKIMBO_RIGHT_CONFIG);

    private static RegistryObject<Item> gun(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig... configs) {
        RegistryObject<Item> item = ITEMS.register(name,
                () -> new ItemGunStandard(new Item.Properties(), quality, defaultAmmo, defaultAmount, configs));
        CREATIVE_ITEMS.add(item);
        return item;
    }

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Guns3Registration::addCreativeItems);
        /* HbmPort must not be edited by this slice, so the 5.56mm slice chains off this one. */
        Guns4Registration.register(modBus);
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

    private Guns3Registration() { }
}
