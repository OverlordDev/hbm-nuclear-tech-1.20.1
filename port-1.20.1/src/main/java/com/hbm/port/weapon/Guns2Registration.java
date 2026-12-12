package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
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
 * Second weapon slice: the black-powder family and its ammunition, built on the ported Sedna
 * framework.
 *
 * <p>Original sources: {@code XFactoryBlackPowder} (pepperbox, stone ammo), {@code XFactory357}
 * (light revolver and its two variants), {@code XFactory44} (heavy revolver, henry and variants)
 * and {@code XFactory12ga} (maresleg and variants). All numeric values are the original defaults of
 * the {@code ConfigWrapper}s and receiver/bullet builders; no value was invented.</p>
 *
 * <p>Not ported: 3D models, animations, recoil, crosshairs, smoke nodes, scopes, weapon mods, the
 * keybind layer and the casing particle. The guns therefore use the original fallback sprite
 * {@code gun_darter}, exactly like {@code ItemGunBaseNT} declared it before the 3D renderer
 * replaced it. Second-config guns (Dani, akimbo maresleg) keep both configs, but the unported
 * secondary-fire keybind means only config 0 is reachable through {@code use()}.</p>
 */
public final class Guns2Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ bullet configs */

    private static BulletConfig ammo(EnumAmmo type) { return new BulletConfig().setAmmo(type); }

    /** {@code XFactoryBlackPowder}: stone, flint, iron and shot. */
    public static final BulletConfig STONE = ammo(EnumAmmo.STONE)
            .setBlackPowder(true).setHeadshot(1F).setSpread(0.025F).setRicochetAngle(15);
    public static final BulletConfig FLINT = ammo(EnumAmmo.STONE_AP)
            .setBlackPowder(true).setHeadshot(1F).setSpread(0.01F).setRicochetAngle(5)
            .setDoesPenetrate(true).setDamageMult(1.5F);
    public static final BulletConfig IRON = ammo(EnumAmmo.STONE_IRON)
            .setBlackPowder(true).setHeadshot(1F).setSpread(0F).setRicochetAngle(90).setRicochetCount(5)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.5F);
    public static final BulletConfig SHOT = ammo(EnumAmmo.STONE_SHOT)
            .setBlackPowder(true).setHeadshot(1F).setSpread(0.1F).setRicochetAngle(45)
            .setProjectiles(6).setDamageMult(1F / 6F);

    /** {@code XFactory357}: .357 Magnum. */
    public static final BulletConfig M357_BP = ammo(EnumAmmo.M357_BP).setDamageMult(0.75F).setBlackPowder(true);
    public static final BulletConfig M357_SP = ammo(EnumAmmo.M357_SP);
    public static final BulletConfig M357_FMJ = ammo(EnumAmmo.M357_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(2F).setArmorPiercing(0.1F);
    public static final BulletConfig M357_JHP = ammo(EnumAmmo.M357_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    public static final BulletConfig M357_AP = ammo(EnumAmmo.M357_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(5F).setArmorPiercing(0.15F);
    public static final BulletConfig M357_EXPRESS = ammo(EnumAmmo.M357_EXPRESS)
            .setDoesPenetrate(true).setDamageMult(1.5F).setThresholdNegation(2F)
            .setArmorPiercing(0.1F).setWear(1.5F);

    /** {@code XFactory44}: .44 Magnum. */
    public static final BulletConfig M44_BP = ammo(EnumAmmo.M44_BP).setDamageMult(0.75F).setBlackPowder(true);
    public static final BulletConfig M44_SP = ammo(EnumAmmo.M44_SP);
    public static final BulletConfig M44_FMJ = ammo(EnumAmmo.M44_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(3F).setArmorPiercing(0.1F);
    public static final BulletConfig M44_JHP = ammo(EnumAmmo.M44_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    public static final BulletConfig M44_AP = ammo(EnumAmmo.M44_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(7.5F).setArmorPiercing(0.15F);
    public static final BulletConfig M44_EXPRESS = ammo(EnumAmmo.M44_EXPRESS)
            .setDoesPenetrate(true).setDamageMult(1.5F).setThresholdNegation(3F)
            .setArmorPiercing(0.1F).setWear(1.5F);

    /** {@code XFactory12ga}: 12 gauge. */
    public static final BulletConfig G12_BP = ammo(EnumAmmo.G12_BP)
            .setBlackPowder(true).setProjectiles(8).setDamageMult(0.75F / 8F)
            .setSpread(0.035F).setRicochetAngle(15);
    public static final BulletConfig G12_BP_MAGNUM = ammo(EnumAmmo.G12_BP_MAGNUM)
            .setBlackPowder(true).setProjectiles(4).setDamageMult(0.75F / 4F)
            .setSpread(0.035F).setRicochetAngle(25);
    public static final BulletConfig G12_BP_SLUG = ammo(EnumAmmo.G12_BP_SLUG)
            .setBlackPowder(true).setDamageMult(0.75F).setSpread(0.01F).setRicochetAngle(5);
    public static final BulletConfig G12 = ammo(EnumAmmo.G12)
            .setProjectiles(8).setDamageMult(1F / 8F).setSpread(0.035F)
            .setRicochetAngle(15).setThresholdNegation(2F);
    public static final BulletConfig G12_SLUG = ammo(EnumAmmo.G12_SLUG)
            .setHeadshot(1.5F).setSpread(0F).setRicochetAngle(25)
            .setThresholdNegation(4F).setArmorPiercing(0.15F);
    public static final BulletConfig G12_FLECHETTE = ammo(EnumAmmo.G12_FLECHETTE)
            .setProjectiles(8).setDamageMult(1F / 8F).setThresholdNegation(5F)
            .setArmorPiercing(0.2F).setSpread(0.025F).setRicochetAngle(5);
    public static final BulletConfig G12_MAGNUM = ammo(EnumAmmo.G12_MAGNUM)
            .setProjectiles(4).setDamageMult(2F / 4F).setSpread(0.015F)
            .setRicochetAngle(15).setThresholdNegation(4F);
    public static final BulletConfig G12_EXPLOSIVE = ammo(EnumAmmo.G12_EXPLOSIVE)
            .setDamageMult(2.5F).setImpact(ImpactEffect.EXPLODE).setSpread(0F).setRicochetAngle(15);
    public static final BulletConfig G12_PHOSPHORUS = ammo(EnumAmmo.G12_PHOSPHORUS)
            .setProjectiles(8).setDamageMult(1F / 8F).setSpread(0.015F)
            .setRicochetAngle(15).setImpact(ImpactEffect.PHOSPHORUS);
    public static final BulletConfig G12_ANTHRAX = ammo(EnumAmmo.G12_ANTHRAX)
            .setProjectiles(8).setDamageMult(0.5F / 8F).setSpread(0.015F)
            .setRicochetAngle(15).setImpact(ImpactEffect.ANTHRAX);

    public static final BulletConfig[] ALL_BULLETS = {
            STONE, FLINT, IRON, SHOT,
            M357_BP, M357_SP, M357_FMJ, M357_JHP, M357_AP, M357_EXPRESS,
            M44_BP, M44_SP, M44_FMJ, M44_JHP, M44_AP, M44_EXPRESS,
            G12_BP, G12_BP_MAGNUM, G12_BP_SLUG, G12, G12_SLUG, G12_FLECHETTE,
            G12_MAGNUM, G12_EXPLOSIVE, G12_PHOSPHORUS, G12_ANTHRAX};

    private static final BulletConfig[] M357_ALL = {M357_BP, M357_SP, M357_FMJ, M357_JHP, M357_AP, M357_EXPRESS};
    private static final BulletConfig[] M44_ALL = {M44_BP, M44_SP, M44_FMJ, M44_JHP, M44_AP, M44_EXPRESS};
    private static final BulletConfig[] G12_ALL = {G12_BP, G12_BP_MAGNUM, G12_BP_SLUG, G12, G12_SLUG,
            G12_FLECHETTE, G12_MAGNUM, G12_EXPLOSIVE, G12_PHOSPHORUS, G12_ANTHRAX};

    /* ------------------------------------------------------------------ gun configs */

    /** {@code XFactoryBlackPowder}: dura 300, draw 4, inspect 23, damage 5, delay 27, reload 67, jam 58, mag 6. */
    public static final GunConfig PEPPERBOX_CONFIG = new GunConfig().dura(300F).draw(4).inspect(23)
            .rec(new Receiver(0).dmg(5F).delay(27).reload(67).jam(58)
                    .sound("hbm:weapon.fire.blackPowder", 1F, 1F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(STONE, FLINT, IRON, SHOT))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code XFactory357.gun_light_revolver}: damage 7.5. */
    public static final GunConfig LIGHT_REVOLVER_CONFIG = new GunConfig().dura(300F).draw(4).inspect(23)
            .rec(new Receiver(0).dmg(7.5F).delay(11).reload(55).jam(45)
                    .sound("hbm:weapon.fire.pistol", 1F, 1F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(M357_ALL))
                    .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory357.gun_light_revolver_atlas}: damage 12.5. */
    public static final GunConfig ATLAS_CONFIG = new GunConfig().dura(300F).draw(4).inspect(23)
            .rec(new Receiver(0).dmg(12.5F).delay(11).reload(55).jam(45)
                    .sound("hbm:weapon.fire.pistol", 1F, 1F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(M357_ALL))
                    .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory357.gun_light_revolver_dani}: two configs, both damage 15, no hipfire penalty. */
    public static final GunConfig DANI_CELESTIAL_CONFIG = new GunConfig().dura(30_000F).draw(20).inspect(23)
            .rec(new Receiver(0).dmg(15F).spreadHipfire(0F).delay(11).reload(55).jam(45)
                    .sound("hbm:weapon.fire.pistol", 1F, 1.1F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(M357_ALL))
                    .offset(0.75D, -0.0625D, 0.3125D));
    public static final GunConfig DANI_LUNAR_CONFIG = new GunConfig().dura(30_000F).draw(20).inspect(23)
            .rec(new Receiver(0).dmg(15F).spreadHipfire(0F).delay(11).reload(55).jam(45)
                    .sound("hbm:weapon.fire.pistol", 1F, 0.9F)
                    .mag(MagazineStandard.full(1, 6).addConfigs(M357_ALL))
                    .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory44.gun_heavy_revolver}: damage 15. */
    public static final GunConfig HEAVY_REVOLVER_CONFIG = new GunConfig().dura(600F).draw(10).inspect(23)
            .rec(new Receiver(0).dmg(15F).delay(14).reload(46).jam(23)
                    .sound("hbm:weapon.44Shoot", 1F, 1F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(M44_ALL))
                    .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory44.gun_heavy_revolver_lilmac}: damage 30, dura 31 000. */
    public static final GunConfig LILMAC_CONFIG = new GunConfig().dura(31_000F).draw(10).inspect(23)
            .rec(new Receiver(0).dmg(30F).delay(14).reload(46).jam(23)
                    .sound("hbm:weapon.44Shoot", 1F, 1F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(M44_ALL))
                    .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory44.gun_heavy_revolver_protege}: damage 30, pitch 0.8. */
    public static final GunConfig PROTEGE_CONFIG = new GunConfig().dura(31_000F).draw(10).inspect(23)
            .rec(new Receiver(0).dmg(30F).delay(14).reload(46).jam(23)
                    .sound("hbm:weapon.44Shoot", 1F, 0.8F)
                    .mag(MagazineStandard.full(0, 6).addConfigs(M44_ALL))
                    .offset(0.75D, -0.0625D, -0.3125D));

    /** {@code XFactory44.gun_henry}: damage 10, single reload 25/11/14, mag 14. */
    public static final GunConfig HENRY_CONFIG = new GunConfig().dura(300F).draw(15).inspect(23)
            .rec(new Receiver(0).dmg(10F).delay(20).reload(25, 11, 14, 8).jam(45)
                    .sound("hbm:weapon.fire.rifle", 1F, 1F)
                    .mag(MagazineStandard.single(0, 14).addConfigs(M44_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code XFactory44.gun_henry_lincoln}: damage 20, no hipfire penalty, pitch 1.25. */
    public static final GunConfig LINCOLN_CONFIG = new GunConfig().dura(300F).draw(15).inspect(23)
            .rec(new Receiver(0).dmg(20F).spreadHipfire(0F).delay(20).reload(25, 11, 14, 8).jam(45)
                    .sound("hbm:weapon.fire.rifle", 1F, 1.25F)
                    .mag(MagazineStandard.single(0, 14).addConfigs(M44_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code XFactory12ga.gun_maresleg}: damage 16, single reload 22/10/13, mag 6. */
    public static final GunConfig MARESLEG_CONFIG = new GunConfig().dura(600F).draw(10).inspect(39)
            .rec(new Receiver(0).dmg(16F).delay(20).reload(22, 10, 13, 0).jam(24)
                    .sound("hbm:weapon.fire.shotgun", 1F, 1F)
                    .mag(MagazineStandard.single(0, 6).addConfigs(G12_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code XFactory12ga.gun_maresleg_akimbo}, left config: ammo spread 1.35, side +0.1875. */
    public static final GunConfig AKIMBO_LEFT_CONFIG = new GunConfig().dura(600F).draw(5).inspect(39)
            .rec(new Receiver(0).dmg(16F).spreadHipfire(0F).spreadAmmo(1.35F).delay(20)
                    .reload(22, 10, 13, 0).jam(24)
                    .sound("hbm:weapon.fire.shotgun", 1F, 1F)
                    .mag(MagazineStandard.single(0, 6).addConfigs(G12_ALL))
                    .offset(0.75D, -0.0625D, 0.1875D));
    /** {@code XFactory12ga.gun_maresleg_akimbo}, right config: side -0.1875, own magazine index 1. */
    public static final GunConfig AKIMBO_RIGHT_CONFIG = new GunConfig().dura(600F).draw(5).inspect(39)
            .rec(new Receiver(0).dmg(16F).spreadHipfire(0F).spreadAmmo(1.35F).delay(20)
                    .reload(22, 10, 13, 0).jam(24)
                    .sound("hbm:weapon.fire.shotgun", 1F, 1F)
                    .mag(MagazineStandard.single(1, 6).addConfigs(G12_ALL))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /** {@code XFactory12ga.gun_maresleg_broken}: dura 0, damage 48, ammo spread 1.15, no anthrax. */
    public static final GunConfig BROKEN_CONFIG = new GunConfig().dura(0F).draw(5).inspect(39)
            .rec(new Receiver(0).dmg(48F).spreadAmmo(1.15F).delay(20).reload(22, 10, 13, 0).jam(24)
                    .sound("hbm:weapon.fire.shotgun", 1F, 1F)
                    .mag(MagazineStandard.single(0, 6).addConfigs(G12_BP, G12_BP_MAGNUM, G12_BP_SLUG, G12,
                            G12_SLUG, G12_FLECHETTE, G12_MAGNUM, G12_EXPLOSIVE, G12_PHOSPHORUS))
                    .offset(0.75D, -0.0625D, -0.1875D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_STONE = ammoItem(EnumAmmo.STONE);
    public static final RegistryObject<Item> AMMO_STONE_AP = ammoItem(EnumAmmo.STONE_AP);
    public static final RegistryObject<Item> AMMO_STONE_IRON = ammoItem(EnumAmmo.STONE_IRON);
    public static final RegistryObject<Item> AMMO_STONE_SHOT = ammoItem(EnumAmmo.STONE_SHOT);
    public static final RegistryObject<Item> AMMO_M357_BP = ammoItem(EnumAmmo.M357_BP);
    public static final RegistryObject<Item> AMMO_M357_SP = ammoItem(EnumAmmo.M357_SP);
    public static final RegistryObject<Item> AMMO_M357_FMJ = ammoItem(EnumAmmo.M357_FMJ);
    public static final RegistryObject<Item> AMMO_M357_JHP = ammoItem(EnumAmmo.M357_JHP);
    public static final RegistryObject<Item> AMMO_M357_AP = ammoItem(EnumAmmo.M357_AP);
    public static final RegistryObject<Item> AMMO_M357_EXPRESS = ammoItem(EnumAmmo.M357_EXPRESS);
    public static final RegistryObject<Item> AMMO_M44_BP = ammoItem(EnumAmmo.M44_BP);
    public static final RegistryObject<Item> AMMO_M44_SP = ammoItem(EnumAmmo.M44_SP);
    public static final RegistryObject<Item> AMMO_M44_FMJ = ammoItem(EnumAmmo.M44_FMJ);
    public static final RegistryObject<Item> AMMO_M44_JHP = ammoItem(EnumAmmo.M44_JHP);
    public static final RegistryObject<Item> AMMO_M44_AP = ammoItem(EnumAmmo.M44_AP);
    public static final RegistryObject<Item> AMMO_M44_EXPRESS = ammoItem(EnumAmmo.M44_EXPRESS);
    public static final RegistryObject<Item> AMMO_G12_BP = ammoItem(EnumAmmo.G12_BP);
    public static final RegistryObject<Item> AMMO_G12_BP_MAGNUM = ammoItem(EnumAmmo.G12_BP_MAGNUM);
    public static final RegistryObject<Item> AMMO_G12_BP_SLUG = ammoItem(EnumAmmo.G12_BP_SLUG);
    public static final RegistryObject<Item> AMMO_G12 = ammoItem(EnumAmmo.G12);
    public static final RegistryObject<Item> AMMO_G12_SLUG = ammoItem(EnumAmmo.G12_SLUG);
    public static final RegistryObject<Item> AMMO_G12_FLECHETTE = ammoItem(EnumAmmo.G12_FLECHETTE);
    public static final RegistryObject<Item> AMMO_G12_MAGNUM = ammoItem(EnumAmmo.G12_MAGNUM);
    public static final RegistryObject<Item> AMMO_G12_EXPLOSIVE = ammoItem(EnumAmmo.G12_EXPLOSIVE);
    public static final RegistryObject<Item> AMMO_G12_PHOSPHORUS = ammoItem(EnumAmmo.G12_PHOSPHORUS);
    public static final RegistryObject<Item> AMMO_G12_ANTHRAX = ammoItem(EnumAmmo.G12_ANTHRAX);

    public static final RegistryObject<Item> GUN_PEPPERBOX = gun("gun_pepperbox", WeaponQuality.A_SIDE, STONE, 12, PEPPERBOX_CONFIG);
    public static final RegistryObject<Item> GUN_LIGHT_REVOLVER = gun("gun_light_revolver", WeaponQuality.A_SIDE, M357_SP, 12, LIGHT_REVOLVER_CONFIG);
    public static final RegistryObject<Item> GUN_LIGHT_REVOLVER_ATLAS = gun("gun_light_revolver_atlas", WeaponQuality.B_SIDE, M357_JHP, 12, ATLAS_CONFIG);
    public static final RegistryObject<Item> GUN_LIGHT_REVOLVER_DANI = gun("gun_light_revolver_dani", WeaponQuality.LEGENDARY, M357_EXPRESS, 24, DANI_CELESTIAL_CONFIG, DANI_LUNAR_CONFIG);
    public static final RegistryObject<Item> GUN_HEAVY_REVOLVER = gun("gun_heavy_revolver", WeaponQuality.A_SIDE, M44_SP, 12, HEAVY_REVOLVER_CONFIG);
    public static final RegistryObject<Item> GUN_HEAVY_REVOLVER_LILMAC = gun("gun_heavy_revolver_lilmac", WeaponQuality.LEGENDARY, M44_JHP, 12, LILMAC_CONFIG);
    public static final RegistryObject<Item> GUN_HEAVY_REVOLVER_PROTEGE = gun("gun_heavy_revolver_protege", WeaponQuality.LEGENDARY, M44_JHP, 12, PROTEGE_CONFIG);
    public static final RegistryObject<Item> GUN_HENRY = gun("gun_henry", WeaponQuality.A_SIDE, M44_SP, 14, HENRY_CONFIG);
    public static final RegistryObject<Item> GUN_HENRY_LINCOLN = gun("gun_henry_lincoln", WeaponQuality.B_SIDE, M44_JHP, 14, LINCOLN_CONFIG);
    public static final RegistryObject<Item> GUN_MARESLEG = gun("gun_maresleg", WeaponQuality.A_SIDE, G12, 12, MARESLEG_CONFIG);
    public static final RegistryObject<Item> GUN_MARESLEG_AKIMBO = gun("gun_maresleg_akimbo", WeaponQuality.B_SIDE, G12, 24, AKIMBO_LEFT_CONFIG, AKIMBO_RIGHT_CONFIG);
    public static final RegistryObject<Item> GUN_MARESLEG_BROKEN = gun("gun_maresleg_broken", WeaponQuality.LEGENDARY, G12_MAGNUM, 24, BROKEN_CONFIG);

    public static final RegistryObject<EntityType<BulletMK4Entity>> BULLET_MK4 = ENTITY_TYPES.register("entity_bullet_mk4",
            () -> EntityType.Builder.<BulletMK4Entity>of(BulletMK4Entity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("entity_bullet_mk4"));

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
        ENTITY_TYPES.register(modBus);
        modBus.addListener(Guns2Registration::addCreativeItems);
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

    private Guns2Registration() { }
}
