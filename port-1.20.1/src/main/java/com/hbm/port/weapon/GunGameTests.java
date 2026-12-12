package com.hbm.port.weapon;

import java.util.Comparator;
import java.util.List;
import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the gun framework and the B92 pilot weapon. Everything is driven directly:
 * inventory ticks for the charge loop, {@code releaseUsing} for the shot, {@code Entity#tick} for
 * the projectile, and NBT save/load for the state.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class GunGameTests {
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void itemsAndEntityRegistered(GameTestHelper helper) {
        Item gun = GunRegistration.GUN_B92.get();
        Item cell = GunRegistration.GUN_B92_AMMO.get();
        if (BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "gun_b92")) != gun
                || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "gun_b92_ammo")) != cell) {
            helper.fail("B92 items are not registered under their original ids"); return;
        }
        if (!gun.getDescriptionId().equals("item.hbm.gun_b92")
                || !cell.getDescriptionId().equals("item.hbm.gun_b92_ammo")) {
            helper.fail("B92 translation keys changed"); return;
        }
        if (new ItemStack(gun).getMaxStackSize() != 1 || new ItemStack(cell).getMaxStackSize() != 1) {
            helper.fail("B92 items must stack to one"); return;
        }
        if (gun.getRarity(new ItemStack(gun)) != Rarity.UNCOMMON) {
            helper.fail("B92 lost its original uncommon rarity"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation("hbm", "b92_beam")) != GunRegistration.B92_BEAM.get()) {
            helper.fail("B92 beam entity type is not registered"); return;
        }
        if (GunRegistration.B92_BEAM.get().getCategory() != MobCategory.MISC
                || GunRegistration.B92_BEAM.get().getDimensions().width != 0.5F) {
            helper.fail("B92 beam entity type lost its original 0.5 hitbox"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void b92ConfigMatchesOriginal(GameTestHelper helper) {
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        GunConfig config = GunRegistration.B92_CONFIG;
        Receiver receiver = config.getReceivers(stack)[0];
        BulletConfig bullet = receiver.getMagazine(stack).getType(stack, null);
        if (bullet != GunRegistration.B92_BULLET || bullet.id != GunRegistration.B92_BULLET.id) {
            helper.fail("B92 receiver is not fed by the B92 bullet config"); return;
        }
        if (bullet.dmgMin != 16F || bullet.dmgMax != 28F) {
            helper.fail("B92 damage is not the original 16..28: " + bullet.dmgMin + ".." + bullet.dmgMax); return;
        }
        if (Math.abs(bullet.velocity - 4.5F) > EPSILON) {
            helper.fail("B92 velocity is not the original 3.0F * 1.5F = 4.5: " + bullet.velocity); return;
        }
        if (bullet.spread != 1.0F) {
            helper.fail("B92 inaccuracy is not the original 1.0: " + bullet.spread); return;
        }
        if (bullet.expires != 100 || bullet.gravity != 0D || bullet.doesPenetrate || !bullet.impactsEntities) {
            helper.fail("B92 projectile flight values changed"); return;
        }
        if (receiver.getMagazine(stack).getCapacity(stack) != 10
                || receiver.getMagazine(stack).getAmount(stack, null) != 0) {
            helper.fail("B92 magazine is not the original 0..10 energy store"); return;
        }
        if (receiver.getBaseDamage(stack) != 1F || receiver.getDelayAfterFire(stack) != 0
                || receiver.getSplitProjectiles(stack) != 1F) {
            helper.fail("B92 receiver values changed"); return;
        }
        if (ItemGunB92.MAX_CHARGE != 10 || ItemGunB92.CHARGE_TICKS != 30 || ItemGunB92.CHARGE_AT_TICK != 15
                || ItemGunB92.MIN_DRAW_TICKS != 10 || ItemGunB92.DIVERGENCE_PER_BEAM != 0.2F
                || ItemGunB92.MAX_DIVERGENCE != 1.0F) {
            helper.fail("B92 charge constants changed"); return;
        }
        if (GunB92CellItem.CAPACITY != 25 || GunB92CellItem.FULL_DAMAGE != 1) {
            helper.fail("B92 cell capacity or full flag changed"); return;
        }
        if (config.getDurability(stack) != 0F) {
            helper.fail("B92 must not gain durability the original did not have"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chargeLoopAddsOneChargePerCycle(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunB92 gun = (ItemGunB92) stack.getItem();

        ItemGunB92.setAnim(stack, 15);
        ItemGunB92.setEnergy(stack, 0);
        gun.inventoryTick(stack, helper.getLevel(), player, 0, false);
        if (ItemGunB92.getAnim(stack) != 16 || ItemGunB92.getEnergy(stack) != 1) {
            helper.fail("The 15th animation tick did not add exactly one charge: anim "
                    + ItemGunB92.getAnim(stack) + " energy " + ItemGunB92.getEnergy(stack)); return;
        }

        for (int i = 0; i < 15; i++) gun.inventoryTick(stack, helper.getLevel(), player, 0, false);
        if (ItemGunB92.getAnim(stack) != 0 || ItemGunB92.getEnergy(stack) != 1) {
            helper.fail("The animation did not reset after 30 ticks without an extra charge: anim "
                    + ItemGunB92.getAnim(stack) + " energy " + ItemGunB92.getEnergy(stack)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overchargeResetsToZero(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunB92 gun = (ItemGunB92) stack.getItem();
        ItemGunB92.setEnergy(stack, ItemGunB92.MAX_CHARGE);
        ItemGunB92.setAnim(stack, 15);
        gun.inventoryTick(stack, helper.getLevel(), player, 0, false);
        if (ItemGunB92.getEnergy(stack) != 0) {
            helper.fail("The original overcharge reset did not fire: " + ItemGunB92.getEnergy(stack)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void firingConsumesChargeAndSpawnsBeams(GameTestHelper helper) {
        Level level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absolutePos(new BlockPos(1, 2, 1)).getX() + 0.5D,
                helper.absolutePos(new BlockPos(1, 2, 1)).getY(),
                helper.absolutePos(new BlockPos(1, 2, 1)).getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);

        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunB92 gun = (ItemGunB92) stack.getItem();
        ItemGunB92.setEnergy(stack, 3);
        gun.releaseUsing(stack, level, player, gun.getUseDuration(stack) - 10);

        if (ItemGunB92.getEnergy(stack) != 0) {
            helper.fail("Firing did not empty the 3 charges: " + ItemGunB92.getEnergy(stack)); return;
        }
        if (ItemGunB92.getAnim(stack) != 1) {
            helper.fail("Firing did not restart the charge animation"); return;
        }
        List<B92BeamEntity> beams = level.getEntitiesOfClass(B92BeamEntity.class, player.getBoundingBox().inflate(6.0D));
        beams.sort(Comparator.comparingInt(B92BeamEntity::getId));
        if (beams.size() != 3) {
            helper.fail("Firing 3 charges spawned " + beams.size() + " beams"); return;
        }
        for (B92BeamEntity beam : beams) {
            if (beam.getBulletConfig() != GunRegistration.B92_BULLET) {
                helper.fail("Beam is not using the B92 bullet config"); return;
            }
            if (beam.getDamage() < 16F || beam.getDamage() > 28F) {
                helper.fail("Beam damage is outside the original 16..28 range: " + beam.getDamage()); return;
            }
        }
        double speed = beams.get(0).getDeltaMovement().length();
        /* 4.5 blocks/tick plus the original per-axis Gaussian; 0.25 is a ~7 sigma bound. */
        if (Math.abs(speed - 4.5D) > 0.25D) {
            helper.fail("The first beam does not travel at the original 4.5 blocks/tick: " + speed); return;
        }
        for (B92BeamEntity beam : beams) beam.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shortDrawAndNoChargeDoNotFire(GameTestHelper helper) {
        Level level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absolutePos(new BlockPos(1, 2, 1)).getX() + 0.5D,
                helper.absolutePos(new BlockPos(1, 2, 1)).getY(),
                helper.absolutePos(new BlockPos(1, 2, 1)).getZ() + 0.5D);
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunB92 gun = (ItemGunB92) stack.getItem();

        ItemGunB92.setEnergy(stack, 3);
        gun.releaseUsing(stack, level, player, gun.getUseDuration(stack) - 9);
        if (ItemGunB92.getEnergy(stack) != 3
                || !level.getEntitiesOfClass(B92BeamEntity.class, player.getBoundingBox().inflate(6.0D)).isEmpty()) {
            helper.fail("A draw shorter than ten ticks fired"); return;
        }

        ItemGunB92.setEnergy(stack, 0);
        gun.releaseUsing(stack, level, player, gun.getUseDuration(stack) - 10);
        if (!level.getEntitiesOfClass(B92BeamEntity.class, player.getBoundingBox().inflate(6.0D)).isEmpty()) {
            helper.fail("An uncharged B92 fired"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void genericFirePathUsesMagazineAndWear(GameTestHelper helper) {
        Level level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absolutePos(new BlockPos(1, 2, 1)).getX() + 0.5D,
                helper.absolutePos(new BlockPos(1, 2, 1)).getY(),
                helper.absolutePos(new BlockPos(1, 2, 1)).getZ() + 0.5D);
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunB92 gun = (ItemGunB92) stack.getItem();
        ItemGunB92.setEnergy(stack, 2);
        ItemGunBase.LambdaContext ctx = new ItemGunBase.LambdaContext(GunRegistration.B92_CONFIG, player,
                player.getInventory(), 0);

        int fired = gun.fireConfigured(stack, ctx, 0, 0.1F);
        if (fired != 1) {
            helper.fail("The standard receiver fired " + fired + " projectiles instead of one"); return;
        }
        if (ItemGunB92.getEnergy(stack) != 1) {
            helper.fail("The standard fire path did not consume exactly one charge: " + ItemGunB92.getEnergy(stack)); return;
        }
        List<B92BeamEntity> beams = level.getEntitiesOfClass(B92BeamEntity.class, player.getBoundingBox().inflate(6.0D));
        if (beams.size() != 1 || beams.get(0).getDamage() < 16F || beams.get(0).getDamage() > 28F) {
            helper.fail("The standard fire path did not spawn one 16..28 damage beam"); return;
        }
        for (B92BeamEntity beam : beams) beam.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beamHitsTargetForConfigDamage(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(base.getX() + 30.5D, base.getY(), base.getZ() + 0.5D);

        Cow cow = new Cow(EntityType.COW, level);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        cow.setHealth(1000.0F);
        cow.setNoAi(true);
        cow.setPos(base.getX() + 5.5D, base.getY(), base.getZ() + 0.5D);
        level.addFreshEntity(cow);

        B92BeamEntity beam = new B92BeamEntity(level, player, GunRegistration.B92_BULLET, 20F);
        beam.setPos(base.getX() + 3.5D, base.getY() + 0.9D, base.getZ() + 0.5D);
        beam.setDeltaMovement(new Vec3(0.5D, 0D, 0D));
        level.addFreshEntity(beam);
        for (int i = 0; i < 10 && !beam.isRemoved(); i++) beam.tick();

        if (!beam.isRemoved()) {
            helper.fail("The beam did not expire on impact"); return;
        }
        if (Math.abs(cow.getHealth() - 980.0F) > EPSILON) {
            helper.fail("The beam dealt " + (1000.0F - cow.getHealth()) + " damage instead of 20"); return;
        }
        if (!cow.isAlive()) {
            helper.fail("The test cow should still be alive after one 20 damage hit"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void damageRollStaysInOriginalRange(GameTestHelper helper) {
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int i = 0; i < 500; i++) {
            float roll = GunRegistration.B92_BULLET.rollDamage(helper.getLevel().random);
            min = Math.min(min, roll);
            max = Math.max(max, roll);
        }
        if (min < 16F || max > 28F || max - min < 1F) {
            helper.fail("B92 damage roll left its original 16..28 range: " + min + ".." + max); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gunAndBeamNbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunBase.setState(stack, 0, ItemGunBase.GunState.COOLDOWN);
        ItemGunBase.setTimer(stack, 0, 7);
        ItemGunBase.setWear(stack, 0, 1.25F);
        ItemGunBase.setMode(stack, 0, 1);
        ItemGunBase.setPrimary(stack, 0, true);
        ItemGunBase.setLastAnim(stack, 0, ItemGunBase.GunAnimation.RELOAD);
        ItemGunB92.setEnergy(stack, 4);
        ItemGunB92.setAnim(stack, 9);

        CompoundTag tag = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(tag);
        if (ItemGunBase.getState(loaded, 0) != ItemGunBase.GunState.COOLDOWN
                || ItemGunBase.getTimer(loaded, 0) != 7
                || Math.abs(ItemGunBase.getWear(loaded, 0) - 1.25F) > EPSILON
                || ItemGunBase.getMode(loaded, 0) != 1
                || !ItemGunBase.getPrimary(loaded, 0)
                || ItemGunBase.getLastAnim(loaded, 0) != ItemGunBase.GunAnimation.RELOAD
                || ItemGunB92.getEnergy(loaded) != 4
                || ItemGunB92.getAnim(loaded) != 9) {
            helper.fail("Gun NBT did not survive a save/load round-trip"); return;
        }

        Level level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        B92BeamEntity beam = new B92BeamEntity(level, player, GunRegistration.B92_BULLET, 22.5F);
        beam.setPos(0, 64, 0);
        CompoundTag beamTag = new CompoundTag();
        beam.saveWithoutId(beamTag);
        B92BeamEntity loadedBeam = new B92BeamEntity(GunRegistration.B92_BEAM.get(), level);
        loadedBeam.load(beamTag);
        if (Math.abs(loadedBeam.getDamage() - 22.5F) > EPSILON
                || loadedBeam.getBulletConfig() != GunRegistration.B92_BULLET) {
            helper.fail("Beam NBT did not survive a save/load round-trip"); return;
        }
        beam.discard();
        loadedBeam.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cellTransfersChargeAndFlagsFull(GameTestHelper helper) {
        Level level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack gunStack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemStack cellStack = new ItemStack(GunRegistration.GUN_B92_AMMO.get());
        GunB92CellItem cell = (GunB92CellItem) cellStack.getItem();
        player.getInventory().items.set(0, gunStack);

        ItemGunB92.setEnergy(gunStack, 10);
        for (int i = 0; i < 10; i++) cell.inventoryTick(cellStack, level, player, 1, false);
        if (GunB92CellItem.getPower(cellStack) != 9 || ItemGunB92.getEnergy(gunStack) != 1) {
            helper.fail("The cell did not draw nine charges from a full B92: cell "
                    + GunB92CellItem.getPower(cellStack) + " gun " + ItemGunB92.getEnergy(gunStack)); return;
        }

        ItemGunB92.setEnergy(gunStack, 1);
        cell.inventoryTick(cellStack, level, player, 1, false);
        if (GunB92CellItem.getPower(cellStack) != 9 || ItemGunB92.getEnergy(gunStack) != 1) {
            helper.fail("The cell drew the last charge, which the original keeps"); return;
        }

        GunB92CellItem.setPower(cellStack, 24);
        ItemGunB92.setEnergy(gunStack, 2);
        cell.inventoryTick(cellStack, level, player, 1, false);
        if (GunB92CellItem.getPower(cellStack) != 25 || cellStack.getDamageValue() != 1) {
            helper.fail("A full cell was not flagged with damage 1"); return;
        }
        ItemStack full = GunB92CellItem.getFullCell();
        if (GunB92CellItem.getPower(full) != 25 || full.getDamageValue() != 1) {
            helper.fail("getFullCell() does not produce the original full cell"); return;
        }
        gunStack.setCount(0);
        cellStack.setCount(0);
        full.setCount(0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reloadAndCooldownStateMachine(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92.get());
        ItemGunB92 gun = (ItemGunB92) stack.getItem();

        ItemGunBase.setState(stack, 0, ItemGunBase.GunState.RELOADING);
        ItemGunBase.setTimer(stack, 0, 1);
        for (int i = 0; i < 10; i++) gun.tickGunState(stack, level, player, true, 0);
        if (ItemGunB92.getEnergy(stack) != 10) {
            helper.fail("Reload did not fill the 0..10 magazine: " + ItemGunB92.getEnergy(stack)); return;
        }
        if (ItemGunBase.getState(stack, 0) != ItemGunBase.GunState.DRAWING) {
            helper.fail("A full magazine did not end the reload: " + ItemGunBase.getState(stack, 0)); return;
        }
        gun.tickGunState(stack, level, player, true, 0);
        if (ItemGunBase.getState(stack, 0) != ItemGunBase.GunState.IDLE) {
            helper.fail("The reload end did not return the gun to idle"); return;
        }

        ItemGunBase.setState(stack, 0, ItemGunBase.GunState.COOLDOWN);
        ItemGunBase.setTimer(stack, 0, 1);
        gun.tickGunState(stack, level, player, true, 0);
        if (ItemGunBase.getState(stack, 0) != ItemGunBase.GunState.IDLE) {
            helper.fail("Cooldown did not return the gun to idle"); return;
        }

        ItemGunBase.setState(stack, 0, ItemGunBase.GunState.DRAWING);
        ItemGunBase.setTimer(stack, 0, 1);
        gun.tickGunState(stack, level, player, true, 0);
        if (ItemGunBase.getState(stack, 0) != ItemGunBase.GunState.IDLE) {
            helper.fail("Drawing did not finish into idle"); return;
        }
        helper.succeed();
    }
}
