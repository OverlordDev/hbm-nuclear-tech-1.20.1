package com.hbm.port.weapon;

import java.util.List;
import java.util.Objects;
import com.hbm.port.HbmPort;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the eighth weapon slice: the {@code XFactoryTurret}, {@code XFactoryCatapult},
 * {@code XFactoryPA} and {@code XFactoryFolly} registrations, their exact original config table,
 * the sixteen bullet configs, Fatman/Folly firing, the Folly spin-up gate, the Folly beam carve and
 * contamination, empty magazines and NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Guns8GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final double POS_EPSILON = 1.0E-4D;

    private record GunExpect(String id, RegistryObject<Item> item, WeaponQuality quality,
            Class<? extends ItemGunBase> type, BulletConfig defaultAmmo, int defaultAmount) { }

    private record BulletExpect(BulletConfig config, EnumAmmo ammo, Item ammoItem, float damageMult,
            int life, float velocity, float spread, double gravity, int projectiles, float threshold,
            float armorPiercing, boolean penetrates, boolean spectral, boolean falloff, boolean beam,
            ImpactEffect impact, BeamImpact beamImpact) { }

    private static final GunExpect[] GUNS = {
            new GunExpect("gun_fatman", Guns8Registration.GUN_FATMAN, WeaponQuality.A_SIDE,
                    ItemGunStandard.class, Guns8Registration.NUKE_STANDARD, 1),
            new GunExpect("gun_folly", Guns8Registration.GUN_FOLLY, WeaponQuality.SECRET,
                    ItemGunFolly.class, null, 0),
            new GunExpect("gun_pa_melee", Guns8Registration.GUN_PA_MELEE, WeaponQuality.UTILITY,
                    ItemGunPA.class, null, 0),
            new GunExpect("gun_pa_ranged", Guns8Registration.GUN_PA_RANGED, WeaponQuality.UTILITY,
                    ItemGunPA.class, null, 0)};

    private static final EnumAmmo[] NEW_AMMO = {
            EnumAmmo.SHELL_STOCK, EnumAmmo.SHELL_EXPLOSIVE, EnumAmmo.SHELL_APFSDS_T,
            EnumAmmo.SHELL_APFSDS_DU, EnumAmmo.SHELL_W9, EnumAmmo.FOLLY_SM, EnumAmmo.FOLLY_NUKE,
            EnumAmmo.NUKE_STANDARD, EnumAmmo.NUKE_DEMO, EnumAmmo.NUKE_HIGH, EnumAmmo.NUKE_TOTS,
            EnumAmmo.NUKE_HIVE, EnumAmmo.NUKE_BALEFIRE};

    private static final BulletExpect[] BULLETS = {
            new BulletExpect(Guns8Registration.DGK_NORMAL, null, Guns8Registration.DGK_AMMO_ITEM, 1F, 30, 10F,
                    0F, 0D, 1, 0F, 0F, false, false, true, false, ImpactEffect.NONE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.SHELL_STOCK, EnumAmmo.SHELL_STOCK,
                    EnumAmmo.SHELL_STOCK.asItem(), 1F, 30, 10F, 0F, 0D, 1, 0F, 0F, false, false, true,
                    false, ImpactEffect.SHELL_STANDARD, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.SHELL_EXPLOSIVE, EnumAmmo.SHELL_EXPLOSIVE,
                    EnumAmmo.SHELL_EXPLOSIVE.asItem(), 1.5F, 30, 10F, 0F, 0D, 1, 0F, 0F, false, false,
                    true, false, ImpactEffect.SHELL_EXPLOSIVE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.SHELL_APFSDS_T, EnumAmmo.SHELL_APFSDS_T,
                    EnumAmmo.SHELL_APFSDS_T.asItem(), 2F, 30, 10F, 0F, 0D, 1, 0F, 0F, true, false, true,
                    false, ImpactEffect.NONE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.SHELL_APFSDS_DU, EnumAmmo.SHELL_APFSDS_DU,
                    EnumAmmo.SHELL_APFSDS_DU.asItem(), 2.5F, 30, 10F, 0F, 0D, 1, 0F, 0F, true, false,
                    false, false, ImpactEffect.NONE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.SHELL_W9, EnumAmmo.SHELL_W9,
                    EnumAmmo.SHELL_W9.asItem(), 2.5F, 30, 10F, 0F, 0D, 1, 0F, 0F, false, false, true,
                    false, ImpactEffect.NUKE_STANDARD, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.SWORD_BEAM, null, null, 1F, 60, 1.5F, 0F, 0D, 1, 0F, 0F,
                    false, false, true, false, ImpactEffect.NONE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.NUKE_STANDARD, EnumAmmo.NUKE_STANDARD,
                    EnumAmmo.NUKE_STANDARD.asItem(), 1F, 300, 3F, 0F, 0.025D, 1, 0F, 0F, false, false,
                    true, false, ImpactEffect.NUKE_STANDARD, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.NUKE_DEMO, EnumAmmo.NUKE_DEMO,
                    EnumAmmo.NUKE_DEMO.asItem(), 1F, 300, 3F, 0F, 0.025D, 1, 0F, 0F, false, false, true,
                    false, ImpactEffect.NUKE_DEMO, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.NUKE_HIGH, EnumAmmo.NUKE_HIGH,
                    EnumAmmo.NUKE_HIGH.asItem(), 1F, 300, 3F, 0F, 0.025D, 1, 0F, 0F, false, false, true,
                    false, ImpactEffect.NUKE_HIGH, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.NUKE_TINYTOT, EnumAmmo.NUKE_TOTS,
                    EnumAmmo.NUKE_TOTS.asItem(), 0.35F, 300, 3F, 0.1F, 0.025D, 8, 0F, 0F, false, false,
                    true, false, ImpactEffect.NUKE_TINYTOT, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.NUKE_HIVE, EnumAmmo.NUKE_HIVE,
                    EnumAmmo.NUKE_HIVE.asItem(), 0.25F, 300, 1F, 0.15F, 0.025D, 12, 0F, 0F, false, false,
                    true, false, ImpactEffect.NUKE_HIVE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.NUKE_BALEFIRE, EnumAmmo.NUKE_BALEFIRE,
                    EnumAmmo.NUKE_BALEFIRE.asItem(), 2.5F, 300, 3F, 0F, 0.025D, 1, 0F, 0F, false, false,
                    true, false, ImpactEffect.NUKE_BALEFIRE, BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.CLUSTER_SUBMUNITION, null, null, 1F, 1_200, 10F, 0F,
                    0.025D, 1, 0F, 0F, false, false, true, false, ImpactEffect.SUBMUNITION,
                    BeamImpact.STANDARD),
            new BulletExpect(Guns8Registration.FOLLY_SM, EnumAmmo.FOLLY_SM, EnumAmmo.FOLLY_SM.asItem(), 1F,
                    100, 2F, 0F, 0.015D, 1, 0F, 0F, true, true, true, true, ImpactEffect.NONE,
                    BeamImpact.FOLLY),
            new BulletExpect(Guns8Registration.FOLLY_NUKE, EnumAmmo.FOLLY_NUKE,
                    EnumAmmo.FOLLY_NUKE.asItem(), 1F, 600, 4F, 0F, 0.015D, 1, 0F, 0F, false, false, true,
                    false, ImpactEffect.FOLLY_NUKE, BeamImpact.STANDARD)};

    @GameTest(template = "empty")
    public static void guns8ItemsRegistered(GameTestHelper helper) {
        if (EnumAmmo.values().length != 110) {
            helper.fail("Expected 110 ammo types after the 13 turret, catapult and Folly rounds, got "
                    + EnumAmmo.values().length); return;
        }
        if (Guns8Registration.creativeItems().size() != 18) {
            helper.fail("Expected 18 items (13 ammo, the dgk belt and 4 guns), got "
                    + Guns8Registration.creativeItems().size()); return;
        }
        for (EnumAmmo ammo : NEW_AMMO) {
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
        ResourceLocation dgkId = new ResourceLocation(HbmPort.MOD_ID, "ammo_dgk");
        if (BuiltInRegistries.ITEM.get(dgkId) != Guns8Registration.AMMO_DGK.get()) {
            helper.fail("The Goalkeeper belt is not registered under hbm:ammo_dgk"); return;
        }
        if (!Guns8Registration.AMMO_DGK.get().getDescriptionId().equals("item.hbm.ammo_dgk")
                || new ItemStack(Guns8Registration.AMMO_DGK.get()).getMaxStackSize() != 4) {
            helper.fail("The Goalkeeper belt lost its original name or four-item stack"); return;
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
            if (!expect.type.isInstance(expect.item.get())
                    || ((ItemGunBase) expect.item.get()).quality != expect.quality) {
                helper.fail("Gun class or quality changed: " + expect.id); return;
            }
        }
        if (Guns8Registration.ALL_BULLETS.length != 16) {
            helper.fail("Expected 16 bullet configs, got " + Guns8Registration.ALL_BULLETS.length); return;
        }
        for (BulletConfig config : Guns8Registration.ALL_BULLETS) {
            if (!BulletConfig.CONFIGS.contains(config)) {
                helper.fail("Bullet config " + config.id + " is not registered"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8ConfigsMatchOriginal(GameTestHelper helper) {
        for (GunExpect expect : GUNS) {
            ItemStack stack = new ItemStack(expect.item.get());
            ItemGunBase gun = (ItemGunBase) stack.getItem();
            if (gun.getConfigCount() != 1) {
                helper.fail(expect.id + " has " + gun.getConfigCount() + " configs instead of 1"); return;
            }
            if (gun instanceof ItemGunStandard standard
                    && (standard.defaultAmmo != expect.defaultAmmo
                            || standard.defaultAmmoAmount != expect.defaultAmount)) {
                helper.fail(expect.id + " default ammo changed"); return;
            }
        }

        ItemStack fatmanStack = new ItemStack(Guns8Registration.GUN_FATMAN.get());
        GunConfig fatman = ((ItemGunBase) fatmanStack.getItem()).getConfig(fatmanStack, 0);
        if (Math.abs(fatman.getDurability(fatmanStack) - 300F) > EPSILON
                || fatman.getDrawDuration(fatmanStack) != 20 || fatman.getInspectDuration(fatmanStack) != 30
                || !fatman.getReloadChangesType(fatmanStack) || fatman.getHideCrosshair(fatmanStack)) {
            helper.fail("gun_fatman gun-level values changed"); return;
        }
        Receiver fatmanRec = fatman.getReceivers(fatmanStack)[0];
        if (Math.abs(fatmanRec.getBaseDamage(fatmanStack) - 100F) > EPSILON
                || fatmanRec.getDelayAfterFire(fatmanStack) != 10
                || fatmanRec.getDelayAfterDryFire(fatmanStack) != 10
                || fatmanRec.getReloadBeginDuration(fatmanStack) != 57
                || fatmanRec.getReloadCycleDuration(fatmanStack) != 57
                || fatmanRec.getReloadEndDuration(fatmanStack) != 0
                || fatmanRec.getJamDuration(fatmanStack) != 40
                || Math.abs(fatmanRec.getHipfireSpread(fatmanStack)) > EPSILON
                || !Objects.equals("hbm:weapon.fire.fatman", fatmanRec.getFireSound(fatmanStack))
                || Math.abs(fatmanRec.getFireVolume(fatmanStack) - 1F) > EPSILON
                || Math.abs(fatmanRec.getFirePitch(fatmanStack) - 1F) > EPSILON) {
            helper.fail("gun_fatman receiver values changed"); return;
        }
        if (Math.abs(fatmanRec.getOffsetForward(fatmanStack) - 1D) > POS_EPSILON
                || Math.abs(fatmanRec.getOffsetHeight(fatmanStack) + 0.09375D) > POS_EPSILON
                || Math.abs(fatmanRec.getOffsetSide(fatmanStack) + 0.1875D) > POS_EPSILON
                || Math.abs(fatmanRec.getScopedOffsetForward(fatmanStack) - 1D) > POS_EPSILON
                || Math.abs(fatmanRec.getScopedOffsetHeight(fatmanStack) + 0.09375D) > POS_EPSILON
                || Math.abs(fatmanRec.getScopedOffsetSide(fatmanStack) + 0.125D) > POS_EPSILON) {
            helper.fail("gun_fatman muzzle offsets changed"); return;
        }
        if (!(fatmanRec.getMagazine(fatmanStack) instanceof MagazineStandard fatmanMag)
                || fatmanMag.capacity != 1 || fatmanMag.index != 0 || !fatmanMag.incremental
                || fatmanMag.getType(fatmanStack, null) != Guns8Registration.NUKE_STANDARD
                || fatmanMag.acceptedBullets.size() != 6
                || !fatmanMag.acceptedBullets.contains(Guns8Registration.NUKE_STANDARD)
                || !fatmanMag.acceptedBullets.contains(Guns8Registration.NUKE_HIGH)) {
            helper.fail("gun_fatman magazine changed"); return;
        }

        ItemStack follyStack = new ItemStack(Guns8Registration.GUN_FOLLY.get());
        GunConfig folly = ((ItemGunBase) follyStack.getItem()).getConfig(follyStack, 0);
        if (Math.abs(folly.getDurability(follyStack)) > EPSILON || folly.getDrawDuration(follyStack) != 40
                || folly.getInspectDuration(follyStack) != 0 || folly.getReloadChangesType(follyStack)
                || !folly.getHideCrosshair(follyStack)) {
            helper.fail("gun_folly gun-level values changed"); return;
        }
        Receiver follyRec = folly.getReceivers(follyStack)[0];
        if (Math.abs(follyRec.getBaseDamage(follyStack) - 1_000F) > EPSILON
                || follyRec.getDelayAfterFire(follyStack) != 26
                || follyRec.getDelayAfterDryFire(follyStack) != 26 || follyRec.getDoesDryFire(follyStack)
                || follyRec.getReloadBeginDuration(follyStack) != 160
                || follyRec.getReloadCycleDuration(follyStack) != 160
                || follyRec.getReloadEndDuration(follyStack) != 0
                || follyRec.getJamDuration(follyStack) != 0
                || !Objects.equals("hbm:weapon.fire.loudestNoiseOnEarth", follyRec.getFireSound(follyStack))
                || Math.abs(follyRec.getFireVolume(follyStack) - 100F) > EPSILON
                || follyRec.getCanFire(follyStack) == null || follyRec.getOnFire(follyStack) == null) {
            helper.fail("gun_folly receiver values changed"); return;
        }
        if (Math.abs(follyRec.getOffsetForward(follyStack) - 0.75D) > POS_EPSILON
                || Math.abs(follyRec.getOffsetHeight(follyStack) + 0.0625D) > POS_EPSILON
                || Math.abs(follyRec.getOffsetSide(follyStack) + 0.1875D) > POS_EPSILON
                || Math.abs(follyRec.getScopedOffsetForward(follyStack) - 0.75D) > POS_EPSILON
                || Math.abs(follyRec.getScopedOffsetHeight(follyStack) + 0.0625D) > POS_EPSILON
                || Math.abs(follyRec.getScopedOffsetSide(follyStack) + 0.125D) > POS_EPSILON) {
            helper.fail("gun_folly muzzle offsets changed"); return;
        }
        if (!(follyRec.getMagazine(follyStack) instanceof MagazineStandard follyMag)
                || follyMag.capacity != 1 || !follyMag.incremental
                || follyMag.getType(follyStack, null) != Guns8Registration.FOLLY_SM
                || follyMag.acceptedBullets.size() != 2
                || !follyMag.acceptedBullets.contains(Guns8Registration.FOLLY_NUKE)) {
            helper.fail("gun_folly magazine changed"); return;
        }

        ItemStack meleeStack = new ItemStack(Guns8Registration.GUN_PA_MELEE.get());
        GunConfig melee = ((ItemGunBase) meleeStack.getItem()).getConfig(meleeStack, 0);
        ItemStack rangedStack = new ItemStack(Guns8Registration.GUN_PA_RANGED.get());
        GunConfig ranged = ((ItemGunBase) rangedStack.getItem()).getConfig(rangedStack, 0);
        if (melee.getDrawDuration(meleeStack) != 10 || ranged.getDrawDuration(rangedStack) != 0
                || melee.getReceivers(meleeStack).length != 1 || ranged.getReceivers(rangedStack).length != 1
                || melee.getReceivers(meleeStack)[0].getMagazine(meleeStack) != null
                || ranged.getReceivers(rangedStack)[0].getMagazine(rangedStack) != null) {
            helper.fail("Power armor controller configs changed"); return;
        }

        if (Math.abs(Guns8Registration.FATMAN_DAMAGE - 100F) > EPSILON
                || Math.abs(Guns8Registration.FOLLY_DAMAGE - 1_000F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_CHEKHOV_DAMAGE - 10F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_FRIENDLY_DAMAGE - 5F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_FRITZ_DAMAGE - 1F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_HOWARD_DAMAGE - 2F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_METHUSALEM_DAMAGE - 2F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_JEREMY_DAMAGE - 50F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_MAXWELL_DAMAGE - 0.25F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_RICHARD_DAMAGE - 30F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_BROWN_DAMAGE - 5F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_EDWIN_DAMAGE - 5F) > EPSILON
                || Math.abs(Guns8Registration.TURRET_TAUON_DAMAGE - 30F) > EPSILON
                || Math.abs(Guns8Registration.RPA_SWINGS_DAMAGE - 15F) > EPSILON
                || Math.abs(Guns8Registration.RPA_SLAP_DAMAGE - 35F) > EPSILON
                || Math.abs(Guns8Registration.RPA_LARGE_MULT - 2.5F) > EPSILON
                || Math.abs(Guns8Registration.NCRPA_SWINGS_DAMAGE - 15F) > EPSILON
                || Math.abs(Guns8Registration.NCRPA_SWEEP_DAMAGE - 35F) > EPSILON
                || Math.abs(Guns8Registration.NCRPA_LARGE_MULT - 2.5F) > EPSILON
                || Math.abs(Guns8Registration.NCRPA_RANGED_DAMAGE - 25F) > EPSILON) {
            helper.fail("A configured default value changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8BulletConfigsMatchOriginal(GameTestHelper helper) {
        for (BulletExpect expect : BULLETS) {
            BulletConfig config = expect.config;
            if (config.ammoType != expect.ammo
                    || config.getAmmoItem() != expect.ammoItem
                    || Math.abs(config.damageMult - expect.damageMult) > EPSILON
                    || config.expires != expect.life
                    || Math.abs(config.velocity - expect.velocity) > EPSILON
                    || Math.abs(config.spread - expect.spread) > EPSILON
                    || Math.abs(config.gravity - expect.gravity) > 1.0E-9D
                    || config.projectilesMin != expect.projectiles || config.projectilesMax != expect.projectiles
                    || Math.abs(config.armorThresholdNegation - expect.threshold) > EPSILON
                    || Math.abs(config.armorPiercingPercent - expect.armorPiercing) > EPSILON
                    || config.doesPenetrate != expect.penetrates || config.isSpectral != expect.spectral
                    || config.damageFalloffByPen != expect.falloff || config.beam != expect.beam
                    || config.impactEffect != expect.impact || config.beamImpact != expect.beamImpact) {
                helper.fail("Weapon bullet config " + config.id + " changed"); return;
            }
            if (Math.abs(config.headshotMult - 1.25F) > EPSILON
                    || Math.abs(config.ricochetAngle - 5F) > EPSILON || config.maxRicochetCount != 2
                    || config.blackPowder || config.rocket || config.ammoReloadCount != 1
                    || Math.abs(config.wear - 1F) > EPSILON || config.selfDamageDelay != 2) {
                helper.fail("Bullet config " + config.id + " flight/default values changed"); return;
            }
        }
        if (Guns8Registration.FOLLY_SM.damageClass != DamageClass.SUBATOMIC) {
            helper.fail("The Folly silver bullet lost its subatomic damage class"); return;
        }
        if (Guns8Registration.SHELL_STOCK.impactEffect != ImpactEffect.SHELL_STANDARD
                || Guns8Registration.SHELL_EXPLOSIVE.impactEffect != ImpactEffect.SHELL_EXPLOSIVE
                || Guns8Registration.SHELL_W9.impactEffect != ImpactEffect.NUKE_STANDARD
                || Guns8Registration.CLUSTER_SUBMUNITION.impactEffect != ImpactEffect.SUBMUNITION) {
            helper.fail("A 240mm or submunition impact effect changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8FiringConsumesAmmoAndSpawnsProjectiles(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        ItemStack fatmanStack = new ItemStack(Guns8Registration.GUN_FATMAN.get());
        GunConfig fatman = ((ItemGunBase) fatmanStack.getItem()).getConfig(fatmanStack, 0);
        Receiver fatmanRec = fatman.getReceivers(fatmanStack)[0];
        MagazineStandard fatmanMag = (MagazineStandard) fatmanRec.getMagazine(fatmanStack);
        fatmanMag.setType(fatmanStack, Guns8Registration.NUKE_STANDARD);
        fatmanMag.setAmount(fatmanStack, 1);
        ItemGunBase.LambdaContext fatmanCtx = new ItemGunBase.LambdaContext(fatman, player,
                player.getInventory(), 0);
        int fired = ((ItemGunBase) fatmanStack.getItem()).fireConfigured(fatmanStack, fatmanCtx, 0);
        if (fired != 1 || fatmanMag.getAmount(fatmanStack, player.getInventory()) != 0) {
            helper.fail("gun_fatman did not fire one round and consume it"); return;
        }
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(12.0D));
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Guns8Registration.NUKE_STANDARD
                || Math.abs(bullets.get(0).getDamage() - 100F) > EPSILON) {
            helper.fail("gun_fatman spawned the wrong projectile"); return;
        }
        bullets.get(0).discard();

        ItemStack follyStack = new ItemStack(Guns8Registration.GUN_FOLLY.get());
        GunConfig folly = ((ItemGunBase) follyStack.getItem()).getConfig(follyStack, 0);
        MagazineStandard follyMag = (MagazineStandard) folly.getReceivers(follyStack)[0].getMagazine(follyStack);
        follyMag.setType(follyStack, Guns8Registration.FOLLY_NUKE);
        follyMag.setAmount(follyStack, 1);
        ItemGunBase.setIsAiming(follyStack, true);
        ItemGunBase.setLastAnim(follyStack, 0, GunAnimation.SPINUP);
        ItemGunBase.setAnimTimer(follyStack, 0, ItemGunFolly.SPINUP_DURATION);
        ItemGunBase.LambdaContext follyCtx = new ItemGunBase.LambdaContext(folly, player,
                player.getInventory(), 0);
        int follyFired = ((ItemGunBase) follyStack.getItem()).fireConfigured(follyStack, follyCtx, 0);
        if (follyFired != 1 || follyMag.getAmount(follyStack, player.getInventory()) != 0) {
            helper.fail("gun_folly did not fire one round and consume it"); return;
        }
        List<BulletMK4Entity> follyBullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(12.0D));
        if (follyBullets.size() != 1 || follyBullets.get(0).getBulletConfig() != Guns8Registration.FOLLY_NUKE
                || Math.abs(follyBullets.get(0).getDamage() - 1_000F) > EPSILON) {
            helper.fail("gun_folly spawned the wrong projectile"); return;
        }
        follyBullets.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8FollySpinUpGate(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);
        player.getInventory().clearContent();

        ItemStack stack = new ItemStack(Guns8Registration.GUN_FOLLY.get());
        ItemGunBase gun = (ItemGunBase) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        magazine.setType(stack, Guns8Registration.FOLLY_NUKE);
        magazine.setAmount(stack, 1);
        ItemGunBase.setState(stack, 0, GunState.IDLE);
        player.getInventory().selected = 8;
        player.getInventory().setItem(8, stack);

        gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!ItemGunBase.getIsAiming(stack)
                || ItemGunBase.getLastAnim(stack, 0) != GunAnimation.SPINUP
                || ItemGunBase.getState(stack, 0) != GunState.DRAWING
                || ItemGunBase.getTimer(stack, 0) != ItemGunFolly.SPINUP_DURATION
                || ItemGunBase.getAnimTimer(stack, 0) != 0) {
            helper.fail("The Folly did not start its original 100 tick spin-up"); return;
        }
        if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(12.0D)).isEmpty()) {
            helper.fail("The Folly fired before the spin-up finished"); return;
        }

        ItemGunBase.setState(stack, 0, GunState.IDLE);
        ItemGunBase.setAnimTimer(stack, 0, 99);
        gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(12.0D)).isEmpty()) {
            helper.fail("The Folly fired one tick before the spin-up timer"); return;
        }

        ItemGunBase.setAnimTimer(stack, 0, ItemGunFolly.SPINUP_DURATION);
        gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(12.0D));
        if (bullets.size() != 1 || magazine.getAmount(stack, player.getInventory()) != 0
                || ItemGunBase.getIsAiming(stack)
                || ItemGunBase.getLastAnim(stack, 0) != GunAnimation.CYCLE
                || ItemGunBase.getAnimTimer(stack, 0) != 0) {
            helper.fail("The Folly did not fire after the spin-up or lost its reset"); return;
        }
        bullets.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8FollyBeamCarvesAndContaminates(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 40D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);
        EntityRadiation.setRadiation(player, 0F);
        BlockPos target = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ() + 3.0D);
        helper.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());

        BeamBulletEntity beam = new BeamBulletEntity(helper.getLevel(), player,
                Guns8Registration.FOLLY_SM, 1_000F, 0F, 0D, 0D, 0D);
        helper.getLevel().addFreshEntity(beam);

        if (!helper.getLevel().getBlockState(target).isAir()) {
            helper.fail("The Folly beam did not carve its 3x3x3 tunnel"); return;
        }
        if (Math.abs(EntityRadiation.getRadiation(player) - 150F) > EPSILON) {
            helper.fail("The Folly beam did not contaminate its shooter with 150 RAD, got "
                    + EntityRadiation.getRadiation(player)); return;
        }
        if (beam.getBulletConfig() != Guns8Registration.FOLLY_SM
                || Math.abs(beam.getDamage() - 1_000F) > EPSILON || beam.getLife() != 100
                || Math.abs(beam.getBeamLength() - 250F) > EPSILON) {
            helper.fail("The Folly beam data changed"); return;
        }
        beam.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8ShellImpacts(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 40.5D, base.getY() + 10D, base.getZ() + 0.5D);

        BlockPos standardBlock = base.offset(3, 0, 0);
        helper.getLevel().setBlockAndUpdate(standardBlock, Blocks.STONE.defaultBlockState());
        BulletMK4Entity standard = makeBullet(helper, player, Guns8Registration.SHELL_STOCK, 10F, base, 0.5D);
        standard.setDeltaMovement(3D, 0D, 0D);
        standard.tick();
        if (!standard.isRemoved() || helper.getLevel().getBlockState(standardBlock).isAir()) {
            helper.fail("The standard 240mm shell must explode without destroying blocks"); return;
        }

        BlockPos explosiveBlock = base.offset(20, 0, 0);
        helper.getLevel().setBlockAndUpdate(explosiveBlock, Blocks.STONE.defaultBlockState());
        BulletMK4Entity explosive = makeBullet(helper, player, Guns8Registration.SHELL_EXPLOSIVE, 10F,
                base.offset(17, 0, 0), 0.5D);
        explosive.setDeltaMovement(3D, 0D, 0D);
        explosive.tick();
        if (!explosive.isRemoved()) {
            helper.fail("The explosive 240mm shell did not explode"); return;
        }

        BlockPos tinyBlock = base.offset(34, 0, 0);
        helper.getLevel().setBlockAndUpdate(tinyBlock, Blocks.STONE.defaultBlockState());
        float before = com.hbm.port.radiation.RadiationData.get(helper.getLevel(),
                tinyBlock.getX(), tinyBlock.getY(), tinyBlock.getZ());
        BulletMK4Entity tiny = makeBullet(helper, player, Guns8Registration.NUKE_TINYTOT, 5F,
                base.offset(31, 0, 0), 0.5D);
        tiny.setDeltaMovement(3D, 0D, 0D);
        tiny.tick();
        float after = com.hbm.port.radiation.RadiationData.get(helper.getLevel(),
                tinyBlock.getX(), tinyBlock.getY(), tinyBlock.getZ());
        if (!tiny.isRemoved() || after <= before) {
            helper.fail("The Tiny Tots round did not explode or leave its 0.25 radiation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8EmptyGunsDoNotFire(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 20D, base.getZ() + 0.5D);
        player.getInventory().clearContent();

        ItemStack fatmanStack = new ItemStack(Guns8Registration.GUN_FATMAN.get());
        ItemGunBase fatman = (ItemGunBase) fatmanStack.getItem();
        GunConfig fatmanConfig = fatman.getConfig(fatmanStack, 0);
        ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(fatmanConfig, player,
                player.getInventory(), 0);
        if (fatman.fireConfigured(fatmanStack, ctx, 0) != 0) {
            helper.fail("gun_fatman fired with an empty magazine"); return;
        }
        ItemGunBase.setState(fatmanStack, 0, GunState.IDLE);
        player.getInventory().selected = 8;
        player.getInventory().setItem(8, fatmanStack);
        fatman.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (ItemGunBase.getState(fatmanStack, 0) != GunState.DRAWING
                || ItemGunBase.getTimer(fatmanStack, 0) != 10) {
            helper.fail("gun_fatman dry fire did not use the original 10 tick delay"); return;
        }

        ItemStack follyStack = new ItemStack(Guns8Registration.GUN_FOLLY.get());
        ItemGunBase folly = (ItemGunBase) follyStack.getItem();
        ItemGunBase.setIsAiming(follyStack, true);
        ItemGunBase.setLastAnim(follyStack, 0, GunAnimation.SPINUP);
        ItemGunBase.setAnimTimer(follyStack, 0, ItemGunFolly.SPINUP_DURATION);
        ItemGunBase.setState(follyStack, 0, GunState.IDLE);
        player.getInventory().setItem(8, follyStack);
        folly.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(12.0D)).isEmpty()
                || !helper.getLevel().getEntitiesOfClass(BeamBulletEntity.class,
                        player.getBoundingBox().inflate(12.0D)).isEmpty()) {
            helper.fail("gun_folly fired with an empty magazine"); return;
        }

        ItemStack paStack = new ItemStack(Guns8Registration.GUN_PA_MELEE.get());
        player.getInventory().setItem(8, paStack);
        ((ItemGunBase) paStack.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                player.getBoundingBox().inflate(8.0D)).isEmpty()) {
            helper.fail("A power armor controller fired a projectile"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guns8NbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Guns8Registration.GUN_FATMAN.get());
        loadFatmanNbt(stack);
        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        MagazineStandard loadedMagazine = (MagazineStandard) ((ItemGunBase) loaded.getItem())
                .getConfig(loaded, 0).getReceivers(loaded)[0].getMagazine(loaded);
        if (ItemGunBase.getState(loaded, 0) != GunState.RELOADING
                || ItemGunBase.getTimer(loaded, 0) != 9
                || Math.abs(ItemGunBase.getWear(loaded, 0) - 12.5F) > EPSILON
                || loadedMagazine.getAmount(loaded, null) != 1
                || loadedMagazine.getType(loaded, null) != Guns8Registration.NUKE_HIGH) {
            helper.fail("Fatman magazine and state NBT did not survive a save/load round-trip"); return;
        }

        ItemStack folly = new ItemStack(Guns8Registration.GUN_FOLLY.get());
        ItemGunBase.setIsAiming(folly, true);
        ItemGunBase.setIsLockedOn(folly, true);
        ItemGunBase.setLastAnim(folly, 0, GunAnimation.SPINUP);
        ItemGunBase.setAnimTimer(folly, 0, 42);
        CompoundTag follyTag = folly.save(new CompoundTag());
        ItemStack loadedFolly = ItemStack.of(follyTag);
        if (!ItemGunBase.getIsAiming(loadedFolly) || !ItemGunBase.getIsLockedOn(loadedFolly)
                || ItemGunBase.getLastAnim(loadedFolly, 0) != GunAnimation.SPINUP
                || ItemGunBase.getAnimTimer(loadedFolly, 0) != 42) {
            helper.fail("Folly spin-up NBT did not survive a save/load round-trip"); return;
        }

        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(0D, 64D, 0D);
        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player,
                Guns8Registration.FOLLY_NUKE, 1_000F, 0F, 0D, 0D, 0D);
        bullet.setPos(0D, 64D, 0D);
        bullet.setDeltaMovement(4D, 0D, 0D);
        CompoundTag bulletTag = new CompoundTag();
        bullet.saveWithoutId(bulletTag);
        BulletMK4Entity loadedBullet = new BulletMK4Entity(Guns2Registration.BULLET_MK4.get(), helper.getLevel());
        loadedBullet.load(bulletTag);
        if (Math.abs(loadedBullet.getDamage() - 1_000F) > EPSILON
                || loadedBullet.getBulletConfig() != Guns8Registration.FOLLY_NUKE) {
            helper.fail("Folly bullet NBT did not survive a save/load round-trip"); return;
        }
        bullet.discard();
        loadedBullet.discard();
        helper.succeed();
    }

    /** Fills the Fatman magazine with one high-yield round and a known state for the NBT test. */
    private static void loadFatmanNbt(ItemStack stack) {
        ItemGunBase gun = (ItemGunBase) stack.getItem();
        MagazineStandard magazine = (MagazineStandard) gun.getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        ItemGunBase.setState(stack, 0, GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 9);
        ItemGunBase.setWear(stack, 0, 12.5F);
        magazine.setType(stack, Guns8Registration.NUKE_HIGH);
        magazine.setAmount(stack, 1);
    }

    private static BulletMK4Entity makeBullet(GameTestHelper helper, Player player, BulletConfig config,
            float damage, BlockPos base, double y) {
        BulletMK4Entity bullet = new BulletMK4Entity(helper.getLevel(), player, config, damage, 0F, 0D, 0D, 0D);
        bullet.setPos(base.getX() + 0.5D, base.getY() + y, base.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(bullet);
        return bullet;
    }

    private Guns8GameTests() { }
}
