package com.hbm.port.weapon.sedna2;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.turret.TurretAmmo;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletConfig.Airdrop;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.EnumAmmo;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Guns2Registration;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import com.hbm.port.weapon.ItemGunStandard;
import com.hbm.port.weapon.MagazineBelt;
import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Tenth weapon slice: the remaining twenty-nine 1.7.10 Sedna firearms and their ammunition.
 * Original sources: {@code GunFactory}, {@code XFactory22lr}, {@code XFactory44} (counter and
 * hangman), {@code XFactory50}, {@code XFactory10ga}, {@code XFactory12ga}, {@code XFactory40mm},
 * {@code XFactory762mm}, {@code XFactoryFlamer}, {@code XFactory35800}, {@code XFactoryTool},
 * {@code XFactoryDrill} and the {@code ItemGunCounter}/{@code ItemGunChargeThrower}/
 * {@code ItemGunChemthrower}/{@code ItemGunDrill} implementations.
 *
 * <p>All gun statistics, receiver tables, magazine types/capacities, accepted rounds, bullet
 * configs, weapon qualities and default ammo values are transcribed verbatim. The port reuses the
 * already-ported shared configs ({@link Guns2Registration}'s .44 Magnum and 12 gauge families and
 * {@link TurretAmmo}'s .50 BMG family). Not ported here: {@code weapon_mod_*}, 3D animation buses,
 * recoil camera application, crosshairs/scopes, casings, smoke nodes, keybind layer, the
 * {@code EntityChemical}/{@code EntityC130}/{@code EntityBoxcar}/{@code EntityTorpedo}/
 * {@code EntityDuchessGambit}/{@code EntityBuilding} entities and the black-fire/phosphorus
 * living NBT; those reductions are listed in {@code merge/weapons1/NOTES.md}.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber}, and also exposes the
 * guarded {@link #register(IEventBus)} entry point.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Weapons1Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    private static BulletConfig ammo(EnumAmmo type) { return new BulletConfig().setAmmo(type); }

    /* ------------------------------------------------------------------ bullet configs */

    /** {@code GunFactory.ammo_debug}: spread 0.01, ricochet 45. */
    public static final BulletConfig DEBUG_BULLET = new BulletConfig().setAmmoId("ammo_debug")
            .setSpread(0.01F).setRicochetAngle(45F);
    /** {@code GunFactory.ammo_debug_shot}: spread 0.05, 6 projectiles, ricochet 45. */
    public static final BulletConfig DEBUG_SHOT = new BulletConfig().setAmmoId("ammo_debug")
            .setSpread(0.05F).setProjectiles(6).setRicochetAngle(45F);

    /** {@code XFactory22lr.p22_*}. */
    public static final BulletConfig P22_SP = ammo(EnumAmmo.P22_SP).setKnockback(0F);
    public static final BulletConfig P22_FMJ = ammo(EnumAmmo.P22_FMJ).setKnockback(0F)
            .setDamageMult(0.8F).setThresholdNegation(1F).setArmorPiercing(0.1F);
    public static final BulletConfig P22_JHP = ammo(EnumAmmo.P22_JHP).setKnockback(0F)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    public static final BulletConfig P22_AP = ammo(EnumAmmo.P22_AP).setKnockback(0F)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(2.5F).setArmorPiercing(0.15F);
    private static final BulletConfig[] P22_ALL = {P22_SP, P22_FMJ, P22_JHP, P22_AP};

    /** {@code XFactory10ga.g10_*}. */
    public static final BulletConfig G10 = ammo(EnumAmmo.G10)
            .setProjectiles(10).setDamageMult(1F / 10F).setSpread(0.035F).setRicochetAngle(15F)
            .setThresholdNegation(5F);
    public static final BulletConfig G10_SHRAPNEL = ammo(EnumAmmo.G10_SHRAPNEL)
            .setProjectiles(10).setDamageMult(1F / 10F).setSpread(0.035F).setRicochetAngle(90F)
            .setRicochetCount(15).setThresholdNegation(5F);
    public static final BulletConfig G10_DU = ammo(EnumAmmo.G10_DU)
            .setProjectiles(10).setDamageMult(1F / 4F).setSpread(0.035F).setRicochetAngle(15F)
            .setThresholdNegation(10F).setArmorPiercing(0.2F).setDoesPenetrate(true).setDamageFalloffByPen(false);
    public static final BulletConfig G10_SLUG = ammo(EnumAmmo.G10_SLUG)
            .setRicochetAngle(15F).setThresholdNegation(10F).setArmorPiercing(0.1F).setDoesPenetrate(true);
    public static final BulletConfig G10_EXPLOSIVE = ammo(EnumAmmo.G10_EXPLOSIVE)
            .setWear(3F).setProjectiles(10).setDamageMult(1F / 4F).setSpread(0.035F)
            .setImpact(ImpactEffect.TINY_EXPLODE);
    private static final BulletConfig[] G10_ALL = {G10, G10_SHRAPNEL, G10_DU, G10_SLUG, G10_EXPLOSIVE};

    /** {@code XFactory12ga}: the four secret/equestrian extras plus the shredder beam rounds. */
    public static final BulletConfig G12_EQUESTRIAN_BJ = ammo(EnumAmmo.G12_EQUESTRIAN)
            .setDamageMult(0F).setImpact(ImpactEffect.EQUESTRIAN_BOAT);
    public static final BulletConfig G12_EQUESTRIAN_TKR = ammo(EnumAmmo.G12_EQUESTRIAN).setDamageMult(0F);

    public static final BulletConfig G12_SUB = shredderSub(Guns2Registration.G12);
    public static final BulletConfig G12_SUB_SLUG = shredderSub(Guns2Registration.G12_SLUG);
    public static final BulletConfig G12_SUB_FLECHETTE = shredderSub(Guns2Registration.G12_FLECHETTE);
    public static final BulletConfig G12_SUB_MAGNUM = shredderSub(Guns2Registration.G12_MAGNUM);
    public static final BulletConfig G12_SUB_EXPLOSIVE = shredderSub(Guns2Registration.G12_EXPLOSIVE);
    public static final BulletConfig G12_SUB_PHOSPHORUS = shredderSub(Guns2Registration.G12_PHOSPHORUS);
    public static final BulletConfig G12_SUB_ANTHRAX = shredderSub(Guns2Registration.G12_ANTHRAX);

    public static final BulletConfig G12_SHREDDER = shredderBeam(Guns2Registration.G12, G12_SUB);
    public static final BulletConfig G12_SHREDDER_SLUG = shredderBeam(Guns2Registration.G12_SLUG, G12_SUB_SLUG);
    public static final BulletConfig G12_SHREDDER_FLECHETTE = shredderBeam(Guns2Registration.G12_FLECHETTE, G12_SUB_FLECHETTE);
    public static final BulletConfig G12_SHREDDER_MAGNUM = shredderBeam(Guns2Registration.G12_MAGNUM, G12_SUB_MAGNUM);
    public static final BulletConfig G12_SHREDDER_EXPLOSIVE = shredderBeam(Guns2Registration.G12_EXPLOSIVE, G12_SUB_EXPLOSIVE);
    public static final BulletConfig G12_SHREDDER_PHOSPHORUS = shredderBeam(Guns2Registration.G12_PHOSPHORUS, G12_SUB_PHOSPHORUS);
    public static final BulletConfig G12_SHREDDER_ANTHRAX = shredderBeam(Guns2Registration.G12_ANTHRAX, G12_SUB_ANTHRAX);
    private static final BulletConfig[] G12_STD = {
            Guns2Registration.G12_BP, Guns2Registration.G12_BP_MAGNUM, Guns2Registration.G12_BP_SLUG,
            Guns2Registration.G12, Guns2Registration.G12_SLUG, Guns2Registration.G12_FLECHETTE,
            Guns2Registration.G12_MAGNUM, Guns2Registration.G12_EXPLOSIVE, Guns2Registration.G12_PHOSPHORUS,
            Guns2Registration.G12_ANTHRAX};
    private static final BulletConfig[] G12_SEXY = {
            G12_EQUESTRIAN_BJ, Guns2Registration.G12_BP, Guns2Registration.G12_BP_MAGNUM,
            Guns2Registration.G12_BP_SLUG, Guns2Registration.G12, Guns2Registration.G12_SLUG,
            Guns2Registration.G12_FLECHETTE, Guns2Registration.G12_MAGNUM, Guns2Registration.G12_EXPLOSIVE,
            Guns2Registration.G12_PHOSPHORUS};
    private static final BulletConfig[] G12_SHREDDER_ALL = {
            G12_SHREDDER, G12_SHREDDER_SLUG, G12_SHREDDER_FLECHETTE, G12_SHREDDER_MAGNUM,
            G12_SHREDDER_EXPLOSIVE, G12_SHREDDER_PHOSPHORUS, G12_SHREDDER_ANTHRAX};

    /** {@code XFactory40mm}: flare rounds and 40mm grenades. */
    public static final BulletConfig G26_FLARE = ammo(EnumAmmo.G26_FLARE)
            .setLife(100).setVel(2F).setGrav(0.015D).setImpact(ImpactEffect.IGNITE);
    public static final BulletConfig G26_FLARE_SUPPLY = ammo(EnumAmmo.G26_FLARE_SUPPLY)
            .setLife(100).setVel(2F).setGrav(0.015D).setImpact(ImpactEffect.IGNITE).setAirdrop(Airdrop.SUPPLIES);
    public static final BulletConfig G26_FLARE_WEAPON = ammo(EnumAmmo.G26_FLARE_WEAPON)
            .setLife(100).setVel(2F).setGrav(0.015D).setImpact(ImpactEffect.IGNITE).setAirdrop(Airdrop.WEAPONS);

    private static final BulletConfig G40_BASE = new BulletConfig().setLife(200).setVel(2F).setGrav(0.035D);
    public static final BulletConfig G40_HE = G40_BASE.clone().setAmmo(EnumAmmo.G40_HE)
            .setImpact(ImpactEffect.G40_HE);
    public static final BulletConfig G40_HEAT = G40_BASE.clone().setAmmo(EnumAmmo.G40_HEAT)
            .setImpact(ImpactEffect.G40_HEAT).setDamageMult(0.5F);
    public static final BulletConfig G40_DEMO = G40_BASE.clone().setAmmo(EnumAmmo.G40_DEMO)
            .setImpact(ImpactEffect.G40_DEMO).setDamageMult(0.75F);
    public static final BulletConfig G40_INC = G40_BASE.clone().setAmmo(EnumAmmo.G40_INC)
            .setImpact(ImpactEffect.G40_INC).setDamageMult(0.75F);
    public static final BulletConfig G40_PHOSPHORUS = G40_BASE.clone().setAmmo(EnumAmmo.G40_PHOSPHORUS)
            .setImpact(ImpactEffect.G40_PHOSPHORUS).setDamageMult(0.75F);
    private static final BulletConfig[] G40_ALL = {G40_HE, G40_HEAT, G40_DEMO, G40_INC, G40_PHOSPHORUS};

    /** {@code XFactory45.p45_*}: the .45 ACP ammo items exist even though no tenth-slice gun fires them. */
    public static final BulletConfig P45_SP = ammo(EnumAmmo.P45_SP);
    public static final BulletConfig P45_FMJ = ammo(EnumAmmo.P45_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(2F).setArmorPiercing(0.1F);
    public static final BulletConfig P45_JHP = ammo(EnumAmmo.P45_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    public static final BulletConfig P45_AP = ammo(EnumAmmo.P45_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(5F).setArmorPiercing(0.15F);
    public static final BulletConfig P45_DU = ammo(EnumAmmo.P45_DU)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(2.5F)
            .setThresholdNegation(15F).setArmorPiercing(0.25F);

    /** {@code XFactory50}: the .50 BMG extras beyond the five shared turret configs. */
    public static final BulletConfig BMG50_HE = ammo(EnumAmmo.BMG50_HE)
            .setWear(3F).setDamageMult(1.75F).setImpact(ImpactEffect.BMG50_HE);
    public static final BulletConfig BMG50_SM = ammo(EnumAmmo.BMG50_SM)
            .setWear(10F).setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(2.5F)
            .setThresholdNegation(30F).setArmorPiercing(0.35F);
    public static final BulletConfig BMG50_BLACK = ammo(EnumAmmo.BMG50_BLACK)
            .setWear(5F).setDoesPenetrate(true).setDamageFalloffByPen(false).setSpectral(true)
            .setDamageMult(1.5F).setHeadshot(3F).setThresholdNegation(30F).setArmorPiercing(0.35F);
    public static final BulletConfig BMG50_EQUESTRIAN = ammo(EnumAmmo.BMG50_EQUESTRIAN)
            .setDamageMult(0F).setImpact(ImpactEffect.EQUESTRIAN_BUILDING);

    /** {@code XFactory50.gun_amat} accepted rounds (the shared configs are TurretAmmo's). */
    private static final BulletConfig[] BMG50_STD = {TurretAmmo.BMG50_SP, TurretAmmo.BMG50_FMJ,
            TurretAmmo.BMG50_JHP, TurretAmmo.BMG50_AP, TurretAmmo.BMG50_DU};
    private static final BulletConfig[] BMG50_AMAT = {TurretAmmo.BMG50_SP, TurretAmmo.BMG50_FMJ,
            TurretAmmo.BMG50_JHP, TurretAmmo.BMG50_AP, TurretAmmo.BMG50_DU, BMG50_SM, BMG50_HE};
    private static final BulletConfig[] BMG50_SUBTLETY = {BMG50_EQUESTRIAN, TurretAmmo.BMG50_SP,
            TurretAmmo.BMG50_FMJ, TurretAmmo.BMG50_JHP, TurretAmmo.BMG50_AP, TurretAmmo.BMG50_DU,
            BMG50_SM, BMG50_HE};
    private static final BulletConfig[] BMG50_PENANCE = {TurretAmmo.BMG50_SP, TurretAmmo.BMG50_FMJ,
            TurretAmmo.BMG50_JHP, TurretAmmo.BMG50_AP, TurretAmmo.BMG50_DU, BMG50_SM, BMG50_HE, BMG50_BLACK};
    private static final BulletConfig[] BMG50_M2 = {TurretAmmo.BMG50_SP, TurretAmmo.BMG50_FMJ,
            TurretAmmo.BMG50_JHP, TurretAmmo.BMG50_AP, TurretAmmo.BMG50_DU, BMG50_HE};

    /** {@code XFactory35800.p35800*}: the Aberrator's .35-800 beam rounds. */
    public static final BulletConfig P35_800 = ammo(EnumAmmo.P35_800)
            .setArmorPiercing(0.5F).setThresholdNegation(50F).setBeam().setSpread(0F).setLife(3);
    public static final BulletConfig P35_800_BL = ammo(EnumAmmo.P35_800_BL)
            .setArmorPiercing(0.5F).setThresholdNegation(50F).setBeam().setSpread(0F).setLife(3)
            .setBeamImpact(BeamImpact.BLACK);
    private static final BulletConfig[] P35_ALL = {P35_800, P35_800_BL};

    /** {@code XFactory44}: the two secret .44 Equestrian effects and the Henry Counter's rebar. */
    public static final BulletConfig M44_EQUESTRIAN_PIP = ammo(EnumAmmo.M44_EQUESTRIAN)
            .setDamageMult(0F).setImpact(ImpactEffect.EQUESTRIAN_BOXCAR);
    public static final BulletConfig M44_EQUESTRIAN_MN7 = ammo(EnumAmmo.M44_EQUESTRIAN)
            .setDamageMult(0F).setImpact(ImpactEffect.EQUESTRIAN_TORPEDO);
    /** {@code XFactory44.rebar}: item bolt_steel, EXPLOSIVE, threshold 35, AP 0.5, headshot 2.5, corrupted. */
    public static final BulletConfig REBAR = new BulletConfig().setAmmoId("bolt_steel")
            .setupDamageClass(DamageClass.EXPLOSIVE).setThresholdNegation(35F).setArmorPiercing(0.5F)
            .setHeadshot(2.5F).setCorrupted(true);

    /** {@code XFactory762mm.energy_lacunae_*} and {@code hell_pellet}. */
    public static final BulletConfig ENERGY_LACUNAE = ammo(EnumAmmo.CAPACITOR)
            .setupDamageClass(DamageClass.LASER).setBeam().setReloadCount(40).setSpread(0F).setLife(5);
    public static final BulletConfig ENERGY_LACUNAE_OVERCHARGE = ammo(EnumAmmo.CAPACITOR_OVERCHARGE)
            .setupDamageClass(DamageClass.LASER).setBeam().setReloadCount(40).setSpread(0F).setLife(5)
            .setDoesPenetrate(true);
    public static final BulletConfig ENERGY_LACUNAE_IR = ammo(EnumAmmo.CAPACITOR_IR)
            .setupDamageClass(DamageClass.FIRE).setBeam().setReloadCount(40).setSpread(0F).setLife(5)
            .setBeamImpact(BeamImpact.FIRE);
    private static final BulletConfig[] LACUNAE_ALL = {ENERGY_LACUNAE, ENERGY_LACUNAE_OVERCHARGE, ENERGY_LACUNAE_IR};
    /** {@code XFactory762mm.hell_pellet}: nugget_lead belt round, ELECTRIC, vel 0.5, life 200, corrupted. */
    public static final BulletConfig HELL_PELLET = new BulletConfig().setAmmoId("nugget_lead")
            .setupDamageClass(DamageClass.ELECTRIC).setVel(0.5F).setSpread(0.02F).setThresholdNegation(25F)
            .setArmorPiercing(0.5F).setCorrupted(true).setLife(200);

    /** {@code XFactoryTool.fext_*}: fire extinguisher tanks. */
    public static final BulletConfig FEXT_WATER = new BulletConfig().setAmmoId("ammo_fireext")
            .setReloadCount(300).setLife(100).setVel(0.75F).setGrav(0.04D).setSpread(0.025F)
            .setImpact(ImpactEffect.FIREEXT_WATER);
    public static final BulletConfig FEXT_FOAM = new BulletConfig().setAmmoId("ammo_fireext_foam")
            .setReloadCount(300).setLife(100).setVel(0.75F).setGrav(0.04D).setSpread(0.05F)
            .setImpact(ImpactEffect.FIREEXT_FOAM);
    public static final BulletConfig FEXT_SAND = new BulletConfig().setAmmoId("ammo_fireext_sand")
            .setReloadCount(300).setLife(100).setVel(0.75F).setGrav(0.04D).setSpread(0.05F)
            .setImpact(ImpactEffect.FIREEXT_SAND);
    private static final BulletConfig[] FEXT_ALL = {FEXT_WATER, FEXT_FOAM, FEXT_SAND};

    /** {@code XFactoryTool.ct_*}: charge thrower rounds. */
    public static final BulletConfig CT_HOOK = ammo(EnumAmmo.CT_HOOK).setLife(6000).setVel(3F)
            .setGrav(0.035D).setDoesPenetrate(true).setDamageFalloffByPen(false)
            .setImpact(ImpactEffect.CT_HOOK);
    public static final BulletConfig CT_MORTAR = ammo(EnumAmmo.CT_MORTAR).setDamageMult(2.5F).setLife(200)
            .setVel(3F).setGrav(0.035D).setImpact(ImpactEffect.CT_MORTAR);
    public static final BulletConfig CT_MORTAR_CHARGE = ammo(EnumAmmo.CT_MORTAR_CHARGE).setDamageMult(5F)
            .setLife(200).setVel(3F).setGrav(0.035D).setImpact(ImpactEffect.CT_MORTAR_CHARGE);
    private static final BulletConfig[] CT_ALL = {CT_HOOK, CT_MORTAR, CT_MORTAR_CHARGE};

    private static final BulletConfig[] M44_STD = {Guns2Registration.M44_BP, Guns2Registration.M44_SP,
            Guns2Registration.M44_FMJ, Guns2Registration.M44_JHP, Guns2Registration.M44_AP,
            Guns2Registration.M44_EXPRESS};

    private static BulletConfig shredderSub(BulletConfig original) {
        BulletConfig cfg = original.clone();
        cfg.setRicochetAngle(90F).setRicochetCount(3).setVel(0.5F).setLife(50)
                .setupDamageClass(DamageClass.PLASMA);
        return cfg;
    }

    private static BulletConfig shredderBeam(BulletConfig original, BulletConfig submunition) {
        return new BulletConfig().setAmmo(original.ammoType).setBeam().setLife(5)
                .setDamageMult(original.damageMult * original.projectilesMax)
                .setupDamageClass(DamageClass.LASER).setShredder(submunition);
    }

    /* ------------------------------------------------------------------ gun configs */

    /** {@code GunFactory.gun_debug}: dura 600, draw 15, inspect 23, two receivers (10 / 5 damage). */
    public static final GunConfig DEBUG_CONFIG = new GunConfig().dura(600F).draw(15).inspect(23)
            .crosshair("L_CLASSIC")
            .rec(new Receiver(0).dmg(10F).delay(14).reload(46).jam(23)
                            .sound("hbm:weapon.44Shoot", 1F, 1F)
                            .mag(MagazineStandard.full(0, 12).addConfigs(DEBUG_BULLET))
                            .offset(0.75D, -0.0625D, -0.3125D),
                    new Receiver(1).dmg(5F).delay(14).reload(46).jam(23)
                            .sound("hbm:weapon.44Shoot", 1F, 1F)
                            .mag(MagazineStandard.full(1, 12).addConfigs(DEBUG_SHOT))
                            .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory44.gun_henry_counter}: dura 30000, draw 15, inspect 23, damage 50, rebar, pitch 0.75. */
    public static final GunConfig HENRY_COUNTER_CONFIG = new GunConfig().dura(30_000F).draw(15).inspect(23)
            .reloadSequential(true).crosshair("L_CIRCUMFLEX")
            .rec(new Receiver(0).dmg(50F).spreadHipfire(0F).delay(20).reload(25, 11, 14, 8).jam(45)
                    .sound("hbm:weapon.fire.rifle", 1F, 0.75F)
                    .mag(MagazineStandard.single(0, 14).addConfigs(REBAR))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(5F, 0F, 0F, 1F));

    /** {@code XFactory40mm.gun_flaregun}: dura 100, draw 7, inspect 39, damage 15, single shot. */
    public static final GunConfig FLAREGUN_CONFIG = new GunConfig().dura(100F).draw(7).inspect(39)
            .crosshair("L_CIRCUMFLEX")
            .rec(new Receiver(0).dmg(15F).delay(20).reload(28).jam(33)
                    .sound("hbm:weapon.hkShoot", 1F, 1F)
                    .mag(MagazineStandard.single(0, 1).addConfigs(G26_FLARE, G26_FLARE_SUPPLY, G26_FLARE_WEAPON))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(10F, 0F, 0F, 1.5F));

    /** {@code XFactory22lr.gun_star_f}: dura 375, draw 15, inspect 38, damage 12.5, mag 15. */
    public static final GunConfig STAR_F_CONFIG = new GunConfig().dura(375F).draw(15).inspect(38)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(12.5F).delay(5).dry(17).spread(0.01F).reload(40).jam(32)
                    .sound("hbm:weapon.fire.pistolLight", 1F, 1F)
                    .mag(MagazineStandard.full(0, 15).addConfigs(P22_ALL))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D)
                    .recoil(2.5F, 0F, 0F, 0.5F));
    /** {@code XFactory22lr.gun_star_f_akimbo}, left config: side +0.25. */
    public static final GunConfig STAR_F_AKIMBO_LEFT_CONFIG = new GunConfig().dura(375F).draw(15).inspect(38)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(12.5F).delay(5).dry(17).spread(0.01F).reload(40).jam(32)
                    .sound("hbm:weapon.fire.pistolLight", 1F, 1F)
                    .mag(MagazineStandard.full(0, 15).addConfigs(P22_ALL))
                    .offset(1D, -0.0625D * 1.5D, 0.25D)
                    .recoil(2.5F, 0F, 0F, 0.5F));
    /** {@code XFactory22lr.gun_star_f_akimbo}, right config: side -0.25, own magazine index 1. */
    public static final GunConfig STAR_F_AKIMBO_RIGHT_CONFIG = new GunConfig().dura(375F).draw(15).inspect(38)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(12.5F).delay(5).dry(17).spread(0.01F).reload(40).jam(32)
                    .sound("hbm:weapon.fire.pistolLight", 1F, 1F)
                    .mag(MagazineStandard.full(1, 15).addConfigs(P22_ALL))
                    .offset(1D, -0.0625D * 1.5D, -0.25D)
                    .recoil(2.5F, 0F, 0F, 0.5F));

    /** {@code XFactory22lr.gun_am180}: dura 4425, draw 15, inspect 38, damage 2, auto, mag 177. */
    public static final GunConfig AM180_CONFIG = new GunConfig().dura(177F * 25F).draw(15).inspect(38)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(2F).delay(1).dry(10).auto(true).spread(0.01F).reload(66).jam(30)
                    .sound("hbm:weapon.fire.greaseGun", 1F, 1F)
                    .mag(MagazineStandard.full(0, 177).addConfigs(P22_ALL))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D)
                    .recoil(0F, 0.25F, 0F, 0.25F));

    /** {@code XFactory40mm.gun_congolake}: dura 400, draw 7, inspect 39, sequential reload, changes type. */
    public static final GunConfig CONGOLAKE_CONFIG = new GunConfig().dura(400F).draw(7).inspect(39)
            .reloadSequential(true).reloadChangeType(true).crosshair("L_CIRCUMFLEX")
            .rec(new Receiver(0).dmg(20F).delay(24).reload(16, 16, 16, 0).jam(0)
                    .sound("hbm:weapon.glShoot", 1F, 1F)
                    .mag(MagazineStandard.single(0, 4).addConfigs(G40_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(10F, 0F, 0F, 1.5F));

    /** {@code XFactory40mm.gun_mk108}: dura 5000, draw 20, inspect 65, autoshotgun 30-round drum. */
    public static final GunConfig MK108_CONFIG = new GunConfig().dura(5_000F).draw(20).inspect(65)
            .crosshair("L_CIRCUMFLEX").hideCrosshair(false)
            .rec(new Receiver(0).dmg(25F).delay(10).auto(true).dryfireAfterAuto(true).reload(135).jam(25)
                    .sound("hbm:weapon.fire.mk108", 1F, 1F)
                    .mag(MagazineStandard.full(0, 30).addConfigs(G40_ALL))
                    .offset(0.75D, -0.125D, -0.125D)
                    .recoil(1F, 1F, 0F, 1F));

    /** {@code XFactoryFlamer.gun_chemthrower}: dura 90000, draw 10, inspect 17, 3000 mB fluid tank. */
    public static final GunConfig CHEMTHROWER_CONFIG = new GunConfig().dura(90_000F).draw(10).inspect(17)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(0F).delay(1).spreadHipfire(0F).auto(true)
                    .mag(new MagazineFluid(0, 3_000))
                    .offset(0.75D, -0.0625D, -0.25D)
                    .canFire(ItemGunChemthrower.LAMBDA_CAN_FIRE)
                    .fire(ItemGunChemthrower.LAMBDA_FIRE));

    /** {@code XFactory50.gun_amat}: dura 350, draw 20, inspect 50, damage 30, mag 7. */
    public static final GunConfig AMAT_CONFIG = new GunConfig().dura(350F).draw(20).inspect(50)
            .crosshair("CIRCLE").scopeTexture("textures/misc/scope_amat.png")
            .rec(new Receiver(0).dmg(30F).delay(25).dry(25).spreadHipfire(0.05F).reload(51).jam(43)
                    .sound("hbm:weapon.fire.amat", 1F, 1F)
                    .mag(MagazineStandard.full(0, 7).addConfigs(BMG50_AMAT))
                    .offset(1D, -0.0625D * 1.5D, -0.25D)
                    .recoil(12.5F, 0F, 0F, 1F));
    /** {@code XFactory50.gun_amat_subtlety}: dura 1000, damage 50, accepts the Equestrian round first. */
    public static final GunConfig AMAT_SUBTLETY_CONFIG = new GunConfig().dura(1_000F).draw(20).inspect(50)
            .crosshair("CIRCLE").scopeTexture("textures/misc/scope_amat.png")
            .rec(new Receiver(0).dmg(50F).delay(25).dry(25).spreadHipfire(0.05F).reload(51).jam(43)
                    .sound("hbm:weapon.fire.amat", 1F, 1F)
                    .mag(MagazineStandard.full(0, 7).addConfigs(BMG50_SUBTLETY))
                    .offset(1D, -0.0625D * 1.5D, -0.25D)
                    .recoil(12.5F, 0F, 0F, 1F));
    /** {@code XFactory50.gun_amat_penance}: dura 5000, damage 45, thermal, silenced, accepts BMG50_BLACK. */
    public static final GunConfig AMAT_PENANCE_CONFIG = new GunConfig().dura(5_000F).draw(20).inspect(50)
            .crosshair("CIRCLE").scopeTexture("textures/misc/scope_penance.png").thermalSights(true)
            .rec(new Receiver(0).dmg(45F).delay(25).dry(25).spreadHipfire(0F).reload(51).jam(43)
                    .sound("hbm:weapon.silencerShoot", 1F, 1F)
                    .mag(MagazineStandard.full(0, 7).addConfigs(BMG50_PENANCE))
                    .offset(1D, -0.0625D * 1.5D, -0.25D)
                    .recoil(12.5F, 0F, 0F, 1F));

    /** {@code XFactory50.gun_m2}: dura 3000, draw 10, inspect 31, damage 7.5, belt fed, spread 0.005. */
    public static final GunConfig M2_CONFIG = new GunConfig().dura(3_000F).draw(10).inspect(31)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(7.5F).delay(2).dry(10).auto(true).spread(0.005F)
                    .sound("hbm:turret.chekhov_fire", 1F, 1F)
                    .mag(new MagazineBelt().addConfigs(BMG50_M2))
                    .offset(1D, -0.0625D * 2.5D, -0.25D)
                    .recoil(0F, 0.5F, 0F, 0.5F));

    /** {@code XFactory12ga.gun_autoshotgun}: dura 2000, draw 10, inspect 33, damage 48, auto. */
    public static final GunConfig AUTOSHOTGUN_CONFIG = new GunConfig().dura(2_000F).draw(10).inspect(33)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(48F).delay(10).auto(true).autoAfterDry(true).dryfireAfterAuto(true)
                    .reload(44).jam(19)
                    .sound("hbm:weapon.fire.shotgunAuto", 1F, 1F)
                    .mag(MagazineStandard.full(0, 20).addConfigs(G12_STD))
                    .offset(0.75D, -0.125D, -0.25D)
                    .recoil(1.5F, 1.5F, 0F, 0.5F));
    /** {@code XFactory12ga.gun_autoshotgun_shredder}: dura 2000, damage 50, belt-fed shredder beams. */
    public static final GunConfig AUTOSHOTGUN_SHREDDER_CONFIG = new GunConfig().dura(2_000F).draw(10).inspect(33)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(50F).delay(10).auto(true).autoAfterDry(true).dryfireAfterAuto(true)
                    .reload(44).jam(19)
                    .sound("hbm:weapon.fire.shotgunAuto", 1F, 1F)
                    .mag(new MagazineBelt().addConfigs(G12_SHREDDER_ALL))
                    .offset(0.75D, -0.125D, -0.25D)
                    .recoil(1.5F, 1.5F, 0F, 0.5F));
    /** {@code XFactory12ga.gun_autoshotgun_sexy}: dura 5000, draw 20, inspect 65, damage 64, mag 100. */
    public static final GunConfig AUTOSHOTGUN_SEXY_CONFIG = new GunConfig().dura(5_000F).draw(20).inspect(65)
            .reloadSequential(true).inspectCancel(false).crosshair("L_CIRCLE").hideCrosshair(false)
            .rec(new Receiver(0).dmg(64F).delay(4).auto(true).dryfireAfterAuto(true).reload(110).jam(19)
                    .sound("hbm:weapon.fire.shotgunAuto", 1F, 1F)
                    .mag(MagazineStandard.full(0, 100).addConfigs(G12_SEXY))
                    .offset(0.75D, -0.125D, -0.25D)
                    .recoil(0F, 0.5F, 0F, 0.5F));
    /** {@code XFactory10ga.gun_autoshotgun_heretic}: dura 0 (no dura call), damage 100, mag 250, no wear. */
    public static final GunConfig AUTOSHOTGUN_HERETIC_CONFIG = new GunConfig().dura(0F).draw(20).inspect(65)
            .reloadSequential(true).inspectCancel(false).crosshair("L_CIRCLE").hideCrosshair(false)
            .rec(new Receiver(0).dmg(100F).delay(3).auto(true).dryfireAfterAuto(true).reload(110).jam(19)
                    .sound("hbm:weapon.fire.shotgunAuto", 1F, 1F)
                    .mag(MagazineStandard.full(0, 250).addConfigs(G10_ALL))
                    .offset(0.75D, -0.125D, -0.25D).nowear(true)
                    .recoil(0F, 0.5F, 0F, 0.5F));

    /** {@code XFactory762mm.gun_minigun_lacunae}: dura 50000, damage 12, capacitor-fed laser gatling. */
    public static final GunConfig MINIGUN_LACUNAE_CONFIG = new GunConfig().dura(50_000F).draw(20).inspect(20)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(12F).delay(1).auto(true).dry(15).reload(15).spread(0.01F)
                    .sound("hbm:weapon.fire.laserGatling", 1F, 1F)
                    .mag(MagazineStandard.full(0, 200).addConfigs(LACUNAE_ALL))
                    .offset(1D, -0.0625D * 2.5D, -0.25D)
                    .recoil(0F, 0F, 0F, 0F));
    /** {@code XFactory762mm.gun_minigun_hell}: dura 500000, damage 25, lead-nugget belt, pitch 1.5. */
    public static final GunConfig MINIGUN_HELL_CONFIG = new GunConfig().dura(500_000F).draw(20).inspect(20)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(25F).delay(2).auto(true).dry(15).spread(0.01F)
                    .sound("hbm:weapon.calShoot", 1F, 1.5F)
                    .mag(new MagazineBelt().addConfigs(HELL_PELLET))
                    .offset(1D, -0.0625D * 2.5D, -0.25D)
                    .recoil(0F, 0.5F, 0F, 0.5F));

    /** {@code XFactory44.gun_hangman}: dura 600, draw 10, inspect 31, damage 25, mag 8. */
    public static final GunConfig HANGMAN_CONFIG = new GunConfig().dura(600F).draw(10).inspect(31)
            .inspectCancel(false).crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(25F).delay(10).reload(46).jam(23)
                    .sound("hbm:weapon.44Shoot", 1F, 1F)
                    .mag(MagazineStandard.full(0, 8).addConfigs(M44_STD))
                    .offset(1D, -0.0625D * 2.5D, -0.25D)
                    .recoil(5F, 0F, 0F, 1F));

    /** {@code XFactory35800.gun_aberrator}: dura 2000, draw 10, inspect 26, damage 100, .35-800 beams. */
    public static final GunConfig ABERRATOR_CONFIG = new GunConfig().dura(2_000F).draw(10).inspect(26)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(100F).delay(13).dry(21).reload(51)
                    .sound("hbm:weapon.fire.aberrator", 1F, 1F)
                    .mag(MagazineStandard.full(0, 5).addConfigs(P35_ALL))
                    .offset(0.75D, -0.0625D * 1.5D, -0.1875D).nowear(true)
                    .recoil(10F, 0F, 0F, 1.5F));
    /** {@code XFactory35800.gun_aberrator_eott}, left config: side +0.1875. */
    public static final GunConfig ABERRATOR_EOTT_LEFT_CONFIG = new GunConfig().dura(2_000F).draw(10).inspect(26)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(100F).spreadHipfire(0F).delay(13).dry(21).reload(51)
                    .sound("hbm:weapon.fire.aberrator", 1F, 1F)
                    .mag(MagazineStandard.full(0, 5).addConfigs(P35_ALL))
                    .offset(0.75D, -0.0625D * 1.5D, 0.1875D).nowear(true)
                    .recoil(10F, 0F, 0F, 1.5F));
    /** {@code XFactory35800.gun_aberrator_eott}, right config: side -0.1875, own magazine index 1. */
    public static final GunConfig ABERRATOR_EOTT_RIGHT_CONFIG = new GunConfig().dura(2_000F).draw(10).inspect(26)
            .crosshair("CIRCLE")
            .rec(new Receiver(0).dmg(100F).spreadHipfire(0F).delay(13).dry(21).reload(51)
                    .sound("hbm:weapon.fire.aberrator", 1F, 1F)
                    .mag(MagazineStandard.full(1, 5).addConfigs(P35_ALL))
                    .offset(0.75D, -0.0625D * 1.5D, -0.1875D).nowear(true)
                    .recoil(10F, 0F, 0F, 1.5F));

    /** {@code XFactory12ga.gun_liberator}: dura 200, draw 20, inspect 21, damage 16, 4-round burst. */
    public static final GunConfig LIBERATOR_CONFIG = new GunConfig().dura(200F).draw(20).inspect(21)
            .reloadSequential(true).crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(16F).delay(20).rounds(4).reload(25, 15, 7, 0).jam(45)
                    .sound("hbm:weapon.fire.shotgunAlt", 1F, 1F)
                    .mag(MagazineStandard.single(0, 4).addConfigs(G12_STD))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(5F, 0F, 0F, 1.5F));
    /** {@code XFactory12ga.gun_spas12}: dura 600, draw 20, inspect 39, damage 32, pre/begin/cycle/end/post 5/10/10/10/0. */
    public static final GunConfig SPAS12_CONFIG = new GunConfig().dura(600F).draw(20).inspect(39)
            .reloadSequential(true).reloadChangeType(true).crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(32F).spreadHipfire(0F).delay(20).reload(5, 10, 10, 10, 0).jam(36)
                    .sound("hbm:weapon.shotgunShoot", 1F, 1F)
                    .mag(MagazineStandard.single(0, 8).addConfigs(G12_STD))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(10F, 0F, 0F, 1.5F));

    /** {@code XFactory10ga.gun_double_barrel}: dura 1000, draw 10, inspect 39, damage 30, 2 rounds, reload on empty. */
    public static final GunConfig DOUBLE_BARREL_CONFIG = new GunConfig().dura(1_000F).draw(10).inspect(39)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(30F).rounds(2).delay(10).reload(41).reloadOnEmpty(true)
                    .sound("hbm:weapon.fire.shotgun", 1F, 0.9F)
                    .mag(MagazineStandard.full(0, 2).addConfigs(G10_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(10F, 0F, 0F, 1.5F));
    /** {@code XFactory10ga.gun_double_barrel_sacred_dragon}: dura 6000, damage 45, ammo spread 1.35. */
    public static final GunConfig DOUBLE_BARREL_SACRED_DRAGON_CONFIG = new GunConfig().dura(6_000F).draw(10).inspect(39)
            .crosshair("L_CIRCLE")
            .rec(new Receiver(0).dmg(45F).spreadAmmo(1.35F).rounds(2).delay(10).reload(41).reloadOnEmpty(true)
                    .sound("hbm:weapon.fire.shotgun", 1F, 0.9F)
                    .mag(MagazineStandard.full(0, 2).addConfigs(G10_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .recoil(10F, 0F, 0F, 1.5F));

    /** {@code XFactoryTool.gun_fireext}: dura 5000, draw 10, inspect 55, damage 0, 300-round tank, auto. */
    public static final GunConfig FIREEXT_CONFIG = new GunConfig().dura(5_000F).draw(10).inspect(55)
            .reloadChangeType(true).crosshair("L_CIRCLE").hideCrosshair(false)
            .rec(new Receiver(0).dmg(0F).delay(1).dry(0).auto(true).spread(0F).spreadHipfire(0F).reload(20).jam(0)
                    .sound("hbm:weapon.extinguisher", 1F, 1F)
                    .mag(MagazineStandard.full(0, 300).addConfigs(FEXT_ALL))
                    .offset(1D, -0.0625D * 2.5D, -0.25D));
    /** {@code XFactoryTool.gun_charge_thrower}: dura 3000, draw 10, inspect 55, damage 10, single-round, auto. */
    public static final GunConfig CHARGE_THROWER_CONFIG = new GunConfig().dura(3_000F).draw(10).inspect(55)
            .reloadChangeType(true).crosshair("L_CIRCUMFLEX").hideCrosshair(false)
            .rec(new Receiver(0).dmg(10F).delay(4).dry(10).auto(true).spread(0F).spreadHipfire(0F).reload(60).jam(0)
                    .sound("hbm:weapon.fire.grenade", 1F, 1F)
                    .mag(MagazineStandard.full(0, 1).addConfigs(CT_ALL))
                    .offset(1D, -0.0625D * 2.5D, -0.25D)
                    .recoil(10F, 0F, 0F, 1.5F));
    /** {@code XFactoryDrill.gun_drill}: dura 3000, draw 10, inspect 55, damage 10, delay 20/dry 30, auto, 4000 mB engine. */
    public static final GunConfig DRILL_CONFIG = new GunConfig().dura(3_000F).draw(10).inspect(55)
            .crosshair("L_CIRCUMFLEX").hideCrosshair(false)
            .rec(new Receiver(0).dmg(10F).delay(20).dry(30).auto(true).jam(0)
                    .mag(new MagazineLiquidEngine(0, 4_000, HbmFluids.GASOLINE, HbmFluids.GASOLINE_LEADED,
                            HbmFluids.COALGAS, HbmFluids.COALGAS_LEADED))
                    .offset(1D, -0.0625D * 2.5D, -0.25D)
                    .fire(ItemGunDrill.LAMBDA_DRILL_FIRE));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    private static RegistryObject<Item> plain(String name, Supplier<Item> supplier) {
        RegistryObject<Item> item = ITEMS.register(name, supplier);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_P22_SP = ammoItem(EnumAmmo.P22_SP);
    public static final RegistryObject<Item> AMMO_P22_FMJ = ammoItem(EnumAmmo.P22_FMJ);
    public static final RegistryObject<Item> AMMO_P22_JHP = ammoItem(EnumAmmo.P22_JHP);
    public static final RegistryObject<Item> AMMO_P22_AP = ammoItem(EnumAmmo.P22_AP);
    public static final RegistryObject<Item> AMMO_BMG50_HE = ammoItem(EnumAmmo.BMG50_HE);
    public static final RegistryObject<Item> AMMO_BMG50_SM = ammoItem(EnumAmmo.BMG50_SM);
    public static final RegistryObject<Item> AMMO_G26_FLARE = ammoItem(EnumAmmo.G26_FLARE);
    public static final RegistryObject<Item> AMMO_G26_FLARE_SUPPLY = ammoItem(EnumAmmo.G26_FLARE_SUPPLY);
    public static final RegistryObject<Item> AMMO_G26_FLARE_WEAPON = ammoItem(EnumAmmo.G26_FLARE_WEAPON);
    public static final RegistryObject<Item> AMMO_G40_HEAT = ammoItem(EnumAmmo.G40_HEAT);
    public static final RegistryObject<Item> AMMO_G40_DEMO = ammoItem(EnumAmmo.G40_DEMO);
    public static final RegistryObject<Item> AMMO_G40_INC = ammoItem(EnumAmmo.G40_INC);
    public static final RegistryObject<Item> AMMO_G40_PHOSPHORUS = ammoItem(EnumAmmo.G40_PHOSPHORUS);
    public static final RegistryObject<Item> AMMO_G10 = ammoItem(EnumAmmo.G10);
    public static final RegistryObject<Item> AMMO_G10_SHRAPNEL = ammoItem(EnumAmmo.G10_SHRAPNEL);
    public static final RegistryObject<Item> AMMO_G10_DU = ammoItem(EnumAmmo.G10_DU);
    public static final RegistryObject<Item> AMMO_G10_SLUG = ammoItem(EnumAmmo.G10_SLUG);
    public static final RegistryObject<Item> AMMO_G10_EXPLOSIVE = ammoItem(EnumAmmo.G10_EXPLOSIVE);
    public static final RegistryObject<Item> AMMO_P45_SP = ammoItem(EnumAmmo.P45_SP);
    public static final RegistryObject<Item> AMMO_P45_FMJ = ammoItem(EnumAmmo.P45_FMJ);
    public static final RegistryObject<Item> AMMO_P45_JHP = ammoItem(EnumAmmo.P45_JHP);
    public static final RegistryObject<Item> AMMO_P45_AP = ammoItem(EnumAmmo.P45_AP);
    public static final RegistryObject<Item> AMMO_P45_DU = ammoItem(EnumAmmo.P45_DU);
    public static final RegistryObject<Item> AMMO_CT_HOOK = ammoItem(EnumAmmo.CT_HOOK);
    public static final RegistryObject<Item> AMMO_CT_MORTAR = ammoItem(EnumAmmo.CT_MORTAR);
    public static final RegistryObject<Item> AMMO_CT_MORTAR_CHARGE = ammoItem(EnumAmmo.CT_MORTAR_CHARGE);
    public static final RegistryObject<Item> AMMO_M44_EQUESTRIAN = ammoItem(EnumAmmo.M44_EQUESTRIAN);
    public static final RegistryObject<Item> AMMO_G12_EQUESTRIAN = ammoItem(EnumAmmo.G12_EQUESTRIAN);
    public static final RegistryObject<Item> AMMO_BMG50_EQUESTRIAN = ammoItem(EnumAmmo.BMG50_EQUESTRIAN);
    public static final RegistryObject<Item> AMMO_P35_800 = ammoItem(EnumAmmo.P35_800);
    public static final RegistryObject<Item> AMMO_BMG50_BLACK = ammoItem(EnumAmmo.BMG50_BLACK);
    public static final RegistryObject<Item> AMMO_P35_800_BL = ammoItem(EnumAmmo.P35_800_BL);

    /** Original {@code ModItems.ammo_debug}: plain 64-stack item, texture {@code ammo_45}. */
    public static final RegistryObject<Item> AMMO_DEBUG = plain("ammo_debug",
            () -> new Item(new Item.Properties().stacksTo(64)));
    /** Original {@code ModItems.ammo_fireext} (AmmoFireExt.WATER/FOAM/SAND flattened). */
    public static final RegistryObject<Item> AMMO_FIREEXT = plain("ammo_fireext",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> AMMO_FIREEXT_FOAM = plain("ammo_fireext_foam",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> AMMO_FIREEXT_SAND = plain("ammo_fireext_sand",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> GUN_DEBUG = gun("gun_debug", WeaponQuality.DEBUG, null, 0, DEBUG_CONFIG);
    public static final RegistryObject<Item> GUN_HENRY_COUNTER = counter("gun_henry_counter", WeaponQuality.CORRUPTED,
            null, 0, HENRY_COUNTER_CONFIG);
    public static final RegistryObject<Item> GUN_FLAREGUN = gun("gun_flaregun", WeaponQuality.A_SIDE,
            G26_FLARE, 3, FLAREGUN_CONFIG);
    public static final RegistryObject<Item> GUN_AM180 = gun("gun_am180", WeaponQuality.A_SIDE,
            P22_SP, 35, AM180_CONFIG);
    public static final RegistryObject<Item> GUN_LIBERATOR = gun("gun_liberator", WeaponQuality.A_SIDE,
            Guns2Registration.G12, 12, LIBERATOR_CONFIG);
    public static final RegistryObject<Item> GUN_CONGOLAKE = gun("gun_congolake", WeaponQuality.A_SIDE,
            G40_HE, 8, CONGOLAKE_CONFIG);
    public static final RegistryObject<Item> GUN_SPAS12 = gun("gun_spas12", WeaponQuality.A_SIDE,
            Guns2Registration.G12, 16, SPAS12_CONFIG);
    public static final RegistryObject<Item> GUN_STAR_F = gun("gun_star_f", WeaponQuality.A_SIDE,
            P22_SP, 15, STAR_F_CONFIG);
    public static final RegistryObject<Item> GUN_STAR_F_AKIMBO = gun("gun_star_f_akimbo", WeaponQuality.B_SIDE,
            P22_SP, 30, STAR_F_AKIMBO_LEFT_CONFIG, STAR_F_AKIMBO_RIGHT_CONFIG);
    public static final RegistryObject<Item> GUN_MK108 = gun("gun_mk108", WeaponQuality.A_SIDE,
            G40_HE, 50, MK108_CONFIG);
    public static final RegistryObject<Item> GUN_CHEMTHROWER = chemthrower("gun_chemthrower", WeaponQuality.A_SIDE,
            null, 0, CHEMTHROWER_CONFIG);
    public static final RegistryObject<Item> GUN_AMAT = gun("gun_amat", WeaponQuality.A_SIDE,
            TurretAmmo.BMG50_SP, 7, AMAT_CONFIG);
    public static final RegistryObject<Item> GUN_AMAT_SUBTLETY = gun("gun_amat_subtlety", WeaponQuality.LEGENDARY,
            TurretAmmo.BMG50_JHP, 7, AMAT_SUBTLETY_CONFIG);
    public static final RegistryObject<Item> GUN_AMAT_PENANCE = gun("gun_amat_penance", WeaponQuality.LEGENDARY,
            TurretAmmo.BMG50_JHP, 7, AMAT_PENANCE_CONFIG);
    public static final RegistryObject<Item> GUN_M2 = gun("gun_m2", WeaponQuality.A_SIDE,
            TurretAmmo.BMG50_FMJ, 25, M2_CONFIG);
    public static final RegistryObject<Item> GUN_AUTOSHOTGUN = gun("gun_autoshotgun", WeaponQuality.A_SIDE,
            Guns2Registration.G12, 20, AUTOSHOTGUN_CONFIG);
    public static final RegistryObject<Item> GUN_AUTOSHOTGUN_SHREDDER = gun("gun_autoshotgun_shredder",
            WeaponQuality.B_SIDE, Guns2Registration.G12, 20, AUTOSHOTGUN_SHREDDER_CONFIG);
    public static final RegistryObject<Item> GUN_AUTOSHOTGUN_SEXY = gun("gun_autoshotgun_sexy",
            WeaponQuality.LEGENDARY, Guns2Registration.G12_MAGNUM, 50, AUTOSHOTGUN_SEXY_CONFIG);
    public static final RegistryObject<Item> GUN_AUTOSHOTGUN_HERETIC = gun("gun_autoshotgun_heretic",
            WeaponQuality.DEBUG, G10, 50, AUTOSHOTGUN_HERETIC_CONFIG);
    public static final RegistryObject<Item> GUN_MINIGUN_LACUNAE = gun("gun_minigun_lacunae",
            WeaponQuality.LEGENDARY, ENERGY_LACUNAE, 15, MINIGUN_LACUNAE_CONFIG);
    public static final RegistryObject<Item> GUN_MINIGUN_HELL = gun("gun_minigun_hell",
            WeaponQuality.CORRUPTED, null, 0, MINIGUN_HELL_CONFIG);
    public static final RegistryObject<Item> GUN_HANGMAN = gun("gun_hangman", WeaponQuality.LEGENDARY,
            Guns2Registration.M44_FMJ, 16, HANGMAN_CONFIG);
    public static final RegistryObject<Item> GUN_ABERRATOR = gun("gun_aberrator", WeaponQuality.SECRET,
            null, 0, ABERRATOR_CONFIG);
    public static final RegistryObject<Item> GUN_ABERRATOR_EOTT = gun("gun_aberrator_eott", WeaponQuality.SECRET,
            null, 0, ABERRATOR_EOTT_LEFT_CONFIG, ABERRATOR_EOTT_RIGHT_CONFIG);
    public static final RegistryObject<Item> GUN_DOUBLE_BARREL = gun("gun_double_barrel", WeaponQuality.SPECIAL,
            G10, 6, DOUBLE_BARREL_CONFIG);
    public static final RegistryObject<Item> GUN_DOUBLE_BARREL_SACRED_DRAGON = gun("gun_double_barrel_sacred_dragon",
            WeaponQuality.B_SIDE, G10_DU, 6, DOUBLE_BARREL_SACRED_DRAGON_CONFIG);
    public static final RegistryObject<Item> GUN_FIREEXT = gun("gun_fireext", WeaponQuality.UTILITY,
            null, 0, FIREEXT_CONFIG);
    public static final RegistryObject<Item> GUN_CHARGE_THROWER = chargeThrower("gun_charge_thrower",
            WeaponQuality.UTILITY, CT_MORTAR, 3, CHARGE_THROWER_CONFIG);
    public static final RegistryObject<Item> GUN_DRILL = drill("gun_drill", WeaponQuality.UTILITY,
            null, 0, DRILL_CONFIG);

    private static RegistryObject<Item> register(String name, Supplier<Item> supplier) {
        RegistryObject<Item> item = ITEMS.register(name, supplier);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    private static RegistryObject<Item> gun(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig... configs) {
        return register(name, () -> new ItemGunStandard(new Item.Properties(), quality, defaultAmmo,
                defaultAmount, configs));
    }

    private static RegistryObject<Item> counter(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig... configs) {
        return register(name, () -> new ItemGunCounter(new Item.Properties(), quality, defaultAmmo,
                defaultAmount, configs));
    }

    private static RegistryObject<Item> chargeThrower(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig... configs) {
        return register(name, () -> new ItemGunChargeThrower(new Item.Properties(), quality, defaultAmmo,
                defaultAmount, configs));
    }

    private static RegistryObject<Item> chemthrower(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig... configs) {
        return register(name, () -> new ItemGunChemthrower(new Item.Properties(), quality, defaultAmmo,
                defaultAmount, configs));
    }

    private static RegistryObject<Item> drill(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig... configs) {
        return register(name, () -> new ItemGunDrill(new Item.Properties(), quality, defaultAmmo,
                defaultAmount, configs));
    }

    private static boolean registered;

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Weapons1Registration::addCreativeItems);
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

    public static List<String> itemIds() {
        List<String> ids = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_ITEMS) ids.add(item.getId().getPath());
        return ids;
    }

    private Weapons1Registration() { }
}
