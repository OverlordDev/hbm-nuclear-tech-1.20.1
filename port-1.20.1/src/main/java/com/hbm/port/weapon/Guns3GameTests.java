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
 * Game tests for the 9mm slice: registration, the exact original config table of
 * {@code XFactory9mm}, single-round trigger pulls, the original auto/semi delays, empty magazines,
 * NBT round-trips and a real projectile impact. Everything is driven directly through the item,
 * magazine and entity objects, without the keybind or animation layers.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns3GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private record GunExpect(String id, RegistryObject<Item> item, WeaponQuality quality, int configCount,
            BulletConfig defaultAmmo, int defaultAmount) { }

    private record ConfigExpect(RegistryObject<Item> item, int index, float dura, int draw, int inspect,
            float damage, int delay, int dry, boolean auto, float spread, int reloadBegin, int reloadCycle,
            int reloadEnd, int jam, int magCapacity, int magIndex, float hipfire, String sound, float pitch,
            double offForward, double offHeight, double offSide, BulletConfig firstAmmo) { }

    private record BulletExpect(BulletConfig config, EnumAmmo ammo, float damageMult, float wear,
            boolean penetrates, boolean falloff, float headshot, float ricochetAngle, int ricochetCount,
            float threshold, float armorPiercing) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_greasegun", Guns3Registration.GUN_GREASEGUN, WeaponQuality.A_SIDE, 1,
                    Guns3Registration.P9_SP, 30),
            new GunExpect("gun_lag", Guns3Registration.GUN_LAG, WeaponQuality.A_SIDE, 1,
                    Guns3Registration.P9_JHP, 17),
            new GunExpect("gun_uzi", Guns3Registration.GUN_UZI, WeaponQuality.A_SIDE, 1,
                    Guns3Registration.P9_SP, 30),
            new GunExpect("gun_uzi_akimbo", Guns3Registration.GUN_UZI_AKIMBO, WeaponQuality.B_SIDE, 2,
                    Guns3Registration.P9_SP, 60)};

    private static final ConfigExpect[] CONFIGS = {
            new ConfigExpect(Guns3Registration.GUN_GREASEGUN, 0, 3_000F, 20, 31, 3F, 4, 40, true, 0.015F,
                    60, 60, 0, 55, 30, 0, 0.025F, "hbm:weapon.fire.greaseGun", 1F,
                    1D, -0.15625D, -0.25D, Guns3Registration.P9_SP),
            new ConfigExpect(Guns3Registration.GUN_LAG, 0, 1_700F, 7, 31, 25F, 4, 10, false, 0.005F,
                    53, 53, 0, 44, 17, 0, 0.025F, "hbm:weapon.fire.pistol", 1F,
                    1D, -0.15625D, -0.25D, Guns3Registration.P9_SP),
            new ConfigExpect(Guns3Registration.GUN_UZI, 0, 3_000F, 15, 31, 3F, 2, 25, true, 0.005F,
                    55, 55, 0, 50, 30, 0, 0.025F, "hbm:weapon.fire.uzi", 1F,
                    1D, -0.15625D, -0.25D, Guns3Registration.P9_SP),
            new ConfigExpect(Guns3Registration.GUN_UZI_AKIMBO, 0, 3_000F, 15, 31, 3F, 2, 25, true, 0.005F,
                    55, 55, 0, 50, 30, 0, 0F, "hbm:weapon.fire.uzi", 1F,
                    1D, -0.15625D, 0.375D, Guns3Registration.P9_SP),
            new ConfigExpect(Guns3Registration.GUN_UZI_AKIMBO, 1, 3_000F, 15, 31, 3F, 2, 25, true, 0.005F,
                    55, 55, 0, 50, 30, 1, 0F, "hbm:weapon.fire.uzi", 1F,
                    1D, -0.15625D, -0.375D, Guns3Registration.P9_SP)};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns3Registration.P9_SP, EnumAmmo.P9_SP, 1F, 1F, false, true, 1.25F, 5F, 2, 0F, 0F),
            new BulletExpect(Guns3Registration.P9_FMJ, EnumAmmo.P9_FMJ, 0.8F, 1F, false, true, 1.25F, 5F, 2, 2F, 0.1F),
            new BulletExpect(Guns3Registration.P9_JHP, EnumAmmo.P9_JHP, 1.5F, 1F, false, true, 1.5F, 5F, 2, 0F, -0.25F),
            new BulletExpect(Guns3Registration.P9_AP, EnumAmmo.P9_AP, 1.25F, 1F, true, false, 1.25F, 5F, 2, 5F, 0.15F)};

    @GameTest(template = "empty")
    public static void guns3ItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 26 black-powder plus 4 nine-millimetre plus 4 five-five-six"
                    + " plus 6 seven-six-two plus 3 capacitor plus 6 rocket plus 13 turret, catapult and Folly"
                    + " ammo types, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns3Registration.creativeItems().size() != 8) {
            helper.fail("Expected 4 guns and 4 ammo items, got " + Guns3Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : new EnumAmmo[] {EnumAmmo.P9_SP, EnumAmmo.P9_FMJ, EnumAmmo.P9_JHP, EnumAmmo.P9_AP}) {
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
    public static void guns3GunConfigsMatchOriginal(GameTestHelper helper) {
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
            if (magazine.acceptedBullets.size() != 4 || !magazine.acceptedBullets.containsAll(List.of(Guns3Registration.ALL_BULLETS))) {
                helper.fail(label + " does not accept all four original 9mm rounds"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns3BulletConfigsMatchOriginal(GameTestHelper helper) {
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
                    || config.blackPowder || config.impactEffect != ImpactEffect.NONE) {
                helper.fail("9mm bullet config " + expect.ammo.id + " changed"); return;
            }
            if (config.velocity != 10F || config.expires != 30 || config.gravity != 0D
                    || !config.impactsEntities || config.isSpectral || config.selfDamageDelay != 2
                    || config.knockbackMult != 0.1F || config.getAmmoItem() != expect.ammo.asItem()) {
                helper.fail("9mm bullet config " + expect.ammo.id + " flight/default values changed"); return;
            }
        }
        for (BulletConfig config : Guns3Registration.ALL_BULLETS) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("9mm bullet config " + config.id + " is not registered"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns3TriggerPullConsumesOneRoundAndSpawnsProjectile(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        for (ConfigExpect expect : CONFIGS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            GunConfig config = gun.getConfig(stack, expect.index);
            Receiver receiver = config.getReceivers(stack)[0];
            MagazineStandard magazine = (MagazineStandard) receiver.getMagazine(stack);
            magazine.setType(stack, Guns3Registration.P9_FMJ);
            magazine.setAmount(stack, expect.magCapacity);
            ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(),
                    expect.index);
            String label = expect.item.get().getDescriptionId() + "[" + expect.index + "]";

            if (gun.fireConfigured(stack, ctx, 0) != 1) {
                helper.fail(label + " did not fire exactly one projectile"); return;
            }
            if (magazine.getAmount(stack, player.getInventory()) != expect.magCapacity - 1) {
                helper.fail(label + " did not consume exactly one round: "
                        + magazine.getAmount(stack, player.getInventory())); return;
            }
            if (magazine.getType(stack, player.getInventory()) != Guns3Registration.P9_FMJ) {
                helper.fail(label + " changed the loaded ammo type"); return;
            }
            List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                    player.getBoundingBox().inflate(8.0D));
            if (bullets.size() != 1) {
                helper.fail(label + " spawned " + bullets.size() + " entities instead of 1"); return;
            }
            BulletMK4Entity bullet = bullets.get(0);
            if (bullet.getBulletConfig() != Guns3Registration.P9_FMJ) {
                helper.fail(label + " spawned a bullet with the wrong config"); return;
            }
            double speed = bullet.getDeltaMovement().length();
            float spread = gun.computeSpread(stack, config, receiver, Guns3Registration.P9_FMJ, expect.index);
            if (Math.abs(speed - 10D) > 10.0D * (spread * 4.0D + 0.05D)) {
                helper.fail(label + " bullet speed is not the original 10: " + speed); return;
            }
            bullet.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns3AutoRefiresAndSemiDoesNot(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);

        /* auto guns: a held trigger refires after the original delay */
        refireOnHold(helper, player, Guns3Registration.GUN_GREASEGUN.get(), 0, Guns3Registration.P9_SP, 4, true);
        refireOnHold(helper, player, Guns3Registration.GUN_UZI.get(), 0, Guns3Registration.P9_SP, 2, true);
        refireOnHold(helper, player, Guns3Registration.GUN_UZI_AKIMBO.get(), 1, Guns3Registration.P9_SP, 2, true);
        /* the long pistol is semi automatic and must not refire */
        refireOnHold(helper, player, Guns3Registration.GUN_LAG.get(), 0, Guns3Registration.P9_JHP, 4, false);
        helper.succeed();
    }

    private static void refireOnHold(GameTestHelper helper, Player player, Item gunItem, int index,
            BulletConfig bullet, int delay, boolean expected) {
        ItemStack stack = new ItemStack(gunItem);
        ItemGunStandard gun = (ItemGunStandard) gunItem;
        GunConfig config = gun.getConfig(stack, index);
        Receiver receiver = config.getReceivers(stack)[0];
        MagazineStandard magazine = (MagazineStandard) receiver.getMagazine(stack);
        magazine.setType(stack, bullet);
        magazine.setAmount(stack, 10);
        ItemGunBase.setState(stack, index, GunState.COOLDOWN);
        ItemGunBase.setTimer(stack, index, 1);
        ItemGunBase.setPrimary(stack, index, true);

        gun.tickGunState(stack, helper.getLevel(), player, true, index);

        int amount = magazine.getAmount(stack, player.getInventory());
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D));
        for (BulletMK4Entity entity : bullets) entity.discard();
        if (expected) {
            if (amount != 9 || ItemGunBase.getState(stack, index) != GunState.COOLDOWN
                    || ItemGunBase.getTimer(stack, index) != delay || bullets.size() != 1) {
                helper.fail(gunItem.getDescriptionId() + " did not refire on hold with the original delay " + delay
                        + " (ammo " + amount + ", state " + ItemGunBase.getState(stack, index)
                        + ", timer " + ItemGunBase.getTimer(stack, index) + ", bullets " + bullets.size() + ")"); return;
            }
        } else {
            if (amount != 10 || ItemGunBase.getState(stack, index) != GunState.IDLE || !bullets.isEmpty()) {
                helper.fail(gunItem.getDescriptionId() + " refired although it is semi automatic"); return;
            }
        }
    }

    @GameTest(template = "empty")
    public static void guns3UsePathHonoursOriginalDelays(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);

        useOnce(helper, player, Guns3Registration.GUN_GREASEGUN.get(), Guns3Registration.P9_SP, 4);
        useOnce(helper, player, Guns3Registration.GUN_LAG.get(), Guns3Registration.P9_JHP, 4);
        useOnce(helper, player, Guns3Registration.GUN_UZI.get(), Guns3Registration.P9_SP, 2);
        useOnce(helper, player, Guns3Registration.GUN_UZI_AKIMBO.get(), Guns3Registration.P9_FMJ, 2);
        helper.succeed();
    }

    private static void useOnce(GameTestHelper helper, Player player, Item gunItem, BulletConfig bullet, int delay) {
        ItemStack stack = new ItemStack(gunItem);
        ItemGunStandard gun = (ItemGunStandard) gunItem;
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        magazine.setType(stack, bullet);
        magazine.setAmount(stack, 5);
        ItemGunBase.setState(stack, 0, GunState.IDLE);
        ItemGunBase.setTimer(stack, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (magazine.getAmount(stack, player.getInventory()) != 4) {
            helper.fail(gunItem.getDescriptionId() + " use() did not consume one round"); return;
        }
        if (ItemGunBase.getState(stack, 0) != GunState.COOLDOWN
                || ItemGunBase.getTimer(stack, 0) != delay) {
            helper.fail(gunItem.getDescriptionId() + " use() did not enter the original " + delay
                    + " tick cooldown"); return;
        }
        if (helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D)).size() != 1) {
            helper.fail(gunItem.getDescriptionId() + " use() did not spawn one bullet"); return;
        }
        for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D))) entity.discard();
    }

    @GameTest(template = "empty")
    public static void guns3EmptyMagazineDoesNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);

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

        /* the right-click path runs the original dry-fire branch and its dry delay */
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
    public static void guns3NbtRoundTrip(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(Guns3Registration.GUN_UZI_AKIMBO.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard left = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0].getMagazine(stack);
        MagazineStandard right = (MagazineStandard) gun.getConfig(stack, 1).getReceivers(stack)[0].getMagazine(stack);

        ItemGunBase.setState(stack, 1, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 1, 9);
        ItemGunBase.setWear(stack, 1, 21.5F);
        ItemGunBase.setMode(stack, 1, 1);
        ItemGunBase.setPrimary(stack, 1, true);
        ItemGunBase.setLastAnim(stack, 1, ItemGunBase.GunAnimation.RELOAD);
        left.setType(stack, Guns3Registration.P9_FMJ);
        left.setAmount(stack, 7);
        right.setType(stack, Guns3Registration.P9_AP);
        right.setAmount(stack, 11);

        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        ItemGunStandard loadedGun = (ItemGunStandard) loaded.getItem();
        MagazineStandard loadedLeft = (MagazineStandard) loadedGun.getConfig(loaded, 0).getReceivers(loaded)[0]
                .getMagazine(loaded);
        MagazineStandard loadedRight = (MagazineStandard) loadedGun.getConfig(loaded, 1).getReceivers(loaded)[0]
                .getMagazine(loaded);
        if (ItemGunBase.getState(loaded, 1) != GunState.RELOADING
                || ItemGunBase.getTimer(loaded, 1) != 9
                || Math.abs(ItemGunBase.getWear(loaded, 1) - 21.5F) > EPSILON
                || ItemGunBase.getMode(loaded, 1) != 1
                || !ItemGunBase.getPrimary(loaded, 1)
                || ItemGunBase.getLastAnim(loaded, 1) != ItemGunBase.GunAnimation.RELOAD
                || loadedLeft.getAmount(loaded, player.getInventory()) != 7
                || loadedLeft.getType(loaded, player.getInventory()) != Guns3Registration.P9_FMJ
                || loadedRight.getAmount(loaded, player.getInventory()) != 11
                || loadedRight.getType(loaded, player.getInventory()) != Guns3Registration.P9_AP) {
            helper.fail("Gun and magazine NBT did not survive a save/load round-trip"); return;
        }

        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player, Guns3Registration.P9_AP, 12F, 0F,
                0D, 0D, 0D);
        bullet.setPos(0D, 64D, 0D);
        CompoundTag bulletTag = new CompoundTag();
        bullet.saveWithoutId(bulletTag);
        BulletMK4Entity loadedBullet = new BulletMK4Entity(Guns2Registration.BULLET_MK4.get(), helper.getLevel());
        loadedBullet.load(bulletTag);
        if (Math.abs(loadedBullet.getDamage() - 12F) > EPSILON
                || loadedBullet.getBulletConfig() != Guns3Registration.P9_AP) {
            helper.fail("Bullet NBT did not survive a save/load round-trip"); return;
        }
        bullet.discard();
        loadedBullet.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns3BulletHitsTargetForDamage(GameTestHelper helper) {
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

        /* uzi base damage 3 x JHP damageMult 1.5 = 4.5 */
        BulletMK4Entity bullet = new BulletMK4Entity(level, player, Guns3Registration.P9_JHP, 4.5F, 0F,
                0D, 0D, 0D);
        bullet.setPos(base.getX() + 3.5D, base.getY() + 0.7D, base.getZ() + 0.5D);
        bullet.setDeltaMovement(new Vec3(0.5D, 0D, 0D));
        level.addFreshEntity(bullet);
        for (int i = 0; i < 10 && !bullet.isRemoved(); i++) bullet.tick();

        if (!bullet.isRemoved()) {
            helper.fail("The 9mm bullet did not expire on impact"); return;
        }
        if (Math.abs(cow.getHealth() - 995.5F) > EPSILON) {
            helper.fail("The 9mm bullet dealt " + (1000.0F - cow.getHealth()) + " damage instead of 4.5"); return;
        }
        cow.discard();
        helper.succeed();
    }
}
