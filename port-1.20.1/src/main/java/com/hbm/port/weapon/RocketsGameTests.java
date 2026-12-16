package com.hbm.port.weapon;

import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.Guidance;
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
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the rocket-launcher slice: registration, the exact {@code XFactoryRocket} config
 * table, every rocket/laser bullet config, rocket consumption and spawning, acceleration/lifetime,
 * all six impact lambdas, the laser beam impact, empty guns, lock-on acquisition, crosshair steering
 * and NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RocketsGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private record AmmoExpect(EnumAmmo ammo, RegistryObject<Item> item) { }

    private record GunExpect(String id, RegistryObject<Item> item, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, float damage, float damageMult, float explosionRadius) { }

    private record ConfigExpect(RegistryObject<Item> item, float dura, int draw, int inspect, float damage,
            int delay, int reload, int jam, float spread, float hipfire, int magCapacity, boolean incremental,
            BulletConfig firstAmmo, int accepted, String sound, float pitch, double scopedSide, boolean hideCrosshair,
            int lockon, double lockonRange, double lockonAngle) { }

    private record BulletExpect(BulletConfig config, EnumAmmo ammo, float damageMult, float velocity, int life,
            float maxAccel, Guidance guidance, ImpactEffect impact) { }

    private static final AmmoExpect[] AMMO = {
            new AmmoExpect(EnumAmmo.ROCKET_HE, RocketsRegistration.AMMO_ROCKET_HE),
            new AmmoExpect(EnumAmmo.ROCKET_HEAT, RocketsRegistration.AMMO_ROCKET_HEAT),
            new AmmoExpect(EnumAmmo.ROCKET_DEMO, RocketsRegistration.AMMO_ROCKET_DEMO),
            new AmmoExpect(EnumAmmo.ROCKET_INC, RocketsRegistration.AMMO_ROCKET_INC),
            new AmmoExpect(EnumAmmo.ROCKET_PHOSPHORUS, RocketsRegistration.AMMO_ROCKET_PHOSPHORUS),
            new AmmoExpect(EnumAmmo.ROCKET_MICRO, RocketsRegistration.AMMO_ROCKET_MICRO)};

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_panzerschreck", RocketsRegistration.GUN_PANZERSCHRECK, WeaponQuality.A_SIDE,
                    RocketsRegistration.ROCKET_TEMPLATE[0], 3, 25F, 1F, 5F),
            new GunExpect("gun_stinger", RocketsRegistration.GUN_STINGER, WeaponQuality.SPECIAL,
                    RocketsRegistration.ROCKET_TEMPLATE[1], 3, 35F, 0.5F, 3.5F),
            new GunExpect("gun_quadro", RocketsRegistration.GUN_QUADRO, WeaponQuality.A_SIDE,
                    RocketsRegistration.ROCKET_TEMPLATE[0], 4, 40F, 1F, 5F),
            new GunExpect("gun_fliegerfaust", RocketsRegistration.GUN_FLIEGERFAUST, WeaponQuality.SPECIAL,
                    RocketsRegistration.ROCKET_FF, 9, 15F, 1F, 1.5F),
            new GunExpect("gun_missile_launcher", RocketsRegistration.GUN_MISSILE_LAUNCHER, WeaponQuality.A_SIDE,
                    RocketsRegistration.ROCKET_TEMPLATE[1], 5, 50F, 0.5F, 3.5F),
            new GunExpect("gun_missile_launcher_laser", RocketsRegistration.GUN_MISSILE_LAUNCHER_LASER,
                    WeaponQuality.CORRUPTED, null, 0, 75F, 1F, 1F)};

    private static final ConfigExpect[] CONFIGS = {
            new ConfigExpect(RocketsRegistration.GUN_PANZERSCHRECK, 300F, 7, 40, 25F, 5, 50, 40, 0F, 0.025F,
                    1, true, RocketsRegistration.ROCKET_RPZB[0], 5, "hbm:weapon.rpgShoot", 1F, 0D, true,
                    0, 150D, 10D),
            new ConfigExpect(RocketsRegistration.GUN_STINGER, 300F, 7, 40, 35F, 5, 50, 40, 0F, 0.025F,
                    1, true, RocketsRegistration.ROCKET_RPZB[0], 5, "hbm:weapon.rpgShoot", 1F, 0D, true,
                    1, 150D, 10D),
            new ConfigExpect(RocketsRegistration.GUN_QUADRO, 400F, 7, 40, 40F, 10, 55, 40, 0F, 0F,
                    4, false, RocketsRegistration.ROCKET_QD[0], 5, "hbm:weapon.rpgShoot", 1F, 0D, false,
                    0, 150D, 10D),
            new ConfigExpect(RocketsRegistration.GUN_FLIEGERFAUST, 225F, 7, 40, 15F, 4, 85, 60, 0.015F, 0.015F,
                    9, false, RocketsRegistration.ROCKET_FF, 1, "hbm:weapon.rocketFlame", 1F, -0.125D, true,
                    0, 150D, 10D),
            new ConfigExpect(RocketsRegistration.GUN_MISSILE_LAUNCHER, 500F, 20, 40, 50F, 5, 48, 33, 0F, 0F,
                    1, true, RocketsRegistration.ROCKET_ML[0], 5, "hbm:weapon.rpgShoot", 1F, 0D, false,
                    2, 150D, 20D),
            new ConfigExpect(RocketsRegistration.GUN_MISSILE_LAUNCHER_LASER, 50_000F, 20, 40, 75F, 20, 48, 33,
                    0F, 0F, 20, false, RocketsRegistration.LASER, 1, "hbm:weapon.rpgShoot", 2F, 0D, false,
                    2, 150D, 20D)};

    private static final BulletExpect[] TEMPLATES = {
            new BulletExpect(RocketsRegistration.ROCKET_TEMPLATE[0], EnumAmmo.ROCKET_HE, 1F, 0F, 300, 7F,
                    Guidance.NONE, ImpactEffect.ROCKET_HE),
            new BulletExpect(RocketsRegistration.ROCKET_TEMPLATE[1], EnumAmmo.ROCKET_HEAT, 0.5F, 0F, 300, 7F,
                    Guidance.NONE, ImpactEffect.ROCKET_HEAT),
            new BulletExpect(RocketsRegistration.ROCKET_TEMPLATE[2], EnumAmmo.ROCKET_DEMO, 0.75F, 0F, 300, 7F,
                    Guidance.NONE, ImpactEffect.ROCKET_DEMO),
            new BulletExpect(RocketsRegistration.ROCKET_TEMPLATE[3], EnumAmmo.ROCKET_INC, 0.75F, 0F, 300, 7F,
                    Guidance.NONE, ImpactEffect.ROCKET_INC),
            new BulletExpect(RocketsRegistration.ROCKET_TEMPLATE[4], EnumAmmo.ROCKET_PHOSPHORUS, 0.75F, 0F, 300,
                    7F, Guidance.NONE, ImpactEffect.ROCKET_PHOSPHORUS),
            new BulletExpect(RocketsRegistration.ROCKET_FF, EnumAmmo.ROCKET_MICRO, 1F, 7F, 300, 0F,
                    Guidance.NONE, ImpactEffect.ROCKET_MICRO)};

    @GameTest(template = "empty")
    public static void rocketsItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 110 ammo types after the six rockets, the seventh slice and the 13 turret, catapult and Folly rounds, got " + EnumAmmo.values().length); return;
        }
        for (AmmoExpect expect : AMMO) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.ammo.itemId());
            if (BuiltInRegistries.ITEM.get(id) != expect.item.get() || expect.item.get() != expect.ammo.asItem()) {
                helper.fail("Rocket ammo is not registered under " + id); return;
            }
            if (!expect.item.get().getDescriptionId().equals("item.hbm." + expect.ammo.itemId())) {
                helper.fail("Rocket ammo translation key changed: " + expect.item.get().getDescriptionId()); return;
            }
            if (new ItemStack(expect.item.get()).getMaxStackSize() != 64) {
                helper.fail("Rocket ammo lost the original stack size of 64: " + expect.ammo.id); return;
            }
            if (!(expect.item.get() instanceof ItemAmmo itemAmmo) || itemAmmo.getAmmoType() != expect.ammo) {
                helper.fail("Rocket ammo item lost its original type: " + expect.ammo.id); return;
            }
        }
        for (GunExpect expect : GUNS) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.id);
            if (BuiltInRegistries.ITEM.get(id) != expect.item.get()) {
                helper.fail("Launcher is not registered under " + id); return;
            }
            if (!expect.item.get().getDescriptionId().equals("item.hbm." + expect.id)) {
                helper.fail("Launcher translation key changed: " + expect.item.get().getDescriptionId()); return;
            }
            if (new ItemStack(expect.item.get()).getMaxStackSize() != 1) {
                helper.fail("Launcher must stack to one: " + expect.id); return;
            }
            if (!(expect.item.get() instanceof ItemGunStandard gun) || gun.quality != expect.quality) {
                helper.fail("Launcher quality changed: " + expect.id); return;
            }
        }
        if (RocketsRegistration.creativeItems().size() != 12) {
            helper.fail("Expected 6 launchers and 6 rocket ammo items, got "
                    + RocketsRegistration.creativeItems().size()); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_rocket_mk4"))
                != RocketEntity.ROCKET.get()) {
            helper.fail("The rocket entity type is not registered under hbm:entity_rocket_mk4"); return;
        }
        if (RocketEntity.ROCKET.get().getCategory() != MobCategory.MISC
                || RocketEntity.ROCKET.get().getDimensions().width != 0.5F
                || RocketEntity.ROCKET.get().getDimensions().height != 0.5F) {
            helper.fail("The rocket entity lost its original 0.5 hitbox or MISC category"); return;
        }
        if (RocketEntity.ACCEL_STEP != 0.4D || RocketEntity.ACCEL_CAP != 7F
                || RocketEntity.STEERING_CAP != 4F || RocketEntity.LOCKON_TURN != 0.005F) {
            helper.fail("Rocket flight constants changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsConfigsMatchOriginal(GameTestHelper helper) {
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
                    || config.getInspectDuration(stack) != expect.inspect
                    || config.getHideCrosshair(stack) != expect.hideCrosshair
                    || config.getReloadChangesType(stack)) {
                helper.fail(label + " gun-level values changed"); return;
            }
            Receiver receiver = config.getReceivers(stack)[0];
            if (Math.abs(receiver.getBaseDamage(stack) - expect.damage) > EPSILON
                    || receiver.getDelayAfterFire(stack) != expect.delay
                    || receiver.getDelayAfterDryFire(stack) != expect.delay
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
            if (receiver.getRefireOnHold(stack) != (expect.item == RocketsRegistration.GUN_FLIEGERFAUST)
                    || receiver.getRefireAfterDry(stack) || !receiver.getDoesDryFire(stack)
                    || receiver.getSplitProjectiles(stack) != 1F
                    || receiver.getRoundsPerCycle(stack) != 1) {
                helper.fail(label + " receiver flags changed"); return;
            }
            if (!expect.sound.equals(receiver.getFireSound(stack))
                    || Math.abs(receiver.getFireVolume(stack) - 1F) > EPSILON
                    || Math.abs(receiver.getFirePitch(stack) - expect.pitch) > EPSILON) {
                helper.fail(label + " fire sound changed"); return;
            }
            if (Math.abs(receiver.getOffsetForward(stack) - 1D) > POS_EPSILON
                    || Math.abs(receiver.getOffsetHeight(stack) + 0.0625D * 1.5D) > POS_EPSILON
                    || Math.abs(receiver.getOffsetSide(stack) + 0.1875D) > POS_EPSILON
                    || Math.abs(receiver.getScopedOffsetSide(stack) - expect.scopedSide) > POS_EPSILON) {
                helper.fail(label + " muzzle offset changed"); return;
            }
            if ((expect.lockon > 0) != receiver.getLockon(stack)
                    || (expect.lockon == 1) != receiver.getLockonRequired(stack)) {
                helper.fail(label + " lock-on flag changed"); return;
            }
            if (expect.lockon > 0 && (Math.abs(receiver.getLockonRange(stack) - expect.lockonRange) > POS_EPSILON
                    || Math.abs(receiver.getLockonAngle(stack) - expect.lockonAngle) > POS_EPSILON)) {
                helper.fail(label + " lock-on cone changed"); return;
            }
            if (!(receiver.getMagazine(stack) instanceof MagazineStandard magazine)
                    || magazine.capacity != expect.magCapacity
                    || magazine.index != 0
                    || magazine.incremental != expect.incremental
                    || magazine.acceptedBullets.size() != expect.accepted
                    || magazine.getType(stack, null) != expect.firstAmmo) {
                helper.fail(label + " magazine semantics changed"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsBulletConfigsMatchOriginal(GameTestHelper helper) {
        for (BulletExpect expect : TEMPLATES) {
            BulletConfig config = expect.config;
            if (config.ammoType != expect.ammo
                    || !config.rocket
                    || config.impactEffect != expect.impact
                    || config.guidance != expect.guidance
                    || Math.abs(config.damageMult - expect.damageMult) > EPSILON
                    || Math.abs(config.velocity - expect.velocity) > EPSILON
                    || Math.abs(config.rocketMaxAccel - expect.maxAccel) > EPSILON
                    || config.expires != expect.life) {
                helper.fail("Rocket bullet config " + expect.ammo.id + " changed"); return;
            }
            if (Math.abs(config.spread) > EPSILON || Math.abs(config.wear - 1F) > EPSILON
                    || Math.abs(config.knockbackMult - 0.1F) > EPSILON
                    || Math.abs(config.headshotMult - 1.25F) > EPSILON
                    || config.gravity != 0D || config.projectilesMin != 1 || config.projectilesMax != 1
                    || !config.impactsEntities || config.doesPenetrate || config.isSpectral
                    || config.selfDamageDelay != 10 || !config.damageFalloffByPen || config.blackPowder
                    || Math.abs(config.ricochetAngle - 5F) > EPSILON || config.maxRicochetCount != 2
                    || config.dmgMin != 1F || config.dmgMax != 1F
                    || config.getAmmoItem() != expect.ammo.asItem()) {
                helper.fail("Rocket bullet config " + expect.ammo.id + " flight/default values changed"); return;
            }
        }
        if (RocketsRegistration.ROCKET_TEMPLATE.length != 5
                || RocketsRegistration.ROCKET_RPZB.length != 5
                || RocketsRegistration.ROCKET_QD.length != 5
                || RocketsRegistration.ROCKET_ML.length != 5) {
            helper.fail("The original five rocket types were not cloned into all three launcher arrays"); return;
        }
        for (int i = 0; i < 5; i++) {
            if (!checkClone(helper, RocketsRegistration.ROCKET_TEMPLATE[i], RocketsRegistration.ROCKET_RPZB[i],
                    300F, 7F, Guidance.NONE)) return;
            if (!checkClone(helper, RocketsRegistration.ROCKET_TEMPLATE[i], RocketsRegistration.ROCKET_QD[i],
                    400F, 4F, Guidance.AIM)) return;
            if (!checkClone(helper, RocketsRegistration.ROCKET_TEMPLATE[i], RocketsRegistration.ROCKET_ML[i],
                    300F, 7F, Guidance.NONE)) return;
        }
        BulletConfig laser = RocketsRegistration.LASER;
        if (!laser.beam || laser.rocket || laser.ammoType != null || laser.getAmmoItem() != Items.REDSTONE
                || laser.damageClass != DamageClass.SUBATOMIC || laser.beamImpact != BulletConfig.BeamImpact.ROCKET_LASER
                || Math.abs(laser.velocity - 10F) > EPSILON || laser.gravity != 0D
                || Math.abs(laser.spread) > EPSILON || laser.expires != 5 || !laser.doesPenetrate
                || !laser.impactsEntities) {
            helper.fail("The missile launcher laser config changed"); return;
        }
        for (BulletConfig config : RocketsRegistration.ROCKET_TEMPLATE) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("Rocket config " + config.id + " is not registered"); return;
            }
        }
        helper.succeed();
    }

    private static boolean checkClone(GameTestHelper helper, BulletConfig template, BulletConfig clone, float life,
            float maxAccel, Guidance guidance) {
        if (clone.expires != life || Math.abs(clone.rocketMaxAccel - maxAccel) > EPSILON
                || clone.guidance != guidance || clone.impactEffect != template.impactEffect
                || clone.ammoType != template.ammoType || !clone.rocket) {
            helper.fail("Rocket clone of " + template.ammoType.id + " changed"); return false;
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void rocketsFiringConsumesRocketAndSpawnsEntity(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        for (GunExpect expect : GUNS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            Receiver receiver = config.getReceivers(stack)[0];
            MagazineStandard magazine = (MagazineStandard) receiver.getMagazine(stack);
            player.getInventory().clearContent();
            BulletConfig loaded = expect.defaultAmmo == null ? null : acceptedFor(magazine, expect.defaultAmmo);
            if (loaded != null) magazine.setType(stack, loaded);
            magazine.setAmount(stack, expect.defaultAmount == 0 ? 1 : expect.defaultAmount);
            int before = magazine.getAmount(stack, player.getInventory());
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

            int fired = gun.fireConfigured(stack, ctx, 0);
            if (fired != 1) {
                helper.fail(expect.id + " fired " + fired + " projectile(s) instead of 1"); return;
            }
            if (magazine.getAmount(stack, player.getInventory()) != before - 1) {
                helper.fail(expect.id + " did not consume exactly one rocket"); return;
            }
            if (expect.item == RocketsRegistration.GUN_MISSILE_LAUNCHER_LASER) {
                List<BeamBulletEntity> beams = helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                        player.getBoundingBox().inflate(12.0D));
                if (beams.size() != 1 || beams.get(0).getBulletConfig() != RocketsRegistration.LASER
                        || Math.abs(beams.get(0).getDamage() - 75F) > EPSILON) {
                    helper.fail("The missile launcher laser did not spawn its 75 damage beam"); return;
                }
                for (BeamBulletEntity beam : beams) beam.discard();
                continue;
            }
            List<RocketEntity> rockets = helper.getLevel().getEntitiesOfClass(RocketEntity.class,
                    player.getBoundingBox().inflate(12.0D));
            if (rockets.size() != 1) {
                helper.fail(expect.id + " spawned " + rockets.size() + " rockets instead of 1"); return;
            }
            RocketEntity rocket = rockets.get(0);
            float expectedDamage = expect.damage * expect.damageMult;
            if (rocket.getBulletConfig() != loaded
                    || Math.abs(rocket.getDamage() - expectedDamage) > EPSILON
                    || Math.abs(rocket.getExplosionRadius() - expect.explosionRadius) > EPSILON) {
                helper.fail(expect.id + " spawned a rocket with the wrong config, damage or radius"); return;
            }
            if (Math.abs(rocket.getDeltaMovement().length() - 1D) > 0.1D
                    || rocket.getAccel() != 0D || rocket.getLife() != loaded.expires) {
                helper.fail(expect.id + " rocket did not start with the original unit heading, accel 0 or life"); return;
            }
            rocket.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsAccelerationAndLifetime(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 0.5D);
        player.setYRot(0F);

        RocketEntity he = new RocketEntity(helper.getLevel(), player, RocketsRegistration.ROCKET_TEMPLATE[0],
                25F, 0F, 0D, 0D, 0D, null);
        he.setPos(base.getX() + 10.5D, base.getY() + 340D, base.getZ() + 0.5D);
        he.setDeltaMovement(0D, 1D, 0D);
        double startX = he.getX();
        double startY = he.getY();
        he.tick();
        if (Math.abs(he.getY() - startY) > POS_EPSILON || Math.abs(he.getAccel() - 0.4D) > POS_EPSILON) {
            helper.fail("A standard rocket moved before its first 0.4 accel step"); return;
        }
        for (int i = 0; i < 9; i++) he.tick();
        if (Math.abs(he.getY() - startY - 18D) > POS_EPSILON || Math.abs(he.getAccel() - 4D) > POS_EPSILON
                || Math.abs(he.getX() - startX) > POS_EPSILON) {
            helper.fail("A standard rocket lost its 0.4 per tick acceleration or zero gravity: dy="
                    + (he.getY() - startY) + " dx=" + (he.getX() - startX) + " accel=" + he.getAccel()
                    + " age=" + he.getAge() + " motion=" + he.getDeltaMovement() + " pos=" + he.position()
                    + " removed=" + he.isRemoved()); return;
        }
        he.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i < 10; i++) he.tick();
        if (Math.abs(he.getAccel() - 7D) > POS_EPSILON) {
            helper.fail("A standard rocket exceeded its original 7 blocks/tick cap: " + he.getAccel()); return;
        }
        he.discard();

        RocketEntity micro = new RocketEntity(helper.getLevel(), player, RocketsRegistration.ROCKET_FF,
                15F, 0F, 0D, 0D, 0D, null);
        micro.setPos(base.getX() + 10.5D, base.getY() + 340D, base.getZ() + 0.5D);
        micro.setDeltaMovement(0D, 1D, 0D);
        double microY = micro.getY();
        micro.tick();
        if (Math.abs(micro.getY() - microY - 7D) > POS_EPSILON || micro.getAccel() != 0D) {
            helper.fail("The micro rocket lost its constant original velocity of 7"); return;
        }
        micro.discard();

        RocketEntity quadro = new RocketEntity(helper.getLevel(), player, RocketsRegistration.ROCKET_QD[2],
                30F, 0F, 0D, 0D, 0D, null);
        quadro.setOwner(null);
        quadro.setPos(base.getX() + 10.5D, base.getY() + 340D, base.getZ() + 0.5D);
        for (int i = 0; i < 20; i++) quadro.tick();
        if (Math.abs(quadro.getAccel() - 4D) > POS_EPSILON || quadro.getLife() != 400) {
            helper.fail("The quadro rocket lost its 4 accel cap or 400 tick life"); return;
        }
        quadro.discard();

        RocketEntity lifetime = new RocketEntity(helper.getLevel(), player, RocketsRegistration.ROCKET_TEMPLATE[0],
                25F, 0F, 0D, 0D, 0D, null);
        lifetime.setPos(base.getX() + 10.5D, base.getY() + 340D, base.getZ() + 0.5D);
        lifetime.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i < 300; i++) lifetime.tick();
        if (lifetime.isRemoved() || lifetime.getAge() != 300) {
            helper.fail("A rocket expired before its original 300 tick life"); return;
        }
        lifetime.tick();
        if (!lifetime.isRemoved()) {
            helper.fail("A rocket did not expire after its original 300 tick life"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsImpactLambdas(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        double x = base.getX() + 5.5D;
        double y = base.getY() + 340D;
        double z = base.getZ() + 0.5D;

        Cow heTarget = makeCow(helper, x, y, z);
        RocketEntity he = rocket(helper, player, RocketsRegistration.ROCKET_TEMPLATE[0], 25F);
        he.impact(heTarget, heTarget.getBoundingBox().getCenter());
        if (Math.abs(heTarget.getHealth() - 975F) > EPSILON || !he.isRemoved()) {
            helper.fail("HE rocket dealt " + (1000F - heTarget.getHealth()) + " instead of 25"); return;
        }
        heTarget.discard();

        Cow heatTarget = makeCow(helper, x, y, z);
        RocketEntity heat = rocket(helper, player, RocketsRegistration.ROCKET_TEMPLATE[1], 35F * 0.5F);
        heat.impact(heatTarget, heatTarget.getBoundingBox().getCenter());
        if (Math.abs(heatTarget.getHealth() - 930F) > EPSILON) {
            helper.fail("HEAT rocket dealt " + (1000F - heatTarget.getHealth()) + " instead of 17.5 + 52.5 (pos="
                    + heatTarget.position() + " radius=" + heat.getExplosionRadius() + ")"); return;
        }
        heatTarget.discard();

        Cow microTarget = makeCow(helper, x, y, z);
        RocketEntity micro = rocket(helper, player, RocketsRegistration.ROCKET_FF, 15F);
        micro.impact(microTarget, microTarget.getBoundingBox().getCenter());
        if (Math.abs(microTarget.getHealth() - 985F) > EPSILON) {
            helper.fail("Micro rocket dealt " + (1000F - microTarget.getHealth()) + " instead of 15"); return;
        }
        microTarget.discard();

        Cow incTarget = makeCow(helper, x, y, z);
        RocketEntity inc = rocket(helper, player, RocketsRegistration.ROCKET_TEMPLATE[3], 40F * 0.75F);
        inc.impact(incTarget, incTarget.getBoundingBox().getCenter());
        List<LingeringFireEntity> diesel = helper.getLevel().getEntitiesOfClass(LingeringFireEntity.class,
                incTarget.getBoundingBox().inflate(8D));
        if (Math.abs(incTarget.getHealth() - 970F) > EPSILON || diesel.size() != 1
                || diesel.get(0).getFireType() != LingeringFireEntity.TYPE_DIESEL
                || diesel.get(0).getDuration() != 300 || diesel.get(0).getWidth() != 6F
                || diesel.get(0).getHeight() != 2F) {
            helper.fail("Incendiary rocket lost its 30 damage or 300 tick 6x2 diesel fire"); return;
        }
        for (LingeringFireEntity fire : diesel) fire.discard();
        incTarget.discard();

        Cow phosTarget = makeCow(helper, x, y, z);
        RocketEntity phos = rocket(helper, player, RocketsRegistration.ROCKET_TEMPLATE[4], 40F * 0.75F);
        phos.impact(phosTarget, phosTarget.getBoundingBox().getCenter());
        List<LingeringFireEntity> phosphorus = helper.getLevel().getEntitiesOfClass(LingeringFireEntity.class,
                phosTarget.getBoundingBox().inflate(8D));
        if (Math.abs(phosTarget.getHealth() - 970F) > EPSILON || phosphorus.size() != 1
                || phosphorus.get(0).getFireType() != LingeringFireEntity.TYPE_PHOSPHORUS
                || phosphorus.get(0).getDuration() != 600) {
            helper.fail("Phosphorus rocket lost its 30 damage or 600 tick WP fire"); return;
        }
        for (LingeringFireEntity fire : phosphorus) fire.discard();
        phosTarget.discard();

        Cow demoTarget = makeCow(helper, x, y, z);
        BlockPos wall = BlockPos.containing(demoTarget.getBoundingBox().getCenter());
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.getLevel().setBlockAndUpdate(wall.offset(2, dy, dz), Blocks.STONE.defaultBlockState());
            }
        }
        RocketEntity demo = rocket(helper, player, RocketsRegistration.ROCKET_TEMPLATE[2], 40F * 0.75F);
        demo.impact(demoTarget, demoTarget.getBoundingBox().getCenter());
        int destroyed = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (helper.getLevel().getBlockState(wall.offset(2, dy, dz)).isAir()) destroyed++;
            }
        }
        if (Math.abs(demoTarget.getHealth() - 970F) > EPSILON || destroyed == 0) {
            helper.fail("Demolition rocket lost its 30 damage or block allocator: destroyed " + destroyed); return;
        }
        demoTarget.discard();
        helper.succeed();
    }

    private static BulletConfig acceptedFor(MagazineStandard magazine, BulletConfig ammo) {
        for (BulletConfig accepted : magazine.acceptedBullets) {
            if (accepted.ammoType == ammo.ammoType) return accepted;
        }
        return ammo;
    }

    private static RocketEntity rocket(GameTestHelper helper, Player player, BulletConfig config, float damage) {
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        RocketEntity rocket = new RocketEntity(helper.getLevel(), player, config, damage, 0F, 0D, 0D, 0D, null);
        rocket.setPos(base.getX() + 5.5D, base.getY(), base.getZ() + 0.5D);
        return rocket;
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

    @GameTest(template = "empty")
    public static void rocketsEmptyMagazinesDoNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 0.5D);
        player.getInventory().clearContent();

        for (GunExpect expect : GUNS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);
            if (gun.fireConfigured(stack, ctx, 0) != 0) {
                helper.fail(expect.id + " fired with an empty magazine"); return;
            }
            if (!helper.getLevel().getEntitiesOfClass(RocketEntity.class,
                    player.getBoundingBox().inflate(8D)).isEmpty()
                    || !helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                    player.getBoundingBox().inflate(8D)).isEmpty()) {
                helper.fail(expect.id + " spawned a projectile with an empty magazine"); return;
            }

            ItemGunBase.setState(stack, 0, GunState.IDLE);
            player.getInventory().selected = 8;
            player.getInventory().setItem(8, stack);
            gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (ItemGunBase.getState(stack, 0) != GunState.DRAWING
                    || ItemGunBase.getTimer(stack, 0) != config.getReceivers(stack)[0].getDelayAfterDryFire(stack)) {
                helper.fail(expect.id + " dry fire did not use the original "
                        + config.getReceivers(stack)[0].getDelayAfterDryFire(stack) + " tick delay"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsNbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(RocketsRegistration.GUN_PANZERSCHRECK.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        ItemGunBase.setState(stack, 0, GunState.COOLDOWN);
        ItemGunBase.setTimer(stack, 0, 4);
        ItemGunBase.setWear(stack, 0, 123.5F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        ItemGunBase.setLockonTarget(stack, 77);
        ItemGunBase.setIsLockedOn(stack, true);
        magazine.setType(stack, RocketsRegistration.ROCKET_RPZB[1]);
        magazine.setAmount(stack, 1);

        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        ItemGunStandard loadedGun = (ItemGunStandard) loaded.getItem();
        MagazineStandard loadedMagazine = (MagazineStandard) loadedGun.getConfig(loaded, 0)
                .getReceivers(loaded)[0].getMagazine(loaded);
        if (ItemGunBase.getState(loaded, 0) != GunState.COOLDOWN
                || ItemGunBase.getTimer(loaded, 0) != 4
                || Math.abs(ItemGunBase.getWear(loaded, 0) - 123.5F) > EPSILON
                || ItemGunBase.getMode(loaded, 0) != 1
                || !ItemGunBase.getPrimary(loaded, 0)
                || ItemGunBase.getLastAnim(loaded, 0) != ItemGunBase.GunAnimation.RELOAD
                || ItemGunBase.getLockonTarget(loaded) != 77
                || !ItemGunBase.getIsLockedOn(loaded)
                || loadedMagazine.getAmount(loaded, null) != 1
                || loadedMagazine.getType(loaded, null) != RocketsRegistration.ROCKET_RPZB[1]) {
            helper.fail("Launcher and rocket magazine NBT did not survive a save/load round-trip"); return;
        }

        Cow target = makeCow(helper, 10D, 282D, 10D);
        RocketEntity rocket = new RocketEntity(helper.getLevel(), helper.makeMockSurvivalPlayer(),
                RocketsRegistration.ROCKET_TEMPLATE[1], 17.5F, 0F, 0D, 0D, 0D, target);
        rocket.setPos(0D, 282D, 0D);
        for (int i = 0; i < 6; i++) rocket.tick();
        CompoundTag rocketTag = new CompoundTag();
        rocket.saveWithoutId(rocketTag);
        RocketEntity loadedRocket = new RocketEntity(RocketEntity.ROCKET.get(), helper.getLevel());
        loadedRocket.load(rocketTag);
        if (loadedRocket.getBulletConfig() != RocketsRegistration.ROCKET_TEMPLATE[1]
                || Math.abs(loadedRocket.getDamage() - 17.5F) > EPSILON
                || loadedRocket.getLife() != 300 || loadedRocket.getAge() != 6
                || Math.abs(loadedRocket.getAccel() - 2.4D) > POS_EPSILON
                || loadedRocket.getLockonTargetId() != target.getId()) {
            helper.fail("Rocket NBT did not survive a save/load round-trip: config="
                    + (loadedRocket.getBulletConfig() == RocketsRegistration.ROCKET_TEMPLATE[1]) + " damage="
                    + loadedRocket.getDamage() + " life=" + loadedRocket.getLife() + " age="
                    + loadedRocket.getAge() + " accel=" + loadedRocket.getAccel() + " lockon="
                    + loadedRocket.getLockonTargetId() + " expected=" + target.getId()); return;
        }
        rocket.discard();
        loadedRocket.discard();
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsLockonGuidance(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 0.5D);
        player.setYRot(-90F);
        player.setXRot(0F);
        Cow target = makeCow(helper, base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 20.5D);

        RocketEntity rocket = new RocketEntity(helper.getLevel(), player, RocketsRegistration.ROCKET_TEMPLATE[0],
                25F, 0F, 0D, 0D, 0D, target);
        for (int i = 0; i < 5; i++) rocket.tick();
        if (rocket.getLockonTargetId() != target.getId()
                || rocket.getDeltaMovement().z < 0.5D) {
            helper.fail("The lock-on turn did not steer the rocket toward its target: "
                    + rocket.getDeltaMovement() + " removed=" + rocket.isRemoved() + " age=" + rocket.getAge());
            return;
        }
        target.discard();
        rocket.tick();
        if (rocket.getLockonTargetId() != -1) {
            helper.fail("A dead lock-on target was not cleared"); return;
        }
        rocket.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsCrosshairGuidance(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);
        BlockPos wall = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ() + 20D);
        helper.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());

        RocketEntity rocket = new RocketEntity(helper.getLevel(), player, RocketsRegistration.ROCKET_QD[0],
                40F, 0F, 0D, 0D, 0D, null);
        rocket.setPos(base.getX() + 2.5D, base.getY() + 340D, base.getZ() + 5.5D);
        rocket.setDeltaMovement(1D, 0D, 0D);
        rocket.tick();
        if (rocket.getDeltaMovement().z < 0.9D || Math.abs(rocket.getAccel() - 0.4D) > POS_EPSILON) {
            helper.fail("The quadro rocket did not steer toward the player's look ray: "
                    + rocket.getDeltaMovement()); return;
        }
        rocket.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsUseAcquiresLockon(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);
        Cow target = makeCow(helper, base.getX() + 0.5D, base.getY() + 340D, base.getZ() + 10.5D);

        ItemStack stingerStack = new ItemStack(RocketsRegistration.GUN_STINGER.get());
        ItemGunStandard stinger = (ItemGunStandard) stingerStack.getItem();
        MagazineStandard stingerMag = (MagazineStandard) stinger.getConfig(stingerStack, 0)
                .getReceivers(stingerStack)[0].getMagazine(stingerStack);
        stingerMag.setType(stingerStack, RocketsRegistration.ROCKET_RPZB[1]);
        stingerMag.setAmount(stingerStack, 1);
        ItemGunBase.setState(stingerStack, 0, GunState.IDLE);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, stingerStack);
        stinger.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        List<RocketEntity> stingerRockets = helper.getLevel().getEntitiesOfClass(RocketEntity.class,
                player.getBoundingBox().inflate(12D));
        if (stingerRockets.size() != 1 || stingerMag.getAmount(stingerStack, player.getInventory()) != 0
                || ItemGunBase.getState(stingerStack, 0) != GunState.COOLDOWN
                || ItemGunBase.getTimer(stingerStack, 0) != 5
                || ItemGunBase.getIsLockedOn(stingerStack)
                || stingerRockets.get(0).getLockonTargetId() != target.getId()) {
            helper.fail("The stinger trigger pull did not lock on, fire and reset the lock"); return;
        }
        for (RocketEntity rocket : stingerRockets) rocket.discard();

        ItemStack missileStack = new ItemStack(RocketsRegistration.GUN_MISSILE_LAUNCHER.get());
        ItemGunStandard missile = (ItemGunStandard) missileStack.getItem();
        MagazineStandard missileMag = (MagazineStandard) missile.getConfig(missileStack, 0)
                .getReceivers(missileStack)[0].getMagazine(missileStack);
        missileMag.setType(missileStack, RocketsRegistration.ROCKET_ML[1]);
        missileMag.setAmount(missileStack, 1);
        ItemGunBase.setState(missileStack, 0, GunState.IDLE);
        player.getInventory().setItem(0, missileStack);
        missile.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        List<RocketEntity> missileRockets = helper.getLevel().getEntitiesOfClass(RocketEntity.class,
                player.getBoundingBox().inflate(12D));
        if (missileRockets.size() != 1 || missileMag.getAmount(missileStack, player.getInventory()) != 0
                || missileRockets.get(0).getLockonTargetId() != target.getId()) {
            helper.fail("The missile launcher trigger pull did not acquire its lock-on target"); return;
        }
        for (RocketEntity rocket : missileRockets) rocket.discard();
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rocketsLaserBeamImpact(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 30.5D, base.getY(), base.getZ() + 0.5D);
        Cow cow = makeCow(helper, base.getX() + 5.5D, base.getY() + 340D, base.getZ() + 0.5D);

        BeamBulletEntity beam = new BeamBulletEntity(helper.getLevel(), player, RocketsRegistration.LASER, 75F);
        beam.setPos(cow.getX() - 2.5D, cow.getY() + 0.7D, cow.getZ());
        beam.setRotationsFromVector(new Vec3(1D, 0D, 0D));
        beam.performHitscan(5D);
        /* the intercept is 0.3 outside the hitbox, so the 1 block explosion falls off by 0.3 / 2 */
        if (Math.abs(cow.getHealth() - 936.25F) > EPSILON) {
            helper.fail("The launcher laser dealt " + (1000F - cow.getHealth()) + " instead of 63.75 (beam length="
                    + beam.getBeamLength() + " cow=" + cow.position() + " beam=" + beam.position() + ")");
            return;
        }
        cow.discard();
        beam.discard();
        helper.succeed();
    }
}
