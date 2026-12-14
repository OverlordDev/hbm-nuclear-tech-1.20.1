package com.hbm.port.missile.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.missile.Missile3Registration;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the compact missile launcher: the original ids, the 3 x 3 / eight cell
 * footprint with its port and plate cells, the size 10 missile gate, the fuel and launch costs, the
 * original target scattering, the launch spawn offset, the 3 x 3 redstone scan, the menu layout and
 * the NBT envelope.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompactLauncherGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    /** The test templates sit at y = 1..5; every launcher and missile goes into open sky. */
    private static final int SKY_Y = 250;
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void compactLauncherContentIsRegistered(GameTestHelper helper) {
        ResourceLocation launcherId = new ResourceLocation(HbmPort.MOD_ID, "compact_launcher");
        ResourceLocation partId = new ResourceLocation(HbmPort.MOD_ID, "compact_launcher_part");
        if (BuiltInRegistries.BLOCK.get(launcherId) != CompactLauncherRegistration.COMPACT_LAUNCHER.get()) {
            helper.fail("The compact launcher is not registered as hbm:compact_launcher"); return;
        }
        if (BuiltInRegistries.BLOCK.get(partId) != CompactLauncherRegistration.COMPACT_LAUNCHER_PART.get()) {
            helper.fail("The footprint cell block is not registered as hbm:compact_launcher_part"); return;
        }
        if (BuiltInRegistries.ITEM.get(launcherId) != CompactLauncherRegistration.COMPACT_LAUNCHER_ITEM.get()) {
            helper.fail("The compact launcher block item is missing"); return;
        }
        if (BuiltInRegistries.ITEM.containsKey(partId)) {
            helper.fail("The footprint cells must not have an item, like the original dummies"); return;
        }
        if (!launcherId.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(CompactLauncherRegistration.COMPACT_LAUNCHER_ENTITY.get()))) {
            helper.fail("The compact launcher block entity id changed"); return;
        }
        if (CompactLauncherRegistration.COMPACT_LAUNCHER_MENU.get() == null) {
            helper.fail("The compact launcher menu is not registered"); return;
        }
        if (CompactLauncherRegistration.rocketFuel() == null) {
            helper.fail("The rocket_fuel item of the solid fuel slot is missing"); return;
        }
        if (CompactLauncherEntity.MAX_POWER != 100_000L || CompactLauncherEntity.LAUNCH_POWER != 75_000L
                || CompactLauncherEntity.MAX_SOLID != 25_000 || CompactLauncherEntity.TANK_CAPACITY != 25_000
                || CompactLauncherEntity.SOLID_PER_ROCKET_FUEL != 250 || CompactLauncherEntity.SLOT_COUNT != 8
                || CompactLauncherEntity.MISSILE_SIZE != PartSize.SIZE_10) {
            helper.fail("The compact launcher constants changed"); return;
        }
        if (CompactLauncherBlock.RANGE != 1 || CompactLauncherBlock.PART_COUNT != 8) {
            helper.fail("The 3 x 3 footprint constants changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void footprintMatchesTheOriginalThreeByThreePad(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        helper.getLevel().getChunk(core.getX() >> 4, core.getZ() >> 4);
        Player player = helper.makeMockPlayer();
        helper.getLevel().setBlockAndUpdate(core, Blocks.AIR.defaultBlockState());
        if (!placeLauncher(player, core).consumesAction()) { helper.fail("Placement failed"); return; }

        for (int index = 0; index < CompactLauncherBlock.PART_COUNT; index++) {
            BlockPos pos = CompactLauncherBlock.partPos(core, index);
            BlockState part = helper.getLevel().getBlockState(pos);
            if (!part.is(CompactLauncherRegistration.COMPACT_LAUNCHER_PART.get())) {
                helper.fail("The footprint cell " + index + " is missing"); return;
            }
            if (part.getValue(CompactLauncherPartBlock.PART) != index
                    || !CompactLauncherPartBlock.core(pos, part).equals(core)) {
                helper.fail("The footprint cell " + index + " does not point back at its core"); return;
            }
            /* The original ports were full cubes, the plates a zero-height plane at y + 1. */
            double minY = part.getCollisionShape(helper.getLevel(), pos).min(Direction.Axis.Y);
            double maxY = part.getCollisionShape(helper.getLevel(), pos).max(Direction.Axis.Y);
            boolean port = CompactLauncherBlock.isPort(index);
            if (maxY != 1.0D || (port ? minY != 0.0D : Math.abs(minY - 15.0D / 16.0D) > EPSILON)) {
                helper.fail("The footprint cell " + index + " port=" + port + " has the wrong box " + minY + ".." + maxY); return;
            }
            if (port != (index % 2 == 0)) { helper.fail("The port/plate order changed"); return; }
        }
        if (!(helper.getLevel().getBlockEntity(core) instanceof CompactLauncherEntity)) {
            helper.fail("The core has no block entity"); return;
        }
        double coreMinY = helper.getLevel().getBlockState(core).getCollisionShape(helper.getLevel(), core).min(Direction.Axis.Y);
        if (Math.abs(coreMinY - 15.0D / 16.0D) > EPSILON) {
            helper.fail("The core does not keep the original top plane, minY = " + coreMinY); return;
        }

        /* The original refused to place any dummy into a blocked cell and dropped the core again. */
        CompactLauncherBlock.dismantle(helper.getLevel(), core, true);
        BlockPos blocked = CompactLauncherBlock.partPos(core, 7);
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        placeLauncher(player, core);
        if (helper.getLevel().getBlockState(core).is(CompactLauncherRegistration.COMPACT_LAUNCHER.get())) {
            helper.fail("The launcher was placed into a blocked footprint"); return;
        }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(8D)).forEach(ItemEntity::discard);

        /* Breaking one cell takes the whole machine down, exactly like the original dummy. */
        if (!placeLauncher(player, core).consumesAction()) { helper.fail("Second placement failed"); return; }
        helper.getLevel().removeBlock(CompactLauncherBlock.partPos(core, 0), false);
        if (helper.getLevel().getBlockState(core).is(CompactLauncherRegistration.COMPACT_LAUNCHER.get())) {
            helper.fail("Breaking a footprint cell left the core behind"); return;
        }
        for (int index = 0; index < CompactLauncherBlock.PART_COUNT; index++) {
            if (helper.getLevel().getBlockState(CompactLauncherBlock.partPos(core, index)).is(CompactLauncherRegistration.COMPACT_LAUNCHER_PART.get())) {
                helper.fail("Breaking one cell left cell " + index + " behind"); return;
            }
        }
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(8D)).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void launcherAcceptsOnlySizeTenMissiles(GameTestHelper helper) {
        CompactLauncherEntity launcher = launcher(helper);
        if (launcher == null) { helper.fail("The compact launcher has no block entity"); return; }

        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                missile("mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
        if (!launcher.isMissileValid()) { helper.fail("A size 10 fuselage was rejected"); return; }

        /* The 10/15 adapter keeps a size 10 top, which is what the original tested. */
        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                missile("mp_c_5", "mp_warhead_15_he", "mp_fuselage_10_15_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
        if (!launcher.isMissileValid()) { helper.fail("A 10/15 fuselage was rejected"); return; }

        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                missile("mp_c_5", "mp_warhead_15_he", "mp_fuselage_15_kerosene", "mp_stability_15_flat", "mp_thruster_15_kerosene"));
        if (launcher.isMissileValid()) { helper.fail("A size 15 fuselage was accepted"); return; }

        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE, new ItemStack(Items.DIRT));
        if (launcher.isMissileValid()) { helper.fail("A plain item was accepted as a custom missile"); return; }
        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE, ItemStack.EMPTY);
        if (launcher.isMissileValid()) { helper.fail("An empty slot was accepted as a custom missile"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelAndLaunchConsumeTheOriginalValues(GameTestHelper helper) {
        CompactLauncherEntity launcher = launcher(helper);
        if (launcher == null) { helper.fail("The compact launcher has no block entity"); return; }
        loadKeroseneMissile(launcher, "mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_thruster_10_kerosene");

        if (launcher.solidState() != -1 || launcher.liquidState() != 0 || launcher.oxidizerState() != 0) {
            helper.fail("The empty kerosene tanks do not report the original short states"); return;
        }
        if (launcher.hasFuel()) { helper.fail("The empty tanks are fuelled"); return; }
        launcher.fuelTank().setFill(10_000);
        launcher.oxidizerTank().setFill(10_000);
        if (!launcher.hasFuel()) { helper.fail("The filled 10,000 mB tanks are not fuelled"); return; }
        launcher.power = CompactLauncherEntity.LAUNCH_POWER - 1L;
        if (launcher.canLaunch()) { helper.fail("A launcher below 75,000 HE could launch"); return; }
        launcher.power = CompactLauncherEntity.LAUNCH_POWER;
        if (!launcher.canLaunch()) { helper.fail("75,000 HE and a full tank set could not launch"); return; }

        launcher.setItem(CompactLauncherEntity.SLOT_DESIGNATOR, designator(120, -40));
        launcher.power = CompactLauncherEntity.MAX_POWER;
        if (!launcher.launchFromDesignator()) { helper.fail("launchFromDesignator did not launch"); return; }
        List<MissileCustomEntity> spawned = helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class,
                new AABB(launcher.getBlockPos()).inflate(32D));
        if (spawned.size() != 1) { helper.fail("The designator launch spawned " + spawned.size() + " missiles"); return; }
        MissileCustomEntity missile = spawned.get(0);

        if (launcher.power != 25_000L) { helper.fail("The launch did not subtract the original 75,000 HE, power = " + launcher.power); return; }
        if (launcher.fuelTank().getFill() != 7_500 || launcher.oxidizerTank().getFill() != 7_500) {
            helper.fail("The launch did not subtract the 2,500 mB fuselage fuel"); return;
        }
        if (!launcher.getItem(CompactLauncherEntity.SLOT_MISSILE).isEmpty()) { helper.fail("The launched missile stayed in the slot"); return; }
        if (missile.fuel != 2_500F || missile.consumption != 1F) {
            helper.fail("The missile fuel/consumption are not 2,500/1, got " + missile.fuel + "/" + missile.consumption); return;
        }
        if (missile.targetX != 120 || missile.targetZ != -40) {
            helper.fail("A zero-inaccuracy chip did not keep the target: " + missile.targetX + "/" + missile.targetZ); return;
        }
        if (launcher.fuelTank().getTankType() != HbmFluids.KEROSENE || launcher.oxidizerTank().getTankType() != HbmFluids.PEROXIDE) {
            helper.fail("The kerosene/peroxide tank types were lost"); return;
        }
        missile.discard();

        /* Solid fuel: 250 mB per rocket_fuel item and the 2,500 mB fuselage tank of the size 10. */
        launcher.clearContent();
        launcher.solid = 1_000;
        launcher.setItem(CompactLauncherEntity.SLOT_SOLID, new ItemStack(CompactLauncherRegistration.rocketFuel(), 3));
        launcher.tick();
        ItemStack fuelStack = launcher.getItem(CompactLauncherEntity.SLOT_SOLID);
        if (launcher.solid != 1_250 || fuelStack.getCount() != 2) {
            helper.fail("solid fuel addition: solid=" + launcher.solid + " slot=" + fuelStack.getCount()); return;
        }
        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                missile("mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_solid", "mp_stability_10_flat", "mp_thruster_10_solid"));
        if (launcher.solidState() != 0) { helper.fail("1,250 mB of solid fuel is not short for the 2,500 mB tank"); return; }
        launcher.solid = 25_000;
        launcher.power = CompactLauncherEntity.MAX_POWER;
        if (launcher.liquidState() != -1 || launcher.oxidizerState() != -1) {
            helper.fail("A solid missile must have no liquid or oxidizer state"); return;
        }
        if (launcher.solidState() != 1 || !launcher.canLaunch()) { helper.fail("A fuelled solid missile was not launchable"); return; }
        launcher.setItem(CompactLauncherEntity.SLOT_DESIGNATOR, designator(400, 400));
        launcher.launchFromDesignator();
        if (launcher.solid != 22_500) { helper.fail("The solid launch did not subtract the 2,500 mB tank, solid = " + launcher.solid); return; }

        /* Solid refill is capped at the original 25,000 mB buffer. */
        launcher.solid = CompactLauncherEntity.MAX_SOLID - 100;
        launcher.setItem(CompactLauncherEntity.SLOT_SOLID, new ItemStack(CompactLauncherRegistration.rocketFuel()));
        launcher.tick();
        if (launcher.solid != CompactLauncherEntity.MAX_SOLID - 100) { helper.fail("The solid buffer overflowed"); return; }
        helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, new AABB(launcher.getBlockPos()).inflate(64D)).forEach(MissileCustomEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void launchSpawnsTheCustomMissileAtTheOriginalOffset(GameTestHelper helper) {
        CompactLauncherEntity launcher = launcher(helper);
        if (launcher == null) { helper.fail("The compact launcher has no block entity"); return; }
        loadKeroseneMissile(launcher, "mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_thruster_10_kerosene");
        launcher.power = CompactLauncherEntity.MAX_POWER;
        launcher.fuelTank().setFill(10_000);
        launcher.oxidizerTank().setFill(10_000);

        if (launcher.launchFromDesignator()) { helper.fail("A launcher without a designator launched"); return; }
        if (launcher.power != CompactLauncherEntity.MAX_POWER) { helper.fail("The failed attempt consumed power"); return; }

        BlockPos core = launcher.getBlockPos();
        launcher.setItem(CompactLauncherEntity.SLOT_DESIGNATOR, designator(core.getX() + 64, core.getZ() - 16));
        launcher.launchFromDesignator();
        List<MissileCustomEntity> spawned = helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class,
                new AABB(core).inflate(64D));
        if (spawned.size() != 1) { helper.fail("The launch spawned " + spawned.size() + " missiles"); return; }
        MissileCustomEntity missile = spawned.get(0);
        if (missile.getX() != core.getX() + 0.5D || missile.getY() != core.getY() + 2.5D
                || missile.getZ() != core.getZ() + 0.5D) {
            helper.fail("The missile did not spawn at x+0.5 / y+2.5 / z+0.5: "
                    + missile.getX() + "/" + missile.getY() + "/" + missile.getZ()); return;
        }
        if (missile.getType() != LaunchTableRegistration.MISSILE_CUSTOM_ENTITY.get()) {
            helper.fail("The launcher did not use the ported custom missile entity"); return;
        }
        if (missile.targetX != core.getX() + 64 || missile.targetZ != core.getZ() - 16) {
            helper.fail("The designator target was not used: " + missile.targetX + "/" + missile.targetZ); return;
        }
        missile.discard();

        /* The original scattering: chip * fin modifier of the distance, at most 10 % of 100 blocks. */
        for (int i = 0; i < 10; i++) {
            launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                    missile("mp_c_1", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
            launcher.power = CompactLauncherEntity.MAX_POWER;
            launcher.fuelTank().setFill(10_000);
            launcher.oxidizerTank().setFill(10_000);
            MissileCustomEntity launched = launcher.launchTo(core.getX() + 100, core.getZ());
            if (launched == null) { helper.fail("launchTo returned no missile"); return; }
            int dx = Math.abs(launched.targetX - (core.getX() + 100));
            int dz = Math.abs(launched.targetZ - core.getZ());
            if (dx > 5 || dz > 5) { helper.fail("The launched target is outside the 5% disc: " + dx + "/" + dz); return; }
            launched.discard();
        }

        int[] exact = CompactLauncherEntity.scatterTarget(0, 0, 100, 0, 0F, 1F, 137.5F);
        if (exact[0] != 100 || exact[1] != 0) { helper.fail("A 0% chip must not scatter the target"); return; }
        int[] east = CompactLauncherEntity.scatterTarget(0, 0, 100, 0, 0.1F, 0.5F, 0F);
        int[] north = CompactLauncherEntity.scatterTarget(0, 0, 100, 0, 0.1F, 0.5F, 270F);
        if (east[0] != 95 || east[1] != 0 || north[0] != 100 || north[1] != -5) {
            helper.fail("The chip * fin scatter changed: " + east[0] + "/" + east[1] + " and " + north[0] + "/" + north[1]); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneAcrossThePadLaunchesThroughTheDesignator(GameTestHelper helper) {
        CompactLauncherEntity launcher = launcher(helper);
        if (launcher == null) { helper.fail("The compact launcher has no block entity"); return; }
        loadKeroseneMissile(launcher, "mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_thruster_10_kerosene");
        launcher.power = CompactLauncherEntity.MAX_POWER;
        launcher.fuelTank().setFill(10_000);
        launcher.oxidizerTank().setFill(10_000);

        BlockPos core = launcher.getBlockPos();
        AABB area = new AABB(core).inflate(64D);
        launcher.tick();
        if (!helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area).isEmpty()) {
            helper.fail("The launcher launched without redstone or a designator"); return;
        }

        /* One block outside the original 3 x 3 scan must not power the launcher. */
        BlockPos outside = core.offset(2, 0, 0);
        helper.getLevel().setBlockAndUpdate(outside.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        launcher.setItem(CompactLauncherEntity.SLOT_DESIGNATOR, designator(core.getX() + 64, core.getZ() - 16));
        launcher.tick();
        if (!helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area).isEmpty()) {
            helper.fail("Redstone outside the 3 x 3 footprint triggered a launch"); return;
        }
        if (launcher.power != CompactLauncherEntity.MAX_POWER) { helper.fail("The outside redstone consumed power"); return; }
        helper.getLevel().setBlockAndUpdate(outside.above(), Blocks.AIR.defaultBlockState());

        /* The pad cells of the original scan are the four plates and the core. */
        for (int[] cell : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
            BlockPos padCell = core.offset(cell[0], 0, cell[1]);
            helper.getLevel().setBlockAndUpdate(padCell.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            launcher.tick();
            List<MissileCustomEntity> launched = helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area);
            if (launched.size() != 1) {
                helper.fail("The redstone on pad cell " + cell[0] + "/" + cell[1] + " launched " + launched.size() + " missiles"); return;
            }
            launched.forEach(MissileCustomEntity::discard);
            helper.getLevel().setBlockAndUpdate(padCell.above(), Blocks.AIR.defaultBlockState());
            launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                    missile("mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
            launcher.power = CompactLauncherEntity.MAX_POWER;
            launcher.fuelTank().setFill(10_000);
            launcher.oxidizerTank().setFill(10_000);
        }

        /* A redstone signal without a designator must not consume anything. */
        BlockPos corner = core.offset(1, 0, 1);
        helper.getLevel().setBlockAndUpdate(corner.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        launcher.setItem(CompactLauncherEntity.SLOT_DESIGNATOR, ItemStack.EMPTY);
        launcher.tick();
        if (!helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area).isEmpty()) {
            helper.fail("The launcher launched without a designator"); return;
        }
        if (launcher.power != CompactLauncherEntity.MAX_POWER || launcher.getItem(CompactLauncherEntity.SLOT_MISSILE).isEmpty()) {
            helper.fail("The failed redstone attempt consumed the missile or the power"); return;
        }
        helper.getLevel().setBlockAndUpdate(corner.above(), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuLayoutAndNbtRoundTripKeepTheOriginalValues(GameTestHelper helper) {
        CompactLauncherEntity launcher = launcher(helper);
        if (launcher == null) { helper.fail("The compact launcher has no block entity"); return; }
        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE,
                missile("mp_c_2", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
        launcher.updateTypes();
        launcher.setItem(CompactLauncherEntity.SLOT_DESIGNATOR, designator(7, -7));
        launcher.power = 88_000L;
        launcher.solid = 24_000;
        launcher.fuelTank().setTankType(HbmFluids.KEROSENE);
        launcher.fuelTank().setFill(12_345);
        launcher.oxidizerTank().setTankType(HbmFluids.PEROXIDE);
        launcher.oxidizerTank().setFill(6_789);
        launcher.setCustomName("Compact Test");

        Player player = helper.makeMockPlayer();
        CompactLauncherMenu menu = new CompactLauncherMenu(0, player.getInventory(), launcher, launcher.data());
        if (menu.slots.size() != 44) { helper.fail("The menu has " + menu.slots.size() + " slots instead of 44"); return; }
        int[][] expected = {{26, 36}, {26, 72}, {116, 72}, {134, 72}, {152, 90}, {116, 108}, {116, 90}, {134, 90},
                {8, 140}, {8, 198}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 7, 8, 35};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position"); return;
            }
        }
        if (menu.data().getCount() != CompactLauncherEntity.DATA_COUNT) { helper.fail("The menu data count changed"); return; }
        if (menu.power() != 88_000L || menu.maxPower() != 100_000L || menu.solid() != 24_000
                || menu.maxSolid() != 25_000 || menu.fuelFill() != 12_345 || menu.oxidizerFill() != 6_789
                || menu.fuelColor() != HbmFluids.KEROSENE.getColor()
                || menu.oxidizerColor() != HbmFluids.PEROXIDE.getColor()) {
            helper.fail("The menu does not mirror the launcher state"); return;
        }
        if (!menu.missileValid() || !menu.designatorReady()) { helper.fail("The menu state markers are wrong"); return; }
        if (menu.liquidState() != 1 || menu.oxidizerState() != 1 || menu.solidState() != -1) {
            helper.fail("The menu fuel gauges are wrong"); return;
        }
        if (launcher.getPowerScaled(34) != 29 || launcher.getSolidScaled(52) != 49) {
            helper.fail("The original scaled gauge values changed"); return;
        }
        if (menu.clickMenuButton(player, 0)) { helper.fail("The compact launcher menu must not have buttons"); return; }

        CompoundTag tag = launcher.saveWithoutMetadata();
        if (!tag.contains("items", Tag.TAG_LIST) || !"Compact Test".equals(tag.getString("name"))) {
            helper.fail("The original items/name NBT envelope is missing"); return;
        }
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        if (list.size() != 2) { helper.fail("Expected two stored stacks, got " + list.size()); return; }
        if (tag.getLong("power") != 88_000L || tag.getInt("solidfuel") != 24_000) {
            helper.fail("The original power/solidfuel keys changed"); return;
        }
        if (tag.getInt("fuel") != 12_345 || tag.getInt("oxidizer") != 6_789) {
            helper.fail("The original fuel/oxidizer tank keys changed"); return;
        }

        CompactLauncherEntity loaded = new CompactLauncherEntity(launcher.getBlockPos(), launcher.getBlockState());
        loaded.load(tag);
        if (loaded.power != 88_000L || loaded.solid != 24_000
                || loaded.fuelTank().getFill() != 12_345 || loaded.oxidizerTank().getFill() != 6_789
                || loaded.fuelTank().getTankType() != HbmFluids.KEROSENE
                || loaded.oxidizerTank().getTankType() != HbmFluids.PEROXIDE) {
            helper.fail("The launcher state did not round-trip through NBT"); return;
        }
        if (!"Compact Test".equals(loaded.getCustomName().getString())) { helper.fail("The custom name did not round-trip"); return; }
        if (!ItemStack.matches(launcher.getItem(0), loaded.getItem(0)) || !ItemStack.matches(launcher.getItem(1), loaded.getItem(1))) {
            helper.fail("The stored stacks did not round-trip"); return;
        }
        helper.succeed();
    }

    private static BlockPos skyCore(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(POS);
        return new BlockPos(core.getX(), SKY_Y, core.getZ());
    }

    /** Places the launcher core directly (the placement path is covered by the footprint test). */
    private static CompactLauncherEntity launcher(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        helper.getLevel().getChunk(core.getX() >> 4, core.getZ() >> 4);
        helper.getLevel().setBlockAndUpdate(core, CompactLauncherRegistration.COMPACT_LAUNCHER.get().defaultBlockState());
        CompactLauncherBlock.createParts(helper.getLevel(), core);
        return helper.getLevel().getBlockEntity(core) instanceof CompactLauncherEntity launcher ? launcher : null;
    }

    private static InteractionResult placeLauncher(Player player, BlockPos pos) {
        BlockItem item = (BlockItem) CompactLauncherRegistration.COMPACT_LAUNCHER_ITEM.get();
        return item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static ItemStack missile(String chip, String warhead, String fuselage, String fins, String thruster) {
        return ItemCustomMissile.buildMissile(MissileParts.item(chip), MissileParts.item(warhead),
                MissileParts.item(fuselage), fins == null ? null : MissileParts.item(fins), MissileParts.item(thruster));
    }

    private static ItemStack designator(int x, int z) {
        ItemStack stack = new ItemStack(Missile3Registration.DESIGNATOR.get());
        stack.getOrCreateTag().putInt("xCoord", x);
        stack.getOrCreateTag().putInt("zCoord", z);
        return stack;
    }

    private static void loadKeroseneMissile(CompactLauncherEntity launcher, String chip, String warhead, String fuselage, String thruster) {
        launcher.setItem(CompactLauncherEntity.SLOT_MISSILE, missile(chip, warhead, fuselage, "mp_stability_10_flat", thruster));
        launcher.updateTypes();
    }
}
