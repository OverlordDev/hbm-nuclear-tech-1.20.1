package com.hbm.port.machine.annihilator;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the force field: the original radius, consumption, health and cooldown values,
 * the power drain and regeneration, the crossing rules for a missile entity, the off state without
 * power, the original NBT keys and the 39 slot menu with its on/off button.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ForceFieldGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", batch = "annihilator")
    public static void valuesAndNoPowerMeansNoField(GameTestHelper helper) {
        if (ForceFieldEntity.BASE_RADIUS != 16 || ForceFieldEntity.RADIUS_UPGRADE != 16
                || ForceFieldEntity.SHIELD_UPGRADE != 50 || ForceFieldEntity.MAX_POWER != 1_000_000L
                || ForceFieldEntity.BASE_CONSUMPTION != 1_000 || ForceFieldEntity.RADIUS_CONSUMPTION != 500
                || ForceFieldEntity.SHIELD_CONSUMPTION != 250) {
            helper.fail("A force field constant differs from the original"); return;
        }
        ForceFieldEntity forceField = build(helper, CORE);
        if (forceField == null) { helper.fail("The force field block entity was not created"); return; }
        if (forceField.canConnect(Direction.UP) || !forceField.canConnect(Direction.DOWN)
                || !forceField.canConnect(Direction.NORTH) || !forceField.canConnect(Direction.SOUTH)
                || !forceField.canConnect(Direction.EAST) || !forceField.canConnect(Direction.WEST)) {
            helper.fail("canConnect must accept every side except up"); return;
        }
        if (forceField.radius != 16F || forceField.maxHealth != 100 || forceField.getMaxPower() != 1_000_000L) {
            helper.fail("The fresh force field values differ from the original"); return;
        }

        forceField.isOn = true;
        forceField.power = 0L;
        BlockPos abs = helper.absolutePos(CORE);
        double cx = abs.getX() + 0.5D, cy = abs.getY() + 0.5D, cz = abs.getZ() + 0.5D;
        MissileEntity missile = spawnMissile(helper, cx + 18.5D, cy, cz);
        forceField.tick();
        missile.moveTo(cx + 14.5D, cy, cz, 0F, 0F);
        missile.setOldPosAndRot();
        forceField.tick();
        forceField.tick();
        if (missile.distanceToSqr(cx, cy, cz) > 16D * 16D) {
            helper.fail("The field pushed an entity without power"); return;
        }
        if (forceField.health != 100 || forceField.power != 0L) {
            helper.fail("The unpowered field changed health or power"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void powerDrainRegenerationAndCooldownFollowTheOriginal(GameTestHelper helper) {
        ForceFieldEntity forceField = build(helper, CORE);
        if (forceField == null) { helper.fail("The force field block entity was not created"); return; }

        forceField.isOn = true;
        forceField.power = 5_000L;
        forceField.health = 50;
        forceField.tick();
        if (forceField.powerCons != 1_000 || forceField.power != 4_000L) {
            helper.fail("The field did not drain 1000 HE, power=" + forceField.power); return;
        }
        if (forceField.health != 51 || forceField.radius != 16F || forceField.maxHealth != 100) {
            helper.fail("The field regen/radius/health is wrong: " + forceField.health + "/" + forceField.radius + "/" + forceField.maxHealth); return;
        }
        if (forceField.getPowerScaled(100_000L) != 400L) { helper.fail("getPowerScaled is wrong"); return; }
        if (forceField.getHealthScaled(52) != 26) { helper.fail("getHealthScaled is wrong"); return; }

        forceField.power = 500L;
        forceField.tick();
        if (forceField.power != 0L) { helper.fail("Power below the consumption was not zeroed"); return; }

        forceField.isOn = false;
        forceField.health = 10;
        forceField.cooldown = 0;
        forceField.tick();
        if (forceField.health != 11) { helper.fail("The field did not regenerate one percent of max health"); return; }

        forceField.health = 0;
        forceField.cooldown = 0;
        forceField.power = 5_000L;
        forceField.isOn = true;
        forceField.tick();
        if (forceField.cooldown != 0) { helper.fail("A dead field without an impact went on cooldown"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void blocksACrossingMissile(GameTestHelper helper) {
        ForceFieldEntity forceField = build(helper, CORE);
        if (forceField == null) { helper.fail("The force field block entity was not created"); return; }
        forceField.isOn = true;
        forceField.power = 1_000_000L;
        forceField.health = 100;

        BlockPos abs = helper.absolutePos(CORE);
        double cx = abs.getX() + 0.5D, cy = abs.getY() + 0.5D, cz = abs.getZ() + 0.5D;
        MissileEntity missile = spawnMissile(helper, cx + 18.5D, cy, cz);
        forceField.tick();
        if (forceField.health != 100) { helper.fail("An outside entity damaged the field"); return; }

        missile.moveTo(cx + 14.5D, cy, cz, 0F, 0F);
        missile.setOldPosAndRot();
        missile.setDeltaMovement(0.5D, 0D, 0D);
        forceField.tick();
        if (missile.distanceToSqr(cx, cy, cz) <= 16D * 16D) {
            helper.fail("The field did not push the missile out: " + missile.distanceToSqr(cx, cy, cz)); return;
        }
        if (forceField.health != 16) {
            helper.fail("The impact damage is " + (100 - forceField.health) + " instead of 84"); return;
        }

        missile.moveTo(cx + 14.5D, cy, cz, 0F, 0F);
        missile.setOldPosAndRot();
        missile.setDeltaMovement(4D, 0D, 0D);
        forceField.tick();
        if (forceField.health != 0 || forceField.cooldown != 116) {
            helper.fail("The lethal impact did not set health 0 / cooldown 116: " + forceField.health + "/" + forceField.cooldown); return;
        }
        forceField.tick();
        if (forceField.cooldown != 115) { helper.fail("The cooldown did not tick down"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void nbtRoundTripsTheOriginalKeys(GameTestHelper helper) {
        BlockState state = AnnihilatorRegistration.MACHINE_FORCEFIELD.get().defaultBlockState();
        ForceFieldEntity forceField = new ForceFieldEntity(BlockPos.ZERO, state);
        forceField.power = 12_345L;
        forceField.health = 42;
        forceField.maxHealth = 150;
        forceField.cooldown = 7;
        forceField.blink = 3;
        forceField.radius = 32F;
        forceField.isOn = true;
        forceField.setCustomName("Test Field");
        forceField.setItem(ForceFieldEntity.SLOT_BATTERY, new ItemStack(BatteryRegistration.BATTERY_POTATO.get()));

        CompoundTag tag = new CompoundTag();
        forceField.saveAdditional(tag);
        if (tag.getLong("powerTime") != 12_345L || tag.getInt("health") != 42 || tag.getInt("maxHealth") != 150
                || tag.getInt("cooldown") != 7 || tag.getInt("blink") != 3 || tag.getFloat("radius") != 32F
                || !tag.getBoolean("isOn") || !tag.getString("name").equals("Test Field")) {
            helper.fail("The force field did not write the original NBT keys"); return;
        }
        if (!tag.contains("items") || tag.contains("Items") || !tag.getList("items", 10).getCompound(0).contains("slot")) {
            helper.fail("The force field inventory does not use the original items/slot keys"); return;
        }

        ForceFieldEntity loaded = new ForceFieldEntity(BlockPos.ZERO, state);
        loaded.load(tag);
        if (loaded.power != 12_345L || loaded.health != 42 || loaded.maxHealth != 150 || loaded.cooldown != 7
                || loaded.blink != 3 || loaded.radius != 32F || !loaded.isOn || !loaded.hasCustomName()) {
            helper.fail("The force field NBT did not round-trip"); return;
        }
        if (!loaded.getItem(ForceFieldEntity.SLOT_BATTERY).is(BatteryRegistration.BATTERY_POTATO.get())) {
            helper.fail("The force field inventory did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void menuKeepsTheOriginalSlotsAndButton(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ForceFieldEntity forceField = build(helper, CORE);
        if (forceField == null) { helper.fail("The force field block entity was not created"); return; }
        forceField.power = 500_000L;
        forceField.health = 60;
        forceField.maxHealth = 150;
        forceField.radius = 32F;
        forceField.isOn = true;

        ForceFieldMenu menu = (ForceFieldMenu) forceField.createMenu(0, player.getInventory(), player);
        if (menu == null) { helper.fail("createMenu returned null"); return; }
        if (!forceField.getDisplayName().equals(Component.translatable("container.hbm.forceField"))) {
            helper.fail("The menu title is not container.hbm.forceField"); return;
        }
        if (menu.slots.size() != 39) { helper.fail("The menu has " + menu.slots.size() + " slots instead of 39"); return; }
        int[][] expected = {{26, 53}, {89, 35}, {107, 35}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y); return;
            }
        }
        if (menu.slots.get(3).x != 8 || menu.slots.get(3).y != 84 || menu.slots.get(12).y != 102 || menu.slots.get(38).y != 142) {
            helper.fail("The player inventory is not at the original 176 x 168 coordinates"); return;
        }
        if (menu.power() != 500_000L || menu.maxPower() != 1_000_000L || menu.health() != 60
                || menu.maxHealth() != 150 || !menu.isOn() || menu.radius() != 32) {
            helper.fail("The menu values are wrong"); return;
        }
        if (!forceField.canPlaceItem(ForceFieldEntity.SLOT_BATTERY, new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))
                || forceField.canPlaceItem(ForceFieldEntity.SLOT_BATTERY, new ItemStack(Items.DIAMOND))
                || !forceField.canPlaceItem(ForceFieldEntity.SLOT_RANGE_UPGRADE, new ItemStack(Items.DIAMOND))
                || forceField.canPlaceItem(ForceFieldEntity.SLOT_HEALTH_UPGRADE, new ItemStack(Items.DIAMOND))) {
            helper.fail("isItemValidForSlot differs from the original"); return;
        }
        if (!menu.clickMenuButton(player, ForceFieldMenu.BUTTON_TOGGLE) || forceField.isOn) {
            helper.fail("The menu button did not switch the field off"); return;
        }
        menu.clickMenuButton(player, ForceFieldMenu.BUTTON_TOGGLE);
        if (!forceField.isOn) { helper.fail("The second button click did not switch the field on"); return; }

        menu.slots.get(1).set(new ItemStack(Items.DIAMOND, 2));
        menu.quickMoveStack(player, 1);
        if (!menu.slots.get(1).getItem().isEmpty()) { helper.fail("Shift-clicking a machine slot did not clear it"); return; }
        menu.slots.get(4).set(new ItemStack(Items.COAL, 2));
        menu.quickMoveStack(player, 4);
        if (!menu.slots.get(1).getItem().is(Items.COAL)) { helper.fail("Shift-clicking a player item did not reach slot 1"); return; }
        if (!menu.slots.get(1).mayPlace(new ItemStack(Items.DIAMOND))) {
            helper.fail("The plain slots no longer accept manual placement"); return;
        }
        helper.succeed();
    }

    private static ForceFieldEntity build(GameTestHelper helper, BlockPos core) {
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core),
                AnnihilatorRegistration.MACHINE_FORCEFIELD.get().defaultBlockState());
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ForceFieldEntity forceField ? forceField : null;
    }

    private static MissileEntity spawnMissile(GameTestHelper helper, double x, double y, double z) {
        MissileEntity missile = new MissileEntity(helper.getLevel(), x, y, z, 0, 0, MissileType.GENERIC);
        missile.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(missile);
        return missile;
    }
}
