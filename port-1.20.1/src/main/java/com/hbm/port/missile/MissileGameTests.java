package com.hbm.port.missile;

import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the missile stage: registration ids, the exact tier 0..2 table, the 3 x 3
 * pad build/dismantle, missile acceptance, fuel mapping, the 100 tick loading sequence, the
 * redstone rising edge, launch resource consumption, the no-missile/no-fuel refusals, NBT, the
 * original VNT damage formula and a live flight to a target that detonates with the tier 1 radius.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MissileGameTests {
    private static final BlockPos CORE = new BlockPos(2, 1, 2);
    private static final float EPSILON = 1.0E-4F;

    private record Expect(MissileType type, MissileItem.MissileTier tier, MissileItem.MissileFormFactor form,
            MissileItem.MissileFuel fuel, int cap, MissileType.Effect effect, float radius, int resolution,
            boolean fire, int count) { }

    private static final Expect[] TABLE = {
            new Expect(MissileType.TEST, MissileItem.MissileTier.TIER0, MissileItem.MissileFormFactor.MICRO,
                    MissileItem.MissileFuel.SOLID, 0, MissileType.Effect.SELLAFIELD, 50F, 0, false, 0),
            new Expect(MissileType.GENERIC, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.V2,
                    MissileItem.MissileFuel.ETHANOL_PEROXIDE, 4_000, MissileType.Effect.STANDARD, 15F, 24, false, 0),
            new Expect(MissileType.DECOY, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.V2,
                    MissileItem.MissileFuel.ETHANOL_PEROXIDE, 4_000, MissileType.Effect.VANILLA, 4F, 0, false, 0),
            new Expect(MissileType.INCENDIARY, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.V2,
                    MissileItem.MissileFuel.ETHANOL_PEROXIDE, 4_000, MissileType.Effect.STANDARD, 15F, 24, true, 0),
            new Expect(MissileType.CLUSTER, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.V2,
                    MissileItem.MissileFuel.ETHANOL_PEROXIDE, 4_000, MissileType.Effect.CLUSTER, 5F, 0, true, 25),
            new Expect(MissileType.BUSTER, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.V2,
                    MissileItem.MissileFuel.ETHANOL_PEROXIDE, 4_000, MissileType.Effect.BUSTER, 5F, 0, true, 15),
            new Expect(MissileType.STRONG, MissileItem.MissileTier.TIER2, MissileItem.MissileFormFactor.STRONG,
                    MissileItem.MissileFuel.KEROSENE_PEROXIDE, 8_000, MissileType.Effect.STANDARD, 30F, 32, false, 0),
            new Expect(MissileType.INCENDIARY_STRONG, MissileItem.MissileTier.TIER2, MissileItem.MissileFormFactor.STRONG,
                    MissileItem.MissileFuel.KEROSENE_PEROXIDE, 8_000, MissileType.Effect.STANDARD, 30F, 32, true, 0),
            new Expect(MissileType.CLUSTER_STRONG, MissileItem.MissileTier.TIER2, MissileItem.MissileFormFactor.STRONG,
                    MissileItem.MissileFuel.KEROSENE_PEROXIDE, 8_000, MissileType.Effect.CLUSTER, 15F, 0, true, 50),
            new Expect(MissileType.BUSTER_STRONG, MissileItem.MissileTier.TIER2, MissileItem.MissileFormFactor.STRONG,
                    MissileItem.MissileFuel.KEROSENE_PEROXIDE, 8_000, MissileType.Effect.BUSTER, 7.5F, 0, true, 20)};

    @GameTest(template = "empty")
    public static void missilesAreRegisteredWithTheOriginalIds(GameTestHelper helper) {
        if (MissileType.values().length != TABLE.length) {
            helper.fail("Expected " + TABLE.length + " conventional missiles, got " + MissileType.values().length); return;
        }
        for (Expect expect : TABLE) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.type.id());
            if (BuiltInRegistries.ITEM.get(id) != MissileRegistration.item(expect.type)) {
                helper.fail("Missile item is not registered under " + id); return;
            }
            ItemStack stack = new ItemStack(MissileRegistration.item(expect.type));
            if (stack.getMaxStackSize() != 1) { helper.fail(expect.type.id() + " is not stack size 1"); return; }
            if (!(stack.getItem() instanceof MissileItem item) || item.missileType != expect.type) {
                helper.fail(expect.type.id() + " does not carry its MissileType"); return;
            }
        }
        if (!BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, "launch_pad"))
                || !BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, "launch_pad_part"))) {
            helper.fail("Launch pad blocks are not registered"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, "entity_missile")).isEmpty()
                || BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, "entity_missile_cluster")).isEmpty()) {
            helper.fail("Missile entity types are not registered"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missileTableMatchesTheOriginalValues(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            MissileType type = expect.type;
            if (type.tier() != expect.tier || type.formFactor() != expect.form
                    || type.fuel() != expect.fuel || type.fuelCap() != expect.cap) {
                helper.fail(type.id() + " tier/form/fuel data changed"); return;
            }
            if (type.effect() != expect.effect || Math.abs(type.radius() - expect.radius) > EPSILON
                    || type.resolution() != expect.resolution || type.fire() != expect.fire
                    || type.count() != expect.count) {
                helper.fail(type.id() + " warhead values changed"); return;
            }
            if (type.launchable() != true || type.isCluster() != (expect.effect == MissileType.Effect.CLUSTER)) {
                helper.fail(type.id() + " launchable/cluster flags changed"); return;
            }
        }
        if (Math.abs(MissileEffects.damageAt(15F, 0D, 1D, MissileEffects.RANGE_MOD) - 481F) > EPSILON
                || Math.abs(MissileEffects.damageAt(30F, 0D, 1D, MissileEffects.RANGE_MOD) - 961F) > EPSILON
                || Math.abs(MissileEffects.damageAt(15F, 0.5D, 1D, MissileEffects.RANGE_MOD) - 181F) > EPSILON) {
            helper.fail("EntityProcessorCross damage formula changed: "
                    + MissileEffects.damageAt(15F, 0D, 1D, MissileEffects.RANGE_MOD) + " / "
                    + MissileEffects.damageAt(30F, 0D, 1D, MissileEffects.RANGE_MOD)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padAcceptsMissilesAndMapsTheirFuel(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        ItemStack generic = new ItemStack(MissileRegistration.item(MissileType.GENERIC));
        if (!pad.canPlaceItem(LaunchPadEntity.SLOT_MISSILE, generic)
                || pad.canPlaceItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(Items.DIRT))) {
            helper.fail("The missile slot does not accept exclusively missiles"); return;
        }
        if (pad.canPlaceItem(LaunchPadEntity.SLOT_DESIGNATOR, new ItemStack(Items.DIRT))
                || pad.canPlaceItem(LaunchPadEntity.SLOT_BATTERY, new ItemStack(Items.REDSTONE))) {
            helper.fail("The designator/battery slots accept non-battery items"); return;
        }
        if (!pad.canPlaceItem(LaunchPadEntity.SLOT_BATTERY, new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))) {
            helper.fail("The battery slot rejects a battery item"); return;
        }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, generic);
        pad.tick();
        if (pad.fuelTank().getTankType() != HbmFluids.KEROSENE
                || pad.oxidizerTank().getTankType() != HbmFluids.PEROXIDE) {
            helper.fail("V2 fuel did not map to KEROSENE/PEROXIDE (ETHANOL is not ported)"); return;
        }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.STRONG)));
        pad.tick();
        if (pad.fuelTank().getTankType() != HbmFluids.KEROSENE
                || pad.oxidizerTank().getTankType() != HbmFluids.PEROXIDE) {
            helper.fail("Strong fuel did not map to KEROSENE/PEROXIDE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padRunsTheOriginalLoadingSequenceAndLaunches(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.GENERIC)));
        pad.tick();
        pad.setPower(LaunchPadEntity.LAUNCH_POWER);
        pad.fuelTank().setFill(4_000);
        pad.oxidizerTank().setFill(4_000);
        pad.setDelay(LaunchPadEntity.LOADING_DELAY);

        if (!pad.isMissileValid() || !pad.hasFuel() || pad.canLaunch()) {
            helper.fail("The pad is not in the original loading state"); return;
        }
        pad.tick();
        if (pad.delay() != 99 || pad.state() != LaunchPadEntity.STATE_LOADING) {
            helper.fail("The first tick did not count 100 -> 99 in LOADING, delay=" + pad.delay()
                    + " state=" + pad.state()); return;
        }
        for (int i = 0; i < 99; i++) pad.tick();
        if (pad.delay() != 0 || pad.state() != LaunchPadEntity.STATE_READY || !pad.canLaunch()) {
            helper.fail("The pad did not reach READY after 100 ticks: delay=" + pad.delay()
                    + " state=" + pad.state()); return;
        }

        BlockPos core = pad.getBlockPos();
        if (!pad.launchFromTarget()) { helper.fail("The ready pad refused to launch"); return; }
        List<MissileEntity> missiles = helper.getLevel().getEntitiesOfClass(MissileEntity.class,
                new AABB(core.getX() - 4D, core.getY() - 4D, core.getZ() - 4D, core.getX() + 4D, core.getY() + 4D, core.getZ() + 4D));
        if (missiles.size() != 1) { helper.fail("Expected one missile entity, got " + missiles.size()); return; }
        MissileEntity missile = missiles.get(0);
        if (missile.getMissileType() != MissileType.GENERIC
                || Math.abs(missile.getX() - (core.getX() + 0.5D)) > EPSILON
                || Math.abs(missile.getY() - (core.getY() + 1D)) > EPSILON
                || Math.abs(missile.getZ() - (core.getZ() + 0.5D)) > EPSILON) {
            helper.fail("The spawned missile is not the original pad-offset missile"); return;
        }
        if (pad.getPower() != 0L || pad.fuelTank().getFill() != 0 || pad.oxidizerTank().getFill() != 0) {
            helper.fail("The launch did not consume 75,000 HE and both fuel caps"); return;
        }
        if (!pad.getItem(LaunchPadEntity.SLOT_MISSILE).isEmpty() || pad.delay() != LaunchPadEntity.LOADING_DELAY) {
            helper.fail("The launch did not consume the missile / reset the delay"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padRefusesWithoutMissileOrFuel(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        long before = pad.getPower();
        if (pad.launchFromTarget()) { helper.fail("An empty pad launched a missile"); return; }

        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.GENERIC)));
        pad.tick();
        pad.setPower(LaunchPadEntity.LAUNCH_POWER);
        if (pad.canLaunch() || pad.launchFromTarget()) {
            helper.fail("The pad launched without fuel"); return;
        }
        if (pad.getItem(LaunchPadEntity.SLOT_MISSILE).isEmpty() || pad.getPower() != LaunchPadEntity.LAUNCH_POWER) {
            helper.fail("A refused launch consumed resources"); return;
        }
        pad.fuelTank().setFill(4_000);
        pad.oxidizerTank().setFill(4_000);
        pad.setPower(LaunchPadEntity.LAUNCH_POWER - 1L);
        if (pad.canLaunch() || pad.launchFromTarget()) { helper.fail("The pad launched below 75,000 HE"); return; }

        pad.setPower(LaunchPadEntity.LAUNCH_POWER);
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.TEST)));
        pad.tick();
        pad.setDelay(LaunchPadEntity.LOADING_DELAY);
        if (pad.canLaunch()) { helper.fail("The loading delay did not block the launch"); return; }
        pad.setDelay(0);
        if (!pad.canLaunch()) { helper.fail("A solid-fuel missile still demanded fluid"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padLoadsFluidContainers(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.GENERIC)));
        pad.tick();
        ItemStack ethanol = FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.KEROSENE);
        pad.setItem(LaunchPadEntity.SLOT_FUEL_IN, ethanol.copy());
        pad.tick();
        if (pad.fuelTank().getFill() != 1_000) {
            helper.fail("The fuel container did not empty 1,000 mB into the tank, fill=" + pad.fuelTank().getFill()); return;
        }
        if (!pad.getItem(LaunchPadEntity.SLOT_FUEL_IN).isEmpty()
                || !pad.getItem(LaunchPadEntity.SLOT_FUEL_OUT).is(ContainerRegistration.FLUID_TANK_EMPTY)) {
            helper.fail("The emptied container was not moved to the output slot: in="
                    + pad.getItem(LaunchPadEntity.SLOT_FUEL_IN) + " out=" + pad.getItem(LaunchPadEntity.SLOT_FUEL_OUT)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padNbtRoundTrips(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.STRONG)));
        pad.tick();
        pad.setPower(54_321L);
        pad.fuelTank().setFill(7_000);
        pad.oxidizerTank().setFill(6_000);
        pad.setTarget(1_234, -567);
        pad.setDelay(42);
        CompoundTag tag = pad.saveWithoutMetadata();
        LaunchPadEntity loaded = new LaunchPadEntity(pad.getBlockPos(), pad.getBlockState());
        loaded.load(tag);
        if (loaded.getPower() != 54_321L || loaded.targetX() != 1_234 || loaded.targetZ() != -567
                || loaded.delay() != 42) {
            helper.fail("Pad scalar NBT changed"); return;
        }
        if (loaded.fuelTank().getTankType() != HbmFluids.KEROSENE
                || loaded.oxidizerTank().getTankType() != HbmFluids.PEROXIDE
                || loaded.fuelTank().getFill() != 7_000 || loaded.oxidizerTank().getFill() != 6_000) {
            helper.fail("Pad tank NBT changed"); return;
        }
        if (!(loaded.getItem(LaunchPadEntity.SLOT_MISSILE).getItem() instanceof MissileItem item)
                || item.missileType != MissileType.STRONG) {
            helper.fail("Pad inventory NBT changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneRisingEdgeLaunches(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.GENERIC)));
        pad.tick();
        pad.setPower(LaunchPadEntity.LAUNCH_POWER);
        pad.fuelTank().setFill(4_000);
        pad.oxidizerTank().setFill(4_000);
        pad.setDelay(0);
        BlockPos core = pad.getBlockPos();

        helper.getLevel().setBlockAndUpdate(core.east(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        pad.tick();
        List<MissileEntity> missiles = helper.getLevel().getEntitiesOfClass(MissileEntity.class, new AABB(core.getX() - 4D, core.getY() - 4D, core.getZ() - 4D, core.getX() + 4D, core.getY() + 4D, core.getZ() + 4D));
        if (missiles.size() != 1) { helper.fail("The redstone rising edge did not launch, missiles=" + missiles.size()); return; }

        /* A held signal must not launch a second missile: no missile is loaded any more. */
        helper.getLevel().setBlockAndUpdate(core.east(2), Blocks.AIR.defaultBlockState());
        pad.tick();
        helper.getLevel().setBlockAndUpdate(core.east(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        pad.tick();
        MissileEntity launched = missiles.get(0);
        /* The shared test grid puts other pads' missiles nearby, so only this pad's column counts. */
        List<MissileEntity> after = helper.getLevel().getEntitiesOfClass(MissileEntity.class, new AABB(core.getX() - 8D, core.getY() - 8D, core.getZ() - 8D, core.getX() + 8D, core.getY() + 8D, core.getZ() + 8D))
                .stream().filter(e -> e.distanceToSqr(core.getX() + 0.5D, core.getY() + 1D, core.getZ() + 0.5D) < 9D).toList();
        if (after.stream().anyMatch(e -> e != launched)) {
            helper.fail("The pad launched without a loaded missile: core=" + core + " first="
                    + launched.position() + " "
                    + after.stream().map(e -> e.getType() + "@" + e.position() + " slot="
                            + pad.getItem(LaunchPadEntity.SLOT_MISSILE)).toList());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padBuildsAndDismantlesTheThreeByThreeFootprint(GameTestHelper helper) {
        LaunchPadEntity pad = buildPad(helper);
        if (pad == null) { helper.fail("Launch pad core was not created"); return; }
        BlockPos core = pad.getBlockPos();
        for (int i = 0; i < LaunchPadPartBlock.DX.length; i++) {
            BlockPos part = LaunchPadPartBlock.part(core, i);
            BlockState state = helper.getLevel().getBlockState(part);
            // dummyable3: only the four corner makeExtra cells carry a proxy entity, like the
            // original; the edge cells have none.
            boolean corner = LaunchPadPartBlock.CORNERS.contains(i);
            boolean hasProxy = helper.getLevel().getBlockEntity(part) instanceof LaunchPadPartEntity;
            if (!state.is(MissileRegistration.LAUNCH_PAD_PART.get())
                    || state.getValue(LaunchPadPartBlock.PART) != i
                    || hasProxy != corner) {
                helper.fail("Pad part " + i + " is missing or malformed"); return;
            }
        }
        helper.getLevel().destroyBlock(LaunchPadPartBlock.part(core, 4), false);
        for (int i = 0; i < LaunchPadPartBlock.DX.length; i++) {
            if (!helper.getLevel().getBlockState(LaunchPadPartBlock.part(core, i)).isAir()) {
                helper.fail("Breaking one part left part " + i + " behind"); return;
            }
        }
        if (!helper.getLevel().getBlockState(core).isAir()) { helper.fail("Breaking a part left the core behind"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missileFliesToTargetAndDetonatesWithTheOriginalRadius(GameTestHelper helper) {
        BlockPos base = remoteBase(helper);
        buildPlatform(helper, base, 32);
        Level level = helper.getLevel();
        if (!level.getBlockState(base.below()).is(Blocks.STONE)) {
            helper.fail("The test platform was not placed at " + base.below()); return;
        }
        MissileEntity missile = new MissileEntity(level, base.getX() + 0.5D, base.getY() + 10D, base.getZ() + 0.5D,
                base.getX() + 20, base.getZ(), MissileType.GENERIC);

        double lastX = missile.getX(), lastZ = missile.getZ();
        for (int i = 0; i < 400 && !missile.isRemoved(); i++) {
            lastX = missile.getX(); lastZ = missile.getZ();
            missile.tick();
        }
        if (!missile.isRemoved()) {
            helper.fail("The missile did not impact within 400 ticks: pos=" + missile.getX() + "/" + missile.getY()
                    + "/" + missile.getZ() + " motion=" + missile.getDeltaMovement()
                    + " velocity=" + missile.velocity); return;
        }
        if (Math.abs(lastX - (base.getX() + 20)) > 8D || Math.abs(lastZ - base.getZ()) > 8D) {
            helper.fail("The missile impacted away from the target: " + lastX + "/" + lastZ); return;
        }
        BlockPos crater = new BlockPos((int) Math.floor(lastX), base.getY() - 1, (int) Math.floor(lastZ));
        if (!level.getBlockState(crater).isAir()) {
            helper.fail("The 15F explosion did not remove the impact block at " + crater); return;
        }
        BlockPos far = crater.offset(-25, 0, 0);
        if (!level.getBlockState(far).is(Blocks.STONE)) {
            helper.fail("The 15F explosion reached 25 blocks away at " + far); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void standardExplosionUsesTheOriginalRadiusAndDamage(GameTestHelper helper) {
        BlockPos base = remoteBase(helper);
        buildPlatform(helper, base, 32);
        Level level = helper.getLevel();
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) { helper.fail("Could not create the damage target"); return; }
        zombie.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        level.addFreshEntity(zombie);

        MissileEffects.standard(level, base.getX() + 0.5D, base.getY() + 0.5D, base.getZ() + 0.5D, 15F, 24, false);
        if (zombie.isAlive()) { helper.fail("The 15F ExplosionVNT did not kill the centre target"); return; }
        if (!level.getBlockState(base.below()).isAir()) {
            helper.fail("The 15F explosion did not remove the centre block"); return;
        }
        if (!level.getBlockState(base.below().offset(25, 0, 0)).is(Blocks.STONE)) {
            helper.fail("The 15F explosion exceeded its 15 block radius"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missileNbtRoundTrips(GameTestHelper helper) {
        BlockPos base = remoteBase(helper);
        MissileEntity missile = new MissileEntity(helper.getLevel(), base.getX() + 0.5D, base.getY() + 1D,
                base.getZ() + 0.5D, base.getX() + 12, base.getZ() + 3, MissileType.STRONG);
        for (int i = 0; i < 10; i++) missile.tick();
        CompoundTag tag = new CompoundTag();
        missile.saveWithoutId(tag);

        MissileEntity loaded = new MissileEntity(helper.getLevel(), 0.5D, 1D, 0.5D, 0, 0, MissileType.GENERIC);
        loaded.load(tag);
        if (loaded.getMissileType() != MissileType.STRONG || loaded.targetX != base.getX() + 12
                || loaded.targetZ != base.getZ() + 3 || Math.abs(loaded.velocity - missile.velocity) > 1.0E-9D) {
            helper.fail("Missile scalar NBT changed"); return;
        }
        if (Math.abs(loaded.getDeltaMovement().y - missile.getDeltaMovement().y) > 1.0E-9D
                || Math.abs(loaded.getX() - missile.getX()) > 1.0E-9D) {
            helper.fail("Missile motion/position NBT changed"); return;
        }
        helper.succeed();
    }

    private static LaunchPadEntity buildPad(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(CORE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) level.setBlockAndUpdate(core.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
        }
        BlockState state = MissileRegistration.LAUNCH_PAD.get().defaultBlockState()
                .setValue(LaunchPadBlock.FACING, Direction.SOUTH);
        // dummyable3: setPlacedBy takes the clicked anchor; the core sits one cell behind it.
        BlockPos anchor = core.relative(Direction.SOUTH, LaunchPadBlock.SHAPE.offset());
        level.setBlockAndUpdate(anchor, state);
        ((LaunchPadBlock) state.getBlock()).setPlacedBy(level, anchor, state, null, ItemStack.EMPTY);
        return level.getBlockEntity(core) instanceof LaunchPadEntity pad ? pad : null;
    }

    /** Open sky above the terrain, far above every test template. */
    private static BlockPos remoteBase(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        return new BlockPos(core.getX(), 200, core.getZ());
    }

    private static void buildPlatform(GameTestHelper helper, BlockPos base, int radius) {
        Level level = helper.getLevel();
        int y = base.getY() - 1;
        level.getChunk((base.getX() - radius) >> 4, (base.getZ() - radius) >> 4);
        level.getChunk((base.getX() + radius) >> 4, (base.getZ() + radius) >> 4);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 0; dy <= 16; dy++) {
                    level.setBlockAndUpdate(new BlockPos(base.getX() + dx, base.getY() + dy, base.getZ() + dz),
                            Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(new BlockPos(base.getX() + dx, y, base.getZ() + dz), Blocks.STONE.defaultBlockState());
            }
        }
    }
}
