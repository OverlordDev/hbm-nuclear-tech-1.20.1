package com.hbm.port.weapon;

import java.util.List;
import com.hbm.port.HbmPort;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the 7.62mm slice: registration, the exact original config table of
 * {@code XFactory762mm}, the six rounds, the belt-fed inventory magazine, semi/auto behaviour,
 * single-round trigger pulls, empty guns, NBT round-trips and a real projectile impact. Everything
 * is driven directly through the item, magazine and entity objects, without the keybind or
 * animation layers.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns5GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private record GunExpect(String id, RegistryObject<Item> item, WeaponQuality quality, int configCount,
            BulletConfig defaultAmmo, int defaultAmount) { }

    private record ConfigExpect(RegistryObject<Item> item, int index, float dura, int draw, int inspect,
            float damage, int delay, int dry, boolean auto, float spread, int reloadBegin, int reloadCycle,
            int reloadEnd, int jam, int magCapacity, int magIndex, float hipfire, String sound, float pitch,
            double offForward, double offHeight, double offSide, BulletConfig firstAmmo, boolean belt) { }

    private record BulletExpect(BulletConfig config, EnumAmmo ammo, float damageMult, float wear,
            boolean penetrates, boolean falloff, float headshot, float ricochetAngle, int ricochetCount,
            float threshold, float armorPiercing, ImpactEffect impact) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_carbine", Guns5Registration.GUN_CARBINE, WeaponQuality.A_SIDE, 1,
                    Guns5Registration.R762_SP, 14),
            new GunExpect("gun_minigun", Guns5Registration.GUN_MINIGUN, WeaponQuality.A_SIDE, 1,
                    Guns5Registration.R762_FMJ, 30),
            new GunExpect("gun_minigun_dual", Guns5Registration.GUN_MINIGUN_DUAL, WeaponQuality.DEBUG, 2,
                    Guns5Registration.R762_SP, 50),
            new GunExpect("gun_mas36", Guns5Registration.GUN_MAS36, WeaponQuality.LEGENDARY, 1,
                    Guns5Registration.R762_AP, 14)};

    private static final ConfigExpect[] CONFIGS = {
            new ConfigExpect(Guns5Registration.GUN_CARBINE, 0, 3_000F, 10, 31, 15F, 5, 15, false, 0F,
                    30, 0, 15, 60, 14, 0, 0.025F, "hbm:weapon.fire.blackPowder", 1F,
                    1D, -0.15625D, -0.25D, Guns5Registration.R762_SP, false),
            new ConfigExpect(Guns5Registration.GUN_MINIGUN, 0, 50_000F, 20, 20, 6F, 1, 15, true, 0.01F,
                    0, 0, 0, 0, 0, -1, 0.025F, "hbm:weapon.calShoot", 1F,
                    1D, -0.15625D, -0.25D, Guns5Registration.R762_SP, true),
            new ConfigExpect(Guns5Registration.GUN_MINIGUN_DUAL, 0, 50_000F, 20, 20, 6F, 1, 15, true, 0.01F,
                    0, 0, 0, 0, 0, -1, 0.025F, "hbm:weapon.calShoot", 1F,
                    1D, -0.15625D, 0.25D, Guns5Registration.R762_SP, true),
            new ConfigExpect(Guns5Registration.GUN_MINIGUN_DUAL, 1, 50_000F, 20, 20, 6F, 1, 15, true, 0.01F,
                    0, 0, 0, 0, 0, -1, 0.025F, "hbm:weapon.calShoot", 1F,
                    1D, -0.15625D, -0.25D, Guns5Registration.R762_SP, true),
            new ConfigExpect(Guns5Registration.GUN_MAS36, 0, 5_000F, 20, 31, 30F, 25, 25, false, 0F,
                    43, 43, 0, 43, 7, 0, 0.025F, "hbm:weapon.fire.rifleHeavy", 1F,
                    1D, -0.09375D, -0.25D, Guns5Registration.R762_SP, false)};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns5Registration.R762_SP, EnumAmmo.R762_SP, 1F, 1F, false, true, 1.25F,
                    5F, 2, 0F, 0F, ImpactEffect.NONE),
            new BulletExpect(Guns5Registration.R762_FMJ, EnumAmmo.R762_FMJ, 0.8F, 1F, false, true, 1.25F,
                    5F, 2, 5F, 0.1F, ImpactEffect.NONE),
            new BulletExpect(Guns5Registration.R762_JHP, EnumAmmo.R762_JHP, 1.5F, 1F, false, true, 1.5F,
                    5F, 2, 0F, -0.25F, ImpactEffect.NONE),
            new BulletExpect(Guns5Registration.R762_AP, EnumAmmo.R762_AP, 1.25F, 1F, true, false, 1.25F,
                    5F, 2, 12.5F, 0.15F, ImpactEffect.NONE),
            new BulletExpect(Guns5Registration.R762_DU, EnumAmmo.R762_DU, 1.5F, 1F, true, false, 1.25F,
                    5F, 2, 15F, 0.25F, ImpactEffect.NONE),
            new BulletExpect(Guns5Registration.R762_HE, EnumAmmo.R762_HE, 1.75F, 3F, false, true, 1.25F,
                    5F, 2, 0F, 0F, ImpactEffect.TINY_EXPLODE)};

    @GameTest(template = "empty")
    public static void guns5ItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 26 black-powder plus 4 nine-millimetre plus 4 five-five-six"
                    + " plus 6 seven-six-two plus 3 capacitor plus 6 rocket plus 13 turret, catapult and Folly"
                    + " ammo types, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns5Registration.creativeItems().size() != 10) {
            helper.fail("Expected 4 guns and 6 ammo items, got " + Guns5Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : new EnumAmmo[] {EnumAmmo.R762_SP, EnumAmmo.R762_FMJ, EnumAmmo.R762_JHP,
                EnumAmmo.R762_AP, EnumAmmo.R762_DU, EnumAmmo.R762_HE}) {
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
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns5GunConfigsMatchOriginal(GameTestHelper helper) {
        for (GunExpect expect : GUNS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            if (gun.getConfigCount() != expect.configCount) {
                helper.fail(expect.id + " has " + gun.getConfigCount() + " configs instead of " + expect.configCount); return;
            }
            if (gun.defaultAmmo != expect.defaultAmmo || gun.defaultAmmoAmount != expect.defaultAmount) {
                helper.fail(expect.id + " default ammo changed"); return;
            }
        }
        for (ConfigExpect expect : CONFIGS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, expect.index);
            String label = expect.item.get().getDescriptionId() + "[" + expect.index + "]";
            if (Math.abs(config.getDurability(stack) - expect.dura) > EPSILON
                    || config.getDrawDuration(stack) != expect.draw
                    || config.getInspectDuration(stack) != expect.inspect) {
                helper.fail(label + " gun-level values changed"); return;
            }
            Receiver receiver = config.getReceivers(stack)[0];
            if (Math.abs(receiver.getBaseDamage(stack) - expect.damage) > EPSILON
                    || receiver.getDelayAfterFire(stack) != expect.delay
                    || receiver.getDelayAfterDryFire(stack) != expect.dry
                    || receiver.getReloadBeginDuration(stack) != expect.reloadBegin
                    || receiver.getReloadCycleDuration(stack) != expect.reloadCycle
                    || receiver.getReloadEndDuration(stack) != expect.reloadEnd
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
            if (!expect.sound.equals(receiver.getFireSound(stack))
                    || Math.abs(receiver.getFireVolume(stack) - 1F) > EPSILON
                    || Math.abs(receiver.getFirePitch(stack) - expect.pitch) > EPSILON) {
                helper.fail(label + " fire sound changed"); return;
            }
            if (Math.abs(receiver.getOffsetForward(stack) - expect.offForward) > POS_EPSILON
                    || Math.abs(receiver.getOffsetHeight(stack) - expect.offHeight) > POS_EPSILON
                    || Math.abs(receiver.getOffsetSide(stack) - expect.offSide) > POS_EPSILON) {
                helper.fail(label + " muzzle offset changed"); return;
            }
            if (expect.belt) {
                if (!(receiver.getMagazine(stack) instanceof MagazineBelt magazine)
                        || magazine.getCapacity(stack) != 0
                        || magazine.canReload(stack, null)) {
                    helper.fail(label + " belt magazine semantics changed"); return;
                }
                if (magazine.acceptedBullets.size() != 6 || !magazine.acceptedBullets.containsAll(List.of(
                        Guns5Registration.R762_SP, Guns5Registration.R762_FMJ, Guns5Registration.R762_JHP,
                        Guns5Registration.R762_AP, Guns5Registration.R762_DU, Guns5Registration.R762_HE))) {
                    helper.fail(label + " does not feed from its six original 7.62mm rounds"); return;
                }
            } else {
                if (!(receiver.getMagazine(stack) instanceof MagazineStandard magazine)
                        || magazine.capacity != expect.magCapacity
                        || magazine.index != expect.magIndex
                        || magazine.incremental) {
                    helper.fail(label + " magazine semantics changed"); return;
                }
                if (magazine.getCapacity(stack) != expect.magCapacity
                        || magazine.getAmount(stack, null) != 0
                        || magazine.getType(stack, null) != expect.firstAmmo) {
                    helper.fail(label + " empty magazine defaults changed"); return;
                }
                if (magazine.acceptedBullets.size() != 6 || !magazine.acceptedBullets.containsAll(List.of(
                        Guns5Registration.R762_SP, Guns5Registration.R762_FMJ, Guns5Registration.R762_JHP,
                        Guns5Registration.R762_AP, Guns5Registration.R762_DU, Guns5Registration.R762_HE))) {
                    helper.fail(label + " does not accept its six original 7.62mm rounds"); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns5BulletConfigsMatchOriginal(GameTestHelper helper) {
        for (BulletExpect expect : BULLETS) {
            BulletConfig config = expect.config;
            if (config.ammoType != expect.ammo
                    || Math.abs(config.damageMult - expect.damageMult) > EPSILON
                    || Math.abs(config.spread) > EPSILON
                    || Math.abs(config.wear - expect.wear) > EPSILON
                    || config.projectilesMin != 1 || config.projectilesMax != 1
                    || config.doesPenetrate != expect.penetrates
                    || config.damageFalloffByPen != expect.falloff
                    || Math.abs(config.headshotMult - expect.headshot) > EPSILON
                    || Math.abs(config.ricochetAngle - expect.ricochetAngle) > EPSILON
                    || config.maxRicochetCount != expect.ricochetCount
                    || Math.abs(config.armorThresholdNegation - expect.threshold) > EPSILON
                    || Math.abs(config.armorPiercingPercent - expect.armorPiercing) > EPSILON
                    || config.blackPowder || config.impactEffect != expect.impact) {
                helper.fail("7.62mm bullet config " + expect.ammo.id + " changed"); return;
            }
            if (config.velocity != 10F || config.expires != 30 || config.gravity != 0D
                    || !config.impactsEntities || config.isSpectral || config.selfDamageDelay != 2
                    || config.knockbackMult != 0.1F || config.getAmmoItem() != expect.ammo.asItem()) {
                helper.fail("7.62mm bullet config " + expect.ammo.id + " flight/default values changed"); return;
            }
        }
        for (BulletConfig config : Guns5Registration.ALL_BULLETS) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("7.62mm bullet config " + config.id + " is not registered"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns5TriggerPullConsumesOneRoundAndSpawnsProjectile(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        for (ConfigExpect expect : CONFIGS) {
            fireOnce(helper, player, expect, 10, 10F);
        }
        helper.succeed();
    }

    private static void fireOnce(GameTestHelper helper, Player player, ConfigExpect expect, int loaded,
            float expectedSpeed) {
        ItemStack stack = new ItemStack(expect.item.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        GunConfig config = gun.getConfig(stack, expect.index);
        Receiver receiver = config.getReceivers(stack)[0];
        IMagazine magazine = receiver.getMagazine(stack);
        String label = expect.item.get().getDescriptionId() + "[" + expect.index + "]";
        player.getInventory().clearContent();

        int before;
        if (expect.belt) {
            player.getInventory().add(new ItemStack(expect.firstAmmo.getAmmoItem(), loaded));
            before = magazine.getAmount(stack, player.getInventory());
        } else {
            MagazineStandard standard = (MagazineStandard) magazine;
            standard.setType(stack, expect.firstAmmo);
            standard.setAmount(stack, loaded);
            before = standard.getAmount(stack, player.getInventory());
        }
        ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(),
                expect.index);

        if (gun.fireConfigured(stack, ctx, 0) != 1) {
            helper.fail(label + " did not fire exactly one projectile"); return;
        }
        if (magazine.getAmount(stack, player.getInventory()) != before - 1) {
            helper.fail(label + " did not consume exactly one round: "
                    + magazine.getAmount(stack, player.getInventory())); return;
        }
        if (magazine.getType(stack, player.getInventory()) != expect.firstAmmo) {
            helper.fail(label + " changed the loaded ammo type"); return;
        }
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D));
        if (bullets.size() != 1) {
            helper.fail(label + " spawned " + bullets.size() + " entities instead of 1"); return;
        }
        BulletMK4Entity bullet = bullets.get(0);
        if (bullet.getBulletConfig() != expect.firstAmmo) {
            helper.fail(label + " spawned a bullet with the wrong config"); return;
        }
        double speed = bullet.getDeltaMovement().length();
        float spread = gun.computeSpread(stack, config, receiver, expect.firstAmmo, expect.index);
        if (Math.abs(speed - expectedSpeed) > expectedSpeed * (spread * 4.0D + 0.05D)) {
            helper.fail(label + " bullet speed is not the original " + expectedSpeed + ": " + speed); return;
        }
        bullet.discard();
    }

    @GameTest(template = "empty")
    public static void guns5AutoAndSemiRespectOriginalDelays(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);

        /* the miniguns are automatic: a held trigger refires after the original 1 tick */
        refireOnHold(helper, player, Guns5Registration.GUN_MINIGUN.get(), 0, Guns5Registration.R762_FMJ, true);
        refireOnHold(helper, player, Guns5Registration.GUN_MINIGUN_DUAL.get(), 0, Guns5Registration.R762_SP, true);
        refireOnHold(helper, player, Guns5Registration.GUN_MINIGUN_DUAL.get(), 1, Guns5Registration.R762_AP, true);
        /* the carbine and MAS 36 are semi-automatic: a press is one round */
        refireOnHold(helper, player, Guns5Registration.GUN_CARBINE.get(), 0, Guns5Registration.R762_SP, false);
        refireOnHold(helper, player, Guns5Registration.GUN_MAS36.get(), 0, Guns5Registration.R762_AP, false);
        helper.succeed();
    }

    private static void refireOnHold(GameTestHelper helper, Player player, Item gunItem, int index,
            BulletConfig bullet, boolean held) {
        ItemStack stack = new ItemStack(gunItem);
        ItemGunStandard gun = (ItemGunStandard) gunItem;
        GunConfig config = gun.getConfig(stack, index);
        Receiver receiver = config.getReceivers(stack)[0];
        player.getInventory().clearContent();
        int amount;
        if (receiver.getMagazine(stack) instanceof MagazineBelt) {
            player.getInventory().add(new ItemStack(bullet.getAmmoItem(), 10));
            amount = 10;
        } else {
            MagazineStandard magazine = (MagazineStandard) receiver.getMagazine(stack);
            magazine.setType(stack, bullet);
            magazine.setAmount(stack, 10);
            amount = magazine.getAmount(stack, player.getInventory());
        }
        ItemGunBase.setState(stack, index, GunState.COOLDOWN);
        ItemGunBase.setTimer(stack, index, 1);
        if (index == 1) {
            ItemGunBase.setSecondary(stack, index, held);
        } else {
            ItemGunBase.setPrimary(stack, index, held);
        }

        gun.tickGunState(stack, helper.getLevel(), player, true, index);

        int remaining = receiver.getMagazine(stack).getAmount(stack, player.getInventory());
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D));
        for (BulletMK4Entity entity : bullets) entity.discard();
        if (held) {
            if (remaining != amount - 1 || ItemGunBase.getState(stack, index) != GunState.COOLDOWN
                    || ItemGunBase.getTimer(stack, index) != 1 || bullets.size() != 1) {
                helper.fail(gunItem.getDescriptionId() + "[" + index + "] did not refire on hold with the"
                        + " original 1 tick delay (ammo " + remaining + ", state "
                        + ItemGunBase.getState(stack, index) + ", timer " + ItemGunBase.getTimer(stack, index)
                        + ", bullets " + bullets.size() + ")"); return;
            }
        } else {
            if (remaining != amount || ItemGunBase.getState(stack, index) != GunState.IDLE
                    || !bullets.isEmpty()) {
                helper.fail(gunItem.getDescriptionId() + " refired although the trigger was released"); return;
            }
        }
    }

    @GameTest(template = "empty")
    public static void guns5BeltReadsAndConsumesFromInventory(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        player.getInventory().clearContent();

        ItemStack stack = new ItemStack(Guns5Registration.GUN_MINIGUN.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        GunConfig config = gun.getConfig(stack, 0);
        MagazineBelt magazine = (MagazineBelt) config.getReceivers(stack)[0].getMagazine(stack);
        ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

        player.getInventory().add(new ItemStack(EnumAmmo.R762_AP.asItem(), 3));
        player.getInventory().add(new ItemStack(EnumAmmo.R762_FMJ.asItem(), 2));
        if (magazine.getType(stack, player.getInventory()) != Guns5Registration.R762_AP
                || magazine.getAmount(stack, player.getInventory()) != 3) {
            helper.fail("The belt did not read the first loaded 7.62mm stack"); return;
        }
        for (int i = 0; i < 3; i++) {
            if (gun.fireConfigured(stack, ctx, 0) != 1) {
                helper.fail("The belt minigun stopped firing with rounds left"); return;
            }
            for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(8.0D))) entity.discard();
        }
        if (magazine.getType(stack, player.getInventory()) != Guns5Registration.R762_FMJ
                || magazine.getAmount(stack, player.getInventory()) != 2) {
            helper.fail("The belt did not switch to the next loaded 7.62mm type"); return;
        }
        for (int i = 0; i < 2; i++) {
            if (gun.fireConfigured(stack, ctx, 0) != 1) {
                helper.fail("The belt minigun stopped firing with rounds left"); return;
            }
            for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(8.0D))) entity.discard();
        }
        if (magazine.getAmount(stack, player.getInventory()) != 0
                || gun.fireConfigured(stack, ctx, 0) != 0) {
            helper.fail("The belt minigun fired from an empty inventory"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns5EmptyGunsDoNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        player.getInventory().clearContent();

        for (ConfigExpect expect : CONFIGS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, expect.index);
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(),
                    expect.index);
            String label = expect.item.get().getDescriptionId() + "[" + expect.index + "]";

            if (gun.fireConfigured(stack, ctx, 0) != 0) {
                helper.fail(label + " fired with an empty magazine"); return;
            }
            if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(8.0D)).isEmpty()) {
                helper.fail(label + " spawned a bullet with an empty magazine"); return;
            }
        }

        /* the right-click path runs the original dry-fire branch and its per-gun dry delay */
        for (ConfigExpect expect : CONFIGS) {
            if (expect.index != 0) continue;
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            ItemGunBase.setState(stack, 0, GunState.IDLE);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (ItemGunBase.getState(stack, 0) != GunState.DRAWING
                    || ItemGunBase.getTimer(stack, 0) != expect.dry) {
                helper.fail(gun.getDescriptionId() + " dry fire did not use the original " + expect.dry
                        + " tick delay"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns5NbtRoundTrip(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(Guns5Registration.GUN_CARBINE.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);

        ItemGunBase.setState(stack, 0, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 9);
        ItemGunBase.setWear(stack, 0, 412.5F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        magazine.setType(stack, Guns5Registration.R762_DU);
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
                || loadedMagazine.getAmount(loaded, player.getInventory()) != 7
                || loadedMagazine.getType(loaded, player.getInventory()) != Guns5Registration.R762_DU) {
            helper.fail("Gun and magazine NBT did not survive a save/load round-trip"); return;
        }

        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player, Guns5Registration.R762_HE, 12F, 0F,
                0D, 0D, 0D);
        bullet.setPos(0D, 64D, 0D);
        CompoundTag bulletTag = new CompoundTag();
        bullet.saveWithoutId(bulletTag);
        BulletMK4Entity loadedBullet = new BulletMK4Entity(Guns2Registration.BULLET_MK4.get(), helper.getLevel());
        loadedBullet.load(bulletTag);
        if (Math.abs(loadedBullet.getDamage() - 12F) > EPSILON
                || loadedBullet.getBulletConfig() != Guns5Registration.R762_HE) {
            helper.fail("Bullet NBT did not survive a save/load round-trip"); return;
        }
        bullet.discard();
        loadedBullet.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns5BulletHitsTargetForDamage(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(base.getX() + 30.5D, base.getY(), base.getZ() + 0.5D);

        Cow cow = new Cow(EntityType.COW, level);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        cow.setHealth(1000.0F);
        cow.setNoAi(true);
        cow.setPos(base.getX() + 5.5D, base.getY(), base.getZ() + 0.5D);
        level.addFreshEntity(cow);

        /* South Star base damage 30 x JHP damageMult 1.5 = 45 */
        BulletMK4Entity bullet = new BulletMK4Entity(level, player, Guns5Registration.R762_JHP, 45F, 0F,
                0D, 0D, 0D);
        bullet.setPos(base.getX() + 3.5D, base.getY() + 0.7D, base.getZ() + 0.5D);
        bullet.setDeltaMovement(new Vec3(0.5D, 0D, 0D));
        level.addFreshEntity(bullet);
        for (int i = 0; i < 10 && !bullet.isRemoved(); i++) bullet.tick();

        if (!bullet.isRemoved()) {
            helper.fail("The 7.62mm bullet did not expire on impact"); return;
        }
        if (Math.abs(cow.getHealth() - 955.0F) > EPSILON) {
            helper.fail("The 7.62mm bullet dealt " + (1000.0F - cow.getHealth()) + " damage instead of 45"); return;
        }
        cow.discard();
        helper.succeed();
    }
}
