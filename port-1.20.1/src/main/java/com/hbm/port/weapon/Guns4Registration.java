package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import com.hbm.port.HbmPort;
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
 * Fourth weapon slice: the 5.56mm family of {@code XFactory556mm} and its four rounds.
 *
 * <p>Ported are the G3 assault rifle, the silenced Zebra rifle and the StG 77 with the exact
 * original durability, draw, inspect, damage, fire/dry delay, auto flag, hipfire spread, reload,
 * jam, magazine, muzzle offset, sound, default ammo and quality values. The {@code ServerConfig}
 * wrappers do not exist in the port, so the class constants below hold the original defaults
 * ({@code GUN_ASSAULT_RIFLE_DAMAGE = 5F}, {@code GUN_ZEBRA_DAMAGE = 7.5F} and
 * {@code GUN_STG77_DAMAGE = 10F}). The original {@code gun_g3} receiver used the literal {@code 5F}
 * instead of the wrapper; both are the same value.</p>
 *
 * <p>The four incendiary rounds are the original {@code r556_sp/fmj/jhp/ap.clone().setOnImpact(...)}
 * variants. The original lambda set {@code HbmLivingProps.phosphorus} to 300, which the port maps
 * to {@link ImpactEffect#PHOSPHORUS} exactly like the 12 gauge phosphorus shell already does.</p>
 *
 * <p>Not ported: 3D models/animation buses, recoil, crosshairs, smoke nodes, scopes, weapon mods
 * and their name mutators ({@code gun_g3_a3}, {@code gun_g3_infiltrator}), the casing/spent-casing
 * particles and the keybind layer. The guns therefore use the original fallback sprite
 * {@code gun_darter} that {@code ItemGunBaseNT} declared for every gun before the 3D renderer
 * replaced it.</p>
 */
public final class Guns4Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured damages */

    /** {@code XFactory556mm.GUN_ASSAULT_RIFLE_DAMAGE} default; {@code gun_g3} used the same 5F literal. */
    public static final float ASSAULT_RIFLE_DAMAGE = 5F;
    /** {@code XFactory556mm.GUN_ZEBRA_DAMAGE} default. */
    public static final float ZEBRA_DAMAGE = 7.5F;
    /** {@code XFactory556mm.GUN_STG77_DAMAGE} default. */
    public static final float STG77_DAMAGE = 10F;

    /* ------------------------------------------------------------------ bullet configs */

    private static BulletConfig ammo(EnumAmmo type) { return new BulletConfig().setAmmo(type); }

    /** {@code XFactory556mm.r556_sp}: plain round, all flight values at the Sedna defaults. */
    public static final BulletConfig R556_SP = ammo(EnumAmmo.R556_SP);
    /** {@code r556_fmj}: damage 0.8, threshold negation 4, armor piercing 0.1. */
    public static final BulletConfig R556_FMJ = ammo(EnumAmmo.R556_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(4F).setArmorPiercing(0.1F);
    /** {@code r556_jhp}: damage 1.5, headshot 1.5, armor piercing -0.25. */
    public static final BulletConfig R556_JHP = ammo(EnumAmmo.R556_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    /** {@code r556_ap}: penetrates, no damage falloff by pen, damage 1.25, threshold 10, AP 0.15. */
    public static final BulletConfig R556_AP = ammo(EnumAmmo.R556_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(10F).setArmorPiercing(0.15F);

    /** {@code r556_inc_sp}: {@code r556_sp.clone().setOnImpact(INCENDIARY)}. */
    public static final BulletConfig R556_INC_SP = R556_SP.clone().setImpact(ImpactEffect.PHOSPHORUS);
    /** {@code r556_inc_fmj}: {@code r556_fmj.clone().setOnImpact(INCENDIARY)}. */
    public static final BulletConfig R556_INC_FMJ = R556_FMJ.clone().setImpact(ImpactEffect.PHOSPHORUS);
    /** {@code r556_inc_jhp}: {@code r556_jhp.clone().setOnImpact(INCENDIARY)}. */
    public static final BulletConfig R556_INC_JHP = R556_JHP.clone().setImpact(ImpactEffect.PHOSPHORUS);
    /** {@code r556_inc_ap}: {@code r556_ap.clone().setOnImpact(INCENDIARY)}. */
    public static final BulletConfig R556_INC_AP = R556_AP.clone().setImpact(ImpactEffect.PHOSPHORUS);

    public static final BulletConfig[] ALL_BULLETS = {
            R556_SP, R556_FMJ, R556_JHP, R556_AP,
            R556_INC_SP, R556_INC_FMJ, R556_INC_JHP, R556_INC_AP};
    private static final BulletConfig[] R556_ALL = {R556_SP, R556_FMJ, R556_JHP, R556_AP};
    private static final BulletConfig[] R556_INC_ALL = {R556_INC_SP, R556_INC_FMJ, R556_INC_JHP, R556_INC_AP};

    /* ------------------------------------------------------------------ gun configs */

    /** {@code gun_g3}: dura 3000, draw 10, inspect 33, damage 5, delay 2, dry 15, auto, reload 50, jam 47, mag 30. */
    public static final GunConfig ASSAULT_RIFLE_CONFIG = new GunConfig().dura(3_000F).draw(10).inspect(33)
            .rec(new Receiver(0).dmg(ASSAULT_RIFLE_DAMAGE).delay(2).dry(15).auto(true)
                    .reload(50).jam(47)
                    .sound("hbm:weapon.fire.assault", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(R556_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_g3_zebra}: dura 6000, draw 10, inspect 33, damage 7.5, delay 2, dry 15, auto, hipfire 0.01, reload 50, jam 47, mag 30, silenced. */
    public static final GunConfig ZEBRA_CONFIG = new GunConfig().dura(6_000F).draw(10).inspect(33)
            .rec(new Receiver(0).dmg(ZEBRA_DAMAGE).delay(2).dry(15).auto(true).spreadHipfire(0.01F)
                    .reload(50).jam(47)
                    .sound("hbm:weapon.fire.silenced", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(R556_INC_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_stg77}: dura 3000, draw 10, inspect 125, damage 10, delay 2, dry 15, auto, reload 46, jam 0, mag 30. */
    public static final GunConfig STG77_CONFIG = new GunConfig().dura(3_000F).draw(10).inspect(125)
            .rec(new Receiver(0).dmg(STG77_DAMAGE).delay(2).dry(15).auto(true)
                    .reload(46).jam(0)
                    .sound("hbm:weapon.fire.assault", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(R556_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_R556_SP = ammoItem(EnumAmmo.R556_SP);
    public static final RegistryObject<Item> AMMO_R556_FMJ = ammoItem(EnumAmmo.R556_FMJ);
    public static final RegistryObject<Item> AMMO_R556_JHP = ammoItem(EnumAmmo.R556_JHP);
    public static final RegistryObject<Item> AMMO_R556_AP = ammoItem(EnumAmmo.R556_AP);

    public static final RegistryObject<Item> GUN_G3 =
            gun("gun_g3", WeaponQuality.A_SIDE, R556_SP, 30, ASSAULT_RIFLE_CONFIG);
    public static final RegistryObject<Item> GUN_G3_ZEBRA =
            gun("gun_g3_zebra", WeaponQuality.B_SIDE, R556_JHP, 30, ZEBRA_CONFIG);
    public static final RegistryObject<Item> GUN_STG77 =
            gun("gun_stg77", WeaponQuality.A_SIDE, R556_FMJ, 30, STG77_CONFIG);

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
        modBus.addListener(Guns4Registration::addCreativeItems);
        /* HbmPort must not be edited by this slice, so the 7.62mm slice chains off this one. */
        Guns5Registration.register(modBus);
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

    private Guns4Registration() { }
}
