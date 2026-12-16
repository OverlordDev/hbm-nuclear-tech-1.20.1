package com.hbm.port.weapon;

import java.util.List;
import java.util.Objects;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.FlamerType;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the seventh weapon slice: registration, the exact {@code XFactory75Bolt},
 * {@code XFactoryAccelerator} and {@code XFactoryFlamer} config table, the twenty-two bullet
 * configs, .75/accelerator/flamer firing, projectile impacts, block-breaking coilgun rounds,
 * empty guns, automatic vs. semi-automatic behaviour and NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns7GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private enum MagKind { FULL, SINGLE, BELT, INFINITE }

    private record GunExpect(String id, RegistryObject<Item> item, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount) { }

    private record ConfigExpect(RegistryObject<Item> item, float dura, int draw, int inspect, float damage,
            int delay, int dry, boolean auto, float spread, float hipfire, int reload, int jam, int magCapacity,
            BulletConfig firstAmmo, MagKind magKind, int accepted, String sound, double offForward,
            double offHeight, double offSide) { }

    private record BulletExpect(BulletConfig config, EnumAmmo ammo, float damageMult, DamageClass damageClass,
            int life, float velocity, float spread, double gravity, int projectiles, int selfDamageDelay,
            float knockback, float wear, boolean penetrates, boolean spectral, float threshold,
            float armorPiercing, boolean beam, ImpactEffect impact, FlamerType flamer, float breakThreshold,
            BeamImpact beamImpact) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_bolter", Guns7Registration.GUN_BOLTER, WeaponQuality.SPECIAL,
                    Guns7Registration.B75, 15),
            new GunExpect("gun_tau", Guns7Registration.GUN_TAU, WeaponQuality.A_SIDE,
                    Guns7Registration.TAU_URANIUM, 15),
            new GunExpect("gun_coilgun", Guns7Registration.GUN_COILGUN, WeaponQuality.SPECIAL,
                    Guns7Registration.COIL_TUNGSTEN, 5),
            new GunExpect("gun_n_i_4_n_i", Guns7Registration.GUN_N_I_4_N_I, WeaponQuality.SPECIAL, null, 0),
            new GunExpect("gun_flamer", Guns7Registration.GUN_FLAMER, WeaponQuality.A_SIDE,
                    Guns7Registration.FLAME_DIESEL, 1),
            new GunExpect("gun_flamer_topaz", Guns7Registration.GUN_FLAMER_TOPAZ, WeaponQuality.B_SIDE,
                    Guns7Registration.FLAME_DIESEL, 1),
            new GunExpect("gun_flamer_daybreaker", Guns7Registration.GUN_FLAMER_DAYBREAKER,
                    WeaponQuality.LEGENDARY, Guns7Registration.FLAME_DIESEL, 1)};

    private static final ConfigExpect[] CONFIGS = {
            new ConfigExpect(Guns7Registration.GUN_BOLTER, 3_000F, 20, 31, 15F, 2, 2, true, 0.005F, 0.025F,
                    40, 55, 30, Guns7Registration.B75, MagKind.FULL, 3, "hbm:weapon.fire.blackPowder",
                    1D, -0.15625D, -0.25D),
            new ConfigExpect(Guns7Registration.GUN_TAU, 6_400F, 10, 10, 25F, 4, 4, true, 0F, 0F,
                    0, 0, 0, Guns7Registration.TAU_URANIUM, MagKind.BELT, 1, null,
                    1D, -0.15625D, -0.25D),
            new ConfigExpect(Guns7Registration.GUN_COILGUN, 400F, 5, 39, 35F, 5, 5, false, 0F, 0.025F,
                    20, 33, 1, Guns7Registration.COIL_TUNGSTEN, MagKind.SINGLE, 2,
                    "hbm:weapon.coilgunShoot", 0.75D, -0.0625D, -0.1875D),
            new ConfigExpect(Guns7Registration.GUN_N_I_4_N_I, 0F, 5, 39, 35F, 10, 10, false, 0F, 0.025F,
                    0, 0, 9_999, Guns7Registration.NI4NI_ARC, MagKind.INFINITE, 1,
                    "hbm:weapon.coilgunShoot", 0.75D, -0.0625D, -0.1875D),
            new ConfigExpect(Guns7Registration.GUN_FLAMER, 20_000F, 10, 17, 1F, 1, 1, true, 0F, 0F,
                    90, 17, 300, Guns7Registration.FLAME_DIESEL, MagKind.FULL, 4, null,
                    0.75D, -0.0625D, -0.25D),
            new ConfigExpect(Guns7Registration.GUN_FLAMER_TOPAZ, 20_000F, 10, 17, 1.5F, 1, 1, true, 0F, 0F,
                    90, 17, 500, Guns7Registration.FLAME_TOPAZ_DIESEL, MagKind.FULL, 4, null,
                    0.75D, -0.0625D, -0.25D),
            new ConfigExpect(Guns7Registration.GUN_FLAMER_DAYBREAKER, 20_000F, 10, 17, 25F, 10, 10, true, 0F, 0F,
                    90, 17, 50, Guns7Registration.FLAME_DAYBREAKER_DIESEL, MagKind.FULL, 4,
                    "hbm:weapon.fire.blackPowder", 0.75D, -0.0625D, -0.25D)};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns7Registration.B75, EnumAmmo.B75, 1F, DamageClass.PHYSICAL, 30, 10F, 0F, 0D,
                    1, 2, 0.1F, 1F, false, false, 0F, 0F, false, ImpactEffect.B75_TINY, FlamerType.NONE, 0F,
                    BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.B75_INC, EnumAmmo.B75_INC, 0.8F, DamageClass.PHYSICAL, 30, 10F, 0F,
                    0D, 1, 2, 0.1F, 1F, false, false, 0F, 0.1F, false, ImpactEffect.PHOSPHORUS,
                    FlamerType.NONE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.B75_EXP, EnumAmmo.B75_EXP, 1.5F, DamageClass.PHYSICAL, 30, 10F, 0F,
                    0D, 1, 2, 0.1F, 1F, false, false, 0F, -0.25F, false, ImpactEffect.B75_STANDARD,
                    FlamerType.NONE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.TAU_URANIUM, EnumAmmo.TAU_URANIUM, 1F, DamageClass.SUBATOMIC, 5, 10F,
                    0F, 0D, 1, 2, 0.1F, 1F, true, false, 0F, 0F, true, ImpactEffect.NONE,
                    FlamerType.NONE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.TAU_URANIUM_CHARGE, EnumAmmo.TAU_URANIUM, 1F, DamageClass.SUBATOMIC,
                    5, 10F, 0F, 0D, 1, 2, 0.1F, 1F, true, true, 0F, 0F, true, ImpactEffect.NONE,
                    FlamerType.NONE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.COIL_TUNGSTEN, EnumAmmo.COIL_TUNGSTEN, 1F, DamageClass.PHYSICAL, 50,
                    7.5F, 0F, 0D, 1, 2, 0.1F, 1F, true, true, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.NONE, 1.25F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.COIL_FERROURANIUM, EnumAmmo.COIL_FERROURANIUM, 1F,
                    DamageClass.PHYSICAL, 50, 7.5F, 0F, 0D, 1, 2, 0.1F, 1F, true, true, 0F, 0F, false,
                    ImpactEffect.NONE, FlamerType.NONE, 2.5F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.NI4NI_ARC, null, 1F, DamageClass.PHYSICAL, 5, 10F, 0F, 0D, 1, 2,
                    0.1F, 1F, false, false, 10F, 0.2F, true, ImpactEffect.NONE, FlamerType.NONE, 0F,
                    BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_DIESEL, EnumAmmo.FLAME_DIESEL, 1F, DamageClass.FIRE, 100, 1F,
                    0F, 0.02D, 1, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.DIESEL, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_GAS, EnumAmmo.FLAME_GAS, 1F, DamageClass.FIRE, 10, 1F,
                    0.05F, 0D, 1, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.GAS, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_NAPALM, EnumAmmo.FLAME_NAPALM, 1F, DamageClass.FIRE, 200, 1F,
                    0F, 0.02D, 1, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.NAPALM, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_BALEFIRE, EnumAmmo.FLAME_BALEFIRE, 1F, DamageClass.FIRE, 200,
                    1F, 0F, 0.02D, 1, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.BALEFIRE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_NOGRAV, EnumAmmo.FLAME_DIESEL, 1F, DamageClass.FIRE, 100, 1F,
                    0F, 0D, 1, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.DIESEL, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_NOGRAV_BF, EnumAmmo.FLAME_BALEFIRE, 1F, DamageClass.FIRE, 100,
                    1F, 0F, 0D, 1, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.BALEFIRE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_TOPAZ_DIESEL, EnumAmmo.FLAME_DIESEL, 1F, DamageClass.FIRE, 60,
                    1F, 0.05F, 0D, 2, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.DIESEL, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_TOPAZ_GAS, EnumAmmo.FLAME_GAS, 1F, DamageClass.FIRE, 10, 1F,
                    0.05F, 0D, 2, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.GAS, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_TOPAZ_NAPALM, EnumAmmo.FLAME_NAPALM, 1F, DamageClass.FIRE, 60,
                    1F, 0.05F, 0D, 2, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.NAPALM, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_TOPAZ_BALEFIRE, EnumAmmo.FLAME_BALEFIRE, 1F, DamageClass.FIRE,
                    60, 1F, 0.05F, 0D, 2, 20, 0F, 1F, false, false, 0F, 0F, false, ImpactEffect.NONE,
                    FlamerType.BALEFIRE, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_DAYBREAKER_DIESEL, EnumAmmo.FLAME_DIESEL, 1F, DamageClass.FIRE,
                    200, 2F, 0F, 0.035D, 1, 20, 0F, 1F, false, false, 0F, 0F, false,
                    ImpactEffect.DAYBREAKER_DIESEL, FlamerType.DIESEL, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_DAYBREAKER_GAS, EnumAmmo.FLAME_GAS, 1F, DamageClass.FIRE,
                    200, 2F, 0.05F, 0.035D, 1, 20, 0F, 1F, false, false, 0F, 0F, false,
                    ImpactEffect.DAYBREAKER_GAS, FlamerType.GAS, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_DAYBREAKER_NAPALM, EnumAmmo.FLAME_NAPALM, 1F, DamageClass.FIRE,
                    200, 2F, 0F, 0.035D, 1, 20, 0F, 1F, false, false, 0F, 0F, false,
                    ImpactEffect.DAYBREAKER_NAPALM, FlamerType.NAPALM, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns7Registration.FLAME_DAYBREAKER_BALEFIRE, EnumAmmo.FLAME_BALEFIRE, 1F,
                    DamageClass.FIRE, 200, 2F, 0F, 0.035D, 1, 20, 0F, 1F, false, false, 0F, 0F, false,
                    ImpactEffect.DAYBREAKER_BALEFIRE, FlamerType.BALEFIRE, 0F, BeamImpact.STANDARD)};

    @GameTest(template = "empty")
    public static void guns7ItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 110 ammo types after the .75 bolts, flamer fuels, accelerator rounds and 13 turret, catapult and Folly rounds, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns7Registration.creativeItems().size() != 17) {
            helper.fail("Expected 7 guns and 10 ammo items, got " + Guns7Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : new EnumAmmo[] {EnumAmmo.B75, EnumAmmo.B75_INC, EnumAmmo.B75_EXP,
                EnumAmmo.FLAME_DIESEL, EnumAmmo.FLAME_GAS, EnumAmmo.FLAME_NAPALM, EnumAmmo.FLAME_BALEFIRE,
                EnumAmmo.TAU_URANIUM, EnumAmmo.COIL_TUNGSTEN, EnumAmmo.COIL_FERROURANIUM}) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, ammo.itemId());
            if (BuiltInRegistries.ITEM.get(id) != ammo.asItem()) {
                helper.fail("Ammo item is not registered under " + id); return;
            }
            if (!ammo.asItem().getDescriptionId().equals("item.hbm." + ammo.itemId())) {
                helper.fail("Ammo translation key changed: " + ammo.asItem().getDescriptionId()); return;
            }
            if (new ItemStack(ammo.asItem()).getMaxStackSize() != 64) {
                helper.fail("Ammo does not keep the original stack size of 64: " + ammo.id); return;
            }
            if (!(ammo.asItem() instanceof ItemAmmo itemAmmo) || itemAmmo.getAmmoType() != ammo) {
                helper.fail("Ammo item lost its original type: " + ammo.id); return;
            }
        }
        for (GunExpect expect : GUNS) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.id);
            if (BuiltInRegistries.ITEM.get(id) != expect.item.get()) {
                helper.fail("Gun is not registered under " + id); return;
            }
            if (!expect.item.get().getDescriptionId().equals("item.hbm." + expect.id)) {
                helper.fail("Gun translation key changed: " + expect.item.get().getDescriptionId()); return;
            }
            if (new ItemStack(expect.item.get()).getMaxStackSize() != 1) {
                helper.fail("Gun must stack to one: " + expect.id); return;
            }
            if (!(expect.item.get() instanceof ItemGunStandard gun) || gun.quality != expect.quality) {
                helper.fail("Gun quality changed: " + expect.id); return;
            }
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_bullet_mk4"))
                != Guns2Registration.BULLET_MK4.get()
                || BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_beam_mk4"))
                        != BeamBulletEntity.BEAM_BULLET.get()
                || BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_fire_lingering"))
                        != LingeringFireEntity.FIRE_LINGERING.get()) {
            helper.fail("Projectile entity types are not registered"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7ConfigsMatchOriginal(GameTestHelper helper) {
        for (GunExpect expect : GUNS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            if (gun.getConfigCount() != 1) {
                helper.fail(expect.id + " has " + gun.getConfigCount() + " configs instead of 1"); return;
            }
            if (gun.defaultAmmo != expect.defaultAmmo || gun.defaultAmmoAmount != expect.defaultAmount) {
                helper.fail(expect.id + " default ammo changed"); return;
            }
        }
        for (ConfigExpect expect : CONFIGS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            String label = expect.item.get().getDescriptionId();
            if (Math.abs(config.getDurability(stack) - expect.dura) > EPSILON
                    || config.getDrawDuration(stack) != expect.draw
                    || config.getInspectDuration(stack) != expect.inspect) {
                helper.fail(label + " gun-level values changed"); return;
            }
            Receiver receiver = config.getReceivers(stack)[0];
            if (Math.abs(receiver.getBaseDamage(stack) - expect.damage) > EPSILON
                    || receiver.getDelayAfterFire(stack) != expect.delay
                    || receiver.getDelayAfterDryFire(stack) != expect.dry
                    || receiver.getReloadBeginDuration(stack) != expect.reload
                    || receiver.getReloadCycleDuration(stack) != expect.reload
                    || receiver.getReloadEndDuration(stack) != 0
                    || receiver.getJamDuration(stack) != expect.jam) {
                helper.fail(label + " receiver timings changed"); return;
            }
            if (Math.abs(receiver.getInnateSpread(stack) - expect.spread) > EPSILON
                    || Math.abs(receiver.getHipfireSpread(stack) - expect.hipfire) > EPSILON
                    || Math.abs(receiver.getAmmoSpread(stack) - 1F) > EPSILON
                    || Math.abs(receiver.getDurabilitySpread(stack) - 0.125F) > EPSILON) {
                helper.fail(label + " spread values changed"); return;
            }
            if (receiver.getRefireOnHold(stack) != expect.auto
                    || receiver.getRefireAfterDry(stack) || !receiver.getDoesDryFire(stack)
                    || receiver.getSplitProjectiles(stack) != 1F || receiver.getRoundsPerCycle(stack) != 1) {
                helper.fail(label + " receiver flags changed"); return;
            }
            if (!Objects.equals(expect.sound, receiver.getFireSound(stack))
                    || Math.abs(receiver.getFireVolume(stack) - 1F) > EPSILON
                    || Math.abs(receiver.getFirePitch(stack) - 1F) > EPSILON) {
                helper.fail(label + " fire sound changed"); return;
            }
            if (Math.abs(receiver.getOffsetForward(stack) - expect.offForward) > POS_EPSILON
                    || Math.abs(receiver.getOffsetHeight(stack) - expect.offHeight) > POS_EPSILON
                    || Math.abs(receiver.getOffsetSide(stack) - expect.offSide) > POS_EPSILON) {
                helper.fail(label + " muzzle offset changed"); return;
            }
            IMagazine magazine = receiver.getMagazine(stack);
            switch (expect.magKind) {
                case BELT -> {
                    if (!(magazine instanceof MagazineBelt belt) || belt.getCapacity(stack) != 0
                            || belt.canReload(stack, null) || belt.acceptedBullets.size() != expect.accepted
                            || !belt.acceptedBullets.contains(expect.firstAmmo)) {
                        helper.fail(label + " belt magazine semantics changed"); return;
                    }
                }
                case INFINITE -> {
                    if (!(magazine instanceof MagazineInfinite infinite) || infinite.getCapacity(stack) != 9_999
                            || infinite.getAmount(stack, null) != 9_999 || infinite.canReload(stack, null)
                            || infinite.getType(stack, null) != expect.firstAmmo) {
                        helper.fail(label + " infinite magazine semantics changed"); return;
                    }
                }
                default -> {
                    if (!(magazine instanceof MagazineStandard standard)
                            || standard.capacity != expect.magCapacity || standard.index != 0
                            || standard.incremental != (expect.magKind == MagKind.SINGLE)) {
                        helper.fail(label + " magazine semantics changed"); return;
                    }
                    if (standard.getCapacity(stack) != expect.magCapacity
                            || standard.getAmount(stack, null) != 0
                            || standard.getType(stack, null) != expect.firstAmmo
                            || standard.acceptedBullets.size() != expect.accepted
                            || !standard.acceptedBullets.contains(expect.firstAmmo)) {
                        helper.fail(label + " magazine contents changed"); return;
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7BulletConfigsMatchOriginal(GameTestHelper helper) {
        for (BulletExpect expect : BULLETS) {
            BulletConfig config = expect.config;
            if (config.ammoType != expect.ammo
                    || Math.abs(config.damageMult - expect.damageMult) > EPSILON
                    || config.damageClass != expect.damageClass
                    || config.expires != expect.life
                    || Math.abs(config.velocity - expect.velocity) > EPSILON
                    || Math.abs(config.spread - expect.spread) > EPSILON
                    || Math.abs(config.gravity - expect.gravity) > 1.0E-9D
                    || config.projectilesMin != expect.projectiles || config.projectilesMax != expect.projectiles
                    || config.selfDamageDelay != expect.selfDamageDelay
                    || Math.abs(config.knockbackMult - expect.knockback) > EPSILON
                    || Math.abs(config.wear - expect.wear) > EPSILON
                    || config.doesPenetrate != expect.penetrates
                    || config.isSpectral != expect.spectral
                    || Math.abs(config.armorThresholdNegation - expect.threshold) > EPSILON
                    || Math.abs(config.armorPiercingPercent - expect.armorPiercing) > EPSILON
                    || config.beam != expect.beam
                    || config.impactEffect != expect.impact
                    || config.flamer != expect.flamer
                    || Math.abs(config.breakThreshold - expect.breakThreshold) > EPSILON
                    || config.beamImpact != expect.beamImpact) {
                helper.fail("Weapon bullet config " + config.id + "/" + expect.ammo + " changed: "
                        + describeMismatch(config, expect)); return;
            }
            if (Math.abs(config.headshotMult - 1.25F) > EPSILON
                    || Math.abs(config.ricochetAngle - 5F) > EPSILON || config.maxRicochetCount != 2
                    || config.blackPowder || config.rocket) {
                helper.fail("Weapon bullet config " + config.id + " flight/default values changed"); return;
            }
            boolean noFalloff = config == Guns7Registration.TAU_URANIUM
                    || config == Guns7Registration.TAU_URANIUM_CHARGE
                    || config == Guns7Registration.COIL_TUNGSTEN
                    || config == Guns7Registration.COIL_FERROURANIUM;
            if (config.damageFalloffByPen == noFalloff) {
                helper.fail("Bullet config " + config.id + " damage falloff flag changed"); return;
            }
            int expectedReloadCount = config.flamer != FlamerType.NONE ? 500 : 1;
            if (config.ammoReloadCount != expectedReloadCount) {
                helper.fail("Bullet config " + config.id + " ammo reload count changed"); return;
            }
            if (expect.ammo != null && config.getAmmoItem() != expect.ammo.asItem()) {
                helper.fail("Bullet config " + config.id + " does not use " + expect.ammo.itemId()); return;
            }
            if (expect.ammo == null && config.getAmmoItem() != null) {
                helper.fail("The N-I-4-N-I arc round must not consume an item"); return;
            }
        }
        for (BulletConfig config : Guns7Registration.ALL_BULLETS) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("Weapon bullet config " + config.id + " is not registered"); return;
            }
        }
        if (Guns7Registration.ALL_BULLETS.length != 22) {
            helper.fail("Expected 22 bullet configs, got " + Guns7Registration.ALL_BULLETS.length); return;
        }
        if (Guns7Registration.TAU_CHARGE_MAG.acceptedBullets.size() != 1
                || Guns7Registration.TAU_CHARGE_MAG.acceptedBullets.get(0) != Guns7Registration.TAU_URANIUM_CHARGE) {
            helper.fail("The Tau charge belt lost its original charge round"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7FiringConsumesAmmoAndSpawnsProjectiles(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        for (GunExpect expect : GUNS) {
            ConfigExpect configExpect = configFor(expect.item);
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            Receiver receiver = config.getReceivers(stack)[0];
            IMagazine magazine = receiver.getMagazine(stack);
            player.getInventory().clearContent();
            loadAmmo(stack, magazine, configExpect.firstAmmo, 10, player);
            BulletConfig shot = magazine.getType(stack, player.getInventory());
            int before = magazine.getAmount(stack, player.getInventory());
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

            int fired = gun.fireConfigured(stack, ctx, 0);
            int expectedShots = expect.item == Guns7Registration.GUN_FLAMER_TOPAZ ? 2 : 1;
            if (fired != expectedShots) {
                helper.fail(expect.id + " fired " + fired + " projectile(s) instead of " + expectedShots); return;
            }
            int consumed = expect.item == Guns7Registration.GUN_N_I_4_N_I ? 0 : 1;
            if (magazine.getAmount(stack, player.getInventory()) != before - consumed) {
                helper.fail(expect.id + " consumed the wrong amount of ammo"); return;
            }
            boolean beam = shot.beam;
            List<BeamBulletEntity> beams = helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                    player.getBoundingBox().inflate(12.0D));
            List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(12.0D));
            if (beam) {
                if (beams.size() != expectedShots || !bullets.isEmpty()) {
                    helper.fail(expect.id + " did not spawn the expected beam projectiles"); return;
                }
                for (BeamBulletEntity entity : beams) {
                    if (entity.getBulletConfig() != shot
                            || Math.abs(entity.getDamage() - configExpect.damage) > EPSILON
                            || entity.getLife() != shot.expires) {
                        helper.fail(expect.id + " beam data changed"); return;
                    }
                    entity.discard();
                }
            } else {
                if (bullets.size() != expectedShots || !beams.isEmpty()) {
                    helper.fail(expect.id + " did not spawn the expected bullet projectiles"); return;
                }
                for (BulletMK4Entity entity : bullets) {
                    if (entity.getBulletConfig() != shot
                            || Math.abs(entity.getDamage() - configExpect.damage) > EPSILON) {
                        helper.fail(expect.id + " bullet data changed"); return;
                    }
                    entity.discard();
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7AutoAndSemiAutoBehaviour(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        for (GunExpect expect : GUNS) {
            ConfigExpect configExpect = configFor(expect.item);
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            Receiver receiver = config.getReceivers(stack)[0];
            IMagazine magazine = receiver.getMagazine(stack);
            player.getInventory().clearContent();
            loadAmmo(stack, magazine, configExpect.firstAmmo, 10, player);
            int before = magazine.getAmount(stack, player.getInventory());

            ItemGunBase.setState(stack, 0, GunState.COOLDOWN);
            ItemGunBase.setTimer(stack, 0, 1);
            ItemGunBase.setPrimary(stack, 0, true);
            gun.tickGunState(stack, helper.getLevel(), player, true, 0);

            int shots = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(12.0D)).size()
                    + helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                            player.getBoundingBox().inflate(12.0D)).size();
            if (expect.item == Guns7Registration.GUN_COILGUN || expect.item == Guns7Registration.GUN_N_I_4_N_I) {
                if (ItemGunBase.getState(stack, 0) != GunState.IDLE || shots != 0
                        || magazine.getAmount(stack, player.getInventory()) != before) {
                    helper.fail(expect.id + " refired although it is semi-automatic"); return;
                }
            } else {
                int expectedShots = expect.item == Guns7Registration.GUN_FLAMER_TOPAZ ? 2 : 1;
                if (ItemGunBase.getState(stack, 0) != GunState.COOLDOWN || shots != expectedShots
                        || magazine.getAmount(stack, player.getInventory()) != before - 1) {
                    helper.fail(expect.id + " did not refire on hold with its original delay"); return;
                }
                if (ItemGunBase.getTimer(stack, 0) != configExpect.delay) {
                    helper.fail(expect.id + " refire did not use the original " + configExpect.delay
                            + " tick delay"); return;
                }
            }
            for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(12.0D))) entity.discard();
            for (BeamBulletEntity entity : helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                    player.getBoundingBox().inflate(12.0D))) entity.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7EmptyGunsDoNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.getInventory().clearContent();

        for (GunExpect expect : GUNS) {
            if (expect.item == Guns7Registration.GUN_N_I_4_N_I) continue; /* the arc rifle is infinite */
            ConfigExpect configExpect = configFor(expect.item);
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

            if (gun.fireConfigured(stack, ctx, 0) != 0) {
                helper.fail(expect.id + " fired with an empty magazine"); return;
            }
            if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(8.0D)).isEmpty()
                    || !helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                            player.getBoundingBox().inflate(8.0D)).isEmpty()) {
                helper.fail(expect.id + " spawned a projectile with an empty magazine"); return;
            }

            ItemGunBase.setState(stack, 0, GunState.IDLE);
            player.getInventory().selected = 8;
            player.getInventory().setItem(8, stack);
            gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (ItemGunBase.getState(stack, 0) != GunState.DRAWING
                    || ItemGunBase.getTimer(stack, 0) != configExpect.dry) {
                helper.fail(expect.id + " dry fire did not use the original " + configExpect.dry
                        + " tick delay"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7FlamerBlockImpactLeavesLingeringFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 40.5D, base.getY() + 10D, base.getZ() + 0.5D);
        helper.getLevel().setBlockAndUpdate(base.offset(3, 0, 0), Blocks.STONE.defaultBlockState());

        BulletMK4Entity diesel = makeBullet(helper, player, Guns7Registration.FLAME_DIESEL, 1F, base, 0.5D);
        diesel.setDeltaMovement(3D, 0D, 0D);
        diesel.tick();
        if (!diesel.isRemoved()) {
            helper.fail("The diesel flame did not die on a block hit"); return;
        }
        if (!hasLingeringFire(helper, base, LingeringFireEntity.TYPE_DIESEL, 100, 2F, 1F)) {
            helper.fail("The diesel flame did not leave its original 2x1 100 tick lingering fire"); return;
        }

        BlockPos gasBase = base.offset(10, 0, 0);
        helper.getLevel().setBlockAndUpdate(gasBase.offset(3, 0, 0), Blocks.STONE.defaultBlockState());
        BulletMK4Entity gas = makeBullet(helper, player, Guns7Registration.FLAME_GAS, 1F, gasBase, 0.5D);
        gas.setDeltaMovement(3D, 0D, 0D);
        gas.tick();
        if (!gas.isRemoved() || hasAnyLingeringFire(helper, gasBase.offset(3, 0, 0), 2.0D)) {
            helper.fail("The gas flame must only ignite blocks, not leave lingering fire"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7FlamerEntityImpactIgnites(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 40.5D, base.getY() + 10D, base.getZ() + 0.5D);

        Cow dieselCow = makeCow(helper, base.getX() + 4.5D, base.getY(), base.getZ() + 0.5D);
        BulletMK4Entity diesel = makeBullet(helper, player, Guns7Registration.FLAME_DIESEL, 1F, base, 0.7D);
        diesel.setPos(base.getX() + 2.5D, base.getY() + 0.7D, base.getZ() + 0.5D);
        diesel.setDeltaMovement(2D, 0D, 0D);
        diesel.tick();
        if (dieselCow.getRemainingFireTicks() < 100 || Math.abs(dieselCow.getHealth() - 999F) > EPSILON) {
            helper.fail("The diesel flame did not deal 1 damage and ignite for 100 ticks"); return;
        }
        dieselCow.discard();

        Cow balefireCow = makeCow(helper, base.getX() + 4.5D, base.getY(), base.getZ() + 0.5D);
        BulletMK4Entity balefire = makeBullet(helper, player, Guns7Registration.FLAME_BALEFIRE, 1F, base, 0.7D);
        balefire.setPos(base.getX() + 2.5D, base.getY() + 0.7D, base.getZ() + 0.5D);
        balefire.setDeltaMovement(2D, 0D, 0D);
        balefire.tick();
        if (balefireCow.getRemainingFireTicks() < 200) {
            helper.fail("The balefire flame did not ignite for 200 ticks (got "
                    + balefireCow.getRemainingFireTicks() + ", removed=" + balefire.isRemoved() + ")"); return;
        }
        balefireCow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7DaybreakerAndBolterExplode(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 40.5D, base.getY() + 10D, base.getZ() + 0.5D);
        helper.getLevel().setBlockAndUpdate(base.offset(3, 0, 0), Blocks.STONE.defaultBlockState());

        BulletMK4Entity bolter = makeBullet(helper, player, Guns7Registration.B75, 15F, base, 0.5D);
        bolter.setDeltaMovement(3D, 0D, 0D);
        bolter.tick();
        if (!bolter.isRemoved()) {
            helper.fail("The .75 bolt did not explode on the block hit"); return;
        }

        BlockPos dayBase = base.offset(10, 0, 0);
        helper.getLevel().setBlockAndUpdate(dayBase.offset(3, 0, 0), Blocks.STONE.defaultBlockState());
        BulletMK4Entity daybreaker = makeBullet(helper, player, Guns7Registration.FLAME_DAYBREAKER_DIESEL, 25F,
                dayBase, 0.5D);
        daybreaker.setDeltaMovement(3D, 0D, 0D);
        daybreaker.tick();
        if (!daybreaker.isRemoved()
                || !hasLingeringFire(helper, dayBase, LingeringFireEntity.TYPE_DIESEL, 200, 6F, 2F)) {
            helper.fail("The Daybreaker diesel fuel did not leave its original 6x2 200 tick fire"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7CoilgunBreaksBlocksInPath(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 40.5D, base.getY() + 10D, base.getZ() + 0.5D);
        BlockPos dirt = base;
        helper.getLevel().setBlockAndUpdate(dirt, Blocks.DIRT.defaultBlockState());

        BulletMK4Entity tungsten = makeBullet(helper, player, Guns7Registration.COIL_TUNGSTEN, 35F, base, 0.5D);
        tungsten.setDeltaMovement(1D, 0D, 0D);
        tungsten.tick();
        if (!helper.getLevel().getBlockState(dirt).isAir()) {
            helper.fail("The tungsten coilgun round did not break the dirt block in its path"); return;
        }

        BlockPos obsidianBase = base.offset(10, 0, 0);
        BlockPos obsidian = obsidianBase;
        helper.getLevel().setBlockAndUpdate(obsidian, Blocks.OBSIDIAN.defaultBlockState());
        BulletMK4Entity ferro = makeBullet(helper, player, Guns7Registration.COIL_FERROURANIUM, 35F,
                obsidianBase, 0.5D);
        ferro.setDeltaMovement(1D, 0D, 0D);
        ferro.tick();
        if (helper.getLevel().getBlockState(obsidian).isAir()) {
            helper.fail("The ferrouranium round broke obsidian above its 2.5 hardness threshold"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns7FlamerReloadUsesOneFuelItem(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        reloadFlameTank(helper, player, Guns7Registration.GUN_FLAMER,
                Guns7Registration.FLAME_DIESEL, 300);
        reloadFlameTank(helper, player, Guns7Registration.GUN_FLAMER_TOPAZ,
                Guns7Registration.FLAME_TOPAZ_DIESEL, 500);
        reloadFlameTank(helper, player, Guns7Registration.GUN_FLAMER_DAYBREAKER,
                Guns7Registration.FLAME_DAYBREAKER_DIESEL, 50);
        helper.succeed();
    }

    private static void reloadFlameTank(GameTestHelper helper, Player player, RegistryObject<Item> gunItem,
            BulletConfig fuel, int capacity) {
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(fuel.getAmmoItem(), 2));
        ItemStack stack = new ItemStack(gunItem.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        magazine.reloadAction(stack, player.getInventory());
        int left = 0;
        for (ItemStack slot : player.getInventory().items) {
            if (!slot.isEmpty() && slot.getItem() == fuel.getAmmoItem()) left += slot.getCount();
        }
        if (magazine.getAmount(stack, player.getInventory()) != capacity
                || magazine.getType(stack, player.getInventory()) != fuel || left != 1) {
            helper.fail(gunItem.get().getDescriptionId() + " did not fill its tank from one fuel item");
        }
    }

    @GameTest(template = "empty")
    public static void guns7NbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Guns7Registration.GUN_FLAMER.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);

        ItemGunBase.setState(stack, 0, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 9);
        ItemGunBase.setWear(stack, 0, 4_125.5F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        magazine.setType(stack, Guns7Registration.FLAME_NAPALM);
        magazine.setAmount(stack, 7);

        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        ItemGunStandard loadedGun = (ItemGunStandard) loaded.getItem();
        MagazineStandard loadedMagazine = (MagazineStandard) loadedGun.getConfig(loaded, 0)
                .getReceivers(loaded)[0].getMagazine(loaded);
        if (ItemGunBase.getState(loaded, 0) != GunState.RELOADING
                || ItemGunBase.getTimer(loaded, 0) != 9
                || Math.abs(ItemGunBase.getWear(loaded, 0) - 4_125.5F) > EPSILON
                || ItemGunBase.getMode(loaded, 0) != 1 || !ItemGunBase.getPrimary(loaded, 0)
                || ItemGunBase.getLastAnim(loaded, 0) != ItemGunBase.GunAnimation.RELOAD
                || loadedMagazine.getAmount(loaded, null) != 7
                || loadedMagazine.getType(loaded, null) != Guns7Registration.FLAME_NAPALM) {
            helper.fail("Gun and flamer fuel NBT did not survive a save/load round-trip"); return;
        }

        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(0D, 64D, 0D);
        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player,
                Guns7Registration.FLAME_DAYBREAKER_BALEFIRE, 25F, 0F, 0D, 0D, 0D);
        bullet.setPos(0D, 64D, 0D);
        bullet.setDeltaMovement(2D, 0D, 0D);
        CompoundTag bulletTag = new CompoundTag();
        bullet.saveWithoutId(bulletTag);
        BulletMK4Entity loadedBullet = new BulletMK4Entity(Guns2Registration.BULLET_MK4.get(), helper.getLevel());
        loadedBullet.load(bulletTag);
        if (Math.abs(loadedBullet.getDamage() - 25F) > EPSILON
                || loadedBullet.getBulletConfig() != Guns7Registration.FLAME_DAYBREAKER_BALEFIRE) {
            helper.fail("Bullet NBT did not survive a save/load round-trip"); return;
        }
        bullet.discard();
        loadedBullet.discard();

        LingeringFireEntity fire = new LingeringFireEntity(helper.getLevel())
                .setArea(7.5F, 2.5F).setDuration(400).setType(LingeringFireEntity.TYPE_BALEFIRE);
        fire.setPos(0D, 64D, 0D);
        CompoundTag fireTag = new CompoundTag();
        fire.saveWithoutId(fireTag);
        LingeringFireEntity loadedFire = new LingeringFireEntity(LingeringFireEntity.FIRE_LINGERING.get(),
                helper.getLevel());
        loadedFire.load(fireTag);
        if (loadedFire.getFireType() != LingeringFireEntity.TYPE_BALEFIRE
                || loadedFire.getDuration() != 400
                || Math.abs(loadedFire.getWidth() - 7.5F) > EPSILON
                || Math.abs(loadedFire.getHeight() - 2.5F) > EPSILON) {
            helper.fail("Lingering fire NBT did not survive a save/load round-trip"); return;
        }
        fire.discard();
        loadedFire.discard();
        helper.succeed();
    }
    private static BulletMK4Entity makeBullet(GameTestHelper helper, Player player, BulletConfig config,
            float damage, BlockPos base, double y) {
        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player, config, damage, 0F, 0D, 0D, 0D);
        bullet.setPos(base.getX() + 0.5D, base.getY() + y, base.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(bullet);
        return bullet;
    }

    private static boolean hasLingeringFire(GameTestHelper helper, BlockPos base, int type, int duration,
            float width, float height) {
        for (LingeringFireEntity fire : helper.getLevel().getEntitiesOfClass(LingeringFireEntity.class,
                new AABB(base.getX(), base.getY(), base.getZ(), base.getX() + 1D,
                        base.getY() + 1D, base.getZ() + 1D).inflate(8.0D))) {
            if (fire.getFireType() == type && fire.getDuration() == duration
                    && Math.abs(fire.getWidth() - width) < EPSILON
                    && Math.abs(fire.getHeight() - height) < EPSILON) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnyLingeringFire(GameTestHelper helper, BlockPos base, double range) {
        return !helper.getLevel().getEntitiesOfClass(LingeringFireEntity.class,
                new AABB(base.getX(), base.getY(), base.getZ(), base.getX() + 1D,
                        base.getY() + 1D, base.getZ() + 1D).inflate(range)).isEmpty();
    }

    private static Cow makeCow(GameTestHelper helper, double x, double y, double z) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        cow.setHealth(1000.0F);
        cow.setNoAi(true);
        cow.setPos(x, y, z);
        helper.getLevel().addFreshEntity(cow);
        return cow;
    }

    private static String describeMismatch(BulletConfig config, BulletExpect expect) {
        StringBuilder diff = new StringBuilder();
        if (config.ammoType != expect.ammo) diff.append("ammo=").append(config.ammoType).append(" expected=").append(expect.ammo).append(';');
        if (Math.abs(config.damageMult - expect.damageMult) > EPSILON) diff.append("damageMult=").append(config.damageMult).append(" expected=").append(expect.damageMult).append(';');
        if (config.damageClass != expect.damageClass) diff.append("damageClass=").append(config.damageClass).append(" expected=").append(expect.damageClass).append(';');
        if (config.expires != expect.life) diff.append("life=").append(config.expires).append(" expected=").append(expect.life).append(';');
        if (Math.abs(config.velocity - expect.velocity) > EPSILON) diff.append("velocity=").append(config.velocity).append(" expected=").append(expect.velocity).append(';');
        if (Math.abs(config.spread - expect.spread) > EPSILON) diff.append("spread=").append(config.spread).append(" expected=").append(expect.spread).append(';');
        if (Math.abs(config.gravity - expect.gravity) > 1.0E-9D) diff.append("gravity=").append(config.gravity).append(" expected=").append(expect.gravity).append(';');
        if (config.projectilesMin != expect.projectiles || config.projectilesMax != expect.projectiles) diff.append("projectiles=").append(config.projectilesMin).append('/').append(config.projectilesMax).append(" expected=").append(expect.projectiles).append(';');
        if (config.selfDamageDelay != expect.selfDamageDelay) diff.append("selfDelay=").append(config.selfDamageDelay).append(" expected=").append(expect.selfDamageDelay).append(';');
        if (Math.abs(config.knockbackMult - expect.knockback) > EPSILON) diff.append("knockback=").append(config.knockbackMult).append(" expected=").append(expect.knockback).append(';');
        if (Math.abs(config.wear - expect.wear) > EPSILON) diff.append("wear=").append(config.wear).append(" expected=").append(expect.wear).append(';');
        if (config.doesPenetrate != expect.penetrates) diff.append("penetrates=").append(config.doesPenetrate).append(" expected=").append(expect.penetrates).append(';');
        if (config.isSpectral != expect.spectral) diff.append("spectral=").append(config.isSpectral).append(" expected=").append(expect.spectral).append(';');
        if (Math.abs(config.armorThresholdNegation - expect.threshold) > EPSILON) diff.append("threshold=").append(config.armorThresholdNegation).append(" expected=").append(expect.threshold).append(';');
        if (Math.abs(config.armorPiercingPercent - expect.armorPiercing) > EPSILON) diff.append("armorPiercing=").append(config.armorPiercingPercent).append(" expected=").append(expect.armorPiercing).append(';');
        if (config.beam != expect.beam) diff.append("beam=").append(config.beam).append(" expected=").append(expect.beam).append(';');
        if (config.impactEffect != expect.impact) diff.append("impact=").append(config.impactEffect).append(" expected=").append(expect.impact).append(';');
        if (config.flamer != expect.flamer) diff.append("flamer=").append(config.flamer).append(" expected=").append(expect.flamer).append(';');
        if (Math.abs(config.breakThreshold - expect.breakThreshold) > EPSILON) diff.append("break=").append(config.breakThreshold).append(" expected=").append(expect.breakThreshold).append(';');
        if (config.beamImpact != expect.beamImpact) diff.append("beamImpact=").append(config.beamImpact).append(" expected=").append(expect.beamImpact).append(';');
        return diff.toString();
    }

    private static void loadAmmo(ItemStack stack, IMagazine magazine, BulletConfig type, int amount, Player player) {
        if (magazine instanceof MagazineBelt) {
            player.getInventory().add(new ItemStack(type.getAmmoItem(), amount));
        } else if (magazine instanceof MagazineStandard standard) {
            standard.setType(stack, type);
            standard.setAmount(stack, amount);
        }
    }

    private static ConfigExpect configFor(RegistryObject<Item> item) {
        for (ConfigExpect expect : CONFIGS) if (expect.item == item) return expect;
        throw new IllegalArgumentException("No config expectation for " + item);
    }
}
