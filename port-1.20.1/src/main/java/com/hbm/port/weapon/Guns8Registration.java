package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Eighth weapon slice: the last four Sedna factories, {@code XFactoryTurret},
 * {@code XFactoryCatapult}, {@code XFactoryPA} and {@code XFactoryFolly}.
 *
 * <p>{@code XFactoryTurret} registers no item of its own; it owns the 240mm shell bullet configs
 * ({@code shell_normal}, {@code shell_explosive}, {@code shell_apfsds_t}, {@code shell_apfsds_du},
 * {@code shell_w9}), the Goalkeeper belt config {@code dgk_normal}, the keybind sword beam config and
 * the eleven turret base-damage values. The turret blocks and tile entities that consume them live in
 * {@code com.hbm.blocks.turret}/{@code com.hbm.tileentity.turret} and are not part of this slice, so
 * no turret item/entity is registered here; see {@code merge/guns8/NOTES.md}.</p>
 *
 * <p>Ported guns: {@code gun_fatman} ({@code XFactoryCatapult}, quality A_SIDE), {@code gun_folly}
 * ({@code XFactoryFolly}, quality SECRET) and the two power-armor controllers {@code gun_pa_melee} /
 * {@code gun_pa_ranged} ({@code XFactoryPA}, quality UTILITY). The original server config wrappers
 * are replaced by the constants below holding the original default values.</p>
 *
 * <p>Not ported: 3D models/animation buses, recoil, crosshairs/scopes, casings, smoke nodes, weapon
 * mods, the keybind layer, the power armor component chain behind the PA controllers, the
 * {@code setChunkloading} flag of the Folly nuclear round and the satellite burst report of the
 * catapult rounds. The guns keep the original {@code gun_darter} fallback sprite.</p>
 *
 * <p>No recipes: the original Fatman recipe needs the BIGMT weapon-part chain and the Folly is a
 * pedestal secret, neither of which is in the port. All eighteen items are creative-only.</p>
 */
