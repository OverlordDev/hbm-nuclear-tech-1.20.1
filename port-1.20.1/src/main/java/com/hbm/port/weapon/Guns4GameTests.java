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
 * Game tests for the 5.56mm slice: registration, the exact original config table of
 * {@code XFactory556mm}, the four plain and four incendiary rounds, single-round trigger pulls,
 * the original auto delay, single-round reload timings, empty magazines, NBT round-trips and a real
 * projectile impact. Everything is driven directly through the item, magazine and entity objects,
 * without the keybind or animation layers.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns4GameTests {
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
            float threshold, float armorPiercing, ImpactEffect impact) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_g3", Guns4Registration.GUN_G3, WeaponQuality.A_SIDE, 1,
                    Guns4Registration.R556_SP, 30),
            new GunExpect("gun_g3_zebra", Guns4Registration.GUN_G3_ZEBRA, WeaponQuality.B_SIDE, 1,
                    Guns4Registration.R556_JHP, 30),
            new GunExpect("gun_stg77", Guns4Registration.GUN_STG77, WeaponQuality.A_SIDE, 1,
                    Guns4Registration.R556_FMJ, 30)};

    private static final ConfigExpect[] CONFIGS = {
            new ConfigExpect(Guns4Registration.GUN_G3, 0, 3_000F, 10, 33, 5F, 2, 15, true, 0F,
                    50, 50, 0, 47, 30, 0, 0.025F, "hbm:weapon.fire.assault", 1F,
                    1D, -0.15625D, -0.25D, Guns4Registration.R556_SP),
            new ConfigExpect(Guns4Registration.GUN_G3_ZEBRA, 0, 6_000F, 10, 33, 7.5F, 2, 15, true, 0F,
                    50, 50, 0, 47, 30, 0, 0.01F, "hbm:weapon.fire.silenced", 1F,
                    1D, -0.15625D, -0.25D, Guns4Registration.R556_INC_SP),
            new ConfigExpect(Guns4Registration.GUN_STG77, 0, 3_000F, 10, 125, 10F, 2, 15, true, 0F,
                    46, 46, 0, 0, 30, 0, 0.025F, "hbm:weapon.fire.assault", 1F,
                    1D, -0.15625D, -0.25D, Guns4Registration.R556_SP)};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns4Registration.R556_SP, EnumAmmo.R556_SP, 1F, 1F, false, true, 1.25F,
                    5F, 2, 0F, 0F, ImpactEffect.NONE),
            new BulletExpect(Guns4Registration.R556_FMJ, EnumAmmo.R556_FMJ, 0.8F, 1F, false, true, 1.25F,
                    5F, 2, 4F, 0.1F, ImpactEffect.NONE),
            new BulletExpect(Guns4Registration.R556_JHP, EnumAmmo.R556_JHP, 1.5F, 1F, false, true, 1.5F,
                    5F, 2, 0F, -0.25F, ImpactEffect.NONE),
            new BulletExpect(Guns4Registration.R556_AP, EnumAmmo.R556_AP, 1.25F, 1F, true, false, 1.25F,
                    5F, 2, 10F, 0.15F, ImpactEffect.NONE),
            new BulletExpect(Guns4Registration.R556_INC_SP, EnumAmmo.R556_SP, 1F, 1F, false, true, 1.25F,
                    5F, 2, 0F, 0F, ImpactEffect.PHOSPHORUS),
            new BulletExpect(Guns4Registration.R556_INC_FMJ, EnumAmmo.R556_FMJ, 0.8F, 1F, false, true, 1.25F,
                    5F, 2, 4F, 0.1F, ImpactEffect.PHOSPHORUS),
            new BulletExpect(Guns4Registration.R556_INC_JHP, EnumAmmo.R556_JHP, 1.5F, 1F, false, true, 1.5F,
                    5F, 2, 0F, -0.25F, ImpactEffect.PHOSPHORUS),
            new BulletExpect(Guns4Registration.R556_INC_AP, EnumAmmo.R556_AP, 1.25F, 1F, true, false, 1.25F,
                    5F, 2, 10F, 0.15F, ImpactEffect.PHOSPHORUS)};

    @GameTest(template = "empty")
    public static void guns4ItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 26 black-powder plus 4 nine-millimetre plus 4 five-five-six"
                    + " plus 6 seven-six-two plus 3 capacitor plus 6 rocket plus 13 turret, catapult and Folly"
                    + " ammo types, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns4Registration.creativeItems().size() != 7) {
            helper.fail("Expected 3 guns and 4 ammo items, got " + Guns4Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : new EnumAmmo[] {EnumAmmo.R556_SP, EnumAmmo.R556_FMJ, EnumAmmo.R556_JHP,
                EnumAmmo.R556_AP}) {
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
    public static void guns4GunConfigsMatchOriginal(GameTestHelper helper) {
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
            List<BulletConfig> accepted = expect.item == Guns4Registration.GUN_G3_ZEBRA
                    ? List.of(Guns4Registration.R556_INC_SP, Guns4Registration.R556_INC_FMJ,
                            Guns4Registration.R556_INC_JHP, Guns4Registration.R556_INC_AP)
                    : List.of(Guns4Registration.R556_SP, Guns4Registration.R556_FMJ,
                            Guns4Registration.R556_JHP, Guns4Registration.R556_AP);
            if (magazine.acceptedBullets.size() != 4 || !magazine.acceptedBullets.containsAll(accepted)) {
                helper.fail(label + " does not accept its four original 5.56mm rounds"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns4BulletConfigsMatchOriginal(GameTestHelper helper) {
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
                helper.fail("5.56mm bullet config " + expect.ammo.id + " changed"); return;
            }
            if (config.velocity != 10F || config.expires != 30 || config.gravity != 0D
                    || !config.impactsEntities || config.isSpectral || config.selfDamageDelay != 2
                    || config.knockbackMult != 0.1F || config.getAmmoItem() != expect.ammo.asItem()) {
                helper.fail("5.56mm bullet config " + expect.ammo.id + " flight/default values changed"); return;
            }
        }
        for (BulletConfig config : Guns4Registration.ALL_BULLETS) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("5.56mm bullet config " + config.id + " is not registered"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns4TriggerPullConsumesOneRoundAndSpawnsProjectile(GameTestHelper helper) {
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
            magazine.setType(stack, expect.firstAmmo);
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
            if (Math.abs(speed - 10D) > 10.0D * (spread * 4.0D + 0.05D)) {
                helper.fail(label + " bullet speed is not the original 10: " + speed); return;
            }
            bullet.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns4AutoRefiresAndReleasedTriggerDoesNot(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);

        /* all three 5.56mm guns are automatic: a held trigger refires after the original 2 ticks */
        refireOnHold(helper, player, Guns4Registration.GUN_G3.get(), Guns4Registration.R556_SP, true);
        refireOnHold(helper, player, Guns4Registration.GUN_G3_ZEBRA.get(), Guns4Registration.R556_INC_JHP, true);
        refireOnHold(helper, player, Guns4Registration.GUN_STG77.get(), Guns4Registration.R556_FMJ, true);
        /* releasing the trigger ends the burst, so one press is one round */
        refireOnHold(helper, player, Guns4Registration.GUN_G3.get(), Guns4Registration.R556_SP, false);
        helper.succeed();
    }

    private static void refireOnHold(GameTestHelper helper, Player player, Item gunItem, BulletConfig bullet,
            boolean held) {
        ItemStack stack = new ItemStack(gunItem);
        ItemGunStandard gun = (ItemGunStandard) gunItem;
        GunConfig config = gun.getConfig(stack, 0);
        Receiver receiver = config.getReceivers(stack)[0];
        MagazineStandard magazine = (MagazineStandard) receiver.getMagazine(stack);
        magazine.setType(stack, bullet);
        magazine.setAmount(stack, 10);
        ItemGunBase.setState(stack, 0, GunState.COOLDOWN);
        ItemGunBase.setTimer(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, held);

        gun.tickGunState(stack, helper.getLevel(), player, true, 0);

        int amount = magazine.getAmount(stack, player.getInventory());
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D));
        for (BulletMK4Entity entity : bullets) entity.discard();
        if (held) {
            if (amount != 9 || ItemGunBase.getState(stack, 0) != GunState.COOLDOWN
                    || ItemGunBase.getTimer(stack, 0) != 2 || bullets.size() != 1) {
                helper.fail(gunItem.getDescriptionId() + " did not refire on hold with the original 2 tick delay"
                        + " (ammo " + amount + ", state " + ItemGunBase.getState(stack, 0)
                        + ", timer " + ItemGunBase.getTimer(stack, 0) + ", bullets " + bullets.size() + ")"); return;
            }
        } else {
            if (amount != 10 || ItemGunBase.getState(stack, 0) != GunState.IDLE || !bullets.isEmpty()) {
                helper.fail(gunItem.getDescriptionId() + " refired although the trigger was released"); return;
            }
        }
    }

    @GameTest(template = "empty")
    public static void guns4UsePathHonoursOriginalDelays(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);

        useOnce(helper, player, Guns4Registration.GUN_G3.get(), Guns4Registration.R556_SP);
        useOnce(helper, player, Guns4Registration.GUN_G3_ZEBRA.get(), Guns4Registration.R556_INC_FMJ);
        useOnce(helper, player, Guns4Registration.GUN_STG77.get(), Guns4Registration.R556_FMJ);
        helper.succeed();
    }

    private static void useOnce(GameTestHelper helper, Player player, Item gunItem, BulletConfig bullet) {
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
                || ItemGunBase.getTimer(stack, 0) != 2) {
            helper.fail(gunItem.getDescriptionId() + " use() did not enter the original 2 tick cooldown"); return;
        }
        if (helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D)).size() != 1) {
            helper.fail(gunItem.getDescriptionId() + " use() did not spawn one bullet"); return;
        }
        for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D))) entity.discard();
    }

    @GameTest(template = "empty")
    public static void guns4EmptyMagazineDoesNotFire(GameTestHelper helper) {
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

        /* the right-click path runs the original dry-fire branch and its 15 tick dry delay */
        for (ConfigExpect expect : CONFIGS) {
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
    public static void guns4NbtRoundTrip(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(Guns4Registration.GUN_G3_ZEBRA.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);

        ItemGunBase.setState(stack, 0, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 9);
        ItemGunBase.setWear(stack, 0, 412.5F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        magazine.setType(stack, Guns4Registration.R556_INC_JHP);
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
                || loadedMagazine.getType(loaded, player.getInventory()) != Guns4Registration.R556_INC_JHP) {
            helper.fail("Gun and magazine NBT did not survive a save/load round-trip"); return;
        }

        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player, Guns4Registration.R556_AP, 12F, 0F,
                0D, 0D, 0D);
        bullet.setPos(0D, 64D, 0D);
        CompoundTag bulletTag = new CompoundTag();
        bullet.saveWithoutId(bulletTag);
        BulletMK4Entity loadedBullet = new BulletMK4Entity(Guns2Registration.BULLET_MK4.get(), helper.getLevel());
        loadedBullet.load(bulletTag);
        if (Math.abs(loadedBullet.getDamage() - 12F) > EPSILON
                || loadedBullet.getBulletConfig() != Guns4Registration.R556_AP) {
            helper.fail("Bullet NBT did not survive a save/load round-trip"); return;
        }
        bullet.discard();
        loadedBullet.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns4BulletHitsTargetForDamage(GameTestHelper helper) {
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

        /* g3 base damage 5 x JHP damageMult 1.5 = 7.5 */
        BulletMK4Entity bullet = new BulletMK4Entity(level, player, Guns4Registration.R556_JHP, 7.5F, 0F,
                0D, 0D, 0D);
        bullet.setPos(base.getX() + 3.5D, base.getY() + 0.7D, base.getZ() + 0.5D);
        bullet.setDeltaMovement(new Vec3(0.5D, 0D, 0D));
        level.addFreshEntity(bullet);
        for (int i = 0; i < 10 && !bullet.isRemoved(); i++) bullet.tick();

        if (!bullet.isRemoved()) {
            helper.fail("The 5.56mm bullet did not expire on impact"); return;
        }
        if (Math.abs(cow.getHealth() - 992.5F) > EPSILON) {
            helper.fail("The 5.56mm bullet dealt " + (1000.0F - cow.getHealth()) + " damage instead of 7.5"); return;
        }
        cow.discard();
        helper.succeed();
    }
}
