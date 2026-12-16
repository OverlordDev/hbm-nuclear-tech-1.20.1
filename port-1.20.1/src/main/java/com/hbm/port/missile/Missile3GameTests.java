package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.deco.DecoRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the tier 3 missile stage: the four large conventional missiles with their
 * exact original warhead table, debris and rare drops, the 9 x 9 large launch pad with its erector
 * sequence and 75,000 HE / 12,000 mB launch cost, the 3 x 3 rusted pad with its launch code/key/
 * designator gate, the designator items and the NBT round trips of both pads and the missile.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Missile3GameTests {
    private static final BlockPos CORE = new BlockPos(2, 1, 2);
    private static final float EPSILON = 1.0E-4F;

    private record Expect(Missile3Type type, MissileType.Effect effect, float radius, int resolution,
            boolean fire, int count, int igniteAll, int igniteFlammable) { }

    private static final Expect[] TABLE = {
            new Expect(Missile3Type.BURST, MissileType.Effect.STANDARD, 50F, 48, false, 0, 0, 0),
            new Expect(Missile3Type.INFERNO, MissileType.Effect.STANDARD, 50F, 48, true, 0, 10, 25),
            new Expect(Missile3Type.RAIN, MissileType.Effect.CLUSTER, 25F, 0, true, 100, 0, 0),
            new Expect(Missile3Type.DRILL, MissileType.Effect.DRILL, 10F, 0, false, 30, 0, 0)};

    @GameTest(template = "empty")
    public static void tier3ItemsAndBlocksAreRegistered(GameTestHelper helper) {
        if (Missile3Type.values().length != TABLE.length) {
            helper.fail("Expected " + TABLE.length + " tier 3 missiles, got " + Missile3Type.values().length); return;
        }
        for (Expect expect : TABLE) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.type.id());
            if (BuiltInRegistries.ITEM.get(id) != Missile3Registration.item(expect.type)) {
                helper.fail("Tier 3 missile item is not registered under " + id); return;
            }
            ItemStack stack = new ItemStack(Missile3Registration.item(expect.type));
            if (stack.getMaxStackSize() != 1) { helper.fail(expect.type.id() + " is not stack size 1"); return; }
            if (!(stack.getItem() instanceof MissileItem item) || item.profile != expect.type || item.missileType != null) {
                helper.fail(expect.type.id() + " does not carry its Missile3Type profile"); return;
            }
        }
        for (String id : new String[]{"warhead_generic_large", "warhead_incendiary_large", "warhead_cluster_large",
                "warhead_buster_large", "thruster_large", "designator", "designator_range", "designator_manual",
                "launch_code", "launch_key", "missile_doomsday_rusted", "launch_pad_large", "launch_pad_rusted"}) {
            if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) {
                helper.fail("Item is not registered: " + id); return;
            }
        }
        for (String id : new String[]{"launch_pad_large", "launch_pad_large_part", "launch_pad_rusted", "launch_pad_rusted_part"}) {
            if (!BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) {
                helper.fail("Block is not registered: " + id); return;
            }
        }
        if (BuiltInRegistries.MENU.getOptional(new ResourceLocation(HbmPort.MOD_ID, "launch_pad_rusted")).isEmpty()) {
            helper.fail("The rusted pad menu is not registered"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, "launch_pad_large")).isEmpty()
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, "launch_pad_rusted")).isEmpty()
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, "pad_part")).isEmpty()) {
            helper.fail("A tier 3 pad block entity type is not registered"); return;
        }
        if (MissileProfiles.indexOf(Missile3Type.BURST) != MissileType.values().length) {
            helper.fail("Tier 3 profiles do not follow the tier 0..2 range"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tier3TableMatchesTheOriginalValues(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            Missile3Type type = expect.type;
            if (type.tier() != MissileItem.MissileTier.TIER3
                    || type.formFactor() != MissileItem.MissileFormFactor.HUGE
                    || type.fuel() != MissileItem.MissileFuel.KEROSENE_LOXY
                    || type.fuelCap() != 12_000 || type.fuelCap() != Missile3Type.FUEL_CAP) {
                helper.fail(type.id() + " tier/form/fuel data changed"); return;
            }
            if (!type.launchable() || type.fuel().defaultCap != 12_000) {
                helper.fail(type.id() + " launchable/fuel default changed"); return;
            }
            if (type.effect() != expect.effect || Math.abs(type.radius() - expect.radius) > EPSILON
                    || type.resolution() != expect.resolution || type.fire() != expect.fire
                    || type.count() != expect.count || type.igniteAll() != expect.igniteAll
                    || type.igniteFlammable() != expect.igniteFlammable) {
                helper.fail(type.id() + " warhead values changed"); return;
            }
            if (type.isCluster() != (expect.effect == MissileType.Effect.CLUSTER)) {
                helper.fail(type.id() + " cluster flag changed"); return;
            }
        }
        /* EntityProcessorCross at 50F: size = 50 * 2 * 2, damage = (k^2 + k) / 2 * 8 * size + 1. */
        if (Math.abs(MissileEffects.damageAt(50F, 0D, 1D, MissileEffects.RANGE_MOD) - 1_601F) > EPSILON
                || Math.abs(MissileEffects.damageAt(50F, 0.5D, 1D, MissileEffects.RANGE_MOD) - 601F) > EPSILON) {
            helper.fail("The 50F damage formula changed: "
                    + MissileEffects.damageAt(50F, 0D, 1D, MissileEffects.RANGE_MOD) + " / "
                    + MissileEffects.damageAt(50F, 0.5D, 1D, MissileEffects.RANGE_MOD)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tier3DebrisAndRareDropMatchTheOriginal(GameTestHelper helper) {
        for (Missile3Type type : Missile3Type.values()) {
            List<ItemStack> debris = type.debris();
            if (debris.size() != 3
                    || !debris.get(0).is(HbmPort.PLATE_STEEL.get()) || debris.get(0).getCount() != 16
                    || !debris.get(1).is(HbmPort.PLATE_TITANIUM.get()) || debris.get(1).getCount() != 10
                    || !debris.get(2).is(Missile3Registration.THRUSTER_LARGE.get()) || debris.get(2).getCount() != 1) {
                helper.fail(type.id() + " debris list changed"); return;
            }
        }
        String[][] rare = {
                {"warhead_generic_large"}, {"warhead_incendiary_large"},
                {"warhead_cluster_large"}, {"warhead_buster_large"}};
        for (int i = 0; i < TABLE.length; i++) {
            Missile3Type type = TABLE[i].type();
            ResourceLocation expected = new ResourceLocation(HbmPort.MOD_ID, rare[i][0]);
            if (!BuiltInRegistries.ITEM.getKey(type.rareDrop().getItem()).equals(expected)) {
                helper.fail(type.id() + " rare drop is not " + expected); return;
            }
        }
        ItemStack inert = new ItemStack(Missile3Registration.MISSILE_DOOMSDAY_RUSTED.get());
        if (!(inert.getItem() instanceof MissileItem item) || item.profile != null
                || item.missileType != null || inert.getMaxStackSize() != 1) {
            helper.fail("The damaged doomsday missile is not the inert tier 4 item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void largePadLaunchesATier3MissileWithTheOriginalValues(GameTestHelper helper) {
        LaunchPadLargeEntity pad = buildLargePad(helper);
        if (pad == null) { helper.fail("Large pad core was not created"); return; }
        if (LaunchPadLargeEntity.SLOT_COUNT != 7 || LaunchPadLargeEntity.TANK_CAPACITY != 24_000
                || LaunchPadLargeEntity.MAX_POWER != 100_000L || LaunchPadLargeEntity.LAUNCH_POWER != 75_000L
                || LaunchPadLargeEntity.PHASE_DELAY != 20) {
            helper.fail("Large pad constants changed"); return;
        }
        if (!pad.canPlaceItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(Missile3Registration.item(Missile3Type.BURST)))
                || !pad.canPlaceItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(MissileRegistration.item(MissileType.GENERIC)))
                || pad.canPlaceItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(net.minecraft.world.item.Items.DIRT))
                || pad.canPlaceItem(LaunchPadLargeEntity.SLOT_MISSILE,
                        new ItemStack(Missile3Registration.MISSILE_DOOMSDAY_RUSTED.get()))) {
            helper.fail("The large pad missile slot rules changed"); return;
        }
        pad.setItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(Missile3Registration.item(Missile3Type.BURST)));
        pad.tick();
        if (pad.fuelTank().getTankType() != HbmFluids.KEROSENE || pad.oxidizerTank().getTankType() != HbmFluids.OXYGEN) {
            helper.fail("HUGE fuel did not map to KEROSENE/OXYGEN"); return;
        }
        if (pad.hasFuel()) { helper.fail("The pad reported fuel without energy or fluid"); return; }
        pad.setPower(LaunchPadLargeEntity.LAUNCH_POWER);
        pad.fuelTank().setFill(12_000);
        pad.oxidizerTank().setFill(12_000);
        if (!pad.hasFuel()) { helper.fail("12,000 mB per side is not enough fuel for a HUGE missile"); return; }
        if (pad.canLaunch()) { helper.fail("The pad launched before the erector cycle"); return; }

        if (pad.launchFromTarget()) { helper.fail("The pad launched while the erector was not ready"); return; }
        if (!pad.getItem(LaunchPadLargeEntity.SLOT_MISSILE).is(Missile3Registration.item(Missile3Type.BURST))) {
            helper.fail("A refused launch consumed the missile"); return;
        }

        for (int i = 0; i < 400 && !pad.canLaunch(); i++) pad.tick();
        if (!pad.isReadyForLaunch() || !pad.canLaunch()) {
            helper.fail("The erector did not reach the launch position: erected=" + pad.erected
                    + " readyToLoad=" + pad.readyToLoad + " lift=" + pad.lift() + " erector=" + pad.erector()
                    + " delay=" + pad.delay()); return;
        }
        BlockPos core = pad.getBlockPos();
        if (!pad.launchFromTarget()) { helper.fail("The ready large pad refused to launch"); return; }
        List<MissileEntity> missiles = helper.getLevel().getEntitiesOfClass(MissileEntity.class,
                new AABB(core.getX() - 6D, core.getY() - 2D, core.getZ() - 6D,
                        core.getX() + 6D, core.getY() + 8D, core.getZ() + 6D));
        if (missiles.size() != 1) { helper.fail("Expected one missile entity, got " + missiles.size()); return; }
        MissileEntity missile = missiles.get(0);
        if (missile.getProfile() != Missile3Type.BURST
                || Math.abs(missile.getX() - (core.getX() + 0.5D)) > EPSILON
                || Math.abs(missile.getY() - (core.getY() + 2D)) > EPSILON
                || Math.abs(missile.getZ() - (core.getZ() + 0.5D)) > EPSILON) {
            helper.fail("The missile is not the original launch-offset-2 missile of the pad"); return;
        }
        if (pad.getPower() != 0L || pad.fuelTank().getFill() != 0 || pad.oxidizerTank().getFill() != 0) {
            helper.fail("The launch did not consume 75,000 HE and both 12,000 mB fuel sides"); return;
        }
        if (!pad.getItem(LaunchPadLargeEntity.SLOT_MISSILE).isEmpty() || pad.erected) {
            helper.fail("The launch did not consume the missile or clear the erected flag"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void largePadErectorSequenceNeedsSeventyFiveThousandPower(GameTestHelper helper) {
        LaunchPadLargeEntity pad = buildLargePad(helper);
        if (pad == null) { helper.fail("Large pad core was not created"); return; }
        pad.setItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(Missile3Registration.item(Missile3Type.RAIN)));
        pad.tick();
        pad.fuelTank().setFill(12_000);
        pad.oxidizerTank().setFill(12_000);
        pad.setPower(LaunchPadLargeEntity.LAUNCH_POWER - 1L);
        for (int i = 0; i < 80; i++) pad.tick();
        if (pad.lift() != LaunchPadLargeEntity.LIFT_START || pad.erector() != LaunchPadLargeEntity.ERECTOR_START
                || pad.erected) {
            helper.fail("The erector moved below 75,000 HE"); return;
        }
        pad.setPower(LaunchPadLargeEntity.LAUNCH_POWER);
        pad.tick();
        if (pad.delay() != LaunchPadLargeEntity.PHASE_DELAY - 1) {
            helper.fail("The phase delay did not start counting: " + pad.delay()); return;
        }
        for (int i = 0; i < 19; i++) pad.tick();
        if (pad.delay() != 0) { helper.fail("The phase delay did not reach zero: " + pad.delay()); return; }
        pad.tick();
        if (pad.erector() >= LaunchPadLargeEntity.ERECTOR_START) {
            helper.fail("The erector did not start lowering: " + pad.erector()); return;
        }
        for (int i = 0; i < 400 && !pad.erected; i++) pad.tick();
        if (!pad.erected || !pad.readyToLoad) { helper.fail("The erector never erected the missile"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void largePadBuildsAndDismantlesTheNineByNineFootprint(GameTestHelper helper) {
        LaunchPadLargeEntity pad = buildLargePad(helper);
        if (pad == null) { helper.fail("Large pad core was not created"); return; }
        BlockPos core = pad.getBlockPos();
        if (PadPartBlock.count(true) != 80) { helper.fail("The large footprint is not 9 x 9 - 1"); return; }
        for (int i = 0; i < PadPartBlock.count(true); i++) {
            BlockPos part = core.offset(PadPartBlock.offsetX(true, i), 0, PadPartBlock.offsetZ(true, i));
            BlockState state = helper.getLevel().getBlockState(part);
            if (!state.is(Missile3Registration.LAUNCH_PAD_LARGE_PART.get()) || state.getValue(PadPartBlock.PART) != i
                    || !(helper.getLevel().getBlockEntity(part) instanceof PadPartEntity)) {
                helper.fail("Large pad part " + i + " is missing or malformed at " + part); return;
            }
            int dx = part.getX() - core.getX(), dz = part.getZ() - core.getZ();
            if (Math.abs(dx) > 4 || Math.abs(dz) > 4 || (dx == 0 && dz == 0)) {
                helper.fail("Part " + i + " is outside the 9 x 9 footprint"); return;
            }
        }
        if (!helper.getLevel().getBlockState(core.offset(4, 0, 0)).is(Missile3Registration.LAUNCH_PAD_LARGE_PART.get())
                || !helper.getLevel().getBlockState(core.offset(-4, 0, 0)).is(Missile3Registration.LAUNCH_PAD_LARGE_PART.get())) {
            helper.fail("The original makeExtra cells are not part of the footprint"); return;
        }
        helper.getLevel().destroyBlock(core.offset(2, 0, 2), false);
        if (!helper.getLevel().getBlockState(core).isAir()) { helper.fail("Breaking a part left the core behind"); return; }
        for (int i = 0; i < PadPartBlock.count(true); i++) {
            BlockPos part = core.offset(PadPartBlock.offsetX(true, i), 0, PadPartBlock.offsetZ(true, i));
            if (!helper.getLevel().getBlockState(part).isAir()) {
                helper.fail("Breaking one part left part " + i + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rustedPadMatchesTheOriginalGateAndFootprint(GameTestHelper helper) {
        LaunchPadRustedEntity pad = buildRustedPad(helper);
        if (pad == null) { helper.fail("Rusted pad core was not created"); return; }
        if (LaunchPadRustedEntity.SLOT_COUNT != 4 || PadPartBlock.count(false) != 8) {
            helper.fail("The rusted pad is not the original 4 slot / 3 x 3 pad"); return;
        }
        BlockPos core = pad.getBlockPos();
        for (int i = 0; i < 8; i++) {
            BlockPos part = core.offset(PadPartBlock.offsetX(false, i), 0, PadPartBlock.offsetZ(false, i));
            if (!helper.getLevel().getBlockState(part).is(Missile3Registration.LAUNCH_PAD_RUSTED_PART.get())) {
                helper.fail("Rusted pad part " + i + " is missing"); return;
            }
            if (helper.getLevel().getBlockEntity(part) != null) {
                helper.fail("The rusted pad part " + i + " has a proxy the original did not have"); return;
            }
        }
        if (pad.launch() != LaunchPadRustedEntity.Result.MISSING_COMPONENT) {
            helper.fail("An empty rusted pad reported a launch"); return;
        }
        pad.setMissileLoaded(true);
        if (pad.launch() != LaunchPadRustedEntity.Result.MISSING_COMPONENT) {
            helper.fail("A locked missile launched without the launch code"); return;
        }
        pad.setItem(LaunchPadRustedEntity.SLOT_CODE, new ItemStack(Missile3Registration.LAUNCH_CODE.get()));
        if (pad.launch() != LaunchPadRustedEntity.Result.MISSING_COMPONENT) {
            helper.fail("A locked missile launched without the launch key"); return;
        }
        pad.setItem(LaunchPadRustedEntity.SLOT_KEY, new ItemStack(Missile3Registration.LAUNCH_KEY.get()));
        ItemStack designator = new ItemStack(Missile3Registration.DESIGNATOR.get());
        if (pad.launch() != LaunchPadRustedEntity.Result.MISSING_COMPONENT) {
            helper.fail("A locked missile launched without a ready designator"); return;
        }
        DesignatorItem designatorItem = (DesignatorItem) Missile3Registration.DESIGNATOR.get();
        designatorItem.setTarget(designator, null, 400, -400);
        pad.setItem(LaunchPadRustedEntity.SLOT_DESIGNATOR, designator);
        /* fxentities1: the rusted pad now launches the original EntityMissileDoomsdayRusted. */
        if (pad.launch() != LaunchPadRustedEntity.Result.LAUNCHED) {
            helper.fail("The complete gate did not launch the doomsday missile"); return;
        }
        MissileEntity rusted = helper.getLevel().getEntitiesOfClass(MissileEntity.class,
                new AABB(core.getX() - 2D, core.getY() - 2D, core.getZ() - 2D,
                        core.getX() + 3D, core.getY() + 5D, core.getZ() + 3D)).stream()
                .filter(m -> m.getProfile() == com.hbm.port.missile.MissileSpecialType.DOOMSDAY_RUSTED)
                .findFirst().orElse(null);
        if (rusted == null || !rusted.getType().equals(com.hbm.port.entity.fx.FxEntityRegistration.MISSILE_DOOMSDAY_RUSTED.get())
                || rusted.targetX != 400 || rusted.targetZ != -400) {
            helper.fail("The rusted pad did not spawn the original rusted doomsday entity"); return;
        }
        rusted.discard();
        if (pad.isMissileLoaded() || !pad.getItem(LaunchPadRustedEntity.SLOT_CODE).isEmpty()
                || pad.getItem(LaunchPadRustedEntity.SLOT_KEY).isEmpty()) {
            helper.fail("The doomsday launch consumed the wrong pad components"); return;
        }
        if (!pad.canPlaceItem(LaunchPadRustedEntity.SLOT_CODE, new ItemStack(Missile3Registration.LAUNCH_CODE.get()))
                || pad.canPlaceItem(LaunchPadRustedEntity.SLOT_CODE, new ItemStack(Missile3Registration.LAUNCH_KEY.get()))) {
            helper.fail("The code slot accepts the wrong items"); return;
        }
        pad.setMissileLoaded(true);
        helper.getLevel().setBlockAndUpdate(core.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        pad.tick();
        if (pad.redstonePower() <= 0) { helper.fail("The rusted pad did not see the redstone signal"); return; }
        if (!pad.release()) { helper.fail("The release control did not unlock the missile"); return; }
        if (pad.isMissileLoaded() || pad.release()) { helper.fail("The release control unlocked twice"); return; }
        if (!pad.getItem(LaunchPadRustedEntity.SLOT_RELEASED).is(Missile3Registration.MISSILE_DOOMSDAY_RUSTED.get())) {
            helper.fail("The release control did not return the damaged doomsday missile"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void designatorOverridesThePadTarget(GameTestHelper helper) {
        ItemStack blank = new ItemStack(Missile3Registration.DESIGNATOR.get());
        DesignatorItem designator = (DesignatorItem) Missile3Registration.DESIGNATOR.get();
        if (designator.isReady(blank)) { helper.fail("A blank designator is ready"); return; }
        designator.setTarget(blank, null, 1_234, -567);
        if (!designator.isReady(blank) || designator.targetX(blank) != 1_234 || designator.targetZ(blank) != -567) {
            helper.fail("The designator did not store the original xCoord/zCoord tags"); return;
        }
        ItemStack ranged = new ItemStack(Missile3Registration.DESIGNATOR_RANGE.get());
        designator.setTarget(ranged, null, -42, 42);
        if (designator.targetX(ranged) != -42 || designator.targetZ(ranged) != 42) {
            helper.fail("The long range designator does not share the tag format"); return;
        }
        if (!(Missile3Registration.DESIGNATOR_MANUAL.get() instanceof DesignatorManualItem manual)
                || manual.isReady(new ItemStack(Missile3Registration.DESIGNATOR_MANUAL.get()))) {
            helper.fail("The manual designator registration changed"); return;
        }

        LaunchPadLargeEntity large = buildLargePad(helper);
        if (large == null) { helper.fail("Large pad core was not created"); return; }
        large.setItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(Missile3Registration.item(Missile3Type.BURST)));
        large.tick();
        large.setPower(LaunchPadLargeEntity.LAUNCH_POWER);
        large.fuelTank().setFill(12_000);
        large.oxidizerTank().setFill(12_000);
        large.setTarget(0, 0);
        if (!large.canPlaceItem(LaunchPadLargeEntity.SLOT_DESIGNATOR, blank)) {
            helper.fail("The large pad designator slot rejects designators"); return;
        }
        waitForLaunchReady(helper, large);
        large.setItem(LaunchPadLargeEntity.SLOT_DESIGNATOR, blank);
        if (!large.launchFromTarget()) { helper.fail("The large pad refused a ready designator launch"); return; }
        MissileEntity launched = lastMissile(helper);
        if (launched == null || launched.targetX != 1_234 || launched.targetZ != -567) {
            helper.fail("The designator did not override the stored pad target: "
                    + (launched == null ? "no missile" : launched.targetX + "/" + launched.targetZ)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void padsAndTier3MissileRoundTripThroughNbt(GameTestHelper helper) {
        LaunchPadLargeEntity large = buildLargePad(helper);
        if (large == null) { helper.fail("Large pad core was not created"); return; }
        large.setItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(Missile3Registration.item(Missile3Type.DRILL)));
        large.tick();
        large.setPower(54_321L);
        large.fuelTank().setFill(9_000);
        large.oxidizerTank().setFill(8_000);
        large.setTarget(1_234, -567);
        large.erected = true;
        large.readyToLoad = false;
        large.lift = 0.25F;
        large.erector = 45F;
        large.formFactor = MissileItem.MissileFormFactor.HUGE.ordinal();
        CompoundTag largeTag = large.saveWithoutMetadata();
        LaunchPadLargeEntity largeLoaded = new LaunchPadLargeEntity(large.getBlockPos(), large.getBlockState());
        largeLoaded.load(largeTag);
        if (largeLoaded.getPower() != 54_321L || largeLoaded.targetX() != 1_234 || largeLoaded.targetZ() != -567
                || !largeLoaded.erected || largeLoaded.readyToLoad || Math.abs(largeLoaded.lift() - 0.25F) > EPSILON
                || Math.abs(largeLoaded.erector() - 45F) > EPSILON
                || largeLoaded.formFactor != MissileItem.MissileFormFactor.HUGE.ordinal()) {
            helper.fail("Large pad scalar NBT changed"); return;
        }
        if (largeLoaded.fuelTank().getTankType() != HbmFluids.KEROSENE
                || largeLoaded.oxidizerTank().getTankType() != HbmFluids.OXYGEN
                || largeLoaded.fuelTank().getFill() != 9_000 || largeLoaded.oxidizerTank().getFill() != 8_000) {
            helper.fail("Large pad tank NBT changed"); return;
        }
        if (!(largeLoaded.getItem(LaunchPadLargeEntity.SLOT_MISSILE).getItem() instanceof MissileItem item)
                || item.profile != Missile3Type.DRILL) {
            helper.fail("Large pad inventory NBT changed"); return;
        }

        LaunchPadRustedEntity rusted = buildRustedPad(helper);
        if (rusted == null) { helper.fail("Rusted pad core was not created"); return; }
        rusted.setMissileLoaded(true);
        rusted.setItem(LaunchPadRustedEntity.SLOT_CODE, new ItemStack(Missile3Registration.LAUNCH_CODE.get()));
        rusted.setItem(LaunchPadRustedEntity.SLOT_KEY, new ItemStack(Missile3Registration.LAUNCH_KEY.get()));
        CompoundTag rustedTag = rusted.saveWithoutMetadata();
        LaunchPadRustedEntity rustedLoaded = new LaunchPadRustedEntity(rusted.getBlockPos(), rusted.getBlockState());
        rustedLoaded.load(rustedTag);
        if (!rustedLoaded.isMissileLoaded()
                || !rustedLoaded.getItem(LaunchPadRustedEntity.SLOT_CODE).is(Missile3Registration.LAUNCH_CODE.get())
                || !rustedLoaded.getItem(LaunchPadRustedEntity.SLOT_KEY).is(Missile3Registration.LAUNCH_KEY.get())) {
            helper.fail("Rusted pad NBT changed"); return;
        }

        BlockPos base = helper.absolutePos(CORE);
        MissileEntity missile = new MissileEntity(helper.getLevel(), base.getX() + 0.5D, 200D, base.getZ() + 0.5D,
                base.getX() + 30, base.getZ() + 5, Missile3Type.RAIN);
        for (int i = 0; i < 5; i++) missile.tick();
        CompoundTag missileTag = new CompoundTag();
        missile.saveWithoutId(missileTag);
        MissileEntity missileLoaded = new MissileEntity(helper.getLevel(), 0.5D, 1D, 0.5D, 0, 0, MissileType.GENERIC);
        missileLoaded.load(missileTag);
        if (missileLoaded.getProfile() != Missile3Type.RAIN || missileLoaded.targetX != base.getX() + 30
                || missileLoaded.targetZ != base.getZ() + 5
                || Math.abs(missileLoaded.velocity - missile.velocity) > 1.0E-9D) {
            helper.fail("Tier 3 missile NBT changed"); return;
        }
        if (MissileProfiles.byIndex(0) != MissileType.TEST || MissileProfiles.byIndex(1) != MissileType.GENERIC) {
            helper.fail("The tier 0..2 profile indices shifted"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rainWarheadSpawnsOneHundredSubmunitions(GameTestHelper helper) {
        BlockPos base = remoteBase(helper);
        buildPlatform(helper, base, 8);
        Level level = helper.getLevel();
        MissileEntity rain = new MissileEntity(level, base.getX() + 0.5D, base.getY() + 1D, base.getZ() + 0.5D,
                base.getX() + 1, base.getZ(), Missile3Type.RAIN);
        rain.onMissileImpact();
        if (!rain.isRemoved()) { helper.fail("The rain missile did not detonate"); return; }
        List<ClusterBombEntity> submunitions = level.getEntitiesOfClass(ClusterBombEntity.class,
                new AABB(base).inflate(48D));
        if (submunitions.size() != 100) {
            helper.fail("Expected the original 100 submunitions, got " + submunitions.size()); return;
        }
        if (!level.getBlockState(base.below()).isAir()) {
            helper.fail("The 25F primary explosion did not remove the impact block"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drillWarheadErodesConcreteLikeTheOriginal(GameTestHelper helper) {
        BlockPos base = remoteBase(helper);
        Level level = helper.getLevel();
        level.getChunk((base.getX() - 6) >> 4, (base.getZ() - 6) >> 4);
        level.getChunk((base.getX() + 6) >> 4, (base.getZ() + 6) >> 4);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -6; dy <= 0; dy++) {
                    level.setBlockAndUpdate(base.offset(dx, dy, dz), DecoRegistration.CONCRETE.get().defaultBlockState());
                }
            }
        }
        int before = countConcrete(level, base);
        MissileEffects.drill(level, base.getX() + 0.5D, base.getY() + 0.5D, base.getZ() + 0.5D, 10F, 30);
        int after = countConcrete(level, base);
        int eroded = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -6; dy <= 0; dy++) {
                    BlockState state = level.getBlockState(base.offset(dx, dy, dz));
                    if (state.is(Blocks.GRAVEL) || state.is(DecoRegistration.BRICK_CONCRETE_BROKEN.get())) eroded++;
                }
            }
        }
        if (after >= before) { helper.fail("The 30 eroding explosions did not remove any concrete: " + before + " -> " + after); return; }
        if (eroded == 0) { helper.fail("The ERRODE attribute left no gravel behind"); return; }
        helper.succeed();
    }

    private static int countConcrete(Level level, BlockPos base) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -6; dy <= 0; dy++) {
                    if (level.getBlockState(base.offset(dx, dy, dz)).is(DecoRegistration.CONCRETE.get())) count++;
                }
            }
        }
        return count;
    }

    /** Builds the 9 x 9 large pad at a high, empty level and returns its core entity. */
    private static LaunchPadLargeEntity buildLargePad(GameTestHelper helper) {
        BlockPos core = new BlockPos(helper.absolutePos(CORE).getX(), 100, helper.absolutePos(CORE).getZ());
        Level level = helper.getLevel();
        for (int dx = -5; dx <= 5; dx += 1) {
            level.getChunk((core.getX() + dx) >> 4, (core.getZ() - 5) >> 4);
            level.getChunk((core.getX() + dx) >> 4, (core.getZ() + 5) >> 4);
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) level.setBlockAndUpdate(core.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
        }
        BlockState state = Missile3Registration.LAUNCH_PAD_LARGE.get().defaultBlockState()
                .setValue(LaunchPadLargeBlock.FACING, Direction.SOUTH);
        // dummyable3: setPlacedBy takes the clicked anchor; the core sits four cells behind it.
        BlockPos anchor = core.relative(Direction.SOUTH, LaunchPadLargeBlock.SHAPE.offset());
        level.setBlockAndUpdate(anchor, state);
        ((LaunchPadLargeBlock) state.getBlock()).setPlacedBy(level, anchor, state, null, ItemStack.EMPTY);
        return level.getBlockEntity(core) instanceof LaunchPadLargeEntity pad ? pad : null;
    }

    /** Builds the 3 x 3 rusted pad at a high, empty level and returns its core entity. */
    private static LaunchPadRustedEntity buildRustedPad(GameTestHelper helper) {
        BlockPos core = new BlockPos(helper.absolutePos(CORE).getX() + 32, 100, helper.absolutePos(CORE).getZ());
        Level level = helper.getLevel();
        level.getChunk((core.getX() - 1) >> 4, (core.getZ() - 1) >> 4);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) level.setBlockAndUpdate(core.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
        }
        BlockState state = Missile3Registration.LAUNCH_PAD_RUSTED.get().defaultBlockState()
                .setValue(LaunchPadRustedBlock.FACING, Direction.SOUTH);
        BlockPos anchor = core.relative(Direction.SOUTH, LaunchPadRustedBlock.SHAPE.offset());
        level.setBlockAndUpdate(anchor, state);
        ((LaunchPadRustedBlock) state.getBlock()).setPlacedBy(level, anchor, state, null, ItemStack.EMPTY);
        return level.getBlockEntity(core) instanceof LaunchPadRustedEntity pad ? pad : null;
    }

    /** Runs the erector cycle of a pad built by {@link #buildLargePad} until it can launch. */
    private static void waitForLaunchReady(GameTestHelper helper, LaunchPadLargeEntity pad) {
        for (int i = 0; i < 400 && !pad.canLaunch(); i++) pad.tick();
        if (!pad.canLaunch()) helper.fail("The large pad did not become ready for the designator test");
    }

    private static MissileEntity lastMissile(GameTestHelper helper) {
        List<MissileEntity> missiles = helper.getLevel().getEntitiesOfClass(MissileEntity.class,
                new AABB(helper.absolutePos(CORE)).inflate(64D, 256D, 64D));
        return missiles.isEmpty() ? null : missiles.get(missiles.size() - 1);
    }

    /** Open sky above the terrain, far above every test template. */
    private static BlockPos remoteBase(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        return new BlockPos(core.getX() + 64, 200, core.getZ() + 64);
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