public final class Guns8Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ configured values */

    /** {@code XFactoryCatapult.GUN_FATMAN_DAMAGE} default. */
    public static final float FATMAN_DAMAGE = 100F;
    /** {@code XFactoryFolly.GUN_FOLLY_DAMAGE} default. */
    public static final float FOLLY_DAMAGE = 1_000F;
    /** {@code XFactoryPA.MELEE_RPA_SWINGS_DAMAGE} default. */
    public static final float RPA_SWINGS_DAMAGE = 15F;
    /** {@code XFactoryPA.MELEE_RPA_SLAP_DAMAGE} default. */
    public static final float RPA_SLAP_DAMAGE = 35F;
    /** {@code XFactoryPA.MELEE_RPA_LARGE_MULT} default. */
    public static final float RPA_LARGE_MULT = 2.5F;
    /** {@code XFactoryPA.MELEE_NCRPA_SWINGS_DAMAGE} default. */
    public static final float NCRPA_SWINGS_DAMAGE = 15F;
    /** {@code XFactoryPA.MELEE_NCRPA_SWEEP_DAMAGE} default. */
    public static final float NCRPA_SWEEP_DAMAGE = 35F;
    /** {@code XFactoryPA.MELEE_NCRPA_LARGE_MULT} default. */
    public static final float NCRPA_LARGE_MULT = 2.5F;
    /** {@code XFactoryPA.RANGED_NCRPA_DAMAGE} default. */
    public static final float NCRPA_RANGED_DAMAGE = 25F;

    /** {@code XFactoryTurret.TURRET_CHEKHOV_DAMAGE} default. */
    public static final float TURRET_CHEKHOV_DAMAGE = 10F;
    /** {@code XFactoryTurret.TURRET_FRIENDLY_DAMAGE} default. */
    public static final float TURRET_FRIENDLY_DAMAGE = 5F;
    /** {@code XFactoryTurret.TURRET_FRITZ_DAMAGE} default. */
    public static final float TURRET_FRITZ_DAMAGE = 1F;
    /** {@code XFactoryTurret.TURRET_HOWARD_DAMAGE} default. */
    public static final float TURRET_HOWARD_DAMAGE = 2F;
    /** {@code XFactoryTurret.TURRET_METHUSALEM_DAMAGE} default. */
    public static final float TURRET_METHUSALEM_DAMAGE = 2F;
    /** {@code XFactoryTurret.TURRET_JEREMY_DAMAGE} default. */
    public static final float TURRET_JEREMY_DAMAGE = 50F;
    /** {@code XFactoryTurret.TURRET_MAXWELL_DAMAGE} default. */
    public static final float TURRET_MAXWELL_DAMAGE = 0.25F;
    /** {@code XFactoryTurret.TURRET_RICHARD_DAMAGE} default. */
    public static final float TURRET_RICHARD_DAMAGE = 30F;
    /** {@code XFactoryTurret.TURRET_BROWN_DAMAGE} default. */
    public static final float TURRET_BROWN_DAMAGE = 5F;
    /** {@code XFactoryTurret.TURRET_EDWIN_DAMAGE} default. */
    public static final float TURRET_EDWIN_DAMAGE = 5F;
    /** {@code XFactoryTurret.TURRET_TAUON_DAMAGE} default. */
    public static final float TURRET_TAUON_DAMAGE = 30F;

    /* ------------------------------------------------------------------ ammo items */

    /** {@code ModItems.ammo_dgk}: a plain four-stack item in the original, not an EnumAmmo entry. */
    public static Item DGK_AMMO_ITEM;

    /* ------------------------------------------------------------------ turret configs */

    /** {@code dgk_normal}: the Goalkeeper belt round, default flight values. */
    public static final BulletConfig DGK_NORMAL = new BulletConfig();

    /** {@code shell_normal}: damage 1, standard 10 block entity explosion, no block damage. */
    public static final BulletConfig SHELL_STOCK = new BulletConfig().setAmmo(EnumAmmo.SHELL_STOCK)
            .setDamageMult(1F).setImpact(ImpactEffect.SHELL_STANDARD);

    /** {@code shell_explosive}: damage 1.5, 10 block blast with the standard block allocator. */
    public static final BulletConfig SHELL_EXPLOSIVE = new BulletConfig().setAmmo(EnumAmmo.SHELL_EXPLOSIVE)
            .setDamageMult(1.5F).setImpact(ImpactEffect.SHELL_EXPLOSIVE);

    /** {@code shell_ap}: damage 2, penetrates, no damage falloff. */
    public static final BulletConfig SHELL_APFSDS_T = new BulletConfig().setAmmo(EnumAmmo.SHELL_APFSDS_T)
            .setDamageMult(2F).setDoesPenetrate(true);

    /** {@code shell_du}: damage 2.5, penetrates, no damage falloff by penetration. */
    public static final BulletConfig SHELL_APFSDS_DU = new BulletConfig().setAmmo(EnumAmmo.SHELL_APFSDS_DU)
            .setDamageMult(2.5F).setDoesPenetrate(true).setDamageFalloffByPen(false);

    /** {@code shell_w9}: damage 2.5, the standard catapult nuke impact. */
    public static final BulletConfig SHELL_W9 = new BulletConfig().setAmmo(EnumAmmo.SHELL_W9)
            .setDamageMult(2.5F).setImpact(ImpactEffect.NUKE_STANDARD);

    /** {@code bullet_config_swordbeam}: velocity 1.5, life 60, no item (keybind attack round). */
    public static final BulletConfig SWORD_BEAM = new BulletConfig().setVel(1.5F).setLife(60);

    /* ------------------------------------------------------------------ catapult configs */

    /** {@code nuke_standard}: life 300, velocity 3, gravity 0.025, standard impact. */
    public static final BulletConfig NUKE_STANDARD = new BulletConfig().setAmmo(EnumAmmo.NUKE_STANDARD)
            .setLife(300).setVel(3F).setGrav(0.025D).setImpact(ImpactEffect.NUKE_STANDARD);

    /** {@code nuke_demo}: the 15 block fire blast. */
    public static final BulletConfig NUKE_DEMO = new BulletConfig().setAmmo(EnumAmmo.NUKE_DEMO)
            .setLife(300).setVel(3F).setGrav(0.025D).setImpact(ImpactEffect.NUKE_DEMO);

    /** {@code nuke_high}: the 35 radius MK5 round. */
    public static final BulletConfig NUKE_HIGH = new BulletConfig().setAmmo(EnumAmmo.NUKE_HIGH)
            .setLife(300).setVel(3F).setGrav(0.025D).setImpact(ImpactEffect.NUKE_HIGH);

    /** {@code nuke_tots}: 8 projectiles, spread 0.1, damage 0.35, the tinytot impact. */
    public static final BulletConfig NUKE_TINYTOT = new BulletConfig().setAmmo(EnumAmmo.NUKE_TOTS)
            .setProjectiles(8).setLife(300).setVel(3F).setGrav(0.025D).setSpread(0.1F)
            .setDamageMult(0.35F).setImpact(ImpactEffect.NUKE_TINYTOT);

    /** {@code nuke_hive}: 12 projectiles, velocity 1, spread 0.15, damage 0.25. */
    public static final BulletConfig NUKE_HIVE = new BulletConfig().setAmmo(EnumAmmo.NUKE_HIVE)
            .setProjectiles(12).setLife(300).setVel(1F).setGrav(0.025D).setSpread(0.15F)
            .setDamageMult(0.25F).setImpact(ImpactEffect.NUKE_HIVE);

    /** {@code nuke_balefire}: damage 2.5, the 10 block balefire blast. */
    public static final BulletConfig NUKE_BALEFIRE = new BulletConfig().setAmmo(EnumAmmo.NUKE_BALEFIRE)
            .setDamageMult(2.5F).setLife(300).setVel(3F).setGrav(0.025D)
            .setImpact(ImpactEffect.NUKE_BALEFIRE);

    /** {@code cluster_submunition}: life 1200, gravity 0.025, the 7.5 block submunition blast. */
    public static final BulletConfig CLUSTER_SUBMUNITION = new BulletConfig()
            .setLife(1_200).setGrav(0.025D).setImpact(ImpactEffect.SUBMUNITION);

    /* ------------------------------------------------------------------ folly configs */

    /** {@code folly_sm}: subatomic spectral beam, life 100, velocity 2, gravity 0.015, penetrates. */
    public static final BulletConfig FOLLY_SM = new BulletConfig().setAmmo(EnumAmmo.FOLLY_SM)
            .setupDamageClass(DamageClass.SUBATOMIC).setBeam().setLife(100).setVel(2F).setGrav(0.015D)
            .setSpectral(true).setDoesPenetrate(true).setBeamImpact(BeamImpact.FOLLY);

    /** {@code folly_nuke}: life 600, velocity 4, gravity 0.015, the 100 radius nuclear impact. */
    public static final BulletConfig FOLLY_NUKE = new BulletConfig().setAmmo(EnumAmmo.FOLLY_NUKE)
            .setLife(600).setVel(4F).setGrav(0.015D).setImpact(ImpactEffect.FOLLY_NUKE);

    public static final BulletConfig[] ALL_BULLETS = {DGK_NORMAL, SHELL_STOCK, SHELL_EXPLOSIVE,
            SHELL_APFSDS_T, SHELL_APFSDS_DU, SHELL_W9, SWORD_BEAM, NUKE_STANDARD, NUKE_DEMO, NUKE_HIGH,
            NUKE_TINYTOT, NUKE_HIVE, NUKE_BALEFIRE, CLUSTER_SUBMUNITION, FOLLY_SM, FOLLY_NUKE};

    private static final BulletConfig[] NUKE_ROUNDS = {NUKE_STANDARD, NUKE_DEMO, NUKE_HIGH, NUKE_TINYTOT,
            NUKE_HIVE, NUKE_BALEFIRE};

    /**
     * {@code XFactoryFolly.LAMBDA_CAN_FIRE}: only while aiming, only during the SPINUP animation
     * and only after its 100 tick timer, plus the loaded-round check.
     */
    public static final BiFunction<ItemStack, LambdaContext, Boolean> FOLLY_CAN_FIRE = (stack, ctx) -> {
        if (ctx.entity instanceof Player) {
            if (!ItemGunBase.getIsAiming(stack)) return false;
            if (ItemGunBase.getLastAnim(stack, ctx.configIndex) != GunAnimation.SPINUP) return false;
            if (ItemGunBase.getAnimTimer(stack, ctx.configIndex) < ItemGunFolly.SPINUP_DURATION) return false;
        }
        return ctx.config.getReceivers(stack)[0].getMagazine(stack).getAmount(stack, ctx.inventory) > 0;
    };

    /** The port's after-fire hook: the original {@code Lego.doStandardFire(CYCLE)} reset the spin-up. */
    public static final BiConsumer<ItemStack, LambdaContext> FOLLY_AFTER_FIRE = (stack, ctx) -> {
        ItemGunBase.setIsAiming(stack, false);
        ItemGunBase.setLastAnim(stack, ctx.configIndex, GunAnimation.CYCLE);
        ItemGunBase.setAnimTimer(stack, ctx.configIndex, 0);
    };

    /* ------------------------------------------------------------------ gun configs */

    /** {@code gun_fatman}: dura 300, draw 20, inspect 30, reload changes type, no crosshair hiding. */
    public static final GunConfig FATMAN_CONFIG = new GunConfig().dura(300F).draw(20).inspect(30)
            .reloadChangeType(true).hideCrosshair(false)
            .rec(new Receiver(0).dmg(FATMAN_DAMAGE).spreadHipfire(0F).delay(10).reload(57).jam(40)
                    .sound("hbm:weapon.fire.fatman", 1F, 1F)
                    .mag(MagazineStandard.single(0, 1).addConfigs(NUKE_ROUNDS))
                    .offset(1D, -0.0625D * 1.5D, -0.1875D)
                    .offsetScoped(1D, -0.0625D * 1.5D, -0.125D));

    /** {@code gun_folly}: dura 0, draw 40, damage 1000, delay 26, dry fire off, reload 160, jam 0. */
    public static final GunConfig FOLLY_CONFIG = new GunConfig().dura(0F).draw(40)
            .rec(new Receiver(0).dmg(FOLLY_DAMAGE).delay(26).dryfire(false).reload(160).jam(0)
                    .sound("hbm:weapon.fire.loudestNoiseOnEarth", 100F, 1F)
                    .mag(MagazineStandard.single(0, 1).addConfigs(FOLLY_SM, FOLLY_NUKE))
                    .offset(0.75D, -0.0625D, -0.1875D)
                    .offsetScoped(0.75D, -0.0625D, -0.125D)
                    .canFire(FOLLY_CAN_FIRE).fire(FOLLY_AFTER_FIRE));

    /** {@code gun_pa_melee}: draw 10, no crosshair, one empty receiver. */
    public static final GunConfig PA_MELEE_CONFIG = new GunConfig().draw(10).rec(new Receiver(0));

    /** {@code gun_pa_ranged}: draw 0, crosshair, one empty receiver. */
    public static final GunConfig PA_RANGED_CONFIG = new GunConfig().draw(0).rec(new Receiver(0));

    /* ------------------------------------------------------------------ item registration */

    private static RegistryObject<Item> ammoItem(EnumAmmo type) {
        RegistryObject<Item> item = ITEMS.register(type.itemId(), type::asItem);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    public static final RegistryObject<Item> AMMO_SHELL = ammoItem(EnumAmmo.SHELL_STOCK);
    public static final RegistryObject<Item> AMMO_SHELL_EXPLOSIVE = ammoItem(EnumAmmo.SHELL_EXPLOSIVE);
    public static final RegistryObject<Item> AMMO_SHELL_APFSDS_T = ammoItem(EnumAmmo.SHELL_APFSDS_T);
    public static final RegistryObject<Item> AMMO_SHELL_APFSDS_DU = ammoItem(EnumAmmo.SHELL_APFSDS_DU);
    public static final RegistryObject<Item> AMMO_SHELL_W9 = ammoItem(EnumAmmo.SHELL_W9);
    public static final RegistryObject<Item> AMMO_FOLLY_SM = ammoItem(EnumAmmo.FOLLY_SM);
    public static final RegistryObject<Item> AMMO_FOLLY_NUKE = ammoItem(EnumAmmo.FOLLY_NUKE);
    public static final RegistryObject<Item> AMMO_NUKE_STANDARD = ammoItem(EnumAmmo.NUKE_STANDARD);
    public static final RegistryObject<Item> AMMO_NUKE_DEMO = ammoItem(EnumAmmo.NUKE_DEMO);
    public static final RegistryObject<Item> AMMO_NUKE_HIGH = ammoItem(EnumAmmo.NUKE_HIGH);
    public static final RegistryObject<Item> AMMO_NUKE_TOTS = ammoItem(EnumAmmo.NUKE_TOTS);
    public static final RegistryObject<Item> AMMO_NUKE_HIVE = ammoItem(EnumAmmo.NUKE_HIVE);
    public static final RegistryObject<Item> AMMO_NUKE_BALEFIRE = ammoItem(EnumAmmo.NUKE_BALEFIRE);

    public static final RegistryObject<Item> AMMO_DGK = register("ammo_dgk", () -> {
        DGK_AMMO_ITEM = new Item(new Item.Properties().stacksTo(4));
        DGK_NORMAL.setItem(DGK_AMMO_ITEM);
        return DGK_AMMO_ITEM;
    });

    public static final RegistryObject<Item> GUN_FATMAN = gun("gun_fatman", WeaponQuality.A_SIDE,
            NUKE_STANDARD, 1, FATMAN_CONFIG);
    public static final RegistryObject<Item> GUN_FOLLY = register("gun_folly",
            () -> new ItemGunFolly(new Item.Properties(), WeaponQuality.SECRET, null, 0, FOLLY_CONFIG));
    public static final RegistryObject<Item> GUN_PA_MELEE = register("gun_pa_melee",
            () -> new ItemGunPA(new Item.Properties(), WeaponQuality.UTILITY, PA_MELEE_CONFIG));
    public static final RegistryObject<Item> GUN_PA_RANGED = register("gun_pa_ranged",
            () -> new ItemGunPA(new Item.Properties(), WeaponQuality.UTILITY, PA_RANGED_CONFIG));

    private static RegistryObject<Item> register(String name, Supplier<Item> supplier) {
        RegistryObject<Item> item = ITEMS.register(name, supplier);
        CREATIVE_ITEMS.add(item);
        return item;
    }

    private static RegistryObject<Item> gun(String name, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, GunConfig config) {
        return register(name, () -> new ItemGunStandard(new Item.Properties(), quality, defaultAmmo,
                defaultAmount, config));
    }

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Guns8Registration::addCreativeItems);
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

    private Guns8Registration() { }
}
