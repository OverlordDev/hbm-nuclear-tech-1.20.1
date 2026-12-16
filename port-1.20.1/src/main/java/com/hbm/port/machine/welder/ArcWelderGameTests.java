package com.hbm.port.machine.welder;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.parts.PartsRegistration;
import com.hbm.port.material.parts2.Parts2Registration;
import com.hbm.port.material.welded.WeldedPlateMaterial;
import com.hbm.port.material.welded.WeldedPlateRegistration;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the arc welder slice: the exact {@code {1, 0, 1, 0, 1, 1}} multiblock and its
 * twelve cells, the ten original port definitions, the motor / dense wire / welded plate recipes,
 * the oxygen tungsten recipe, every stop condition, the upgrade formulas, the original NBT keys,
 * both port networks, the eight-slot menu and the welded plate tags.
 *
 * <p>The template is the 3 x 3 x 3 {@code hbm:empty}; the core sits at relative (1, 1, 1), so the
 * 3 x 2 x 2 body fits exactly and leaves one free row on the south side for ducts and cables. Ticks
 * are driven directly on the block entity for deterministic costs.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcWelderGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final String MOTOR = "hbm:arc_welder/motor";
    private static final String WELDED_IRON = "hbm:arc_welder/plate_welded_iron";
    private static final String WELDED_TUNGSTEN = "hbm:arc_welder/plate_welded_tungsten";

    @GameTest(template = "empty")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        Block machine = WelderRegistration.MACHINE_ARC_WELDER.get();
        Block part = WelderRegistration.MACHINE_ARC_WELDER_PART.get();
        if (machine.defaultDestroyTime() != 5.0F || part.defaultDestroyTime() != 5.0F) {
            helper.fail("Arc welder blocks do not keep the original hardness 5"); return;
        }
        if (machine.getExplosionResistance() != 30.0F || part.getExplosionResistance() != 30.0F) {
            helper.fail("Arc welder blocks do not keep the original blast resistance 30"); return;
        }
        if (!machine.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
                || !part.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Arc welder blocks are not in the pickaxe tag"); return;
        }
        if (!part.getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getDescriptionId().equals("block.hbm.machine_arc_welder")) {
            helper.fail("The arc welder does not use the block.hbm.machine_arc_welder key"); return;
        }

        BlockPos pos = helper.absolutePos(CORE);
        helper.getLevel().setBlockAndUpdate(pos, machine.defaultBlockState().setValue(ArcWelderBlock.FACING, FACING));
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(WelderRegistration.MACHINE_ARC_WELDER_ITEM.get())) {
            helper.fail("machine_arc_welder does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(ArcWelderLayout.DIMENSIONS, new int[]{1, 0, 1, 0, 1, 1}) || ArcWelderLayout.OFFSET != 0) {
            helper.fail("The dimensions or placement offset differ from MachineArcWelder"); return;
        }
        if (!Arrays.equals(ArcWelderLayout.rotate(ArcWelderLayout.DIMENSIONS, Direction.EAST), new int[]{1, 0, 1, 1, 1, 0})
                || !Arrays.equals(ArcWelderLayout.rotate(ArcWelderLayout.DIMENSIONS, Direction.NORTH), new int[]{1, 0, 0, 1, 1, 1})
                || !Arrays.equals(ArcWelderLayout.rotate(ArcWelderLayout.DIMENSIONS, Direction.WEST), new int[]{1, 0, 1, 1, 0, 1})) {
            helper.fail("The symmetric dimension rotation differs from MultiblockHandlerXR.rotate"); return;
        }

        List<BlockPos> occupied = ArcWelderLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != ArcWelderLayout.VOLUME || ArcWelderLayout.VOLUME != 12) {
            helper.fail("The footprint is " + occupied.size() + " cells instead of 12"); return;
        }
        if (!occupied.contains(CORE.above()) || !occupied.contains(CORE.offset(0, 0, -1))
                || !occupied.contains(CORE.offset(1, 1, -1))) {
            helper.fail("The 3 x 2 x 2 footprint is missing a corner or the top layer"); return;
        }

        List<ArcWelderLayout.Port> south = ArcWelderLayout.ports(CORE, Direction.SOUTH);
        if (south.size() != 10) { helper.fail("The original port table has ten entries, got " + south.size()); return; }
        expectPort(helper, south.get(0), CORE, Direction.SOUTH);
        expectPort(helper, south.get(3), CORE.offset(1, 0, 0), Direction.EAST);
        expectPort(helper, south.get(5), CORE.offset(0, 0, -1), Direction.NORTH);
        expectPort(helper, south.get(8), CORE.offset(1, 0, -1), Direction.EAST);
        List<ArcWelderLayout.Port> east = ArcWelderLayout.ports(CORE, Direction.EAST);
        expectPort(helper, east.get(0), CORE, Direction.EAST);
        expectPort(helper, east.get(3), CORE.offset(0, 0, -1), Direction.NORTH);
        if (ArcWelderLayout.portCells(CORE, FACING).size() != 6) { helper.fail("The machine does not have six port cells"); return; }

        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(WelderRegistration.MACHINE_ARC_WELDER.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(WelderRegistration.MACHINE_ARC_WELDER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!ArcWelderPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean port = pos.getY() == CORE.getY();
            if (state.getValue(ArcWelderPartBlock.PORT) != port) { helper.fail("Wrong port flag at " + pos); return; }
            if (port && !(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ArcWelderPartEntity)) {
                helper.fail("Port part at " + pos + " has no proxy entity"); return;
            }
            if (!port && helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Upper part at " + pos + " carries a block entity"); return;
            }
        }

        List<ArcWelderLayout.Port> actual = welder.getPorts();
        if (actual.size() != 10) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 10; i++) {
            if (!actual.get(i).pos().equals(helper.absolutePos(south.get(i).pos())) || actual.get(i).side() != south.get(i).side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        if (!Arrays.equals(welder.getAccessibleSlotsAt(helper.absolutePos(CORE.offset(1, 0, 0))), new int[]{0, 3})
                || !Arrays.equals(welder.getAccessibleSlotsAt(helper.absolutePos(CORE.offset(0, 0, -1))), new int[]{1, 3})
                || !Arrays.equals(welder.getAccessibleSlotsAt(helper.absolutePos(CORE.offset(-1, 0, 0))), new int[]{2, 3})
                || !Arrays.equals(welder.getAccessibleSlotsAt(helper.absolutePos(CORE)), new int[]{})) {
            helper.fail("The original per-port inventory routing differs"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placesWithOriginalFacingAndOffset(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(CORE);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            if (!placeBlock(player, pos).consumesAction()) { helper.fail("Placement failed for facing " + facing); return; }
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(WelderRegistration.MACHINE_ARC_WELDER.get())) { helper.fail("Block missing for facing " + facing); return; }
            if (state.getValue(ArcWelderBlock.FACING) != facing) { helper.fail("Facing is wrong for " + facing); return; }
            if (!(helper.getLevel().getBlockEntity(pos) instanceof ArcWelderEntity)) {
                helper.fail("The core is not at the clicked block for " + facing); return;
            }
            for (BlockPos part : ArcWelderLayout.occupiedPositions(CORE, facing)) {
                boolean coreCell = part.equals(CORE);
                BlockState partState = helper.getLevel().getBlockState(helper.absolutePos(part));
                if (coreCell ? !partState.is(WelderRegistration.MACHINE_ARC_WELDER.get())
                        : !partState.is(WelderRegistration.MACHINE_ARC_WELDER_PART.get())) {
                    helper.fail("Placement did not fill " + part + " for " + facing); return;
                }
            }
            helper.getLevel().destroyBlock(pos, false);
        }
        player.setYRot(yawFor(FACING));
        player.setYHeadRot(yawFor(FACING));
        placeBlock(player, pos);
        helper.getLevel().destroyBlock(pos, true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4),
                entity -> entity.getItem().is(WelderRegistration.MACHINE_ARC_WELDER_ITEM.get()));
        int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (drops.size() != 1 || count != 1) { helper.fail("Expected one arc welder drop, got " + drops.size() + " stacks / " + count + " items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void weldedPlatesKeepMaterialsAndTags(GameTestHelper helper) {
        if (WeldedPlateRegistration.creativeItems().size() != 6) {
            helper.fail("Expected the six ported welded plate materials"); return;
        }
        TagKey<Item> welded = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "plates/welded"));
        for (WeldedPlateMaterial material : WeldedPlateMaterial.values()) {
            Item item = WeldedPlateRegistration.item(material);
            if (item == null) { helper.fail("Missing welded plate " + material.id()); return; }
            ItemStack stack = new ItemStack(item);
            if (!stack.is(welded)) { helper.fail(material.id() + " is not in forge:plates/welded"); return; }
            TagKey<Item> materialTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "plates/welded/" + material.tagName()));
            if (!stack.is(materialTag)) { helper.fail(material.id() + " is not in forge:plates/welded/" + material.tagName()); return; }
            if (material.moltenColor() != WeldedPlateRegistration.tint(stack, 0)) {
                helper.fail(material.id() + " does not use the original molten colour"); return;
            }
        }
        for (String skipped : new String[]{"plate_welded_gold", "plate_welded_lead", "plate_welded_zirconium",
                "plate_welded_tcalloy", "plate_welded_cdalloy", "plate_welded_cmb", "plate_welded_osmiridium"}) {
            if (WeldedPlateRegistration.item(skipped) != null) { helper.fail("Invented welded plate " + skipped); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesKeepOriginalValues(GameTestHelper helper) {
        List<ArcWelderRecipe> all = ArcWelderRecipes.all(helper.getLevel());
        if (all.size() != 30) { helper.fail("Expected the thirty ported arc welder recipes, got " + all.size()); return; }

        ArcWelderRecipe motor = ArcWelderRecipes.byId(helper.getLevel(), new ResourceLocation(MOTOR));
        if (motor == null) { helper.fail("Missing the motor recipe"); return; }
        if (motor.duration() != 100 || motor.consumption() != 400L || motor.output().getCount() != 2
                || !motor.output().is(PartsRegistration.item("motor"))) {
            helper.fail("The motor recipe does not keep 100 ticks / 400 HE / two motors"); return;
        }
        if (motor.ingredients().size() != 2
                || !motor.ingredients().get(0).ingredient().test(new ItemStack(HbmPort.PLATE_STEEL.get()))
                || motor.ingredients().get(0).count() != 2
                || !motor.ingredients().get(1).ingredient().test(new ItemStack(PartsRegistration.item("wire_dense_red_copper")))
                || motor.ingredients().get(1).count() != 2) {
            helper.fail("The motor recipe is not steel plate x2 + dense red copper wire x2"); return;
        }
        if (!motor.matches(List.of(new ItemStack(HbmPort.PLATE_STEEL.get(), 2),
                new ItemStack(PartsRegistration.item("wire_dense_red_copper"), 2)))) {
            helper.fail("The motor recipe does not match its two inputs"); return;
        }
        if (motor.matches(List.of(new ItemStack(HbmPort.PLATE_STEEL.get(), 1),
                new ItemStack(PartsRegistration.item("wire_dense_red_copper"), 2)))) {
            helper.fail("The motor recipe matched a one-item stack"); return;
        }
        if (motor.matches(List.of(new ItemStack(HbmPort.PLATE_STEEL.get(), 2),
                new ItemStack(PartsRegistration.item("wire_dense_red_copper"), 2), new ItemStack(Items.DIRT)))) {
            helper.fail("The motor recipe matched an extra input"); return;
        }

        ArcWelderRecipe iron = ArcWelderRecipes.byId(helper.getLevel(), new ResourceLocation(WELDED_IRON));
        if (iron == null || iron.duration() != 100 || iron.consumption() != 100L || iron.fluid() != null
                || iron.output().getCount() != 1 || !iron.output().is(WeldedPlateRegistration.item(WeldedPlateMaterial.IRON))) {
            helper.fail("The welded iron recipe values differ from the original"); return;
        }
        ArcWelderRecipe tungsten = ArcWelderRecipes.byId(helper.getLevel(), new ResourceLocation(WELDED_TUNGSTEN));
        if (tungsten == null || tungsten.duration() != 1_200 || tungsten.consumption() != 250_000L
                || tungsten.fluid() != HbmFluids.OXYGEN || tungsten.fluidAmount() != 1_000) {
            helper.fail("The welded tungsten recipe does not keep 1,200 ticks / 250,000 HE / 1,000 mB oxygen"); return;
        }
        ArcWelderRecipe copperWire = ArcWelderRecipes.byId(helper.getLevel(), new ResourceLocation("hbm:arc_welder/wire_dense_copper"));
        if (copperWire == null || copperWire.duration() != 100 || copperWire.consumption() != 10_000L
                || copperWire.output().getCount() != 1 || copperWire.ingredients().get(0).count() != 8) {
            helper.fail("The dense copper wire recipe does not keep its original values"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void motorRecipeCompletesWithExactOutput(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(HbmPort.PLATE_STEEL.get(), 2));
        welder.setItem(ArcWelderEntity.SLOT_INPUT_2, new ItemStack(PartsRegistration.item("wire_dense_red_copper"), 2));
        welder.power = 40_000L;
        welder.maxPower = 40_000L;

        for (int i = 0; i < 99; i++) tick(helper, welder);
        if (!welder.getItem(ArcWelderEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The motor completed before 100 ticks"); return; }
        if (welder.getItem(ArcWelderEntity.SLOT_INPUT_1).getCount() != 2
                || welder.getItem(ArcWelderEntity.SLOT_INPUT_2).getCount() != 2) {
            helper.fail("An input was consumed before completion"); return;
        }
        if (welder.progress != 99) { helper.fail("Progress after 99 ticks is " + welder.progress); return; }

        tick(helper, welder);
        ItemStack output = welder.getItem(ArcWelderEntity.SLOT_OUTPUT);
        if (!output.is(PartsRegistration.item("motor")) || output.getCount() != 2) { helper.fail("The motor recipe did not produce two motors"); return; }
        if (!welder.getItem(ArcWelderEntity.SLOT_INPUT_1).isEmpty() || !welder.getItem(ArcWelderEntity.SLOT_INPUT_2).isEmpty()) {
            helper.fail("The motor recipe did not consume both inputs"); return;
        }
        if (welder.power != 0L || welder.consumption != 400L || welder.processTime != 100 || welder.maxPower != 8_000L) {
            helper.fail("Motor completion state is wrong: power=" + welder.power + " consumption=" + welder.consumption
                    + " processTime=" + welder.processTime + " maxPower=" + welder.maxPower); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void weldedPlateRecipeCompletesAtExactDuration(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(Parts2Registration.item("plate_cast_iron"), 2));
        welder.power = 10_000L;
        welder.maxPower = 10_000L;

        for (int i = 0; i < 99; i++) tick(helper, welder);
        if (!welder.getItem(ArcWelderEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The welded plate completed before 100 ticks"); return; }
        tick(helper, welder);
        ItemStack output = welder.getItem(ArcWelderEntity.SLOT_OUTPUT);
        if (!output.is(WeldedPlateRegistration.item(WeldedPlateMaterial.IRON)) || output.getCount() != 1) {
            helper.fail("The welded iron recipe did not produce one welded iron plate"); return;
        }
        if (!welder.getItem(ArcWelderEntity.SLOT_INPUT_1).isEmpty() || welder.power != 0L) {
            helper.fail("The welded iron recipe did not consume two cast plates and 10,000 HE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void oxygenRecipeConsumesTheOriginalFluid(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(Parts2Registration.item("plate_cast_tungsten"), 2));
        welder.getTank().setTankType(HbmFluids.OXYGEN);
        welder.getTank().setFill(1_000);
        welder.power = 250_000L * 1_200L;
        welder.maxPower = 250_000L * 1_200L;

        for (int i = 0; i < 1_199; i++) tick(helper, welder);
        if (!welder.getItem(ArcWelderEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The tungsten plate completed before 1,200 ticks"); return; }
        if (welder.getTank().getFill() != 1_000) { helper.fail("Oxygen was consumed before completion"); return; }
        tick(helper, welder);
        if (!welder.getItem(ArcWelderEntity.SLOT_OUTPUT).is(WeldedPlateRegistration.item(WeldedPlateMaterial.TUNGSTEN))) {
            helper.fail("The oxygen tungsten recipe did not produce a welded tungsten plate"); return;
        }
        if (welder.getTank().getFill() != 0 || welder.power != 0L) {
            helper.fail("The oxygen recipe did not consume 1,000 mB and 300,000,000 HE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void insufficientPowerInputAndSpaceStopProcessing(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(Parts2Registration.item("plate_cast_iron"), 2));
        welder.power = 99L;

        for (int i = 0; i < 10; i++) tick(helper, welder);
        if (welder.progress != 0 || welder.power != 99L) { helper.fail("The machine processed below 100 HE"); return; }

        welder.power = 100L;
        tick(helper, welder);
        if (welder.progress != 1 || welder.power != 0L) { helper.fail("The machine did not start at exactly 100 HE"); return; }
        tick(helper, welder);
        if (welder.progress != 0) { helper.fail("Progress did not reset after the power ran out"); return; }

        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(Parts2Registration.item("plate_cast_iron"), 1));
        welder.power = 1_000L;
        for (int i = 0; i < 5; i++) tick(helper, welder);
        if (welder.progress != 0 || welder.power != 1_000L) { helper.fail("A one-item input stack did not block the two-item recipe"); return; }

        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(Parts2Registration.item("plate_cast_iron"), 2));
        welder.setItem(ArcWelderEntity.SLOT_OUTPUT, new ItemStack(Items.DIRT));
        tick(helper, welder);
        if (welder.progress != 0 || welder.power != 1_000L) { helper.fail("An incompatible output item did not block the machine"); return; }

        welder.setItem(ArcWelderEntity.SLOT_OUTPUT,
                new ItemStack(WeldedPlateRegistration.item(WeldedPlateMaterial.IRON), 64));
        tick(helper, welder);
        if (welder.progress != 0 || welder.power != 1_000L) { helper.fail("A full output stack did not block the machine"); return; }

        welder.setItem(ArcWelderEntity.SLOT_OUTPUT,
                new ItemStack(WeldedPlateRegistration.item(WeldedPlateMaterial.IRON), 63));
        tick(helper, welder);
        if (welder.progress != 1 || welder.power != 900L) { helper.fail("A 63/64 output did not accept one more plate"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void upgradeSlotsKeepOriginalFormulas(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(Parts2Registration.item("plate_cast_iron"), 2));

        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        tick(helper, welder);
        if (welder.processTime != 50 || welder.consumption != 400L || welder.maxPower != 8_000L) {
            helper.fail("Speed III is not duration / 2 at +300% consumption"); return;
        }

        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_SPEED, ItemStack.EMPTY);
        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_POWER, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        tick(helper, welder);
        if (welder.processTime != 200 || welder.consumption != 50L || welder.maxPower != 1_000L) {
            helper.fail("Power III is not double duration at half consumption"); return;
        }

        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_POWER, ItemStack.EMPTY);
        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_POWER, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        tick(helper, welder);
        if (welder.processTime != 150 || welder.consumption != 350L || welder.maxPower != 7_000L) {
            helper.fail("The combined speed/power formulas differ from the original"); return;
        }

        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        welder.setItem(ArcWelderEntity.SLOT_UPGRADE_POWER, ItemStack.EMPTY);
        welder.power = 8_000L;
        welder.progress = 0;
        tick(helper, welder);
        if (welder.progress != 4 || welder.power != 6_200L || welder.consumption != 800L) {
            helper.fail("Overdrive III is not +4 progress at x8 consumption"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        BlockState state = WelderRegistration.MACHINE_ARC_WELDER.get().defaultBlockState();
        ArcWelderEntity welder = new ArcWelderEntity(BlockPos.ZERO, state);
        welder.power = 54_321L;
        welder.maxPower = 123_456L;
        welder.progress = 17;
        welder.processTime = 333;
        welder.consumption = 4_242L;
        welder.getTank().setTankType(HbmFluids.OXYGEN);
        welder.getTank().setFill(12_345);
        welder.setItem(ArcWelderEntity.SLOT_INPUT_1, new ItemStack(HbmPort.PLATE_STEEL.get(), 3));
        welder.setItem(ArcWelderEntity.SLOT_OUTPUT, new ItemStack(PartsRegistration.item("motor"), 2));

        CompoundTag tag = welder.saveWithoutMetadata();
        if (!tag.contains("power") || !tag.contains("maxPower") || !tag.contains("progress")
                || !tag.contains("processTime") || !tag.contains("t") || !tag.contains("t_type")) {
            helper.fail("The original NBT keys are missing"); return;
        }
        if (tag.contains("consumption")) { helper.fail("The port invented a consumption NBT key"); return; }

        ArcWelderEntity loaded = new ArcWelderEntity(BlockPos.ZERO, state);
        loaded.load(tag);
        if (loaded.power != 54_321L || loaded.maxPower != 123_456L || loaded.progress != 17 || loaded.processTime != 333) {
            helper.fail("The scalar NBT values did not round-trip"); return;
        }
        if (loaded.getTank().getTankType() != HbmFluids.OXYGEN || loaded.getTank().getFill() != 12_345) {
            helper.fail("The tank did not round-trip through the original t keys"); return;
        }
        if (!loaded.getItem(ArcWelderEntity.SLOT_INPUT_1).is(HbmPort.PLATE_STEEL.get())
                || loaded.getItem(ArcWelderEntity.SLOT_INPUT_1).getCount() != 3
                || !loaded.getItem(ArcWelderEntity.SLOT_OUTPUT).is(PartsRegistration.item("motor"))
                || loaded.getItem(ArcWelderEntity.SLOT_OUTPUT).getCount() != 2) {
            helper.fail("The inventory did not round-trip"); return;
        }
        if (loaded.consumption != 0L) { helper.fail("Consumption should not be persisted, like the original"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidIdentifierRetypesTheTank(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.getTank().setTankType(HbmFluids.WATER);
        welder.getTank().setFill(1_000);
        welder.setItem(ArcWelderEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.OXYGEN, HbmFluids.NONE));
        tick(helper, welder);
        if (welder.getTank().getTankType() != HbmFluids.OXYGEN || welder.getTank().getFill() != 0) {
            helper.fail("The identifier did not retype and void the tank"); return;
        }
        if (welder.getItem(ArcWelderEntity.SLOT_FLUID_ID).isEmpty()) { helper.fail("The identifier was moved out of its slot"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.getTank().setTankType(HbmFluids.OXYGEN);
        welder.getTank().setFill(0);

        BlockPos partPos = CORE.offset(-1, 0, 0);
        BlockPos ductPos = CORE.offset(-1, 0, 1);
        BlockPos barrelPos = CORE.offset(0, 0, 1);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing fluid duct or barrel"); return; }
        duct.setFluidType(HbmFluids.OXYGEN);
        barrel.setTankType(HbmFluids.OXYGEN);
        barrel.setMode(BarrelEntity.MODE_SEND);
        barrel.tank.setFill(5_000);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(partPos)) instanceof ArcWelderPartEntity part)
                || part.getFluidCore() != welder) {
            helper.fail("The ground port part does not resolve to the arc welder core"); return;
        }

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (welder.getTank().getFill() != 5_000 || barrel.tank.getFill() != 0) {
            helper.fail("Oxygen did not flow through the port: welder=" + welder.getTank().getFill()
                    + " barrel=" + barrel.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        welder.power = 0L;

        BlockPos cablePos = CORE.offset(1, 0, 1);
        BlockPos sourcePos = CORE.offset(0, 0, 1);
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 1_000L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (welder.power != 1_000L || source.power != 0L) {
            helper.fail("Power did not flow through the port: welder=" + welder.power + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ArcWelderEntity welder = new ArcWelderEntity(BlockPos.ZERO,
                WelderRegistration.MACHINE_ARC_WELDER.get().defaultBlockState());
        welder.power = 12_345_678L;
        welder.maxPower = 20_000_000L;
        welder.consumption = 400L;
        welder.progress = 33;
        welder.processTime = 100;
        welder.getTank().setTankType(HbmFluids.OXYGEN);
        welder.getTank().setFill(5_000);
        ArcWelderMenu menu = (ArcWelderMenu) welder.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 44) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 44"); return; }
        int[][] expected = {{17, 36}, {35, 36}, {53, 36}, {107, 36}, {152, 72}, {17, 63}, {89, 63}, {107, 63},
                {8, 122}, {152, 180}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 7, 8, 43};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at " + menu.getSlot(indexes[i]).x + "/" + menu.getSlot(indexes[i]).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }

        if (menu.getSlot(ArcWelderEntity.SLOT_OUTPUT).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The output slot accepts items"); return;
        }
        if (!menu.getSlot(ArcWelderEntity.SLOT_UPGRADE_SPEED).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || menu.getSlot(ArcWelderEntity.SLOT_UPGRADE_SPEED).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Upgrade slot validation is wrong"); return;
        }
        if (!menu.getSlot(ArcWelderEntity.SLOT_BATTERY).mayPlace(new ItemStack(Items.DIRT))
                || !menu.getSlot(ArcWelderEntity.SLOT_FLUID_ID).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Battery or fluid identifier slot is not a plain slot"); return;
        }

        if (menu.power() != 12_345_678L || menu.maxPower() != 20_000_000L || menu.consumption() != 400L
                || menu.progress() != 33 || menu.processTime() != 100 || menu.tankFill() != 5_000
                || menu.tankTypeId() != HbmFluids.OXYGEN.getId()) {
            helper.fail("Menu split values do not recombine to the original amounts"); return;
        }

        menu.getSlot(8).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 8);
        if (!menu.getSlot(ArcWelderEntity.SLOT_UPGRADE_SPEED).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach slot 6"); return;
        }
        menu.getSlot(9).set(ItemFluidIdentifier.create(HbmFluids.OXYGEN, HbmFluids.NONE));
        menu.quickMoveStack(player, 9);
        if (!(menu.getSlot(ArcWelderEntity.SLOT_FLUID_ID).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking a fluid identifier did not reach slot 5"); return;
        }
        menu.getSlot(10).set(new ItemStack(Items.DIRT));
        menu.quickMoveStack(player, 10);
        if (!menu.getSlot(ArcWelderEntity.SLOT_INPUT_1).getItem().is(Items.DIRT)) {
            helper.fail("Shift-clicking a plain item did not reach the inputs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedRecipesAndItemsAreAbsent(GameTestHelper helper) {
        for (String skipped : new String[]{"plate_welded_cmb", "plate_welded_gold", "plate_welded_lead",
                "part_lde_aluminium", "part_lde_titanium", "neutron_reflector",
                "missile_anti_ballistic", "missile_emp_strong", "missile_burst", "missile_inferno",
                "missile_rain", "missile_drill", "missile_nuclear", "missile_nuclear_cluster",
                "missile_volcano"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "arc_welder/" + skipped)).isPresent()) {
                helper.fail("Invented skipped recipe " + skipped); return;
            }
        }
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(WelderRegistration.ARC_WELDER_TYPE.get()).size() != 30) {
            helper.fail("More than the thirty ported recipes are loaded"); return;
        }
        // The exotic welded plates (zirconium, TC/CD alloy, combine steel, osmiridium) are ported
        // by the exotic1 slice under their material ids; their recipes are checked there.
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void serializerRoundTripsOriginalFields(GameTestHelper helper) {
        ArcWelderRecipe recipe = ArcWelderRecipes.byId(helper.getLevel(), new ResourceLocation(WELDED_TUNGSTEN));
        if (recipe == null) { helper.fail("Missing the tungsten recipe"); return; }
        ArcWelderRecipe.Serializer serializer = (ArcWelderRecipe.Serializer) WelderRegistration.ARC_WELDER_SERIALIZER.get();
        ByteBuf bytes = Unpooled.buffer();
        FriendlyByteBuf buffer = new FriendlyByteBuf(bytes);
        serializer.toNetwork(buffer, recipe);
        ArcWelderRecipe copy = serializer.fromNetwork(recipe.getId(), buffer);
        if (buffer.readableBytes() != 0 || copy.duration() != 1_200 || copy.consumption() != 250_000L
                || copy.fluid() != HbmFluids.OXYGEN || copy.fluidAmount() != 1_000
                || copy.ingredients().size() != 1 || copy.ingredients().get(0).count() != 2
                || !copy.output().is(WeldedPlateRegistration.item(WeldedPlateMaterial.TUNGSTEN))) {
            helper.fail("The arc welder serializer did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loadedFlagFollowsChunkAndRemoval(GameTestHelper helper) {
        ArcWelderEntity welder = build(helper, CORE, FACING);
        if (welder == null) { helper.fail("Arc welder core was not created"); return; }
        if (!welder.isLoaded()) { helper.fail("A fresh arc welder is not loaded"); return; }
        welder.onChunkUnloaded();
        if (welder.isLoaded()) { helper.fail("onChunkUnloaded did not clear the loaded flag"); return; }
        welder.tick();
        if (!welder.isLoaded()) { helper.fail("A tick did not restore the loaded flag"); return; }
        welder.setRemoved();
        if (welder.isLoaded()) { helper.fail("setRemoved did not clear the loaded flag"); return; }
        helper.succeed();
    }

    private static void expectPort(GameTestHelper helper, ArcWelderLayout.Port port, BlockPos pos, Direction side) {
        if (!port.pos().equals(pos) || port.side() != side) {
            helper.fail("Port at " + port.pos() + "/" + port.side() + " is not " + pos + "/" + side);
        }
    }

    private static ArcWelderEntity build(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos pos = helper.absolutePos(core);
        BlockState state = WelderRegistration.MACHINE_ARC_WELDER.get().defaultBlockState().setValue(ArcWelderBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(pos, state);
        BlockState placed = helper.getLevel().getBlockState(pos);
        ((ArcWelderBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), pos, placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(pos) instanceof ArcWelderEntity welder ? welder : null;
    }

    private static void tick(GameTestHelper helper, ArcWelderEntity welder) {
        BlockPos pos = welder.getBlockPos();
        ArcWelderEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), welder);
    }

    private static InteractionResult placeBlock(Player player, BlockPos pos) {
        BlockItem item = (BlockItem) WelderRegistration.MACHINE_ARC_WELDER_ITEM.get();
        return item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static float yawFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0F;
            case EAST -> 90F;
            case SOUTH -> 180F;
            case WEST -> 270F;
            default -> 0F;
        };
    }
}
