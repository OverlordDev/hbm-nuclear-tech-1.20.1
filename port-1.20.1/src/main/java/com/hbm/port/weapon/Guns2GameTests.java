package com.hbm.port.weapon;

import java.util.List;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.GunState;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the black-powder slice: registration, the exact original config table, one-round
 * trigger pulls with multiple pellets, empty magazines, reload semantics, NBT round-trips and the
 * ported ammo recipe. Everything is driven directly through the item, magazine and entity objects.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns2GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private record GunExpect(String id, RegistryObject<Item> item, float dura, int draw, int inspect,
            float damage, int delay, int reloadBegin, int reloadCycle, int reloadEnd, int jam,
            int magCapacity, int magIndex, boolean incremental, float hipfire, float ammoSpread,
            String sound, float pitch, double offForward, double offHeight, double offSide,
            BulletConfig firstAmmo, BulletConfig defaultAmmo, int defaultAmount, int configCount) { }

    private record BulletExpect(BulletConfig config, float damageMult, float spread, float wear,
            int projectilesMin, int projectilesMax, boolean penetrates, boolean falloff, float headshot,
            float ricochetAngle, int ricochetCount, float threshold, float armorPiercing, boolean blackPowder,
            ImpactEffect impact) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_pepperbox", Guns2Registration.GUN_PEPPERBOX, 300F, 4, 23, 5F, 27, 67, 67, 0, 58,
                    6, 0, false, 0.025F, 1F, "hbm:weapon.fire.blackPowder", 1F, 0.75D, -0.0625D, -0.1875D,
                    Guns2Registration.STONE, Guns2Registration.STONE, 12, 1),
            new GunExpect("gun_light_revolver", Guns2Registration.GUN_LIGHT_REVOLVER, 300F, 4, 23, 7.5F, 11, 55, 55, 0, 45,
                    6, 0, false, 0.025F, 1F, "hbm:weapon.fire.pistol", 1F, 0.75D, -0.0625D, -0.3125D,
                    Guns2Registration.M357_BP, Guns2Registration.M357_SP, 12, 1),
            new GunExpect("gun_light_revolver_atlas", Guns2Registration.GUN_LIGHT_REVOLVER_ATLAS, 300F, 4, 23, 12.5F, 11, 55, 55, 0, 45,
                    6, 0, false, 0.025F, 1F, "hbm:weapon.fire.pistol", 1F, 0.75D, -0.0625D, -0.3125D,
                    Guns2Registration.M357_BP, Guns2Registration.M357_JHP, 12, 1),
            new GunExpect("gun_light_revolver_dani", Guns2Registration.GUN_LIGHT_REVOLVER_DANI, 30_000F, 20, 23, 15F, 11, 55, 55, 0, 45,
                    6, 0, false, 0F, 1F, "hbm:weapon.fire.pistol", 1.1F, 0.75D, -0.0625D, 0.3125D,
                    Guns2Registration.M357_BP, Guns2Registration.M357_EXPRESS, 24, 2),
            new GunExpect("gun_heavy_revolver", Guns2Registration.GUN_HEAVY_REVOLVER, 600F, 10, 23, 15F, 14, 46, 46, 0, 23,
                    6, 0, false, 0.025F, 1F, "hbm:weapon.44Shoot", 1F, 0.75D, -0.0625D, -0.3125D,
                    Guns2Registration.M44_BP, Guns2Registration.M44_SP, 12, 1),
            new GunExpect("gun_heavy_revolver_lilmac", Guns2Registration.GUN_HEAVY_REVOLVER_LILMAC, 31_000F, 10, 23, 30F, 14, 46, 46, 0, 23,
                    6, 0, false, 0.025F, 1F, "hbm:weapon.44Shoot", 1F, 0.75D, -0.0625D, -0.3125D,
                    Guns2Registration.M44_BP, Guns2Registration.M44_JHP, 12, 1),
            new GunExpect("gun_heavy_revolver_protege", Guns2Registration.GUN_HEAVY_REVOLVER_PROTEGE, 31_000F, 10, 23, 30F, 14, 46, 46, 0, 23,
                    6, 0, false, 0.025F, 1F, "hbm:weapon.44Shoot", 0.8F, 0.75D, -0.0625D, -0.3125D,
                    Guns2Registration.M44_BP, Guns2Registration.M44_JHP, 12, 1),
            new GunExpect("gun_henry", Guns2Registration.GUN_HENRY, 300F, 15, 23, 10F, 20, 25, 11, 14, 45,
                    14, 0, true, 0.025F, 1F, "hbm:weapon.fire.rifle", 1F, 0.75D, -0.0625D, -0.1875D,
                    Guns2Registration.M44_BP, Guns2Registration.M44_SP, 14, 1),
            new GunExpect("gun_henry_lincoln", Guns2Registration.GUN_HENRY_LINCOLN, 300F, 15, 23, 20F, 20, 25, 11, 14, 45,
                    14, 0, true, 0F, 1F, "hbm:weapon.fire.rifle", 1.25F, 0.75D, -0.0625D, -0.1875D,
                    Guns2Registration.M44_BP, Guns2Registration.M44_JHP, 14, 1),
            new GunExpect("gun_maresleg", Guns2Registration.GUN_MARESLEG, 600F, 10, 39, 16F, 20, 22, 10, 13, 24,
                    6, 0, true, 0.025F, 1F, "hbm:weapon.fire.shotgun", 1F, 0.75D, -0.0625D, -0.1875D,
                    Guns2Registration.G12_BP, Guns2Registration.G12, 12, 1),
            new GunExpect("gun_maresleg_akimbo", Guns2Registration.GUN_MARESLEG_AKIMBO, 600F, 5, 39, 16F, 20, 22, 10, 13, 24,
                    6, 0, true, 0F, 1.35F, "hbm:weapon.fire.shotgun", 1F, 0.75D, -0.0625D, 0.1875D,
                    Guns2Registration.G12_BP, Guns2Registration.G12, 24, 2),
            new GunExpect("gun_maresleg_broken", Guns2Registration.GUN_MARESLEG_BROKEN, 0F, 5, 39, 48F, 20, 22, 10, 13, 24,
                    6, 0, true, 0.025F, 1.15F, "hbm:weapon.fire.shotgun", 1F, 0.75D, -0.0625D, -0.1875D,
                    Guns2Registration.G12_BP, Guns2Registration.G12_MAGNUM, 24, 1)};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns2Registration.STONE, 1F, 0.025F, 1F, 1, 1, false, true, 1F, 15F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.FLINT, 1.5F, 0.01F, 1F, 1, 1, true, true, 1F, 5F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.IRON, 1.5F, 0F, 1F, 1, 1, true, false, 1F, 90F, 5, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.SHOT, 1F / 6F, 0.1F, 1F, 6, 6, false, true, 1F, 45F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M357_BP, 0.75F, 0F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M357_SP, 1F, 0F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 0F, 0F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M357_FMJ, 0.8F, 0F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 2F, 0.1F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M357_JHP, 1.5F, 0F, 1F, 1, 1, false, true, 1.5F, 5F, 2, 0F, -0.25F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M357_AP, 1.25F, 0F, 1F, 1, 1, true, false, 1.25F, 5F, 2, 5F, 0.15F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M357_EXPRESS, 1.5F, 0F, 1.5F, 1, 1, true, true, 1.25F, 5F, 2, 2F, 0.1F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M44_BP, 0.75F, 0F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M44_SP, 1F, 0F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 0F, 0F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M44_FMJ, 0.8F, 0F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 3F, 0.1F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M44_JHP, 1.5F, 0F, 1F, 1, 1, false, true, 1.5F, 5F, 2, 0F, -0.25F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M44_AP, 1.25F, 0F, 1F, 1, 1, true, false, 1.25F, 5F, 2, 7.5F, 0.15F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.M44_EXPRESS, 1.5F, 0F, 1.5F, 1, 1, true, true, 1.25F, 5F, 2, 3F, 0.1F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_BP, 0.75F / 8F, 0.035F, 1F, 8, 8, false, true, 1.25F, 15F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_BP_MAGNUM, 0.75F / 4F, 0.035F, 1F, 4, 4, false, true, 1.25F, 25F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_BP_SLUG, 0.75F, 0.01F, 1F, 1, 1, false, true, 1.25F, 5F, 2, 0F, 0F, true, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12, 1F / 8F, 0.035F, 1F, 8, 8, false, true, 1.25F, 15F, 2, 2F, 0F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_SLUG, 1F, 0F, 1F, 1, 1, false, true, 1.5F, 25F, 2, 4F, 0.15F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_FLECHETTE, 1F / 8F, 0.025F, 1F, 8, 8, false, true, 1.25F, 5F, 2, 5F, 0.2F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_MAGNUM, 2F / 4F, 0.015F, 1F, 4, 4, false, true, 1.25F, 15F, 2, 4F, 0F, false, ImpactEffect.NONE),
            new BulletExpect(Guns2Registration.G12_EXPLOSIVE, 2.5F, 0F, 1F, 1, 1, false, true, 1.25F, 15F, 2, 0F, 0F, false, ImpactEffect.EXPLODE),
            new BulletExpect(Guns2Registration.G12_PHOSPHORUS, 1F / 8F, 0.015F, 1F, 8, 8, false, true, 1.25F, 15F, 2, 0F, 0F, false, ImpactEffect.PHOSPHORUS),
            new BulletExpect(Guns2Registration.G12_ANTHRAX, 0.5F / 8F, 0.015F, 1F, 8, 8, false, true, 1.25F, 15F, 2, 0F, 0F, false, ImpactEffect.ANTHRAX)};

    @GameTest(template = "empty")
    public static void guns2ItemsAndEntityRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected the original 26 black-powder plus 4 nine-millimetre plus 4 five-five-six"
                    + " plus 6 seven-six-two plus 3 capacitor plus 6 rocket plus 13 turret, catapult and Folly"
                    + " ammo types, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns2Registration.creativeItems().size() != 38) {
            helper.fail("Expected 12 guns and 26 ammo items, got " + Guns2Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : EnumAmmo.values()) {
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
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_bullet_mk4"))
                != Guns2Registration.BULLET_MK4.get()) {
            helper.fail("The MK4 bullet entity is not registered under its original id"); return;
        }
        if (Guns2Registration.BULLET_MK4.get().getCategory() != MobCategory.MISC
                || Guns2Registration.BULLET_MK4.get().getDimensions().width != 0.5F) {
            helper.fail("The MK4 bullet entity lost its 0.5 hitbox"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2GunConfigsMatchOriginal(GameTestHelper helper) {
        for (GunExpect expect : GUNS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunStandard gun = (ItemGunStandard) stack.getItem();
            if (gun.getConfigCount() != expect.configCount) {
                helper.fail(expect.id + " has " + gun.getConfigCount() + " configs instead of " + expect.configCount); return;
            }
            GunConfig config = gun.getConfig(stack, 0);
            if (Math.abs(config.getDurability(stack) - expect.dura) > EPSILON
                    || config.getDrawDuration(stack) != expect.draw
                    || config.getInspectDuration(stack) != expect.inspect) {
                helper.fail(expect.id + " gun-level values changed"); return;
            }
            if (gun.defaultAmmo != expect.defaultAmmo || gun.defaultAmmoAmount != expect.defaultAmount) {
                helper.fail(expect.id + " default ammo changed"); return;
            }
            Receiver receiver = config.getReceivers(stack)[0];
            if (Math.abs(receiver.getBaseDamage(stack) - expect.damage) > EPSILON
                    || receiver.getDelayAfterFire(stack) != expect.delay
                    || receiver.getDelayAfterDryFire(stack) != expect.delay
                    || receiver.getReloadBeginDuration(stack) != expect.reloadBegin
                    || receiver.getReloadCycleDuration(stack) != expect.reloadCycle
                    || receiver.getReloadEndDuration(stack) != expect.reloadEnd
                    || receiver.getJamDuration(stack) != expect.jam) {
                helper.fail(expect.id + " receiver timings changed"); return;
            }
            if (Math.abs(receiver.getInnateSpread(stack)) > EPSILON
                    || Math.abs(receiver.getHipfireSpread(stack) - expect.hipfire) > EPSILON
                    || Math.abs(receiver.getAmmoSpread(stack) - expect.ammoSpread) > EPSILON
                    || Math.abs(receiver.getDurabilitySpread(stack) - 0.125F) > EPSILON) {
                helper.fail(expect.id + " spread values changed"); return;
            }
            if (!expect.sound.equals(receiver.getFireSound(stack))
                    || Math.abs(receiver.getFireVolume(stack) - 1F) > EPSILON
                    || Math.abs(receiver.getFirePitch(stack) - expect.pitch) > EPSILON) {
                helper.fail(expect.id + " fire sound changed"); return;
            }
            if (Math.abs(receiver.getOffsetForward(stack) - expect.offForward) > POS_EPSILON
                    || Math.abs(receiver.getOffsetHeight(stack) - expect.offHeight) > POS_EPSILON
                    || Math.abs(receiver.getOffsetSide(stack) - expect.offSide) > POS_EPSILON) {
                helper.fail(expect.id + " muzzle offset changed"); return;
            }
            if (!(receiver.getMagazine(stack) instanceof MagazineStandard magazine)
                    || magazine.capacity != expect.magCapacity
                    || magazine.index != expect.magIndex
                    || magazine.incremental != expect.incremental) {
                helper.fail(expect.id + " magazine semantics changed"); return;
            }
            if (magazine.getCapacity(stack) != expect.magCapacity
                    || magazine.getAmount(stack, null) != 0
                    || magazine.getType(stack, null) != expect.firstAmmo) {
                helper.fail(expect.id + " empty magazine defaults changed"); return;
            }
            if (receiver.getSplitProjectiles(stack) != 1F || receiver.getRoundsPerCycle(stack) != 1
                    || receiver.getRefireOnHold(stack) || receiver.getRefireAfterDry(stack)
                    || !receiver.getDoesDryFire(stack)) {
                helper.fail(expect.id + " receiver flags changed"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2BulletConfigsMatchOriginal(GameTestHelper helper) {
        for (BulletExpect expect : BULLETS) {
            BulletConfig config = expect.config;
            if (Math.abs(config.damageMult - expect.damageMult) > EPSILON
                    || Math.abs(config.spread - expect.spread) > EPSILON
                    || Math.abs(config.wear - expect.wear) > EPSILON
                    || config.projectilesMin != expect.projectilesMin
                    || config.projectilesMax != expect.projectilesMax
                    || config.doesPenetrate != expect.penetrates
                    || config.damageFalloffByPen != expect.falloff
                    || Math.abs(config.headshotMult - expect.headshot) > EPSILON
                    || Math.abs(config.ricochetAngle - expect.ricochetAngle) > EPSILON
                    || config.maxRicochetCount != expect.ricochetCount
                    || Math.abs(config.armorThresholdNegation - expect.threshold) > EPSILON
                    || Math.abs(config.armorPiercingPercent - expect.armorPiercing) > EPSILON
                    || config.blackPowder != expect.blackPowder
                    || config.impactEffect != expect.impact) {
                helper.fail("Bullet config " + config.id + " changed"); return;
            }
            if (config.velocity != 10F || config.expires != 30 || config.gravity != 0D
                    || !config.impactsEntities || config.isSpectral || config.selfDamageDelay != 2
                    || config.knockbackMult != 0.1F || config.getAmmoItem() == null) {
                helper.fail("Bullet config " + config.id + " flight/default values changed"); return;
            }
        }
        if (BulletConfig.CONFIGS.size() < BULLETS.length + 1) {
            helper.fail("Expected the B92 config plus 26 black-powder configs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2TriggerPullConsumesOneRoundAndSpawnsPellets(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);
        for (int x = -5; x <= 5; x++)
            for (int y = 0; y <= 4; y++)
                for (int z = -5; z <= 5; z++)
                    helper.getLevel().setBlockAndUpdate(new BlockPos(base.getX() + x, base.getY() + y, base.getZ() + z), Blocks.AIR.defaultBlockState());

        fireOnce(helper, player, Guns2Registration.GUN_PEPPERBOX.get(), 0, Guns2Registration.STONE, 6, 1);
        fireOnce(helper, player, Guns2Registration.GUN_PEPPERBOX.get(), 0, Guns2Registration.SHOT, 6, 6);
        fireOnce(helper, player, Guns2Registration.GUN_MARESLEG.get(), 0, Guns2Registration.G12_BP, 6, 8);
        fireOnce(helper, player, Guns2Registration.GUN_MARESLEG.get(), 0, Guns2Registration.G12_MAGNUM, 6, 4);
        fireOnce(helper, player, Guns2Registration.GUN_MARESLEG.get(), 0, Guns2Registration.G12, 6, 8);
        fireOnce(helper, player, Guns2Registration.GUN_HENRY.get(), 0, Guns2Registration.M44_SP, 14, 1);
        helper.succeed();
    }

    private static void fireOnce(GameTestHelper helper, Player player, Item gunItem, int configIndex,
            BulletConfig bullet, int capacity, int expectedPellets) {
        ItemStack stack = new ItemStack(gunItem);
        ItemGunStandard gun = (ItemGunStandard) gunItem;
        GunConfig config = gun.getConfig(stack, configIndex);
        Receiver receiver = config.getReceivers(stack)[0];
        MagazineStandard magazine = (MagazineStandard) receiver.getMagazine(stack);
        magazine.setType(stack, bullet);
        magazine.setAmount(stack, capacity);
        ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), configIndex);

        int fired = gun.fireConfigured(stack, ctx, 0);
        if (fired != expectedPellets) {
            helper.fail(gunItem.getDescriptionId() + " fired " + fired + " projectiles instead of " + expectedPellets); return;
        }
        if (magazine.getAmount(stack, player.getInventory()) != capacity - 1) {
            helper.fail(gunItem.getDescriptionId() + " did not consume exactly one round: "
                    + magazine.getAmount(stack, player.getInventory())); return;
        }
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D));
        if (bullets.size() != expectedPellets) {
            helper.fail(gunItem.getDescriptionId() + " spawned " + bullets.size() + " entities instead of " + expectedPellets); return;
        }
        for (BulletMK4Entity entity : bullets) {
            if (entity.getBulletConfig() != bullet) {
                helper.fail(gunItem.getDescriptionId() + " spawned a bullet with the wrong config"); return;
            }
            double speed = entity.getDeltaMovement().length();
            float spread = gun.computeSpread(stack, config, receiver, bullet, configIndex);
            double tolerance = 10.0D * (spread * 4.0D + 0.05D);
            if (Math.abs(speed - 10D) > tolerance) {
                helper.fail(gunItem.getDescriptionId() + " bullet speed is not the original 10: " + speed); return;
            }
            entity.discard();
        }
    }

    @GameTest(template = "empty")
    public static void guns2EmptyMagazineDoesNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        ItemStack stack = new ItemStack(Guns2Registration.GUN_PEPPERBOX.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ItemGunBase.setState(stack, 0, GunState.IDLE);
        GunConfig config = gun.getConfig(stack, 0);
        ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(config, player, player.getInventory(), 0);

        if (gun.fireConfigured(stack, ctx, 0) != 0) {
            helper.fail("An empty pepperbox fired through the standard path"); return;
        }
        gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(8.0D)).isEmpty()) {
            helper.fail("An empty pepperbox fired through use()"); return;
        }
        if (ItemGunBase.getState(stack, 0) != GunState.DRAWING) {
            helper.fail("The original dry-fire path did not reset the gun"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2UsePathFiresLoadedGun(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        ItemStack stack = new ItemStack(Guns2Registration.GUN_PEPPERBOX.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) Guns2Registration.PEPPERBOX_CONFIG
                .getReceivers(stack)[0].getMagazine(stack);
        magazine.setType(stack, Guns2Registration.STONE);
        magazine.setAmount(stack, 6);
        ItemGunBase.setState(stack, 0, GunState.IDLE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (magazine.getAmount(stack, player.getInventory()) != 5) {
            helper.fail("The use() path did not consume one round"); return;
        }
        if (helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(8.0D)).size() != 1) {
            helper.fail("The use() path did not spawn one bullet"); return;
        }
        if (ItemGunBase.getState(stack, 0) != GunState.COOLDOWN
                || ItemGunBase.getTimer(stack, 0) != 27) {
            helper.fail("The use() path did not enter the original 27 tick cooldown"); return;
        }
        for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D))) entity.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2MagazineReloadSemantics(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().setItem(0, new ItemStack(Guns2Registration.AMMO_STONE.get(), 12));
        ItemStack pepperbox = new ItemStack(Guns2Registration.GUN_PEPPERBOX.get());
        MagazineStandard pepperMag = (MagazineStandard) Guns2Registration.PEPPERBOX_CONFIG
                .getReceivers(pepperbox)[0].getMagazine(pepperbox);
        if (!pepperMag.canReload(pepperbox, player.getInventory())) {
            helper.fail("The pepperbox does not see the stone ammo in the inventory"); return;
        }
        pepperMag.reloadAction(pepperbox, player.getInventory());
        if (pepperMag.getAmount(pepperbox, player.getInventory()) != 6
                || player.getInventory().getItem(0).getCount() != 6) {
            helper.fail("The full reload did not load six rounds from six items: "
                    + pepperMag.getAmount(pepperbox, player.getInventory())); return;
        }
        if (pepperMag.getType(pepperbox, player.getInventory()) != Guns2Registration.STONE) {
            helper.fail("The full reload selected the wrong ammo type"); return;
        }
        if (pepperMag.canReload(pepperbox, player.getInventory())) {
            helper.fail("A full magazine still reports that it can reload"); return;
        }

        ItemStack henry = new ItemStack(Guns2Registration.GUN_HENRY.get());
        MagazineStandard henryMag = (MagazineStandard) Guns2Registration.HENRY_CONFIG
                .getReceivers(henry)[0].getMagazine(henry);
        player.getInventory().setItem(1, new ItemStack(Guns2Registration.AMMO_M44_SP.get(), 14));
        henryMag.reloadAction(henry, player.getInventory());
        if (henryMag.getAmount(henry, player.getInventory()) != 1
                || player.getInventory().getItem(1).getCount() != 13) {
            helper.fail("The single reload did not load exactly one round"); return;
        }

        pepperMag.setType(pepperbox, Guns2Registration.STONE);
        pepperMag.setAmount(pepperbox, 3);
        player.getInventory().setItem(0, new ItemStack(Guns2Registration.AMMO_STONE_AP.get(), 12));
        if (pepperMag.canReload(pepperbox, player.getInventory())) {
            helper.fail("A partially loaded magazine accepted a different ammo type"); return;
        }
        player.getInventory().setItem(0, new ItemStack(Guns2Registration.AMMO_STONE.get(), 12));
        pepperMag.reloadAction(pepperbox, player.getInventory());
        if (pepperMag.getAmount(pepperbox, player.getInventory()) != 6) {
            helper.fail("The partial magazine did not top up to six with its own type"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2AkimboKeepsTwoMagazines(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        ItemStack stack = new ItemStack(Guns2Registration.GUN_MARESLEG_AKIMBO.get());
        ItemGunStandard gun = (ItemGunStandard) stack.getItem();
        MagazineStandard left = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0].getMagazine(stack);
        MagazineStandard right = (MagazineStandard) gun.getConfig(stack, 1).getReceivers(stack)[0].getMagazine(stack);
        if (left.index != 0 || right.index != 1) {
            helper.fail("The akimbo configs do not use separate magazine indices"); return;
        }
        left.setType(stack, Guns2Registration.G12);
        left.setAmount(stack, 6);
        right.setType(stack, Guns2Registration.G12_MAGNUM);
        right.setAmount(stack, 6);
        ItemGunBase.LambdaContext rightCtx = new ItemGunBase.LambdaContext(gun.getConfig(stack, 1), player,
                player.getInventory(), 1);
        if (gun.fireConfigured(stack, rightCtx, 0) != 4) {
            helper.fail("The right maresleg did not fire the four magnum pellets"); return;
        }
        if (left.getAmount(stack, player.getInventory()) != 6
                || right.getAmount(stack, player.getInventory()) != 5) {
            helper.fail("Firing the right gun changed the left magazine"); return;
        }
        for (BulletMK4Entity entity : helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D))) entity.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2NbtRoundTrip(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(Guns2Registration.GUN_MARESLEG.get());
        MagazineStandard magazine = (MagazineStandard) Guns2Registration.MARESLEG_CONFIG
                .getReceivers(stack)[0].getMagazine(stack);
        ItemGunBase.setState(stack, 0, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 7);
        ItemGunBase.setWear(stack, 0, 12.5F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        magazine.setAmount(stack, 4);
        magazine.setType(stack, Guns2Registration.G12_SLUG);

        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        MagazineStandard loadedMag = (MagazineStandard) Guns2Registration.MARESLEG_CONFIG
                .getReceivers(loaded)[0].getMagazine(loaded);
        if (ItemGunBase.getState(loaded, 0) != GunState.RELOADING
                || ItemGunBase.getTimer(loaded, 0) != 7
                || Math.abs(ItemGunBase.getWear(loaded, 0) - 12.5F) > EPSILON
                || ItemGunBase.getMode(loaded, 0) != 1
                || !ItemGunBase.getPrimary(loaded, 0)
                || ItemGunBase.getLastAnim(loaded, 0) != ItemGunBase.GunAnimation.RELOAD
                || loadedMag.getAmount(loaded, player.getInventory()) != 4
                || loadedMag.getType(loaded, player.getInventory()) != Guns2Registration.G12_SLUG) {
            helper.fail("Gun and magazine NBT did not survive a save/load round-trip"); return;
        }

        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player, Guns2Registration.G12_SLUG, 16F, 0F, 0D, 0D, 0D);
        bullet.setPos(0D, 64D, 0D);
        CompoundTag bulletTag = new CompoundTag();
        bullet.saveWithoutId(bulletTag);
        BulletMK4Entity loadedBullet = new BulletMK4Entity(Guns2Registration.BULLET_MK4.get(), helper.getLevel());
        loadedBullet.load(bulletTag);
        if (Math.abs(loadedBullet.getDamage() - 16F) > EPSILON
                || loadedBullet.getBulletConfig() != Guns2Registration.G12_SLUG) {
            helper.fail("Bullet NBT did not survive a save/load round-trip"); return;
        }
        bullet.discard();
        loadedBullet.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2BulletHitsTargetForDamage(GameTestHelper helper) {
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

        BulletMK4Entity bullet = new BulletMK4Entity(level, player, Guns2Registration.M44_SP, 10F, 0F, 0D, 0D, 0D);
        bullet.setPos(base.getX() + 3.5D, base.getY() + 0.7D, base.getZ() + 0.5D);
        bullet.setDeltaMovement(new Vec3(0.5D, 0D, 0D));
        level.addFreshEntity(bullet);
        for (int i = 0; i < 10 && !bullet.isRemoved(); i++) bullet.tick();

        if (!bullet.isRemoved()) {
            helper.fail("The bullet did not expire on impact"); return;
        }
        if (Math.abs(cow.getHealth() - 990.0F) > EPSILON) {
            helper.fail("The bullet dealt " + (1000.0F - cow.getHealth()) + " damage instead of 10"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns2OnlyPortableRecipesExist(GameTestHelper helper) {
        for (String name : new String[] {"ammo_stone", "ammo_stone_ap", "ammo_stone_iron", "ammo_stone_shot"}) {
            var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name));
            if (recipe.isEmpty()) {
                helper.fail("Missing the original stone ammo recipe " + name); return;
            }
            ItemStack result = recipe.get().getResultItem(helper.getLevel().registryAccess());
            if (result.getItem() != BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name))
                    || result.getCount() != 6) {
                helper.fail("Recipe " + name + " no longer produces six rounds"); return;
            }
        }
        var pepperbox = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "gun_pepperbox"));
        if (pepperbox.isEmpty()) {
            helper.fail("The portable pepperbox recipe is missing"); return;
        }
        ItemStack pepperboxResult = pepperbox.get().getResultItem(helper.getLevel().registryAccess());
        if (!pepperboxResult.is(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "gun_pepperbox")))
                || pepperboxResult.getCount() != 1) {
            helper.fail("The pepperbox recipe does not produce one gun"); return;
        }
        helper.succeed();
    }
}
