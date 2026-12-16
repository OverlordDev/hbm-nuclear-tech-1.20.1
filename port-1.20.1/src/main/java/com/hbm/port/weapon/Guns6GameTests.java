package com.hbm.port.weapon;

import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the energy weapon slice: registration, the exact {@code XFactoryEnergy} config
 * table, the ten beam configs, capacitor consumption, the five-round Pew Pew burst, beam hits for
 * the original damage, chain lightning, empty guns, semi-automatic behaviour and NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns6GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private record GunExpect(String id, RegistryObject<Item> item, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmount, int rounds) { }

    private record ConfigExpect(RegistryObject<Item> item, float dura, int draw, int inspect, float damage,
            int delay, int dry, boolean auto, float spread, float hipfire, int reload, int jam, int magCapacity,
            BulletConfig firstAmmo, String sound, float pitch, double offForward, double offHeight, double offSide,
            double scopedSide, boolean belt) { }

    private record BulletExpect(BulletConfig config, EnumAmmo ammo, float damageMult, DamageClass damageClass,
            int life, float wear, boolean penetrates, float threshold, float armorPiercing, BeamImpact impact) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_tesla_cannon", Guns6Registration.GUN_TESLA_CANNON, WeaponQuality.A_SIDE,
                    Guns6Registration.TESLA, 15, 1),
            new GunExpect("gun_laser_pistol", Guns6Registration.GUN_LASER_PISTOL, WeaponQuality.A_SIDE,
                    Guns6Registration.LASER, 15, 1),
            new GunExpect("gun_laser_pistol_pew_pew", Guns6Registration.GUN_LASER_PISTOL_PEW_PEW,
                    WeaponQuality.B_SIDE, Guns6Registration.LASER_OVERCHARGE, 10, 5),
            new GunExpect("gun_laser_pistol_morning_glory", Guns6Registration.GUN_LASER_PISTOL_MORNING_GLORY,
                    WeaponQuality.LEGENDARY, Guns6Registration.EMERALD_OVERCHARGE, 20, 1),
            new GunExpect("gun_lasrifle", Guns6Registration.GUN_LASRIFLE, WeaponQuality.A_SIDE,
                    Guns6Registration.LASER, 24, 1)};

    private static final ConfigExpect[] CONFIGS = {
            new ConfigExpect(Guns6Registration.GUN_TESLA_CANNON, 1_000F, 10, 33, 35F, 20, 20, false, 0F,
                    1.5F, 44, 19, 0, Guns6Registration.TESLA, "hbm:weapon.fire.tesla", 1F,
                    0.75D, 0D, -0.375D, -0.25D, true),
            new ConfigExpect(Guns6Registration.GUN_LASER_PISTOL, 500F, 10, 26, 25F, 5, 5, false, 1F,
                    1F, 45, 37, 30, Guns6Registration.LASER, "hbm:weapon.fire.laserPistol", 1F,
                    0.75D, -0.09375D, -0.1875D, 0D, false),
            new ConfigExpect(Guns6Registration.GUN_LASER_PISTOL_PEW_PEW, 500F, 10, 26, 30F, 10, 10, false,
                    0.25F, 1F, 45, 37, 10, Guns6Registration.LASER, "hbm:weapon.fire.laserPistol", 0.8F,
                    0.75D, -0.09375D, -0.1875D, 0D, false),
            new ConfigExpect(Guns6Registration.GUN_LASER_PISTOL_MORNING_GLORY, 1_500F, 10, 26, 30F, 7, 7, false,
                    0F, 0.5F, 45, 37, 20, Guns6Registration.EMERALD, "hbm:weapon.fire.laserPistol", 1.1F,
                    0.75D, -0.09375D, -0.1875D, 0D, false),
            new ConfigExpect(Guns6Registration.GUN_LASRIFLE, 2_000F, 10, 26, 50F, 8, 8, false, 0F,
                    1F, 44, 36, 24, Guns6Registration.LASER, "hbm:weapon.fire.laser", 1F,
                    0.75D, -0.09375D, -0.1875D, 0D, false)};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns6Registration.TESLA, EnumAmmo.CAPACITOR, 1F, DamageClass.ELECTRIC, 5, 1F,
                    true, 0F, 0F, BeamImpact.LIGHTNING),
            new BulletExpect(Guns6Registration.TESLA_OVERCHARGE, EnumAmmo.CAPACITOR_OVERCHARGE, 1.5F,
                    DamageClass.ELECTRIC, 5, 1F, true, 0F, 0F, BeamImpact.LIGHTNING),
            new BulletExpect(Guns6Registration.TESLA_IR, EnumAmmo.CAPACITOR_IR, 0.8F, DamageClass.ELECTRIC, 5, 1F,
                    false, 0F, 0F, BeamImpact.LIGHTNING_SPLIT),
            new BulletExpect(Guns6Registration.TESLA_IR_SUB, EnumAmmo.CAPACITOR_IR, 0.5F, DamageClass.ELECTRIC, 3, 3F,
                    true, 0F, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns6Registration.LASER, EnumAmmo.CAPACITOR, 1F, DamageClass.LASER, 5, 1F,
                    false, 0F, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns6Registration.LASER_OVERCHARGE, EnumAmmo.CAPACITOR_OVERCHARGE, 1F, DamageClass.LASER,
                    5, 1F, true, 0F, 0F, BeamImpact.STANDARD),
            new BulletExpect(Guns6Registration.LASER_IR, EnumAmmo.CAPACITOR_IR, 1F, DamageClass.FIRE, 5, 1F,
                    false, 0F, 0F, BeamImpact.FIRE),
            new BulletExpect(Guns6Registration.EMERALD, EnumAmmo.CAPACITOR, 1F, DamageClass.LASER, 5, 1F,
                    false, 50F, 0.5F, BeamImpact.STANDARD),
            new BulletExpect(Guns6Registration.EMERALD_OVERCHARGE, EnumAmmo.CAPACITOR_OVERCHARGE, 1F,
                    DamageClass.LASER, 5, 1F, true, 75F, 0.5F, BeamImpact.STANDARD),
            new BulletExpect(Guns6Registration.EMERALD_IR, EnumAmmo.CAPACITOR_IR, 1F, DamageClass.FIRE, 5, 1F,
                    false, 50F, 0.5F, BeamImpact.FIRE)};

    @GameTest(template = "empty")
    public static void guns6ItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 110 ammo types after the capacitors, rockets, .75 bolts, accelerator rounds, flamer fuels and the 13 turret, catapult and Folly rounds, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns6Registration.creativeItems().size() != 8) {
            helper.fail("Expected 5 guns and 3 ammo items, got " + Guns6Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : new EnumAmmo[] {EnumAmmo.CAPACITOR, EnumAmmo.CAPACITOR_OVERCHARGE,
                EnumAmmo.CAPACITOR_IR}) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, ammo.itemId());
            if (BuiltInRegistries.ITEM.get(id) != ammo.asItem()) {
                helper.fail("Ammo item is not registered under " + id); return;
            }
            if (!ammo.asItem().getDescriptionId().equals("item.hbm." + ammo.itemId())) {
                helper.fail("Ammo translation key changed: " + ammo.asItem().getDescriptionId()); return;
            }
            if (new ItemStack(ammo.asItem()).getMaxStackSize() != 64) {
                helper.fail("Capacitor does not keep the original stack size of 64: " + ammo.id); return;
            }
            if (!(ammo.asItem() instanceof ItemAmmo itemAmmo) || itemAmmo.getAmmoType() != ammo) {
                helper.fail("Capacitor item lost its original type: " + ammo.id); return;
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
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_beam_mk4"))
                != BeamBulletEntity.BEAM_BULLET.get()) {
            helper.fail("The beam entity type is not registered under hbm:entity_beam_mk4"); return;
        }
        if (BeamBulletEntity.BEAM_BULLET.get().getCategory() != MobCategory.MISC
                || BeamBulletEntity.BEAM_BULLET.get().getDimensions().width != 0.5F
                || BeamBulletEntity.BEAM_BULLET.get().getDimensions().height != 0.5F) {
            helper.fail("The beam entity lost its original 0.5 hitbox or MISC category"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_fire_lingering"))
                != LingeringFireEntity.FIRE_LINGERING.get()) {
            helper.fail("The lingering fire entity type is not registered"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6ConfigsMatchOriginal(GameTestHelper helper) {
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
                    || receiver.getSplitProjectiles(stack) != 1F
                    || receiver.getRoundsPerCycle(stack) != (expect.item == Guns6Registration.GUN_LASER_PISTOL_PEW_PEW ? 5 : 1)) {
                helper.fail(label + " receiver flags changed"); return;
            }
            if (!expect.sound.equals(receiver.getFireSound(stack))
                    || Math.abs(receiver.getFireVolume(stack) - 1F) > EPSILON
                    || Math.abs(receiver.getFirePitch(stack) - expect.pitch) > EPSILON) {
                helper.fail(label + " fire sound changed"); return;
            }
            if (Math.abs(receiver.getOffsetForward(stack) - expect.offForward) > POS_EPSILON
                    || Math.abs(receiver.getOffsetHeight(stack) - expect.offHeight) > POS_EPSILON
                    || Math.abs(receiver.getOffsetSide(stack) - expect.offSide) > POS_EPSILON
                    || Math.abs(receiver.getScopedOffsetSide(stack) - expect.scopedSide) > POS_EPSILON) {
                helper.fail(label + " muzzle offset changed"); return;
            }
            if (expect.belt) {
                if (!(receiver.getMagazine(stack) instanceof MagazineBelt magazine)
                        || magazine.getCapacity(stack) != 0
                        || magazine.canReload(stack, null)
                        || magazine.acceptedBullets.size() != 3
                        || !magazine.acceptedBullets.containsAll(List.of(Guns6Registration.TESLA,
                                Guns6Registration.TESLA_OVERCHARGE, Guns6Registration.TESLA_IR))) {
                    helper.fail(label + " belt magazine semantics changed"); return;
                }
            } else {
                if (!(receiver.getMagazine(stack) instanceof MagazineStandard magazine)
                        || magazine.capacity != expect.magCapacity
                        || magazine.index != 0
                        || magazine.incremental) {
                    helper.fail(label + " magazine semantics changed"); return;
                }
                if (magazine.getCapacity(stack) != expect.magCapacity
                        || magazine.getAmount(stack, null) != 0
                        || magazine.getType(stack, null) != expect.firstAmmo) {
                    helper.fail(label + " empty magazine defaults changed"); return;
                }
                List<BulletConfig> expected = expect.item == Guns6Registration.GUN_LASER_PISTOL_MORNING_GLORY
                        ? List.of(Guns6Registration.EMERALD, Guns6Registration.EMERALD_OVERCHARGE,
                                Guns6Registration.EMERALD_IR)
                        : List.of(Guns6Registration.LASER, Guns6Registration.LASER_OVERCHARGE,
                                Guns6Registration.LASER_IR);
                if (magazine.acceptedBullets.size() != 3 || !magazine.acceptedBullets.containsAll(expected)) {
                    helper.fail(label + " does not accept its three original capacitor rounds"); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6BulletConfigsMatchOriginal(GameTestHelper helper) {
        for (BulletExpect expect : BULLETS) {
            BulletConfig config = expect.config;
            if (config.ammoType != expect.ammo
                    || !config.beam
                    || config.damageClass != expect.damageClass
                    || config.beamImpact != expect.impact
                    || Math.abs(config.damageMult - expect.damageMult) > EPSILON
                    || Math.abs(config.spread) > EPSILON
                    || Math.abs(config.wear - expect.wear) > EPSILON
                    || config.expires != expect.life
                    || config.projectilesMin != 1 || config.projectilesMax != 1
                    || config.doesPenetrate != expect.penetrates
                    || config.damageFalloffByPen != true
                    || Math.abs(config.headshotMult - 1.25F) > EPSILON
                    || Math.abs(config.ricochetAngle - 5F) > EPSILON
                    || config.maxRicochetCount != 2
                    || Math.abs(config.armorThresholdNegation - expect.threshold) > EPSILON
                    || Math.abs(config.armorPiercingPercent - expect.armorPiercing) > EPSILON
                    || config.blackPowder || config.impactEffect != BulletConfig.ImpactEffect.NONE) {
                helper.fail("Energy bullet config " + expect.ammo.id + "/" + expect.impact + " changed"); return;
            }
            if (config.velocity != 10F || config.gravity != 0D || !config.impactsEntities
                    || config.isSpectral || config.selfDamageDelay != 2
                    || config.knockbackMult != 0.1F || config.getAmmoItem() != expect.ammo.asItem()) {
                helper.fail("Energy bullet config " + expect.ammo.id + " flight/default values changed"); return;
            }
        }
        for (BulletConfig config : Guns6Registration.ALL_BULLETS) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("Energy bullet config " + config.id + " is not registered"); return;
            }
        }
        if (Guns6Registration.ALL_BULLETS.length != 10) {
            helper.fail("Expected 10 energy bullet configs, got " + Guns6Registration.ALL_BULLETS.length); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6FiringConsumesCapacitorAndSpawnsBeams(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 10D, base.getZ() + 0.5D);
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

            int loaded = 10;
            if (magazine instanceof MagazineBelt) {
                player.getInventory().add(new ItemStack(expect.defaultAmmo.getAmmoItem(), loaded));
            } else {
                MagazineStandard standard = (MagazineStandard) magazine;
                standard.setType(stack, expect.defaultAmmo);
                standard.setAmount(stack, loaded);
            }
            int before = magazine.getAmount(stack, player.getInventory());
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

            int fired = gun.fireConfigured(stack, ctx, 0);
            if (fired != expect.rounds) {
                helper.fail(expect.id + " fired " + fired + " projectile(s) instead of " + expect.rounds); return;
            }
            if (magazine.getAmount(stack, player.getInventory()) != before - expect.rounds) {
                helper.fail(expect.id + " did not consume " + expect.rounds + " capacitor(s): "
                        + magazine.getAmount(stack, player.getInventory())); return;
            }
            List<BeamBulletEntity> beams = helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                    player.getBoundingBox().inflate(12.0D));
            if (beams.size() != expect.rounds) {
                helper.fail(expect.id + " spawned " + beams.size() + " beam(s) instead of " + expect.rounds); return;
            }
            for (BeamBulletEntity beam : beams) {
                if (beam.getBulletConfig() != expect.defaultAmmo) {
                    helper.fail(expect.id + " spawned a beam with the wrong config"); return;
                }
                float expectedDamage = configExpect.damage * expect.defaultAmmo.damageMult;
                if (Math.abs(beam.getDamage() - expectedDamage) > EPSILON) {
                    helper.fail(expect.id + " beam damage is " + beam.getDamage() + " instead of " + expectedDamage); return;
                }
                if (beam.getLife() != expect.defaultAmmo.expires) {
                    helper.fail(expect.id + " beam life changed"); return;
                }
                beam.discard();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6BeamHitsDealOriginalDamage(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 30.5D, base.getY(), base.getZ() + 0.5D);

        /* direct standard beam hits: 25, 37.5, 25 (fire), 30, 30 and 30 */
        hitCow(helper, player, base, Guns6Registration.LASER, 25F, 25F);
        hitCow(helper, player, base, Guns6Registration.LASER_OVERCHARGE, 37.5F, 37.5F);
        hitCow(helper, player, base, Guns6Registration.LASER_IR, 25F, 25F);
        hitCow(helper, player, base, Guns6Registration.EMERALD, 30F, 30F);
        hitCow(helper, player, base, Guns6Registration.EMERALD_OVERCHARGE, 30F, 30F);
        hitCow(helper, player, base, Guns6Registration.EMERALD_IR, 30F, 30F);
        helper.succeed();
    }

    private static void hitCow(GameTestHelper helper, Player player, BlockPos base, BulletConfig config,
            float damage, float expectedLoss) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        cow.setHealth(1000.0F);
        cow.setNoAi(true);
        cow.setPos(base.getX() + 5.5D, base.getY(), base.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(cow);

        BeamBulletEntity beam = new BeamBulletEntity(helper.getLevel(), player, config, damage);
        beam.setPos(cow.getX() - 2.5D, cow.getY() + 0.7D, cow.getZ());
        beam.setRotationsFromVector(new Vec3(1D, 0D, 0D));
        beam.performHitscan(5D);

        float lost = 1000.0F - cow.getHealth();
        if (Math.abs(lost - expectedLoss) > EPSILON) {
            helper.fail("Beam " + config.beamImpact + " dealt " + lost + " damage instead of " + expectedLoss);
        }
        if (config.beamImpact == BeamImpact.FIRE && cow.getRemainingFireTicks() < 100) {
            helper.fail("Infrared beam did not set the target on fire for 100 ticks"); return;
        }
        cow.discard();
        beam.discard();
    }

    @GameTest(template = "empty")
    public static void guns6TeslaExplosionAndChainLightning(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        /* the 1x1 "empty" template only clears its own block; the batch grid can land in solid terrain */
        for (int x = 1; x <= 8; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = -1; z <= 2; z++) {
                    helper.getLevel().setBlockAndUpdate(new BlockPos(base.getX() + x, base.getY() + y, base.getZ() + z),
                            Blocks.AIR.defaultBlockState());
                }
            }
        }
        player.setPos(base.getX() + 30.5D, base.getY(), base.getZ() + 0.5D);

        Cow direct = makeCow(helper, base.getX() + 5.5D, base.getY(), base.getZ() + 0.5D);
        BeamBulletEntity tesla = new BeamBulletEntity(helper.getLevel(), player, Guns6Registration.TESLA, 35F);
        tesla.setPos(direct.getX() - 2.5D, direct.getY() + 0.7D, direct.getZ());
        tesla.setRotationsFromVector(new Vec3(1D, 0D, 0D));
        tesla.performHitscan(5D);
        /* the hit point is 0.3 outside the 0.3-expanded hitbox, so the 4 block explosion falls off by 0.3/4 */
        if (Math.abs(direct.getHealth() - 967.625F) > EPSILON) {
            helper.fail("Tesla beam dealt " + (1000.0F - direct.getHealth()) + " explosion damage instead of 32.375");
            return;
        }
        if (direct.getEffect(MobEffects.MOVEMENT_SLOWDOWN) == null
                || direct.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() != 9
                || direct.getEffect(MobEffects.DIG_SLOWDOWN) == null) {
            helper.fail("Tesla beam did not apply the original level 10 slowness/dig slowdown"); return;
        }
        direct.discard();
        tesla.discard();

        Cow first = makeCow(helper, base.getX() + 5.5D, base.getY(), base.getZ() + 0.5D);
        Cow second = makeCow(helper, base.getX() + 5.5D, base.getY(), base.getZ() + 3.5D);
        BeamBulletEntity chain = new BeamBulletEntity(helper.getLevel(), player, Guns6Registration.TESLA_IR, 28F);
        chain.setPos(first.getX() - 2.5D, first.getY() + 0.7D, first.getZ());
        chain.setRotationsFromVector(new Vec3(1D, 0D, 0D));
        chain.performHitscan(5D);
        List<BeamBulletEntity> beams = helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                first.getBoundingBox().inflate(8.0D));
        boolean foundSub = false;
        for (BeamBulletEntity beam : beams) {
            if (beam.getBulletConfig() == Guns6Registration.TESLA_IR_SUB
                    && Math.abs(beam.getDamage() - 14F) < EPSILON) {
                foundSub = true;
            }
        }
        if (!foundSub) {
            helper.fail("Tesla infrared beam did not spawn a 14 damage chain-lightning sub beam"); return;
        }
        for (BeamBulletEntity beam : beams) beam.discard();
        first.discard();
        second.discard();
        chain.discard();
        helper.succeed();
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
    public static void guns6EmptyGunsDoNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 10D, base.getZ() + 0.5D);
        player.getInventory().clearContent();

        for (GunExpect expect : GUNS) {
            ConfigExpect configExpect = configFor(expect.item);
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, 0);
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

            if (gun.fireConfigured(stack, ctx, 0) != 0) {
                helper.fail(expect.id + " fired with an empty magazine"); return;
            }
            if (!helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                    player.getBoundingBox().inflate(8.0D)).isEmpty()) {
                helper.fail(expect.id + " spawned a beam with an empty magazine"); return;
            }

            ItemGunBase.setState(stack, 0, GunState.IDLE);
            player.getInventory().selected = 8;
            player.getInventory().setItem(8, stack);
            gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (ItemGunBase.getState(stack, 0) != GunState.DRAWING
                    || ItemGunBase.getTimer(stack, 0) != configExpect.dry) {
                helper.fail(expect.id + " dry fire did not use the original " + configExpect.dry + " tick delay"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6SemiAutoDelaysAndTriggerPull(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 10D, base.getZ() + 0.5D);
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

            if (magazine instanceof MagazineBelt) {
                player.getInventory().add(new ItemStack(expect.defaultAmmo.getAmmoItem(), 10));
            } else {
                MagazineStandard standard = (MagazineStandard) magazine;
                standard.setType(stack, expect.defaultAmmo);
                standard.setAmount(stack, 10);
            }

            /* held trigger in COOLDOWN: every energy gun is semi-automatic, so it must return to IDLE */
            ItemGunBase.setState(stack, 0, GunState.COOLDOWN);
            ItemGunBase.setTimer(stack, 0, 1);
            ItemGunBase.setPrimary(stack, 0, true);
            int before = magazine.getAmount(stack, player.getInventory());
            gun.tickGunState(stack, helper.getLevel(), player, true, 0);
            if (ItemGunBase.getState(stack, 0) != GunState.IDLE
                    || magazine.getAmount(stack, player.getInventory()) != before
                    || !helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                            player.getBoundingBox().inflate(8.0D)).isEmpty()) {
                helper.fail(expect.id + " refired although it is semi-automatic"); return;
            }

            /* a fresh trigger pull fires and starts the original cooldown */
            ItemGunBase.setState(stack, 0, GunState.IDLE);
            player.getInventory().selected = 8;
            player.getInventory().setItem(8, stack);
            gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (ItemGunBase.getState(stack, 0) != GunState.COOLDOWN
                    || ItemGunBase.getTimer(stack, 0) != configExpect.delay) {
                helper.fail(expect.id + " did not start the original " + configExpect.delay + " tick cooldown"); return;
            }
            if (magazine.getAmount(stack, player.getInventory()) != before - expect.rounds) {
                helper.fail(expect.id + " trigger pull did not consume " + expect.rounds + " rounds"); return;
            }
            for (BeamBulletEntity beam : helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                    player.getBoundingBox().inflate(8.0D))) beam.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6BeamLifetimeAndRenderData(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.setYRot(90F);
        player.setXRot(0F);

        BeamBulletEntity beam = new BeamBulletEntity(helper.getLevel(), player, Guns6Registration.EMERALD,
                30F, 0F, 0D, 0D, 0D);
        if (beam.getLife() != 5 || beam.getBeamLength() <= 0F
                || Math.abs(beam.getYRot() - 90F) > EPSILON || Math.abs(beam.getXRot()) > EPSILON) {
            helper.fail("Beam lost its original life, yaw/pitch or beam length render data"); return;
        }
        if (BeamBulletEntity.RANGE != 250D || BeamBulletEntity.TRACKING_RANGE != 10) {
            helper.fail("Beam range or tracking range changed"); return;
        }
        for (int i = 0; i < 5; i++) {
            beam.tickCount++;
            beam.tick();
        }
        if (beam.isRemoved()) {
            helper.fail("Beam expired before its original 5 tick life"); return;
        }
        beam.tickCount++;
        beam.tick();
        if (!beam.isRemoved()) {
            helper.fail("Beam did not expire after its original 5 tick life"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns6NbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Guns6Registration.GUN_LASER_PISTOL.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);

        ItemGunBase.setState(stack, 0, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 9);
        ItemGunBase.setWear(stack, 0, 412.5F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        magazine.setType(stack, Guns6Registration.LASER_IR);
        magazine.setAmount(stack, 7);

        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        ItemGunStandard loadedGun = (ItemGunStandard) loaded.getItem();
        MagazineStandard loadedMagazine = (MagazineStandard) loadedGun.getConfig(loaded, 0)
                .getReceivers(loaded)[0].getMagazine(loaded);
        if (ItemGunBase.getState(loaded, 0) != GunState.RELOADING
                || ItemGunBase.getTimer(loaded, 0) != 9
                || Math.abs(ItemGunBase.getWear(loaded, 0) - 412.5F) > EPSILON
                || ItemGunBase.getMode(loaded, 0) != 1
                || !ItemGunBase.getPrimary(loaded, 0)
                || ItemGunBase.getLastAnim(loaded, 0) != ItemGunBase.GunAnimation.RELOAD
                || loadedMagazine.getAmount(loaded, null) != 7
                || loadedMagazine.getType(loaded, null) != Guns6Registration.LASER_IR) {
            helper.fail("Gun and capacitor magazine NBT did not survive a save/load round-trip"); return;
        }

        BeamBulletEntity beam = new BeamBulletEntity(helper.getLevel(), null,
                Guns6Registration.TESLA_OVERCHARGE, 52.5F);
        beam.setPos(0D, 64D, 0D);
        beam.setBeamLength(123.5F);
        beam.setLife(8);
        CompoundTag beamTag = new CompoundTag();
        beam.saveWithoutId(beamTag);
        BeamBulletEntity loadedBeam = new BeamBulletEntity(BeamBulletEntity.BEAM_BULLET.get(), helper.getLevel());
        loadedBeam.load(beamTag);
        if (Math.abs(loadedBeam.getDamage() - 52.5F) > EPSILON
                || loadedBeam.getBulletConfig() != Guns6Registration.TESLA_OVERCHARGE
                || Math.abs(loadedBeam.getBeamLength() - 123.5F) > EPSILON
                || loadedBeam.getLife() != 8) {
            helper.fail("Beam NBT did not survive a save/load round-trip"); return;
        }
        beam.discard();
        loadedBeam.discard();
        helper.succeed();
    }

    private static ConfigExpect configFor(RegistryObject<Item> item) {
        for (ConfigExpect expect : CONFIGS) if (expect.item == item) return expect;
        throw new IllegalArgumentException("No config expectation for " + item);
    }
}
