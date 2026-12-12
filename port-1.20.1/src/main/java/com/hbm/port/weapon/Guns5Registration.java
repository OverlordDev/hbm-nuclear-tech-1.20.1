package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Fifth weapon slice: the 7.62mm family of {@code XFactory762mm} and its six rounds.
 *
 * <p>Ported are the carbine, the minigun, the dual miniguns and the MAS 36 "South Star" with the
 * exact original durability, draw, inspect, damage, fire/dry delay, auto flag, hipfire spread,
 * reload, jam, magazine, muzzle offset, sound, default ammo and quality values. The
 * {@code ServerConfig} wrappers do not exist in the port, so the class constants below hold the
 * original defaults ({@code GUN_CARBINE_DAMAGE = 15F}, {@code GUN_MINIGUN_DAMAGE = 6F}, both akimbo
 * minigun damages {@code 6F} and {@code GUN_SOUTH_STAR_DAMAGE = 30F}). The original bayonet wrappers
 * ({@code GUN_CARBINE_BAYONET_DAMAGE = 15F}, {@code GUN_SOUTH_STAR_BAYONET_DAMAGE = 15F}) belong to
 * the unported weapon-mod layer.</p>
 *
 * <p>The miniguns use {@link MagazineBelt}, the port of {@code MagazineBelt}; the carbine and the
 * MAS 36 use {@code MagazineFullReload} capacities 14 and 7. The high-explosive round keeps the
 * original {@code LAMBDA_TINY_EXPLODE}, mapped to {@link ImpactEffect#TINY_EXPLODE} with the
 * original 1.5 block radius.</p>
 *
 * <p>Not ported: 3D models/animation buses, recoil, crosshairs, smoke nodes, scopes, weapon mods
 * and their name mutators, the casing/spent-casing particles and the keybind layer. The dual
 * minigun keeps both configs and the original secondary-input decider for the right barrel, but the
 * unported secondary keybind means only config 0 is reachable through {@code use()}. Also not
 * ported because they do not fire 7.62mm rounds: {@code gun_minigun_lacunae} (capacitor laser
 * minigun, needs the capacitor ammo and a beam projectile outside this slice) and
 * {@code gun_minigun_hell} (lead-nugget electric pellet minigun). The guns keep the original
 * fallback sprite {@code gun_darter} that {@code ItemGunBaseNT} declared for every gun before the
 * 3D renderer replaced it.</p>
 *
 * <p>No recipes: the original gun recipes need the weapon-part chain ({@code DESH.lightBarrel()},
 * {@code GUNMETAL.mechanism()}, ...) and the 7.62mm rounds come from the ammo press, neither of
 * which is in the port, so all ten items are creative-only.</p>
 */
public final class Guns5Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured damages */

    /** {@code XFactory762mm.GUN_CARBINE_DAMAGE} default. */
    public static final float CARBINE_DAMAGE = 15F;
    /** {@code XFactory762mm.GUN_MINIGUN_DAMAGE} default. */
    public static final float MINIGUN_DAMAGE = 6F;
    /** {@code XFactory762mm.GUN_MINIGUN_DUAL_LEFT_DAMAGE} default. */
    public static final float MINIGUN_DUAL_LEFT_DAMAGE = 6F;
    /** {@code XFactory762mm.GUN_MINIGUN_DUAL_RIGHT_DAMAGE} default. */
    public static final float MINIGUN_DUAL_RIGHT_DAMAGE = 6F;
    /** {@code XFactory762mm.GUN_SOUTH_STAR_DAMAGE} default. */
    public static final float MAS36_DAMAGE = 30F;

    /* ------------------------------------------------------------------ bullet configs */

    private static BulletConfig ammo(EnumAmmo type) { return new BulletConfig().setAmmo(type); }

    /** {@code XFactory762mm.r762_sp}: plain round, all flight values at the Sedna defaults. */
    public static final BulletConfig R762_SP = ammo(EnumAmmo.R762_SP);
    /** {@code r762_fmj}: damage 0.8, threshold negation 5, armor piercing 0.1. */
    public static final BulletConfig R762_FMJ = ammo(EnumAmmo.R762_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(5F).setArmorPiercing(0.1F);
    /** {@code r762_jhp}: damage 1.5, headshot 1.5, armor piercing -0.25. */
    public static final BulletConfig R762_JHP = ammo(EnumAmmo.R762_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    /** {@code r762_ap}: penetrates, no damage falloff by pen, damage 1.25, threshold 12.5, AP 0.15. */
    public static final BulletConfig R762_AP = ammo(EnumAmmo.R762_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(12.5F).setArmorPiercing(0.15F);
    /** {@code r762_du}: penetrates, no damage falloff by pen, damage 1.5, threshold 15, AP 0.25. */
    public static final BulletConfig R762_DU = ammo(EnumAmmo.R762_DU)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.5F)
            .setThresholdNegation(15F).setArmorPiercing(0.25F);
    /** {@code r762_he}: wear 3, damage 1.75, {@code LAMBDA_TINY_EXPLODE} on impact. */
    public static final BulletConfig R762_HE = ammo(EnumAmmo.R762_HE)
            .setWear(3F).setDamageMult(1.75F).setImpact(ImpactEffect.TINY_EXPLODE);

    public static final BulletConfig[] ALL_BULLETS = {R762_SP, R762_FMJ, R762_JHP, R762_AP, R762_DU, R762_HE};
    private static final BulletConfig[] R762_ALL = {R762_SP, R762_FMJ, R762_JHP, R762_AP, R762_DU, R762_HE};

    /* ------------------------------------------------------------------ gun configs */

    /**
     * {@code XFactory762mm.LAMBDA_SECOND_MINIGUN}: the right barrel of the dual minigun only refires
     * while the original secondary input is held. The port has no keybind layer, so the flag stays
     * false in normal play; the decider keeps the config faithful and testable.
     */
    public static final BiConsumer<ItemStack, LambdaContext> MINIGUN_SECOND_DECIDER = (stack, ctx) -> {
        int index = ctx.configIndex;
        GunState state = ItemGunBase.getState(stack, index);
        if (state == GunState.DRAWING || state == GunState.JAMMED) {
            ItemGunBase.setState(stack, index, GunState.IDLE);
            ItemGunBase.setTimer(stack, index, 0);
            return;
        }
        if (state == GunState.RELOADING) {
            ItemGunBase.setState(stack, index, GunState.DRAWING);
            ItemGunBase.setTimer(stack, index, 0);
            return;
        }
        if (state != GunState.COOLDOWN) return;
        Receiver receiver = ctx.config.getReceivers(stack)[0];
        boolean refire = receiver.getRefireOnHold(stack)
                && ItemGunBase.getSecondary(stack, index) && ItemGunBase.getMode(stack, index) == 0;
        if (refire && ((ItemGunBase) stack.getItem()).fireConfigured(stack, ctx, 0) > 0) {
            ItemGunBase.setState(stack, index, GunState.COOLDOWN);
            ItemGunBase.setTimer(stack, index, receiver.getDelayAfterFire(stack));
            return;
        }
        ItemGunBase.setState(stack, index, GunState.IDLE);
        ItemGunBase.setTimer(stack, index, 0);
    };

    /** {@code gun_carbine}: dura 3000, draw 10, inspect 31, damage 15, delay 5, dry 15, semi, reload 30/0/15, jam 60, mag 14. */
    public static final GunConfig CARBINE_CONFIG = new GunConfig().dura(3_000F).draw(10).inspect(31)
            .rec(new Receiver(0).dmg(CARBINE_DAMAGE).delay(5).dry(15).spread(0F)
                    .reload(30, 0, 15, 0).jam(60)
                    .sound("hbm:weapon.fire.blackPowder", 1F, 1F)
                    .mag(MagazineStandard.full(0, 14).addConfigs(R762_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_minigun}: dura 50000, draw 20, inspect 20, damage 6, delay 1, dry 15, auto, spread 0.01, belt. */
    public static final GunConfig MINIGUN_CONFIG = new GunConfig().dura(50_000F).draw(20).inspect(20)
            .rec(new Receiver(0).dmg(MINIGUN_DAMAGE).delay(1).dry(15).auto(true).spread(0.01F)
                    .sound("hbm:weapon.calShoot", 1F, 1F)
                    .mag(new MagazineBelt().addConfigs(R762_ALL))
                    .offset(1D, -0.15625D, -0.25D));

    /** {@code gun_minigun_dual}, left config: damage 6, side +0.25, original 50/tick belt. */
    public static final GunConfig MINIGUN_DUAL_LEFT_CONFIG = new GunConfig().dura(50_000F).draw(20).inspect(20)
            .rec(new Receiver(0).dmg(MINIGUN_DUAL_LEFT_DAMAGE).delay(1).dry(15).auto(true).spread(0.01F)
                    .sound("hbm:weapon.calShoot", 1F, 1F)
                    .mag(new MagazineBelt().addConfigs(R762_ALL))
                    .offset(1D, -0.15625D, 0.25D));

    /** {@code gun_minigun_dual}, right config: damage 6, side -0.25, secondary-input decider. */
    public static final GunConfig MINIGUN_DUAL_RIGHT_CONFIG = new GunConfig().dura(50_000F).draw(20).inspect(20)
            .rec(new Receiver(0).dmg(MINIGUN_DUAL_RIGHT_DAMAGE).delay(1).dry(15).auto(true).spread(0.01F)
                    .sound("hbm:weapon.calShoot", 1F, 1F)
                    .mag(new MagazineBelt().addConfigs(R762_ALL))
                    .offset(1D, -0.15625D, -0.25D))
            .decider(MINIGUN_SECOND_DECIDER);

    /** {@code gun_mas36}: dura 5000, draw 20, inspect 31, damage 30, delay 25, dry 25, semi, reload 43, jam 43, mag 7. */
    public static final GunConfig MAS36_CONFIG = new GunConfig().dura(5_000F).draw(20).inspect(31)
            .rec(new Receiver(0).dmg(MAS36_DAMAGE).delay(25).dry(25).spread(0F)
                    .reload(43).jam(43)
                    .sound("hbm:weapon.fire.rifleHeavy", 1F, 1F)
                    .mag(MagazineStandard.full(0, 7).addConfigs(R762_ALL))
                    .offset(1D, -0.09375D, -0.25D));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_R762_SP = ammoItem(EnumAmmo.R762_SP);
    public static final RegistryObject<Item> AMMO_R762_FMJ = ammoItem(EnumAmmo.R762_FMJ);
    public static final RegistryObject<Item> AMMO_R762_JHP = ammoItem(EnumAmmo.R762_JHP);
    public static final RegistryObject<Item> AMMO_R762_AP = ammoItem(EnumAmmo.R762_AP);
    public static final RegistryObject<Item> AMMO_R762_DU = ammoItem(EnumAmmo.R762_DU);
    public static final RegistryObject<Item> AMMO_R762_HE = ammoItem(EnumAmmo.R762_HE);

    public static final RegistryObject<Item> GUN_CARBINE =
            gun("gun_carbine", WeaponQuality.A_SIDE, R762_SP, 14, CARBINE_CONFIG);
    public static final RegistryObject<Item> GUN_MINIGUN =
            gun("gun_minigun", WeaponQuality.A_SIDE, R762_FMJ, 30, MINIGUN_CONFIG);
    public static final RegistryObject<Item> GUN_MINIGUN_DUAL =
            gun("gun_minigun_dual", WeaponQuality.DEBUG, R762_SP, 50,
                    MINIGUN_DUAL_LEFT_CONFIG, MINIGUN_DUAL_RIGHT_CONFIG);
    public static final RegistryObject<Item> GUN_MAS36 =
            gun("gun_mas36", WeaponQuality.LEGENDARY, R762_AP, 14, MAS36_CONFIG);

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
        modBus.addListener(Guns5Registration::addCreativeItems);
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

    private Guns5Registration() { }
}
